package com.chicoestudioso.listapp.repos

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReposUiState(
    val repos: List<WatchedRepo> = emptyList(),
    val news: List<RepoNewsItem> = emptyList(),
    val notifyEnabled: Boolean = true,
    val githubTokenConfigured: Boolean = false,
    val aiSettings: RepoAiSettings = RepoAiSettings(),
    val aiKeyConfigured: Boolean = false,
    val lastAiError: String? = null,
    val adding: Boolean = false,
    val refreshing: Boolean = false,
    val message: String? = null,
    val error: String? = null
) {
    val unreadCount: Int get() = news.count { !it.read }
}

class RepoNewsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application.applicationContext
    private val _state = MutableStateFlow(ReposUiState())
    val state: StateFlow<ReposUiState> = _state.asStateFlow()

    private var lastAutoRefreshAt = 0L

    init {
        viewModelScope.launch {
            ReposRepository.observe(app).collect { data ->
                _state.update { current ->
                    current.copy(
                        repos = data.repos,
                        news = data.news,
                        notifyEnabled = data.notifyEnabled,
                        githubTokenConfigured = data.githubTokenConfigured,
                        aiSettings = data.ai,
                        aiKeyConfigured = data.aiKeyConfigured,
                        lastAiError = data.lastAiError
                    )
                }
            }
        }
    }

    fun clearMessages() {
        _state.update { it.copy(message = null, error = null) }
    }

    fun addRepo(input: String) {
        if (_state.value.adding) return
        if (input.isBlank()) {
            _state.update { it.copy(error = "Pega el enlace de un repositorio de GitHub.") }
            return
        }
        _state.update { it.copy(adding = true, message = null, error = null) }
        viewModelScope.launch {
            try {
                val repo = RepoNewsService.addRepo(app, input)
                ReposScheduler.apply(app)
                _state.update {
                    it.copy(adding = false, message = "Repositorio añadido: ${repo.fullName}")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        adding = false,
                        error = e.message ?: "No se pudo añadir el repositorio."
                    )
                }
            }
        }
    }

    fun removeRepo(fullName: String) {
        viewModelScope.launch {
            runCatching {
                RepoNewsService.removeRepo(app, fullName)
                ReposScheduler.apply(app)
            }.onSuccess {
                _state.update {
                    it.copy(message = "Repositorio eliminado: $fullName", error = null)
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(error = error.message ?: "No se pudo quitar el repositorio.")
                }
            }
        }
    }

    fun refreshNow() {
        if (_state.value.refreshing || _state.value.adding) return
        _state.update { it.copy(refreshing = true, message = null, error = null) }
        viewModelScope.launch {
            try {
                val outcome = RepoNewsService.refreshAll(app, notify = false)
                val newCount = outcome.newItems.size
                val message = when {
                    newCount > 0 -> "$newCount novedad(es) nueva(s)"
                    outcome.errors.isEmpty() -> "Sin novedades nuevas"
                    else -> null
                }
                _state.update {
                    it.copy(
                        refreshing = false,
                        message = message,
                        error = outcome.errors.takeIf { list -> list.isNotEmpty() }?.joinToString("\n")
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        refreshing = false,
                        error = e.message ?: "No se pudieron actualizar los repositorios."
                    )
                }
            }
        }
    }

    /** Al entrar en la pestaña, refresca si algún repo lleva más de 30 min sin comprobarse. */
    fun refreshIfStale() {
        val current = _state.value
        if (current.refreshing || current.adding || current.repos.isEmpty()) return
        val now = System.currentTimeMillis()
        if (now - lastAutoRefreshAt < 2 * 60_000L) return
        val stale = current.repos.any { repo ->
            repo.lastCheckedAtMillis <= 0L || now - repo.lastCheckedAtMillis >= 30 * 60_000L
        }
        if (stale) {
            lastAutoRefreshAt = now
            refreshNow()
        }
    }

    fun setRead(id: String, read: Boolean = true) {
        viewModelScope.launch {
            runCatching { RepoNewsService.setRead(app, id, read) }
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            runCatching { RepoNewsService.markAllRead(app) }
        }
    }

    fun setNotifyEnabled(enabled: Boolean) {
        ReposRepository.setNotifyEnabled(app, enabled)
        if (!enabled) ReposNotifier.cancelNews(app)
    }

    fun saveGithubToken(token: String) {
        val clean = token.trim()
        if (clean.isBlank()) {
            _state.update { it.copy(error = "Pega un token de GitHub válido.") }
            return
        }
        if (ReposRepository.setGithubToken(app, clean)) {
            _state.update { it.copy(message = "Token de GitHub guardado", error = null) }
        } else {
            _state.update { it.copy(error = "No se pudo guardar el token de forma segura en este dispositivo.") }
        }
    }

    fun clearGithubToken() {
        ReposRepository.clearGithubToken(app)
        _state.update { it.copy(message = "Token de GitHub borrado", error = null) }
    }

    fun saveAiSettings(provider: RepoAiProvider, apiKeyInput: String, model: String, baseUrl: String) {
        val hasKey = ReposRepository.aiKey(app) != null
        val previousProvider = ReposRepository.aiSettings(app).provider
        val newKey = apiKeyInput.trim()
        if (provider != RepoAiProvider.NONE && newKey.isBlank() && (!hasKey || previousProvider != provider)) {
            _state.update {
                it.copy(
                    error = if (hasKey && previousProvider != provider) {
                        "Añade una clave de API para el nuevo proveedor de IA."
                    } else {
                        "Añade una clave de API para activar la IA."
                    }
                )
            }
            return
        }
        ReposRepository.setAiSettings(
            app,
            RepoAiSettings(provider = provider, model = model.trim(), baseUrl = baseUrl.trim())
        )
        if (provider == RepoAiProvider.NONE) {
            ReposRepository.clearAiKey(app)
        } else if (newKey.isNotBlank() && !ReposRepository.setAiKey(app, newKey)) {
            _state.update { it.copy(error = "No se pudo guardar la clave de IA de forma segura.") }
            return
        }
        ReposRepository.clearAiError(app)
        _state.update {
            it.copy(
                message = if (provider == RepoAiProvider.NONE) {
                    "IA desactivada: se usará la traducción local"
                } else {
                    "IA configurada: ${provider.label}"
                },
                error = null
            )
        }
    }

    fun clearAiKey() {
        ReposRepository.clearAiKey(app)
        ReposRepository.setAiSettings(app, RepoAiSettings(provider = RepoAiProvider.NONE))
        ReposRepository.clearAiError(app)
        _state.update { it.copy(message = "Clave de IA borrada", error = null) }
    }
}
