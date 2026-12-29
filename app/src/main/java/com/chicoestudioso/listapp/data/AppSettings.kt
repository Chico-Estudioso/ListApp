package com.chicoestudioso.listapp.data

import android.content.Context
import com.chicoestudioso.listapp.ui.theme.ComicPalette

object AppSettings {

    private const val PREFS = "listapp_settings"
    private const val KEY_REMINDER_ENABLED = "reminder_enabled"
    private const val KEY_REMINDER_HOUR = "reminder_hour"
    private const val KEY_REMINDER_MINUTE = "reminder_minute"
    private const val KEY_DARK_MODE = "dark_mode"
    private const val KEY_PALETTE = "palette"
    private const val KEY_LARGE_TEXT = "large_text"
    private const val KEY_HIGH_CONTRAST = "high_contrast"
    private const val KEY_DICTATION_VOCABULARY = "dictation_vocabulary"
    private const val KEY_DICTATION_LANGUAGE = "dictation_language"
    private const val KEY_DISMISSED_UPDATE_TAG = "dismissed_update_tag"
    private const val KEY_CUSTOM_THEME = "custom_theme"
    private const val KEY_COMPACT_MODE = "compact_mode"
    private const val KEY_AUTO_BACKUP = "auto_backup"
    private const val KEY_LAST_BACKUP_AT = "last_backup_at"
    private const val KEY_WIDGET_CATEGORY = "widget_category"
    private const val KEY_WIDGET_TAG = "widget_tag"
    private const val KEY_WIDGET_PENDING_ONLY = "widget_pending_only"
    private const val KEY_WIDGET_MAX_ROWS = "widget_max_rows"
    private const val KEY_FOCUS_GOAL_ID = "focus_goal_id"
    private const val KEY_FOCUS_DURATION = "focus_duration"
    private const val KEY_FOCUS_STARTED_AT = "focus_started_at"
    private const val KEY_FOCUS_TOTAL_SESSIONS = "focus_total_sessions"
    private const val KEY_FOCUS_TOTAL_MINUTES = "focus_total_minutes"
    private const val KEY_WEB_ID_TOKEN = "web_id_token"
    private const val KEY_WEB_REFRESH_TOKEN = "web_refresh_token"
    private const val KEY_WEB_USER_ID = "web_user_id"
    private const val KEY_WEB_EMAIL = "web_email"
    private const val KEY_WEB_EXPIRES_AT = "web_expires_at"
    private const val KEY_LISTAPP_LAST_SYNC_AT = "listapp_last_sync_at"
    private const val KEY_QUICK_CALENDAR_ID = "quick_calendar_id"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_THEME_DARK_START = "theme_dark_start"
    private const val KEY_THEME_LIGHT_START = "theme_light_start"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isReminderEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_REMINDER_ENABLED, false)

    fun reminderHour(context: Context): Int = prefs(context).getInt(KEY_REMINDER_HOUR, 9)

    fun reminderMinute(context: Context): Int = prefs(context).getInt(KEY_REMINDER_MINUTE, 0)

    fun setReminder(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        prefs(context).edit()
            .putBoolean(KEY_REMINDER_ENABLED, enabled)
            .putInt(KEY_REMINDER_HOUR, hour)
            .putInt(KEY_REMINDER_MINUTE, minute)
            .apply()
    }

    fun isDarkMode(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DARK_MODE, false)

    fun palette(context: Context): ComicPalette {
        val name = prefs(context).getString(KEY_PALETTE, ComicPalette.CLASSIC.name)
            ?: ComicPalette.CLASSIC.name
        return runCatching { ComicPalette.valueOf(name) }.getOrDefault(ComicPalette.CLASSIC)
    }

    fun setTheme(context: Context, darkMode: Boolean, palette: ComicPalette) {
        prefs(context).edit()
            .putBoolean(KEY_DARK_MODE, darkMode)
            .putString(KEY_PALETTE, palette.name)
            .apply()
    }

    fun themeMode(context: Context): ThemeMode {
        val name = prefs(context).getString(KEY_THEME_MODE, ThemeMode.MANUAL.name)
            ?: ThemeMode.MANUAL.name
        return runCatching { ThemeMode.valueOf(name) }.getOrDefault(ThemeMode.MANUAL)
    }

    /** Hora (minutos desde medianoche) a la que empieza el modo oscuro programado. */
    fun themeDarkStart(context: Context): Int =
        prefs(context).getInt(KEY_THEME_DARK_START, 20 * 60).coerceIn(0, 1439)

    /** Hora (minutos desde medianoche) a la que comienza el modo claro programado. */
    fun themeLightStart(context: Context): Int =
        prefs(context).getInt(KEY_THEME_LIGHT_START, 7 * 60).coerceIn(0, 1439)

    fun setThemeMode(
        context: Context,
        mode: ThemeMode,
        darkStartMinute: Int = themeDarkStart(context),
        lightStartMinute: Int = themeLightStart(context)
    ) {
        prefs(context).edit()
            .putString(KEY_THEME_MODE, mode.name)
            .putInt(KEY_THEME_DARK_START, darkStartMinute.coerceIn(0, 1439))
            .putInt(KEY_THEME_LIGHT_START, lightStartMinute.coerceIn(0, 1439))
            .apply()
    }

    fun isLargeText(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LARGE_TEXT, false)

    fun isHighContrast(context: Context): Boolean =
        prefs(context).getBoolean(KEY_HIGH_CONTRAST, false)

    fun setAccessibility(context: Context, largeText: Boolean, highContrast: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_LARGE_TEXT, largeText)
            .putBoolean(KEY_HIGH_CONTRAST, highContrast)
            .apply()
    }

    fun dictationVocabulary(context: Context): List<String> {
        val raw = prefs(context).getString(KEY_DICTATION_VOCABULARY, "") ?: ""
        return raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .toList()
    }

    fun setDictationVocabulary(context: Context, words: List<String>) {
        val clean = words
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .joinToString("\n")
        prefs(context).edit().putString(KEY_DICTATION_VOCABULARY, clean).apply()
    }

    fun dictationLanguage(context: Context): DictationLanguage {
        val name = prefs(context).getString(KEY_DICTATION_LANGUAGE, DictationLanguage.AUTO.name)
            ?: DictationLanguage.AUTO.name
        return runCatching { DictationLanguage.valueOf(name) }.getOrDefault(DictationLanguage.AUTO)
    }

    fun setDictationLanguage(context: Context, language: DictationLanguage) {
        prefs(context).edit().putString(KEY_DICTATION_LANGUAGE, language.name).apply()
    }

    /** Tag de la última actualización que el usuario decidió posponer en el aviso de inicio. */
    fun dismissedUpdateTag(context: Context): String? =
        prefs(context).getString(KEY_DISMISSED_UPDATE_TAG, null)

    fun setDismissedUpdateTag(context: Context, tag: String) {
        prefs(context).edit()
            .putString(KEY_DISMISSED_UPDATE_TAG, tag)
            .apply()
    }

    fun customTheme(context: Context): CustomTheme =
        CustomThemeJson.decode(prefs(context).getString(KEY_CUSTOM_THEME, null))

    fun setCustomTheme(context: Context, theme: CustomTheme) {
        prefs(context).edit()
            .putString(KEY_CUSTOM_THEME, CustomThemeJson.encode(theme))
            .apply()
    }

    fun isCompactMode(context: Context): Boolean =
        prefs(context).getBoolean(KEY_COMPACT_MODE, false)

    fun setCompactMode(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_COMPACT_MODE, enabled).apply()
    }

    fun isAutoBackupEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AUTO_BACKUP, false)

    fun setAutoBackupEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO_BACKUP, enabled).apply()
    }

    fun lastBackupAt(context: Context): Long? =
        prefs(context).getLong(KEY_LAST_BACKUP_AT, 0L).takeIf { it > 0L }

    fun setLastBackupAt(context: Context, time: Long) {
        prefs(context).edit().putLong(KEY_LAST_BACKUP_AT, time).apply()
    }

    fun widgetCategory(context: Context): String? =
        prefs(context).getString(KEY_WIDGET_CATEGORY, null)?.takeIf { it.isNotBlank() }

    fun widgetTag(context: Context): String? =
        prefs(context).getString(KEY_WIDGET_TAG, null)?.takeIf { it.isNotBlank() }

    fun widgetPendingOnly(context: Context): Boolean =
        prefs(context).getBoolean(KEY_WIDGET_PENDING_ONLY, false)

    fun widgetMaxRows(context: Context): Int =
        prefs(context).getInt(KEY_WIDGET_MAX_ROWS, 5).coerceIn(1, 10)

    fun setWidgetConfig(
        context: Context,
        category: String?,
        tag: String?,
        pendingOnly: Boolean,
        maxRows: Int
    ) {
        prefs(context).edit()
            .putString(KEY_WIDGET_CATEGORY, category?.takeIf { it.isNotBlank() })
            .putString(KEY_WIDGET_TAG, tag?.takeIf { it.isNotBlank() })
            .putBoolean(KEY_WIDGET_PENDING_ONLY, pendingOnly)
            .putInt(KEY_WIDGET_MAX_ROWS, maxRows.coerceIn(1, 10))
            .apply()
    }

    fun activeFocusGoalId(context: Context): String? =
        prefs(context).getString(KEY_FOCUS_GOAL_ID, null)?.takeIf { it.isNotBlank() }

    fun focusDurationMinutes(context: Context): Int =
        prefs(context).getInt(KEY_FOCUS_DURATION, 25).coerceIn(1, 180)

    fun focusStartedAt(context: Context): Long =
        prefs(context).getLong(KEY_FOCUS_STARTED_AT, 0L)

    fun startFocus(context: Context, goalId: String, minutes: Int, startedAt: Long) {
        prefs(context).edit()
            .putString(KEY_FOCUS_GOAL_ID, goalId)
            .putInt(KEY_FOCUS_DURATION, minutes.coerceIn(1, 180))
            .putLong(KEY_FOCUS_STARTED_AT, startedAt)
            .apply()
    }

    fun clearFocus(context: Context) {
        prefs(context).edit()
            .remove(KEY_FOCUS_GOAL_ID)
            .remove(KEY_FOCUS_DURATION)
            .remove(KEY_FOCUS_STARTED_AT)
            .apply()
    }

    fun focusTotalSessions(context: Context): Int =
        prefs(context).getInt(KEY_FOCUS_TOTAL_SESSIONS, 0)

    fun focusTotalMinutes(context: Context): Int =
        prefs(context).getInt(KEY_FOCUS_TOTAL_MINUTES, 0)

    fun recordFocusSession(context: Context, minutes: Int) {
        val prefs = prefs(context)
        prefs.edit()
            .putInt(KEY_FOCUS_TOTAL_SESSIONS, prefs.getInt(KEY_FOCUS_TOTAL_SESSIONS, 0) + 1)
            .putInt(KEY_FOCUS_TOTAL_MINUTES, prefs.getInt(KEY_FOCUS_TOTAL_MINUTES, 0) + minutes)
            .apply()
    }

    /** Sesión de la cuenta web del portfolio (Firebase Auth REST), si hay alguna iniciada. */
    fun webSession(context: Context): WebSession? {
        val prefs = prefs(context)
        val idToken = prefs.getString(KEY_WEB_ID_TOKEN, null) ?: return null
        val refreshToken = prefs.getString(KEY_WEB_REFRESH_TOKEN, null) ?: return null
        val userId = prefs.getString(KEY_WEB_USER_ID, null) ?: return null
        val email = prefs.getString(KEY_WEB_EMAIL, "").orEmpty()
        val expiresAt = prefs.getLong(KEY_WEB_EXPIRES_AT, 0L)
        return WebSession(
            idToken = idToken,
            refreshToken = refreshToken,
            userId = userId,
            email = email,
            expiresAtMillis = expiresAt
        )
    }

    fun setWebSession(context: Context, session: WebSession) {
        prefs(context).edit()
            .putString(KEY_WEB_ID_TOKEN, session.idToken)
            .putString(KEY_WEB_REFRESH_TOKEN, session.refreshToken)
            .putString(KEY_WEB_USER_ID, session.userId)
            .putString(KEY_WEB_EMAIL, session.email)
            .putLong(KEY_WEB_EXPIRES_AT, session.expiresAtMillis)
            .apply()
    }

    fun clearWebSession(context: Context) {
        prefs(context).edit()
            .remove(KEY_WEB_ID_TOKEN)
            .remove(KEY_WEB_REFRESH_TOKEN)
            .remove(KEY_WEB_USER_ID)
            .remove(KEY_WEB_EMAIL)
            .remove(KEY_WEB_EXPIRES_AT)
            .apply()
    }

    /** Última vez que se sincronizó la copia de ListApp con la web. */
    fun listAppLastSyncAt(context: Context): Long? =
        prefs(context).getLong(KEY_LISTAPP_LAST_SYNC_AT, 0L).takeIf { it > 0L }

    fun setListAppLastSyncAt(context: Context, time: Long) {
        prefs(context).edit().putLong(KEY_LISTAPP_LAST_SYNC_AT, time).apply()
    }

    /** Calendario elegido para guardar directamente los eventos de la acción rápida. */
    fun quickCalendarId(context: Context): Long? =
        prefs(context).getLong(KEY_QUICK_CALENDAR_ID, -1L).takeIf { it >= 0L }

    fun setQuickCalendarId(context: Context, calendarId: Long) {
        prefs(context).edit().putLong(KEY_QUICK_CALENDAR_ID, calendarId).apply()
    }
}
