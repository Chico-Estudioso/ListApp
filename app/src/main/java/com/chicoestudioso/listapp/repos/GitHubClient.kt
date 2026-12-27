package com.chicoestudioso.listapp.repos

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class GitHubException(message: String) : Exception(message)

data class GitHubRepoInfo(
    val fullName: String,
    val description: String,
    val htmlUrl: String
)

data class GitHubPullRequestInfo(
    val number: Int,
    val title: String,
    val body: String,
    val htmlUrl: String
)

/** Cliente mínimo de la API REST pública de GitHub (repos, eventos y detalle de PRs). */
object GitHubClient {

    private const val API_BASE = "https://api.github.com"

    suspend fun fetchRepo(slug: RepoSlug, token: String?): GitHubRepoInfo =
        withContext(Dispatchers.IO) {
            val body = request("$API_BASE/repos/${slug.owner}/${slug.name}", token)
            val json = runCatching { JSONObject(body) }.getOrNull()
                ?: throw GitHubException("Respuesta inesperada de GitHub.")
            val fullName = json.text("full_name")
            if (fullName.isBlank()) throw GitHubException("Repositorio no encontrado.")
            GitHubRepoInfo(
                fullName = fullName,
                description = json.text("description"),
                htmlUrl = json.text("html_url").ifBlank { "https://github.com/$fullName" }
            )
        }

    suspend fun fetchEvents(repoFullName: String, token: String?): List<RepoRawEvent> =
        withContext(Dispatchers.IO) {
            val body = request("$API_BASE/repos/$repoFullName/events?per_page=30", token)
            GitHubEventsParser.parse(body, repoFullName)
        }

    /**
     * Obtiene título y descripción de una pull request porque `/events` de GitHub
     * suele devolver un payload reducido sin `title` ni `body`.
     */
    suspend fun fetchPullRequest(
        repoFullName: String,
        number: Int,
        token: String?
    ): GitHubPullRequestInfo? = withContext(Dispatchers.IO) {
        if (number <= 0) return@withContext null
        val raw = request("$API_BASE/repos/$repoFullName/pulls/$number", token)
        parsePullRequestJson(raw, number)
    }

    internal fun parsePullRequestJson(raw: String, fallbackNumber: Int): GitHubPullRequestInfo? {
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val number = json.optInt("number", fallbackNumber).takeIf { it > 0 } ?: fallbackNumber
        val title = json.text("title")
        val body = json.text("body")
        val htmlUrl = json.text("html_url")
        if (title.isBlank() && body.isBlank()) return null
        return GitHubPullRequestInfo(
            number = number,
            title = title,
            body = body,
            htmlUrl = htmlUrl
        )
    }

    private fun request(url: String, token: String?): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 25_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "ListApp")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            if (!token.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer ${token.trim()}")
            }
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val message = runCatching { JSONObject(body).optString("message") }.getOrDefault("")
                throw GitHubException(friendlyError(code, message, connection.getHeaderField("X-RateLimit-Remaining")))
            }
            return body
        } catch (e: GitHubException) {
            throw e
        } catch (_: IOException) {
            throw GitHubException("No se pudo conectar con GitHub. Comprueba la conexión a internet.")
        } finally {
            connection.disconnect()
        }
    }

    private fun friendlyError(code: Int, message: String, remaining: String?): String {
        val lower = message.lowercase()
        return when {
            code == 401 -> "Token de GitHub no válido o caducado. Revísalo en Ajustes."
            code == 403 && (remaining == "0" || lower.contains("rate limit")) ->
                "Límite de peticiones de GitHub alcanzado. Añade un token en Ajustes o espera unos minutos."
            code == 404 ->
                "Repositorio no encontrado o sin acceso. Si es privado, configura un token de GitHub en Ajustes."
            code == 429 -> "GitHub ha limitado las peticiones. Inténtalo de nuevo más tarde."
            message.isNotBlank() -> "GitHub ($code): $message"
            else -> "GitHub respondió con error $code."
        }
    }

    private fun JSONObject.text(key: String): String {
        if (!has(key) || isNull(key)) return ""
        return optString(key, "").trim()
    }
}
