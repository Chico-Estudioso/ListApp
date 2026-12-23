package com.chicoestudioso.listapp.claude

import org.json.JSONObject
import java.time.Instant
import java.time.OffsetDateTime
import kotlin.math.roundToInt

/** Credenciales OAuth de Claude Code copiadas desde `~/.claude/.credentials.json`. */
data class ClaudeCredentials(
    val accessToken: String,
    val refreshToken: String? = null,
    val expiresAtMillis: Long? = null,
    val subscriptionType: String? = null
)

/** Ventana de uso de Claude (5 horas, semanal o por modelo). */
data class ClaudeUsageWindow(
    val usedPercent: Double,
    val resetsAtMillis: Long? = null
) {
    val remainingPercent: Int
        get() = (100.0 - usedPercent).roundToInt().coerceIn(0, 100)

    val remainingFraction: Float
        get() = ((100.0 - usedPercent) / 100.0).toFloat().coerceIn(0f, 1f)
}

data class ClaudeUsageSnapshot(
    val fetchedAtMillis: Long,
    val fiveHour: ClaudeUsageWindow? = null,
    val weekly: ClaudeUsageWindow? = null,
    val opusWeekly: ClaudeUsageWindow? = null,
    val sonnetWeekly: ClaudeUsageWindow? = null
)

/**
 * Parsea las credenciales de Claude Code y las respuestas del endpoint de uso
 * (`/api/oauth/usage`). No depende de Android para poder probarlo con JUnit.
 */
object ClaudeUsageParser {

    private const val EPOCH_MILLIS_THRESHOLD = 100_000_000_000L

    fun parseCredentials(raw: String): ClaudeCredentials? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        if (!text.startsWith("{")) {
            return if (text.startsWith("sk-ant-") || text.length >= 20) {
                ClaudeCredentials(accessToken = text)
            } else {
                null
            }
        }
        val root = runCatching { JSONObject(text) }.getOrNull() ?: return null
        val oauth = root.optJSONObject("claudeAiOauth")
            ?: root.optJSONObject("claude_ai_oauth")
            ?: root
        val accessToken = firstNonBlank(oauth, "accessToken", "access_token", "access")
            ?: return null
        val refreshToken = firstNonBlank(oauth, "refreshToken", "refresh_token", "refresh")
        val expiresAt = parseEpochMillis(
            oauth.opt("expiresAt") ?: oauth.opt("expires_at")
        )
        val subscription = firstNonBlank(
            oauth,
            "subscriptionType",
            "subscription_type",
            "rateLimitTier",
            "rate_limit_tier"
        )
        return ClaudeCredentials(
            accessToken = accessToken,
            refreshToken = refreshToken,
            expiresAtMillis = expiresAt,
            subscriptionType = subscription
        )
    }

    fun encodeCredentials(credentials: ClaudeCredentials): String =
        JSONObject()
            .put("accessToken", credentials.accessToken)
            .put("refreshToken", credentials.refreshToken ?: JSONObject.NULL)
            .put("expiresAt", credentials.expiresAtMillis ?: JSONObject.NULL)
            .put("subscriptionType", credentials.subscriptionType ?: JSONObject.NULL)
            .toString()

    fun decodeCredentials(raw: String?): ClaudeCredentials? {
        if (raw.isNullOrBlank()) return null
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val accessToken = json.optString("accessToken").takeIf { it.isNotBlank() } ?: return null
        return ClaudeCredentials(
            accessToken = accessToken,
            refreshToken = json.optString("refreshToken").takeIf { it.isNotBlank() },
            expiresAtMillis = if (json.isNull("expiresAt")) null else json.optLong("expiresAt").takeIf { it > 0L },
            subscriptionType = json.optString("subscriptionType").takeIf { it.isNotBlank() }
        )
    }

    fun parseUsage(body: String, fetchedAtMillis: Long): ClaudeUsageSnapshot? {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val fiveHour = parseWindow(root.opt("five_hour"))
        val weekly = parseWindow(root.opt("seven_day"))
        val opus = parseWindow(root.opt("seven_day_opus"))
        val sonnet = parseWindow(root.opt("seven_day_sonnet"))
        if (fiveHour == null && weekly == null && opus == null && sonnet == null) return null
        return ClaudeUsageSnapshot(
            fetchedAtMillis = fetchedAtMillis,
            fiveHour = fiveHour,
            weekly = weekly,
            opusWeekly = opus,
            sonnetWeekly = sonnet
        )
    }

    fun encodeSnapshot(snapshot: ClaudeUsageSnapshot): String =
        JSONObject()
            .put("fetchedAt", snapshot.fetchedAtMillis)
            .apply {
                putWindow("fiveHour", snapshot.fiveHour)
                putWindow("weekly", snapshot.weekly)
                putWindow("opusWeekly", snapshot.opusWeekly)
                putWindow("sonnetWeekly", snapshot.sonnetWeekly)
            }
            .toString()

    fun decodeSnapshot(raw: String?): ClaudeUsageSnapshot? {
        if (raw.isNullOrBlank()) return null
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val fetchedAt = json.optLong("fetchedAt", 0L)
        if (fetchedAt <= 0L) return null
        return ClaudeUsageSnapshot(
            fetchedAtMillis = fetchedAt,
            fiveHour = readWindow(json.optJSONObject("fiveHour")),
            weekly = readWindow(json.optJSONObject("weekly")),
            opusWeekly = readWindow(json.optJSONObject("opusWeekly")),
            sonnetWeekly = readWindow(json.optJSONObject("sonnetWeekly"))
        )
    }

    private fun parseWindow(value: Any?): ClaudeUsageWindow? {
        if (value !is JSONObject) return null
        val utilization = when {
            value.has("utilization") && !value.isNull("utilization") ->
                value.optDouble("utilization", Double.NaN)
            value.has("used_percentage") && !value.isNull("used_percentage") ->
                value.optDouble("used_percentage", Double.NaN)
            else -> Double.NaN
        }
        if (utilization.isNaN()) return null
        return ClaudeUsageWindow(
            usedPercent = utilization.coerceIn(0.0, 100.0),
            resetsAtMillis = parseEpochMillis(value.opt("resets_at"))
        )
    }

    private fun JSONObject.putWindow(key: String, window: ClaudeUsageWindow?) {
        if (window == null) {
            put(key, JSONObject.NULL)
        } else {
            put(
                key,
                JSONObject()
                    .put("usedPercent", window.usedPercent)
                    .put("resetsAt", window.resetsAtMillis ?: JSONObject.NULL)
            )
        }
    }

    private fun readWindow(json: JSONObject?): ClaudeUsageWindow? {
        if (json == null) return null
        if (!json.has("usedPercent") || json.isNull("usedPercent")) return null
        val used = json.optDouble("usedPercent", Double.NaN)
        if (used.isNaN()) return null
        val resets = if (json.isNull("resetsAt")) null else json.optLong("resetsAt").takeIf { it > 0L }
        return ClaudeUsageWindow(usedPercent = used.coerceIn(0.0, 100.0), resetsAtMillis = resets)
    }

    private fun firstNonBlank(json: JSONObject, vararg keys: String): String? {
        keys.forEach { key ->
            if (json.has(key) && !json.isNull(key)) {
                val value = json.optString(key).trim()
                if (value.isNotEmpty()) return value
            }
        }
        return null
    }

    private fun parseEpochMillis(value: Any?): Long? {
        return when (value) {
            null, JSONObject.NULL -> null
            is Number -> normalizeEpochMillis(value.toLong())
            is String -> {
                val text = value.trim()
                if (text.isEmpty() || text == "null") return null
                text.toLongOrNull()?.let { normalizeEpochMillis(it) }
                    ?: runCatching { OffsetDateTime.parse(text).toInstant().toEpochMilli() }.getOrNull()
                    ?: runCatching { Instant.parse(text).toEpochMilli() }.getOrNull()
            }
            else -> null
        }
    }

    private fun normalizeEpochMillis(value: Long): Long? {
        if (value <= 0L) return null
        return if (value < EPOCH_MILLIS_THRESHOLD) value * 1000L else value
    }
}
