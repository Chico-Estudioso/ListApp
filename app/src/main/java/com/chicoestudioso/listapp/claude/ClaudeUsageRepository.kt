package com.chicoestudioso.listapp.claude

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Cifra las credenciales OAuth con una clave propia del Android Keystore. */
private object ClaudeSecretBox {

    private const val KEY_ALIAS = "listapp_claude_oauth_key"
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

/**
 * Persistencia local del monitor de Claude Code.
 *
 * Usa un SharedPreferences propio que no entra en los backups JSON ni en la sincronización web.
 * Las credenciales se guardan cifradas con Android Keystore; el resto de ajustes son preferencias
 * normales.
 */
object ClaudeUsageRepository {

    private const val PREFS = "claude_usage"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_NOTIFY_THRESHOLDS = "notify_thresholds"
    private const val KEY_NOTIFY_RESET = "notify_reset"
    private const val KEY_ONGOING = "ongoing_notification"
    private const val KEY_CREDENTIALS = "credentials_encrypted"
    private const val KEY_SUBSCRIPTION = "subscription"
    private const val KEY_SNAPSHOT = "snapshot"
    private const val KEY_LAST_ATTEMPT = "last_attempt_at"
    private const val KEY_LAST_ERROR = "last_error"

    data class ThresholdState(val resetsAtMillis: Long, val tier: Int)

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun notifyThresholds(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NOTIFY_THRESHOLDS, true)

    fun setNotifyThresholds(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_NOTIFY_THRESHOLDS, enabled).apply()
    }

    fun notifyReset(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NOTIFY_RESET, true)

    fun setNotifyReset(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_NOTIFY_RESET, enabled).apply()
    }

    fun ongoingNotification(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ONGOING, false)

    fun setOngoingNotification(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ONGOING, enabled).apply()
    }

    fun hasCredentials(context: Context): Boolean =
        !prefs(context).getString(KEY_CREDENTIALS, null).isNullOrBlank()

    fun saveCredentials(context: Context, credentials: ClaudeCredentials): Boolean {
        val plain = ClaudeUsageParser.encodeCredentials(credentials)
        val encrypted = ClaudeSecretBox.encrypt(plain) ?: return false
        prefs(context).edit()
            .putString(KEY_CREDENTIALS, encrypted)
            .putString(KEY_SUBSCRIPTION, credentials.subscriptionType)
            .apply()
        return true
    }

    fun loadCredentials(context: Context): ClaudeCredentials? {
        val encrypted = prefs(context).getString(KEY_CREDENTIALS, null) ?: return null
        val plain = ClaudeSecretBox.decrypt(encrypted) ?: return null
        return ClaudeUsageParser.decodeCredentials(plain)
    }

    fun clearCredentials(context: Context) {
        prefs(context).edit()
            .remove(KEY_CREDENTIALS)
            .remove(KEY_SUBSCRIPTION)
            .remove(KEY_SNAPSHOT)
            .remove(KEY_LAST_ATTEMPT)
            .remove(KEY_LAST_ERROR)
            .remove(thresholdTierKey("5h"))
            .remove(thresholdResetsKey("5h"))
            .remove(thresholdTierKey("7d"))
            .remove(thresholdResetsKey("7d"))
            .putBoolean(KEY_ENABLED, false)
            .apply()
    }

    fun subscriptionType(context: Context): String? =
        prefs(context).getString(KEY_SUBSCRIPTION, null)?.takeIf { it.isNotBlank() }

    fun loadSnapshot(context: Context): ClaudeUsageSnapshot? =
        ClaudeUsageParser.decodeSnapshot(prefs(context).getString(KEY_SNAPSHOT, null))

    fun saveSnapshot(context: Context, snapshot: ClaudeUsageSnapshot) {
        prefs(context).edit()
            .putString(KEY_SNAPSHOT, ClaudeUsageParser.encodeSnapshot(snapshot))
            .apply()
    }

    fun lastAttemptAt(context: Context): Long =
        prefs(context).getLong(KEY_LAST_ATTEMPT, 0L)

    fun recordAttempt(context: Context, millis: Long) {
        prefs(context).edit().putLong(KEY_LAST_ATTEMPT, millis).apply()
    }

    fun lastError(context: Context): String? =
        prefs(context).getString(KEY_LAST_ERROR, null)?.takeIf { it.isNotBlank() }

    fun recordError(context: Context, message: String) {
        val now = System.currentTimeMillis()
        prefs(context).edit()
            .putLong(KEY_LAST_ATTEMPT, now)
            .putString(KEY_LAST_ERROR, message)
            .apply()
    }

    fun clearError(context: Context) {
        prefs(context).edit().remove(KEY_LAST_ERROR).apply()
    }

    fun thresholdState(context: Context, windowKey: String): ThresholdState {
        val prefs = prefs(context)
        return ThresholdState(
            resetsAtMillis = prefs.getLong(thresholdResetsKey(windowKey), 0L),
            tier = prefs.getInt(thresholdTierKey(windowKey), 0)
        )
    }

    fun setThresholdState(
        context: Context,
        windowKey: String,
        resetsAtMillis: Long,
        tier: Int
    ) {
        prefs(context).edit()
            .putLong(thresholdResetsKey(windowKey), resetsAtMillis)
            .putInt(thresholdTierKey(windowKey), tier)
            .apply()
    }

    private fun thresholdTierKey(windowKey: String) = "threshold_tier_$windowKey"

    private fun thresholdResetsKey(windowKey: String) = "threshold_resets_$windowKey"
}
