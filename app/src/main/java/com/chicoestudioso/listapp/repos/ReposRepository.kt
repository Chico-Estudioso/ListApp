package com.chicoestudioso.listapp.repos

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import java.security.KeyStore
import java.time.LocalDate
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Cifra token de GitHub y clave de IA con una clave propia del Android Keystore. */
private object RepoSecretBox {

    private const val KEY_ALIAS = "listapp_repos_secrets_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    fun encrypt(plain: String): String? = runCatching {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val data = Base64.encodeToString(cipher.doFinal(plain.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
        "$iv:$data"
    }.getOrNull()

    fun decrypt(blob: String): String? = runCatching {
        val parts = blob.split(":")
        if (parts.size != 2) return@runCatching null
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val data = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        String(cipher.doFinal(data), Charsets.UTF_8)
    }.getOrNull()
}

data class RepoStoreData(
    val repos: List<WatchedRepo> = emptyList(),
    val news: List<RepoNewsItem> = emptyList(),
    val notifyEnabled: Boolean = true,
    val githubTokenConfigured: Boolean = false,
    val ai: RepoAiSettings = RepoAiSettings(),
    val aiKeyConfigured: Boolean = false,
    val lastAiError: String? = null
)

/**
 * Persistencia local de la pestaña Repos (repos vigilados, novedades y ajustes).
 * Usa SharedPreferences propias, fuera de backups y de la sincronización web.
 * El token de GitHub y la clave de IA se guardan cifrados con Android Keystore.
 */
object ReposRepository {

    private const val PREFS = "listapp_repos"
    private const val KEY_REPOS = "repos_json"
    private const val KEY_NEWS = "news_json"
    private const val KEY_NOTIFY = "notify_enabled"
    private const val KEY_GITHUB_TOKEN = "github_token_encrypted"
    private const val KEY_AI_PROVIDER = "ai_provider"
    private const val KEY_AI_KEY = "ai_key_encrypted"
    private const val KEY_AI_MODEL = "ai_model"
    private const val KEY_AI_BASE_URL = "ai_base_url"
    private const val KEY_AI_CALL_DATE = "ai_call_date"
    private const val KEY_AI_CALL_COUNT = "ai_call_count"
    private const val KEY_LAST_AI_ERROR = "last_ai_error"

    const val MAX_AI_CALLS_PER_DAY = 20

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context): RepoStoreData {
        val p = prefs(context)
        val provider = runCatching {
            RepoAiProvider.valueOf(p.getString(KEY_AI_PROVIDER, RepoAiProvider.NONE.name) ?: RepoAiProvider.NONE.name)
        }.getOrDefault(RepoAiProvider.NONE)
        return RepoStoreData(
            repos = RepoJson.decodeRepos(p.getString(KEY_REPOS, null)),
            news = RepoJson.decodeNews(p.getString(KEY_NEWS, null)),
            notifyEnabled = p.getBoolean(KEY_NOTIFY, true),
            githubTokenConfigured = !p.getString(KEY_GITHUB_TOKEN, null).isNullOrBlank(),
            ai = RepoAiSettings(
                provider = provider,
                model = p.getString(KEY_AI_MODEL, "").orEmpty(),
                baseUrl = p.getString(KEY_AI_BASE_URL, "").orEmpty()
            ),
            aiKeyConfigured = !p.getString(KEY_AI_KEY, null).isNullOrBlank(),
            lastAiError = p.getString(KEY_LAST_AI_ERROR, null)?.takeIf { it.isNotBlank() }
        )
    }

    /** Observa cambios en preferencias (incluidos los que haga el worker en segundo plano). */
    fun observe(context: Context): Flow<RepoStoreData> = callbackFlow {
        val app = context.applicationContext
        val p = prefs(app)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            trySend(load(app))
        }
        p.registerOnSharedPreferenceChangeListener(listener)
        trySend(load(app))
        awaitClose { p.unregisterOnSharedPreferenceChangeListener(listener) }
    }.distinctUntilChanged().conflate().flowOn(Dispatchers.IO)

    fun loadRepos(context: Context): List<WatchedRepo> =
        RepoJson.decodeRepos(prefs(context).getString(KEY_REPOS, null))

    fun saveRepos(context: Context, repos: List<WatchedRepo>) {
        prefs(context).edit().putString(KEY_REPOS, RepoJson.encodeRepos(repos)).apply()
    }

    fun loadNews(context: Context): List<RepoNewsItem> =
        RepoJson.decodeNews(prefs(context).getString(KEY_NEWS, null))

    fun saveNews(context: Context, news: List<RepoNewsItem>) {
        prefs(context).edit().putString(KEY_NEWS, RepoJson.encodeNews(news)).apply()
    }

    fun notifyEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NOTIFY, true)

    fun setNotifyEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_NOTIFY, enabled).apply()
    }

    fun githubToken(context: Context): String? {
        val encrypted = prefs(context).getString(KEY_GITHUB_TOKEN, null) ?: return null
        return RepoSecretBox.decrypt(encrypted)?.takeIf { it.isNotBlank() }
    }

    fun setGithubToken(context: Context, token: String): Boolean {
        val encrypted = RepoSecretBox.encrypt(token.trim()) ?: return false
        prefs(context).edit().putString(KEY_GITHUB_TOKEN, encrypted).apply()
        return true
    }

    fun clearGithubToken(context: Context) {
        prefs(context).edit().remove(KEY_GITHUB_TOKEN).apply()
    }

    fun aiSettings(context: Context): RepoAiSettings {
        val p = prefs(context)
        val provider = runCatching {
            RepoAiProvider.valueOf(p.getString(KEY_AI_PROVIDER, RepoAiProvider.NONE.name) ?: RepoAiProvider.NONE.name)
        }.getOrDefault(RepoAiProvider.NONE)
        return RepoAiSettings(
            provider = provider,
            model = p.getString(KEY_AI_MODEL, "").orEmpty(),
            baseUrl = p.getString(KEY_AI_BASE_URL, "").orEmpty()
        )
    }

    fun setAiSettings(context: Context, settings: RepoAiSettings) {
        prefs(context).edit()
            .putString(KEY_AI_PROVIDER, settings.provider.name)
            .putString(KEY_AI_MODEL, settings.model.trim())
            .putString(KEY_AI_BASE_URL, settings.baseUrl.trim())
            .apply()
    }

    fun aiKey(context: Context): String? {
        val encrypted = prefs(context).getString(KEY_AI_KEY, null) ?: return null
        return RepoSecretBox.decrypt(encrypted)?.takeIf { it.isNotBlank() }
    }

    fun setAiKey(context: Context, key: String): Boolean {
        val encrypted = RepoSecretBox.encrypt(key.trim()) ?: return false
        prefs(context).edit().putString(KEY_AI_KEY, encrypted).apply()
        return true
    }

    fun clearAiKey(context: Context) {
        prefs(context).edit().remove(KEY_AI_KEY).apply()
    }

    /** Devuelve false si ya se alcanzó el máximo diario de llamadas a la IA. */
    fun tryConsumeAiCall(context: Context, maxPerDay: Int = MAX_AI_CALLS_PER_DAY): Boolean {
        val p = prefs(context)
        val today = LocalDate.now().toString()
        val storedDate = p.getString(KEY_AI_CALL_DATE, null)
        val count = if (storedDate == today) p.getInt(KEY_AI_CALL_COUNT, 0) else 0
        if (count >= maxPerDay) return false
        p.edit()
            .putString(KEY_AI_CALL_DATE, today)
            .putInt(KEY_AI_CALL_COUNT, count + 1)
            .apply()
        return true
    }

    fun lastAiError(context: Context): String? =
        prefs(context).getString(KEY_LAST_AI_ERROR, null)?.takeIf { it.isNotBlank() }

    fun recordAiError(context: Context, message: String) {
        prefs(context).edit()
            .putString(KEY_LAST_AI_ERROR, message.take(300))
            .apply()
    }

    fun clearAiError(context: Context) {
        prefs(context).edit().remove(KEY_LAST_AI_ERROR).apply()
    }
}
