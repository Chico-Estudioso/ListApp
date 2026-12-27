package com.chicoestudioso.listapp.repos

import org.json.JSONArray
import org.json.JSONObject
import java.time.OffsetDateTime

/**
 * Convierte la respuesta de `/repos/{owner}/{repo}/events` en eventos relevantes.
 * Ignora ruido (estrellas, ramas, sincronizaciones de PR, comentarios, etc.).
 */
object GitHubEventsParser {

    fun parse(raw: String, fallbackRepoFullName: String = ""): List<RepoRawEvent> {
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val events = mutableListOf<RepoRawEvent>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val eventId = obj.text("id")
            if (eventId.isBlank()) continue
            val type = obj.text("type")
            val actor = obj.optJSONObject("actor")?.text("login").orEmpty().ifBlank { "alguien" }
            val repoFullName = obj.optJSONObject("repo")?.text("name").orEmpty()
                .ifBlank { fallbackRepoFullName }
            if (repoFullName.isBlank()) continue
            val createdAt = parseIsoMillis(obj.text("created_at"))
            val payload = obj.optJSONObject("payload") ?: JSONObject()
            val event = when (type) {
                "PullRequestEvent" -> parsePullRequest(eventId, payload, repoFullName, actor, createdAt)
                "IssuesEvent" -> parseIssue(eventId, payload, repoFullName, actor, createdAt)
                "ReleaseEvent" -> parseRelease(eventId, payload, actor, createdAt)
                "PushEvent" -> parsePush(eventId, payload, repoFullName, actor, createdAt)
                "ForkEvent" -> parseFork(eventId, payload, repoFullName, actor, createdAt)
                "CreateEvent" -> parseCreate(eventId, payload, repoFullName, actor, createdAt)
                else -> null
            }
            if (event != null) events.add(event)
        }
        return events.sortedByDescending { it.createdAtMillis }
    }

    private fun parsePullRequest(
        eventId: String,
        payload: JSONObject,
        repoFullName: String,
        actor: String,
        createdAt: Long
    ): RepoRawEvent? {
        val action = payload.text("action")
        val pr = payload.optJSONObject("pull_request") ?: return null
        val merged = action == "merged" || pr.optBoolean("merged", false) || pr.text("merged_at").isNotBlank()
        val actionLabel = when (action) {
            "opened" -> "abierta"
            "reopened" -> "reabierta"
            "merged" -> "mergeada"
            "closed" -> if (merged) "mergeada" else "cerrada"
            else -> return null
        }
        val number = pr.optInt("number", 0).takeIf { it > 0 } ?: payload.optInt("number", 0)
        val title = pr.text("title").ifBlank {
            if (number > 0) "Pull request #$number" else "Pull request"
        }
        val url = pr.text("html_url").ifBlank {
            if (number > 0) "https://github.com/$repoFullName/pull/$number" else "https://github.com/$repoFullName/pulls"
        }
        return RepoRawEvent(
            eventId = eventId,
            kind = RepoEventKind.PULL_REQUEST,
            actionLabel = actionLabel,
            headline = title,
            details = pr.text("body"),
            url = url,
            actor = actor,
            createdAtMillis = createdAt
        )
    }

    private val PR_URL_NUMBER_REGEX = Regex("/pulls?/(\\d+)(?:[/?#]|$)")
    private val PLACEHOLDER_PR_TITLE_REGEX = Regex("^Pull request #\\d+$")

    fun extractPullRequestNumber(url: String): Int? =
        PR_URL_NUMBER_REGEX.find(url)?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it > 0 }

    fun isPlaceholderPullRequestTitle(title: String): Boolean =
        PLACEHOLDER_PR_TITLE_REGEX.matches(title.trim())

    fun needsPullRequestEnrichment(event: RepoRawEvent): Boolean {
        if (event.kind != RepoEventKind.PULL_REQUEST) return false
        return event.details.isBlank() || isPlaceholderPullRequestTitle(event.headline)
    }

    fun mergePullRequestDetails(event: RepoRawEvent, info: GitHubPullRequestInfo): RepoRawEvent =
        event.copy(
            headline = info.title.trim().ifBlank { event.headline },
            details = info.body.trim().ifBlank { event.details },
            url = info.htmlUrl.trim().ifBlank { event.url }
        )

    private fun parseIssue(
        eventId: String,
        payload: JSONObject,
        repoFullName: String,
        actor: String,
        createdAt: Long
    ): RepoRawEvent? {
        val actionLabel = when (payload.text("action")) {
            "opened" -> "abierta"
            "reopened" -> "reabierta"
            "closed" -> "cerrada"
            else -> return null
        }
        val issue = payload.optJSONObject("issue") ?: return null
        val number = issue.optInt("number", 0)
        val title = issue.text("title").ifBlank { "Issue #$number" }
        return RepoRawEvent(
            eventId = eventId,
            kind = RepoEventKind.ISSUE,
            actionLabel = actionLabel,
            headline = title,
            details = issue.text("body"),
            url = issue.text("html_url").ifBlank { "https://github.com/$repoFullName/issues/$number" },
            actor = actor,
            createdAtMillis = createdAt
        )
    }

    private fun parseRelease(
        eventId: String,
        payload: JSONObject,
        actor: String,
        createdAt: Long
    ): RepoRawEvent? {
        val action = payload.text("action")
        if (action != "published" && action != "released" && action != "prereleased") return null
        val release = payload.optJSONObject("release") ?: return null
        val tag = release.text("tag_name")
        val name = release.text("name")
        val prerelease = release.optBoolean("prerelease", false)
        return RepoRawEvent(
            eventId = eventId,
            kind = RepoEventKind.RELEASE,
            actionLabel = if (prerelease) "pre-release publicada" else "publicada",
            headline = name.ifBlank { tag }.ifBlank { "Nueva release" },
            details = release.text("body"),
            url = release.text("html_url"),
            actor = actor,
            createdAtMillis = createdAt
        )
    }

    private fun parsePush(
        eventId: String,
        payload: JSONObject,
        repoFullName: String,
        actor: String,
        createdAt: Long
    ): RepoRawEvent? {
        val commits = payload.optJSONArray("commits") ?: return null
        val messages = mutableListOf<String>()
        var firstCommitUrl = ""
        for (i in 0 until commits.length()) {
            val commit = commits.optJSONObject(i) ?: continue
            val message = commit.text("message").lineSequence()
                .map { it.trim() }
                .firstOrNull { it.isNotBlank() }
                .orEmpty()
            if (message.isNotBlank()) messages.add(message)
            if (firstCommitUrl.isBlank()) {
                val sha = commit.text("sha")
                if (sha.isNotBlank()) firstCommitUrl = "https://github.com/$repoFullName/commit/$sha"
            }
            if (messages.size >= 8) break
        }
        if (messages.isEmpty()) return null
        val branch = payload.text("ref").removePrefix("refs/heads/")
        val compareUrl = payload.text("compare")
        val url = compareUrl.ifBlank { firstCommitUrl }.ifBlank { "https://github.com/$repoFullName" }
        val details = buildString {
            if (branch.isNotBlank()) append("Branch $branch\n")
            append(messages.joinToString("\n"))
        }
        return RepoRawEvent(
            eventId = eventId,
            kind = RepoEventKind.COMMITS,
            actionLabel = if (commits.length() > 1) "${commits.length()} commits" else "commit",
            headline = messages.first(),
            details = details,
            url = url,
            actor = actor,
            createdAtMillis = createdAt
        )
    }

    private fun parseFork(
        eventId: String,
        payload: JSONObject,
        repoFullName: String,
        actor: String,
        createdAt: Long
    ): RepoRawEvent? {
        val forkee = payload.optJSONObject("forkee") ?: return null
        val repoName = repoFullName.substringAfter('/', repoFullName)
        val fullName = forkee.text("full_name").ifBlank { "$actor/$repoName" }
        val description = forkee.text("description")
        return RepoRawEvent(
            eventId = eventId,
            kind = RepoEventKind.FORK,
            actionLabel = "nuevo fork",
            headline = fullName,
            details = description.ifBlank { "Fork of $repoFullName" },
            url = forkee.text("html_url").ifBlank { "https://github.com/$fullName" },
            actor = actor,
            createdAtMillis = createdAt
        )
    }

    private fun parseCreate(
        eventId: String,
        payload: JSONObject,
        repoFullName: String,
        actor: String,
        createdAt: Long
    ): RepoRawEvent? {
        if (payload.text("ref_type") != "tag") return null
        val ref = payload.text("ref")
        if (ref.isBlank()) return null
        val encoded = ref.replace(" ", "%20")
        return RepoRawEvent(
            eventId = eventId,
            kind = RepoEventKind.TAG,
            actionLabel = "nueva etiqueta",
            headline = ref,
            details = "",
            url = "https://github.com/$repoFullName/tree/$encoded",
            actor = actor,
            createdAtMillis = createdAt
        )
    }

    private fun parseIsoMillis(value: String): Long =
        runCatching { OffsetDateTime.parse(value).toInstant().toEpochMilli() }.getOrDefault(0L)

    private fun JSONObject.text(key: String): String {
        if (!has(key) || isNull(key)) return ""
        return optString(key, "").trim()
    }
}
