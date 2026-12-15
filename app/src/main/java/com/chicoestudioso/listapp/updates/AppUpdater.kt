package com.chicoestudioso.listapp.updates

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val version: String,
    val tag: String,
    val notes: String,
    val downloadUrl: String,
    val size: Long,
    val releaseUrl: String
)

class UpdateException(message: String) : Exception(message)

sealed interface InstallAttempt {
    data object Started : InstallAttempt
    data object NeedsPermission : InstallAttempt
    data class Failed(val message: String) : InstallAttempt
}

/** Intenta abrir el instalador del sistema con el APK descargado. */
fun attemptInstallUpdate(context: Context, file: File): InstallAttempt {
    if (!AppUpdater.canInstallPackages(context)) return InstallAttempt.NeedsPermission
    return runCatching { AppUpdater.launchInstaller(context, file) }.fold(
        onSuccess = { InstallAttempt.Started },
        onFailure = { error ->
            InstallAttempt.Failed(
                "No se pudo abrir el instalador: ${error.message ?: "error desconocido"}"
            )
        }
    )
}

/**
 * Actualizador integrado basado en las releases de GitHub.
 * Descarga el APK adjunto a la última release estable y abre el instalador del sistema.
 */
object AppUpdater {

    private const val REPO = "Chico-Estudioso/ListApp"
    private const val RELEASES_API = "https://api.github.com/repos/$REPO/releases/latest"
    private const val UPDATE_DIR = "updates"
    private const val UPDATE_FILE = "listapp-update.apk"
    private const val APK_MIME = "application/vnd.android.package-archive"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 20_000

    @Suppress("DEPRECATION")
    fun currentVersion(context: Context): String {
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        return packageInfo.versionName?.takeIf { it.isNotBlank() } ?: "0.0.0"
    }

    /**
     * Devuelve [UpdateInfo] si la última release publicada es más nueva que la versión instalada,
     * o `null` si ya estamos al día. Lanza [UpdateException] ante fallos de red o formato.
     */
    suspend fun checkForUpdate(context: Context): UpdateInfo? {
        val current = currentVersion(context)
        val info = withContext(Dispatchers.IO) { fetchLatestRelease(current) }
        if (info == null) {
            // Si ya estamos al día, limpiamos cualquier APK descargado previamente.
            runCatching { updateFile(context).delete() }
        }
        return info
    }

    private fun fetchLatestRelease(currentVersion: String): UpdateInfo? {
        val connection = (URL(RELEASES_API).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "ListApp/$currentVersion")
        }
        try {
            val code = try {
                connection.responseCode
            } catch (e: IOException) {
                throw UpdateException("No se pudo conectar con GitHub. Comprueba tu conexión a Internet.")
            }
            if (code == 404) return null
            if (code == 403 || code == 429) {
                throw UpdateException("GitHub ha limitado las peticiones temporalmente. Inténtalo de nuevo en unos minutos.")
            }
            if (code !in 200..299) {
                throw UpdateException("GitHub respondió con un error ($code). Inténtalo de nuevo más tarde.")
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = try {
                JSONObject(body)
            } catch (e: Exception) {
                throw UpdateException("La respuesta de GitHub no tiene un formato válido.")
            }

            val tag = json.optString("tag_name").trim().ifBlank { json.optString("name").trim() }
            if (tag.isBlank()) throw UpdateException("La última release no tiene una versión válida.")
            if (!isNewerVersion(tag, currentVersion)) return null

            val version = tag.removePrefix("v").removePrefix("V")
            val notes = json.optString("body").trim()
            val releaseUrl = json.optString("html_url").trim()
            val asset = findApkAsset(json)
                ?: throw UpdateException("La release $version no incluye ningún APK descargable.")
            return UpdateInfo(
                version = version,
                tag = tag,
                notes = notes,
                downloadUrl = asset.first,
                size = asset.second,
                releaseUrl = releaseUrl
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun findApkAsset(json: JSONObject): Pair<String, Long>? {
        val assets = json.optJSONArray("assets") ?: return null
        var fallback: Pair<String, Long>? = null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name")
            if (!name.endsWith(".apk", ignoreCase = true)) continue
            val url = asset.optString("browser_download_url").trim()
            if (url.isBlank()) continue
            val size = asset.optLong("size", 0L)
            val candidate = url to size
            if (name.equals("app-release.apk", ignoreCase = true)) return candidate
            if (fallback == null) fallback = candidate
        }
        return fallback
    }

    /** Descarga el APK en `filesDir/updates/listapp-update.apk` e informa del progreso (0..100). */
    suspend fun downloadUpdate(
        context: Context,
        info: UpdateInfo,
        onProgress: (Int) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val directory = File(context.filesDir, UPDATE_DIR).apply { mkdirs() }
        val target = File(directory, UPDATE_FILE)
        val temp = File(directory, "$UPDATE_FILE.tmp")
        if (temp.exists()) temp.delete()

        val connection = (URL(info.downloadUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "ListApp/${currentVersion(context)}")
        }
        try {
            val code = try {
                connection.responseCode
            } catch (e: IOException) {
                throw UpdateException("No se pudo conectar con GitHub para descargar la actualización.")
            }
            if (code !in 200..299) {
                throw UpdateException("No se pudo descargar la actualización (error $code).")
            }
            val total = connection.contentLengthLong.takeIf { it > 0 } ?: info.size
            var downloaded = 0L
            var lastPercent = -1
            var lastReported = 0L
            connection.inputStream.use { input ->
                temp.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0 && (downloaded - lastReported >= 256 * 1024 || downloaded == total)) {
                            lastReported = downloaded
                            val percent = ((downloaded * 100) / total).toInt().coerceIn(0, 100)
                            if (percent != lastPercent) {
                                lastPercent = percent
                                withContext(Dispatchers.Main) { onProgress(percent) }
                            }
                        }
                    }
                }
            }
            if (downloaded <= 0L) {
                throw UpdateException("El APK descargado está vacío.")
            }
            if (info.size > 0L && downloaded != info.size) {
                throw UpdateException("La descarga quedó incompleta. Inténtalo de nuevo.")
            }
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            withContext(Dispatchers.Main) { onProgress(100) }
            target
        } finally {
            connection.disconnect()
            if (temp.exists()) temp.delete()
        }
    }

    fun updateFile(context: Context): File = File(File(context.filesDir, UPDATE_DIR), UPDATE_FILE)

    fun canInstallPackages(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    fun installPermissionIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        )

    /** Lanza el instalador del sistema para el APK descargado (actualización sobre la app actual). */
    fun launchInstaller(context: Context, apk: File) {
        check(apk.exists()) { "No se encuentra el APK descargado." }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apk
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, APK_MIME)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun isNewerVersion(latest: String, current: String): Boolean {
        val latestParts = parseVersion(latest)
        val currentParts = parseVersion(current)
        if (latestParts.isEmpty()) return false
        val size = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until size) {
            val newPart = latestParts.getOrElse(i) { 0 }
            val oldPart = currentParts.getOrElse(i) { 0 }
            if (newPart != oldPart) return newPart > oldPart
        }
        return false
    }

    private fun parseVersion(raw: String): List<Int> {
        val clean = raw.trim().removePrefix("v").removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
        return clean.split('.').mapNotNull { part -> part.toIntOrNull() }
    }
}
