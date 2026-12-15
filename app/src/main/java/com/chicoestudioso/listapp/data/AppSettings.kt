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
    private const val KEY_DISMISSED_UPDATE_TAG = "dismissed_update_tag"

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

    /** Tag de la última actualización que el usuario decidió posponer en el aviso de inicio. */
    fun dismissedUpdateTag(context: Context): String? =
        prefs(context).getString(KEY_DISMISSED_UPDATE_TAG, null)

    fun setDismissedUpdateTag(context: Context, tag: String) {
        prefs(context).edit()
            .putString(KEY_DISMISSED_UPDATE_TAG, tag)
            .apply()
    }
}
