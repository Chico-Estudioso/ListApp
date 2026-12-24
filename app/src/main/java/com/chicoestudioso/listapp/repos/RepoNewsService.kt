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
        val baseline = events.take(MAX_BASELINE_EVENTS)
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
                val selected = if (baseline) {
                    unseen.take(MAX_BASELINE_EVENTS)
                } else {
                    unseen.take(MAX_NEW_EVENTS_PER_CHECK)
                }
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

    private fun prune(news: List<RepoNewsItem>): List<RepoNewsItem> =
        news.distinctBy { it.id }
            .sortedWith(compareByDescending<RepoNewsItem> { it.createdAtMillis }.thenByDescending { it.fetchedAtMillis })
            .take(MAX_NEWS)
}
