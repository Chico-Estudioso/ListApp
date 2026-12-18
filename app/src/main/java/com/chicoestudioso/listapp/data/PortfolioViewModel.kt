package com.chicoestudioso.listapp.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PortfolioUiState(
    val session: WebSession? = null,
    val member: PortfolioMember? = null,
    val threads: List<PortfolioThread> = emptyList(),
    val loading: Boolean = false,
    val signingIn: Boolean = false,
    val error: String? = null
)

/**
 * Estado de la cuenta web y del foro ListApp del portfolio.
 * Mantiene la sesión persistida en [AppSettings] y renueva el token cuando hace falta.
 */
class PortfolioViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application.applicationContext
    private val _state = MutableStateFlow(PortfolioUiState())
    val state: StateFlow<PortfolioUiState> = _state.asStateFlow()

    init {
        val stored = AppSettings.webSession(app)
        if (stored != null) {
            _state.value = PortfolioUiState(session = stored, loading = true)
            viewModelScope.launch { loadAll(stored) }
        }
    }

    /** Sincroniza con lo guardado (por si se cerró sesión u otra pantalla lo cambió). */
    fun syncSession() {
        val stored = AppSettings.webSession(app)
        val current = _state.value.session
        if (stored == null) {
            if (current != null) _state.value = PortfolioUiState()
            return
        }
        if (current == null || current.userId != stored.userId || current.idToken != stored.idToken) {
            _state.update {
                it.copy(
                    session = stored,
                    member = null,
                    threads = emptyList(),
                    loading = true,
                    error = null
                )
            }
            viewModelScope.launch { loadAll(stored) }
        }
    }

    fun signIn(email: String, password: String) {
        if (_state.value.signingIn) return
        _state.update { it.copy(signingIn = true, error = null) }
        viewModelScope.launch {
            try {
                val session = PortfolioApi.signIn(email, password)
                AppSettings.setWebSession(app, session)
                _state.update { it.copy(session = session, signingIn = false, loading = true) }
                loadAll(session)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        signingIn = false,
                        error = e.message ?: "No se pudo iniciar sesión con el portfolio."
                    )
                }
            }
        }
    }

    fun refresh() {
        val session = _state.value.session ?: return
        if (_state.value.loading) return
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch { loadAll(session) }
    }

    fun logout() {
        AppSettings.clearWebSession(app)
        _state.value = PortfolioUiState()
    }

    fun dismissError() {
        _state.update { it.copy(error = null) }
    }

    private suspend fun loadAll(session: WebSession) {
        try {
            val activeSession = ensureFresh(session)
            val member = PortfolioApi.fetchMember(activeSession)
            val threads = if (member.isActive) PortfolioApi.listThreads(activeSession) else emptyList()
            _state.update {
                it.copy(
                    session = activeSession,
                    member = member,
                    threads = threads,
                    loading = false,
                    error = null
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: PortfolioAuthException) {
            handleAuthExpired(e)
        } catch (e: Exception) {
            _state.update {
                it.copy(
                    loading = false,
                    error = e.message ?: "No se pudo conectar con el portfolio."
                )
            }
        }
    }

    private suspend fun ensureFresh(session: WebSession): WebSession =
        if (PortfolioApi.needsRefresh(session)) refreshAndSave(session) else session

    private suspend fun refreshAndSave(session: WebSession): WebSession {
        val fresh = PortfolioApi.refresh(session)
        AppSettings.setWebSession(app, fresh)
        _state.update { it.copy(session = fresh) }
        return fresh
    }

    private fun handleAuthExpired(error: PortfolioException) {
        AppSettings.clearWebSession(app)
        _state.update {
            it.copy(
                session = null,
                member = null,
                threads = emptyList(),
                loading = false,
                signingIn = false,
                error = error.message ?: "La sesión del portfolio ha caducado."
            )
        }
    }

    private suspend fun <T> withValidSession(block: suspend (WebSession) -> T): T {
        val current = _state.value.session
            ?: throw PortfolioAuthException("Inicia sesión con tu cuenta del portfolio.")
        val session = try {
            ensureFresh(current)
        } catch (e: PortfolioAuthException) {
            handleAuthExpired(e)
            throw e
        }
        return try {
            block(session)
        } catch (e: PortfolioUnauthorizedException) {
            val fresh = try {
                refreshAndSave(session)
            } catch (refreshError: PortfolioAuthException) {
                handleAuthExpired(refreshError)
                throw refreshError
            }
            block(fresh)
        }
    }

    private suspend fun currentMember(session: WebSession): PortfolioMember {
        _state.value.member?.let { return it }
        val fetched = PortfolioApi.fetchMember(session)
        _state.update { it.copy(member = fetched) }
        return fetched
    }

    suspend fun createThread(title: String, content: String, tags: List<String>): String =
        withValidSession { session ->
            val member = currentMember(session)
            PortfolioApi.createThread(session, member, title, content, tags)
        }

    suspend fun listComments(slug: String): List<PortfolioComment> =
        withValidSession { session -> PortfolioApi.listComments(session, slug) }

    suspend fun addComment(slug: String, content: String) {
        withValidSession { session ->
            val member = currentMember(session)
            PortfolioApi.addComment(session, member, slug, content)
        }
    }
}
