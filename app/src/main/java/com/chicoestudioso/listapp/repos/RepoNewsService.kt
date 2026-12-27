package com.chicoestudioso.listapp.repos

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class RepoNewsException(message: String) : Exception(message)

data class RepoRefreshOutcome(
    val newItems: List<RepoNewsItem>,
    val errors: List<String>
)

/**
 * Lógica de la pestaña Repos: validar/añadir repositorios, consultar novedades en GitHub,
 * resumir/traducir con IA o en local, guardar el feed y lanzar la notificación agrupada.
 */
object RepoNewsService {

    private val mutex = Mutex()
    private const val MAX_NEWS = 200
    private const val MAX_BASELINE_EVENTS = 5
    private const val MAX_NEW_EVENTS_PER_CHECK = 20
    private const val MAX_SEEN_IDS = 150
    private const val MAX_ANON_PR_FETCHES = 5
    private const val MAX_BACKFILL_PRS_PER_REFRESH = 5

    suspend fun addRepo(context: Context, input: String): WatchedRepo = mutex.withLock {
        val app = context.applicationContext
        val slug = RepoLinkParser.parse(input)
            ?: throw RepoNewsException("Enlace no válido. Ejemplo: https://github.com/usuario/repositorio")
        val repos = ReposRepository.loadRepos(app)
        if (repos.any { it.fullName.equals(slug.fullName, ignoreCase = true) }) {
            throw RepoNewsException("Ese repositorio ya está en tu lista.")
        }
        val token = ReposRepository.githubToken(app)
        val info = GitHubClient.fetchRepo(slug, token)
        val canonical = RepoLinkParser.parse(info.fullName) ?: slug
        if (repos.any { it.fullName.equals(canonical.fullName, ignoreCase = true) }) {
            throw RepoNewsException("Ese repositorio ya está en tu lista.")
        }
        val now = System.currentTimeMillis()
        val events = GitHubClient.fetchEvents(canonical.fullName, token)
        val baseline = enrichPullRequests(canonical.fullName, events.take(MAX_BASELINE_EVENTS), token)
        val summaries = summarizeEvents(app, baseline)
        val items = baseline.map { raw ->
            toNewsItem(canonical.fullName, raw, summaries[raw.eventId], read = true, now = now)
        }
        val repo = WatchedRepo(
            fullName = canonical.fullName,
            owner = canonical.owner,
            name = canonical.name,
            description = info.description,
            addedAtMillis = now,
            lastCheckedAtMillis = now,
            lastError = null,
            seenEventIds = events.map { it.eventId }.distinct().take(MAX_SEEN_IDS)
        )
        ReposRepository.saveRepos(app, repos + repo)
        if (items.isNotEmpty()) {
            val merged = prune(items + ReposRepository.loadNews(app))
            ReposRepository.saveNews(app, merged)
        }
        repo
    }

    suspend fun refreshAll(context: Context, notify: Boolean): RepoRefreshOutcome = mutex.withLock {
        val app = context.applicationContext
        val repos = ReposRepository.loadRepos(app)
        if (repos.isEmpty()) return@withLock RepoRefreshOutcome(emptyList(), emptyList())
        val token = ReposRepository.githubToken(app)
        val newsById = ReposRepository.loadNews(app).associateBy { it.id }.toMutableMap()
        val newUnread = mutableListOf<RepoNewsItem>()
        val errors = mutableListOf<String>()

        val updatedRepos = repos.map { repo ->
            try {
                val events = GitHubClient.fetchEvents(repo.fullName, token)
                val seen = repo.seenEventIds.toSet()
                val unseen = events.filter { it.eventId !in seen }
                val baseline = repo.lastCheckedAtMillis <= 0L
                val rawSelected = if (baseline) {
                    unseen.take(MAX_BASELINE_EVENTS)
                } else {
                    unseen.take(MAX_NEW_EVENTS_PER_CHECK)
                }
                val prCache = mutableMapOf<Int, GitHubPullRequestInfo?>()
                val selected = enrichPullRequests(repo.fullName, rawSelected, token, prCache)
                val summaries = summarizeEvents(app, selected)
                val now = System.currentTimeMillis()
                selected.forEach { raw ->
                    val item = toNewsItem(
                        repoFullName = repo.fullName,
                        raw = raw,
                        summary = summaries[raw.eventId],
                        read = baseline,
                        now = now
                    )
                    newsById[item.id] = item
                    if (!baseline) newUnread.add(item)
                }
                if (!token.isNullOrBlank()) {
                    backfillPlaceholderPullRequests(app, repo.fullName, token, newsById, prCache)
                }
                repo.copy(
                    lastCheckedAtMillis = now,
                    lastError = null,
                    seenEventIds = (events.map { it.eventId } + repo.seenEventIds)
                        .distinct()
                        .take(MAX_SEEN_IDS)
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val message = e.message?.takeIf { it.isNotBlank() }
                    ?: "No se pudo actualizar el repositorio."
                errors.add("${repo.fullName}: $message")
                repo.copy(
                    lastCheckedAtMillis = System.currentTimeMillis(),
                    lastError = message
                )
            }
        }

        ReposRepository.saveRepos(app, updatedRepos)
        ReposRepository.saveNews(app, prune(newsById.values.toList()))

        if (newUnread.isNotEmpty() && notify && ReposRepository.notifyEnabled(app)) {
            ReposNotifier.showNewsSummary(app, newUnread)
        }
        RepoRefreshOutcome(newUnread, errors)
    }

    suspend fun removeRepo(context: Context, fullName: String) = mutex.withLock {
        val app = context.applicationContext
        ReposRepository.saveRepos(app, ReposRepository.loadRepos(app).filterNot { it.fullName == fullName })
        ReposRepository.saveNews(app, ReposRepository.loadNews(app).filterNot { it.repoFullName == fullName })
    }

    suspend fun setRead(context: Context, id: String, read: Boolean) = mutex.withLock {
        val app = context.applicationContext
        val news = ReposRepository.loadNews(app)
        if (news.none { it.id == id }) return@withLock
        ReposRepository.saveNews(
            app,
            news.map { if (it.id == id) it.copy(read = read) else it }
        )
    }

    suspend fun markAllRead(context: Context) = mutex.withLock {
        val app = context.applicationContext
        val news = ReposRepository.loadNews(app)
        if (news.none { !it.read }) return@withLock
        ReposRepository.saveNews(app, news.map { if (it.read) it else it.copy(read = true) })
    }

    private suspend fun summarizeEvents(
        context: Context,
        events: List<RepoRawEvent>
    ): Map<String, RepoSummary> {
        if (events.isEmpty()) return emptyMap()
        val settings = ReposRepository.aiSettings(context)
        val key = ReposRepository.aiKey(context)
        if (settings.provider != RepoAiProvider.NONE && !key.isNullOrBlank()) {
            if (ReposRepository.tryConsumeAiCall(context)) {
                try {
                    val result = RepoAiClient.summarize(events, settings, key)
                    if (result.isNotEmpty()) {
                        ReposRepository.clearAiError(context)
                        return result
                    }
                    ReposRepository.recordAiError(context, "La IA no devolvió un resumen válido.")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    ReposRepository.recordAiError(
                        context,
                        e.message ?: "Error al consultar el servicio de IA."
                    )
                }
            } else {
                ReposRepository.recordAiError(
                    context,
                    "Límite diario de IA alcanzado (${ReposRepository.MAX_AI_CALLS_PER_DAY} llamadas). Se usa la traducción local."
                )
            }
        }
        return RepoLocalSummarizer.summarize(events)
    }

    private fun toNewsItem(
        repoFullName: String,
        raw: RepoRawEvent,
        summary: RepoSummary?,
        read: Boolean,
        now: Long
    ): RepoNewsItem {
        val fallback = RepoSummary(
            title = raw.headline.take(140).ifBlank { raw.kind.label },
            summary = RepoSummaryText.extractiveSummary(raw.details),
            aiGenerated = false
        )
        val finalSummary = summary ?: fallback
        return RepoNewsItem(
            id = "$repoFullName:${raw.eventId}",
            repoFullName = repoFullName,
            eventId = raw.eventId,
            kind = raw.kind,
            actionLabel = raw.actionLabel,
            title = finalSummary.title.ifBlank { raw.headline.ifBlank { raw.actionLabel } },
            summary = finalSummary.summary,
            url = raw.url,
            actor = raw.actor,
            createdAtMillis = raw.createdAtMillis,
            fetchedAtMillis = now,
            read = read,
            aiGenerated = finalSummary.aiGenerated
        )
    }

    private suspend fun enrichPullRequests(
        repoFullName: String,
        events: List<RepoRawEvent>,
        token: String?,
        cache: MutableMap<Int, GitHubPullRequestInfo?> = mutableMapOf()
    ): List<RepoRawEvent> {
        val maxFetches = if (token.isNullOrBlank()) MAX_ANON_PR_FETCHES else Int.MAX_VALUE
        var fetchCount = 0
        return events.map { event ->
            if (!GitHubEventsParser.needsPullRequestEnrichment(event)) return@map event
            val number = GitHubEventsParser.extractPullRequestNumber(event.url) ?: return@map event
            val info = if (cache.containsKey(number)) {
                cache[number]
            } else if (fetchCount < maxFetches) {
                fetchCount++
                try {
                    GitHubClient.fetchPullRequest(repoFullName, number, token)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }.also { cache[number] = it }
            } else {
                null
            }
            if (info != null) GitHubEventsParser.mergePullRequestDetails(event, info) else event
        }
    }

    private suspend fun backfillPlaceholderPullRequests(
        context: Context,
        repoFullName: String,
        token: String,
        newsById: MutableMap<String, RepoNewsItem>,
        cache: MutableMap<Int, GitHubPullRequestInfo?>
    ) {
        val candidates = newsById.values
            .filter { item ->
                item.repoFullName == repoFullName &&
                    item.kind == RepoEventKind.PULL_REQUEST &&
                    item.summary.isBlank() &&
                    GitHubEventsParser.isPlaceholderPullRequestTitle(item.title)
            }
            .sortedByDescending { it.createdAtMillis }
            .take(MAX_BACKFILL_PRS_PER_REFRESH)
        if (candidates.isEmpty()) return

        val syntheticEvents = candidates.mapNotNull { item ->
            val number = GitHubEventsParser.extractPullRequestNumber(item.url) ?: return@mapNotNull null
            val info = if (cache.containsKey(number)) {
                cache[number]
            } else {
                try {
                    GitHubClient.fetchPullRequest(repoFullName, number, token)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }.also { cache[number] = it }
            } ?: return@mapNotNull null
            item to RepoRawEvent(
                eventId = item.eventId,
                kind = item.kind,
                actionLabel = item.actionLabel,
                headline = info.title.trim().ifBlank { item.title },
                details = info.body.trim(),
                url = info.htmlUrl.trim().ifBlank { item.url },
                actor = item.actor,
                createdAtMillis = item.createdAtMillis
            )
        }
        if (syntheticEvents.isEmpty()) return

        val summaries = summarizeEvents(context, syntheticEvents.map { it.second })
        syntheticEvents.forEach { (existing, raw) ->
            val summary = summaries[raw.eventId]
            val fallbackTitle = raw.headline.take(140).ifBlank { existing.title }
            val fallbackSummary = RepoSummaryText.extractiveSummary(raw.details)
            newsById[existing.id] = existing.copy(
                title = summary?.title?.ifBlank { fallbackTitle } ?: fallbackTitle,
                summary = summary?.summary?.ifBlank { fallbackSummary } ?: fallbackSummary,
                url = raw.url,
                aiGenerated = summary?.aiGenerated ?: existing.aiGenerated
            )
        }
    }

    private fun prune(news: List<RepoNewsItem>): List<RepoNewsItem> =
        news.distinctBy { it.id }
            .sortedWith(compareByDescending<RepoNewsItem> { it.createdAtMillis }.thenByDescending { it.fetchedAtMillis })
            .take(MAX_NEWS)
}
