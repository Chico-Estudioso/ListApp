package com.chicoestudioso.listapp.repos

import org.json.JSONArray
import org.json.JSONObject
import java.net.URI

enum class RepoEventKind(val label: String, val emoji: String) {
    RELEASE("Release", "🚀"),
    PULL_REQUEST("Pull request", "🔀"),
    ISSUE("Issue", "🐛"),
    COMMITS("Commits", "💻"),
    FORK("Fork", "🍴"),
    TAG("Etiqueta", "🏷️")
}

enum class RepoAiProvider(val label: String) {
    NONE("Sin IA (solo local)"),
    GEMINI("Gemini"),
    ANTHROPIC("Anthropic"),
    OPENAI_COMPATIBLE("OpenAI compatible")
}

data class RepoSlug(val owner: String, val name: String) {
    val fullName: String get() = "$owner/$name"
    val htmlUrl: String get() = "https://github.com/$owner/$name"
}

/** Repositorio vigilado. `seenEventIds` evita volver a avisar de eventos ya procesados. */
data class WatchedRepo(
    val fullName: String,
    val owner: String,
    val name: String,
    val description: String = "",
    val addedAtMillis: Long = 0L,
    val lastCheckedAtMillis: Long = 0L,
    val lastError: String? = null,
    val seenEventIds: List<String> = emptyList()
)

/** Evento relevante extraído de la API de eventos de GitHub, aún sin traducir/resumir. */
data class RepoRawEvent(
    val eventId: String,
    val kind: RepoEventKind,
    val actionLabel: String,
    val headline: String,
    val details: String,
    val url: String,
    val actor: String,
    val createdAtMillis: Long
)

data class RepoNewsItem(
    val id: String,
    val repoFullName: String,
    val eventId: String,
    val kind: RepoEventKind,
    val actionLabel: String,
    val title: String,
    val summary: String,
    val url: String,
    val actor: String,
    val createdAtMillis: Long,
    val fetchedAtMillis: Long,
    val read: Boolean = false,
    val aiGenerated: Boolean = false
)

data class RepoAiSettings(
    val provider: RepoAiProvider = RepoAiProvider.NONE,
    val model: String = "",
    val baseUrl: String = ""
)

/** Convierte un enlace o texto de GitHub en `owner/repo`. No depende de Android. */
object RepoLinkParser {

    private val SEGMENT = Regex("^[A-Za-z0-9_.-]+$")
    private val SSH = Regex("^git@github\\.com:(.+)$", RegexOption.IGNORE_CASE)

    fun parse(input: String): RepoSlug? {
        var text = input.trim().trim('"', '\'', '<', '>')
        if (text.isBlank()) return null
        val sshMatch = SSH.matchEntire(text)
        text = if (sshMatch != null) {
            sshMatch.groupValues[1]
        } else {
            val lower = text.lowercase()
            when {
                lower.startsWith("http://") || lower.startsWith("https://") -> {
                    val uri = runCatching { URI(text) }.getOrNull() ?: return null
                    val host = uri.host?.lowercase() ?: return null
                    if (host != "github.com" && host != "www.github.com") return null
                    uri.path.orEmpty().trim('/')
                }
                lower.startsWith("github.com/") || lower.startsWith("www.github.com/") -> {
                    text.substringAfter('/', "").trim('/')
                }
                else -> text
            }
        }
        text = text.substringBefore('?').substringBefore('#').trim('/')
        if (text.endsWith(".git", ignoreCase = true)) text = text.dropLast(4)
        val parts = text.split('/').filter { it.isNotBlank() }
        if (parts.size < 2) return null
        val owner = parts[0].trim()
        val name = parts[1].trim().let { if (it.endsWith(".git", ignoreCase = true)) it.dropLast(4) else it }
        if (!SEGMENT.matches(owner) || !SEGMENT.matches(name)) return null
        if (owner == "." || owner == ".." || name == "." || name == "..") return null
        if (owner.equals("github.com", ignoreCase = true)) return null
        return RepoSlug(owner, name)
    }
}

/** Serialización JSON local de repositorios y novedades. */
object RepoJson {

    fun encodeRepos(repos: List<WatchedRepo>): String {
        val array = JSONArray()
        repos.forEach { repo ->
            array.put(
                JSONObject()
                    .put("fullName", repo.fullName)
                    .put("owner", repo.owner)
                    .put("name", repo.name)
                    .put("description", repo.description)
                    .put("addedAt", repo.addedAtMillis)
                    .put("lastCheckedAt", repo.lastCheckedAtMillis)
                    .put("lastError", repo.lastError ?: JSONObject.NULL)
                    .put("seenEventIds", JSONArray(repo.seenEventIds))
            )
        }
        return array.toString()
    }

    fun decodeRepos(raw: String?): List<WatchedRepo> {
        if (raw.isNullOrBlank()) return emptyList()
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val result = mutableListOf<WatchedRepo>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val fullName = obj.text("fullName")
            if (fullName.isBlank()) continue
            val owner = obj.text("owner").ifBlank { fullName.substringBefore('/', "") }
            val name = obj.text("name").ifBlank { fullName.substringAfter('/', "") }
            result.add(
                WatchedRepo(
                    fullName = fullName,
                    owner = owner,
                    name = name,
                    description = obj.text("description"),
                    addedAtMillis = obj.optLong("addedAt", 0L),
                    lastCheckedAtMillis = obj.optLong("lastCheckedAt", 0L),
                    lastError = obj.text("lastError").takeIf { it.isNotBlank() },
                    seenEventIds = obj.optJSONArray("seenEventIds").stringList()
                )
            )
        }
        return result
    }

    fun encodeNews(news: List<RepoNewsItem>): String {
        val array = JSONArray()
        news.forEach { item ->
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("repoFullName", item.repoFullName)
                    .put("eventId", item.eventId)
                    .put("kind", item.kind.name)
                    .put("actionLabel", item.actionLabel)
                    .put("title", item.title)
                    .put("summary", item.summary)
                    .put("url", item.url)
                    .put("actor", item.actor)
                    .put("createdAt", item.createdAtMillis)
                    .put("fetchedAt", item.fetchedAtMillis)
                    .put("read", item.read)
                    .put("aiGenerated", item.aiGenerated)
            )
        }
        return array.toString()
    }

    fun decodeNews(raw: String?): List<RepoNewsItem> {
        if (raw.isNullOrBlank()) return emptyList()
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val result = mutableListOf<RepoNewsItem>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.text("id")
            if (id.isBlank()) continue
            val kind = runCatching { RepoEventKind.valueOf(obj.text("kind")) }
                .getOrDefault(RepoEventKind.COMMITS)
            result.add(
                RepoNewsItem(
                    id = id,
                    repoFullName = obj.text("repoFullName"),
                    eventId = obj.text("eventId"),
                    kind = kind,
                    actionLabel = obj.text("actionLabel"),
                    title = obj.text("title"),
                    summary = obj.text("summary"),
                    url = obj.text("url"),
                    actor = obj.text("actor"),
                    createdAtMillis = obj.optLong("createdAt", 0L),
                    fetchedAtMillis = obj.optLong("fetchedAt", 0L),
                    read = obj.optBoolean("read", false),
                    aiGenerated = obj.optBoolean("aiGenerated", false)
                )
            )
        }
        return result
    }

    private fun JSONObject.text(key: String): String {
        if (!has(key) || isNull(key)) return ""
        return optString(key, "").trim()
    }

    private fun JSONArray?.stringList(): List<String> {
        if (this == null) return emptyList()
        val result = mutableListOf<String>()
        for (i in 0 until length()) {
            val value = optString(i, "").trim()
            if (value.isNotBlank()) result.add(value)
        }
        return result
    }
}
