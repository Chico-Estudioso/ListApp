package com.chicoestudioso.listapp.claude

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

open class ClaudeUsageException(message: String) : Exception(message)

class ClaudeAuthException(message: String) : ClaudeUsageException(message)

/**
 * Consulta el endpoint de uso de Claude Code con las credenciales OAuth guardadas.
 *
 * El endpoint (`/api/oauth/usage`) es el mismo que usa Claude Code para mostrar el consumo;
 * no es una API pública documentada para terceros, así que puede cambiar o limitar peticiones.
 */
object ClaudeUsageService {

    private const val USAGE_URL = "https://api.anthropic.com/api/oauth/usage"
    private const val TOKEN_URL = "https://console.anthropic.com/v1/oauth/token"
    private const val CLIENT_ID = "9d1c250a-e61b-44d9-88ed-5944d1962f5e"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 20_000
    private const val REFRESH_SKEW_MS = 2 * 60 * 1000L

    private val mutex = Mutex()

    private data class HttpResult(val code: Int, val body: String)

    suspend fun refresh(context: Context): ClaudeUsageSnapshot = mutex.withLock {
        val app = context.applicationContext
        try {
            withContext(Dispatchers.IO) { doRefresh(app) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ClaudeUsageException) {
            ClaudeUsageRepository.recordError(app, e.message ?: "No se pudo consultar el uso de Claude.")
            throw e
        } catch (e: IOException) {
            val message = "No se pudo conectar con Claude: ${e.message ?: "error de red"}"
            ClaudeUsageRepository.recordError(app, message)
            throw ClaudeUsageException(message)
        } catch (e: Exception) {
            val message = "No se pudo consultar el uso de Claude: ${e.message ?: "error desconocido"}"
            ClaudeUsageRepository.recordError(app, message)
            throw ClaudeUsageException(message)
        }
    }

    /** Refresca solo si el monitor está activo y el último dato tiene más de [maxAgeMillis]. */
    suspend fun refreshIfStale(context: Context, maxAgeMillis: Long) {
        val app = context.applicationContext
        if (!ClaudeUsageRepository.isEnabled(app) || !ClaudeUsageRepository.hasCredentials(app)) return
        val snapshot = ClaudeUsageRepository.loadSnapshot(app)
        val age = System.currentTimeMillis() - (snapshot?.fetchedAtMillis ?: 0L)
        if (age < maxAgeMillis) return
        runCatching { refresh(app) }
    }

    private fun doRefresh(app: Context): ClaudeUsageSnapshot {
        var credentials = ClaudeUsageRepository.loadCredentials(app)
            ?: throw ClaudeUsageException("No hay credenciales de Claude Code guardadas.")

        ClaudeUsageRepository.recordAttempt(app, System.currentTimeMillis())

        if (needsRefresh(credentials)) {
            tryRefresh(app, credentials)?.let { credentials = it }
        }

        var result = requestUsage(credentials.accessToken)
        if ((result.code == 401 || result.code == 403) && !credentials.refreshToken.isNullOrBlank()) {
            val refreshed = tryRefresh(app, credentials)
            if (refreshed != null) {
                credentials = refreshed
                result = requestUsage(credentials.accessToken)
            }
        }

        if (result.code !in 200..299) {
            val message = when (result.code) {
                401, 403 -> "La sesión de Claude Code ha caducado o no es válida. Copia de nuevo las credenciales."
                429 -> "Claude está limitando las consultas de uso. Se reintentará más tarde."
                else -> "No se pudo consultar el uso de Claude (HTTP ${result.code})."
            }
            if (result.code == 401 || result.code == 403) throw ClaudeAuthException(message)
            throw ClaudeUsageException(message)
        }

        val snapshot = ClaudeUsageParser.parseUsage(result.body, System.currentTimeMillis())
            ?: throw ClaudeUsageException("La respuesta de uso de Claude no es válida.")

        ClaudeUsageRepository.saveSnapshot(app, snapshot)
        ClaudeUsageRepository.clearError(app)
        ClaudeUsageRepository.recordAttempt(app, snapshot.fetchedAtMillis)

        if (ClaudeUsageRepository.isEnabled(app)) {
            if (ClaudeUsageRepository.ongoingNotification(app)) {
                ClaudeUsageNotifier.showStatusNotification(app, snapshot, ongoing = true)
            }
            ClaudeUsageNotifier.maybeNotifyThresholds(app, snapshot)
            ClaudeUsageScheduler.rescheduleResetAlarms(app)
        }
        return snapshot
    }

    private fun needsRefresh(credentials: ClaudeCredentials): Boolean {
        val expiresAt = credentials.expiresAtMillis ?: return false
        return expiresAt <= System.currentTimeMillis() + REFRESH_SKEW_MS
    }

    private fun tryRefresh(app: Context, credentials: ClaudeCredentials): ClaudeCredentials? {
        val refreshToken = credentials.refreshToken?.takeIf { it.isNotBlank() } ?: return null
        val body = JSONObject()
            .put("grant_type", "refresh_token")
            .put("refresh_token", refreshToken)
            .put("client_id", CLIENT_ID)
            .toString()
        val result = runCatching { execute("POST", TOKEN_URL, body) }.getOrNull() ?: return null
        if (result.code !in 200..299) return null
        val json = runCatching { JSONObject(result.body) }.getOrNull() ?: return null
        val accessToken = json.optString("access_token").takeIf { it.isNotBlank() } ?: return null
        val newRefresh = json.optString("refresh_token").takeIf { it.isNotBlank() } ?: refreshToken
        val expiresIn = json.optLong("expires_in", 3600L).coerceAtLeast(60L)
        val updated = credentials.copy(
            accessToken = accessToken,
            refreshToken = newRefresh,
            expiresAtMillis = System.currentTimeMillis() + expiresIn * 1000L
        )
        if (!ClaudeUsageRepository.saveCredentials(app, updated)) return null
        return updated
    }

    private fun requestUsage(accessToken: String): HttpResult =
        execute(
            method = "GET",
            url = USAGE_URL,
            body = null,
            headers = mapOf(
                "Authorization" to "Bearer $accessToken",
                "anthropic-beta" to "oauth-2025-04-20",
                "Accept" to "application/json",
                "User-Agent" to "claude-code/2.0.55"
            )
        )

    private fun execute(
        method: String,
        url: String,
        body: String?,
        headers: Map<String, String> = emptyMap()
    ): HttpResult {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Content-Type", "application/json")
            headers.forEach { (key, value) -> setRequestProperty(key, value) }
            if (body != null) {
                doOutput = true
            }
        }
        return try {
            if (body != null) {
                connection.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                    writer.write(body)
                }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val responseBody = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            HttpResult(code, responseBody)
        } finally {
            connection.disconnect()
        }
    }
}
