package com.chicoestudioso.listapp.claude

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.chicoestudioso.listapp.R
import com.chicoestudioso.listapp.notifications.GoalIntents
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Notificaciones de uso de Claude Code: umbrales, reinicio y estado opcional. */
object ClaudeUsageNotifier {

    const val CHANNEL_CLAUDE = "claude_usage_channel"

    private const val STATUS_NOTIFICATION_ID = 3001
    private const val LIMIT_NOTIFICATION_ID = 3002
    private const val RESET_5H_NOTIFICATION_ID = 3003
    private const val RESET_WEEKLY_NOTIFICATION_ID = 3004

    private val THRESHOLDS = listOf(80, 95, 100)

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_CLAUDE) != null) return
        val channel = NotificationChannel(
            CHANNEL_CLAUDE,
            "Claude Code",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Uso y reinicio de los límites de Claude Code"
            setShowBadge(true)
        }
        manager.createNotificationChannel(channel)
    }

    private fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

    /** Revisa los umbrales 80 %, 95 % y 100 % una vez por ventana de reinicio. */
    fun maybeNotifyThresholds(context: Context, snapshot: ClaudeUsageSnapshot) {
        if (!ClaudeUsageRepository.notifyThresholds(context)) return
        evaluateThreshold(context, windowKey = "5h", window = snapshot.fiveHour)
        evaluateThreshold(context, windowKey = "7d", window = snapshot.weekly)
    }

    private fun evaluateThreshold(
        context: Context,
        windowKey: String,
        window: ClaudeUsageWindow?
    ) {
        if (window == null) return
        val resetsAt = window.resetsAtMillis ?: 0L
        val previous = ClaudeUsageRepository.thresholdState(context, windowKey)
        val previousTier = if (previous.resetsAtMillis == resetsAt) previous.tier else 0
        val newTier = THRESHOLDS.lastOrNull { window.usedPercent >= it.toDouble() } ?: 0
        if (newTier > previousTier) {
            ClaudeUsageRepository.setThresholdState(context, windowKey, resetsAt, newTier)
            showLimitAlert(context, windowKey, window)
        } else if (previous.resetsAtMillis != resetsAt || previous.tier != previousTier) {
            ClaudeUsageRepository.setThresholdState(context, windowKey, resetsAt, previousTier)
        }
    }

    private fun showLimitAlert(context: Context, windowKey: String, window: ClaudeUsageWindow) {
        ensureChannel(context)
        if (!canNotify(context)) return
        val label = windowLabel(windowKey)
        val remaining = window.remainingPercent
        val title = if (remaining <= 0) {
            "Claude: $label agotado"
        } else {
            "Claude: te queda un $remaining %"
        }
        val text = if (remaining <= 0) {
            "Has agotado el $label. ${resetSentence(windowKey, window.resetsAtMillis)}."
        } else {
            "Del $label. ${resetSentence(windowKey, window.resetsAtMillis)}."
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_CLAUDE)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(GoalIntents.openApp(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
        notifySafely(context, LIMIT_NOTIFICATION_ID, notification)
    }

    fun showResetNotification(context: Context, windowKey: String, resetsAtMillis: Long) {
        ensureChannel(context)
        if (!canNotify(context)) return
        val label = windowLabel(windowKey)
        val whenText = if (resetsAtMillis > 0L) {
            if (windowKey == "5h") {
                " (a las ${clockFormat(resetsAtMillis)})"
            } else {
                " (el ${dateTimeFormat(resetsAtMillis)})"
            }
        } else {
            ""
        }
        val text = "El $label se ha reiniciado$whenText. Ya tienes uso disponible de nuevo."
        val notification = NotificationCompat.Builder(context, CHANNEL_CLAUDE)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Claude: ya vuelves a tener uso")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(GoalIntents.openApp(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
        val id = if (windowKey == "5h") RESET_5H_NOTIFICATION_ID else RESET_WEEKLY_NOTIFICATION_ID
        notifySafely(context, id, notification)
    }

    /** Notificación con los porcentajes restantes; fija si [ongoing] es true. */
    fun showStatusNotification(
        context: Context,
        snapshot: ClaudeUsageSnapshot,
        ongoing: Boolean
    ) {
        ensureChannel(context)
        if (!canNotify(context)) return
        val five = snapshot.fiveHour
        val weekly = snapshot.weekly
        val shortText = "5 h: " +
            (five?.let { "queda ${it.remainingPercent} %" } ?: "sin datos") +
            " · Semanal: " +
            (weekly?.let { "queda ${it.remainingPercent} %" } ?: "sin datos")
        val lines = mutableListOf<String>()
        lines += "Límite de 5 horas: " + (
            five?.let { "queda un ${it.remainingPercent} %. ${resetSentence("5h", it.resetsAtMillis)}." }
                ?: "sin datos todavía."
            )
        lines += "Límite semanal: " + (
            weekly?.let { "queda un ${it.remainingPercent} %. ${resetSentence("7d", it.resetsAtMillis)}." }
                ?: "sin datos todavía."
            )
        snapshot.opusWeekly?.let { lines += "Semanal Opus: queda un ${it.remainingPercent} %." }
        snapshot.sonnetWeekly?.let { lines += "Semanal Sonnet: queda un ${it.remainingPercent} %." }
        lines += "Actualizado: ${dateTimeFormat(snapshot.fetchedAtMillis)}"
        val bigText = lines.joinToString("\n")
        val builder = NotificationCompat.Builder(context, CHANNEL_CLAUDE)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Uso de Claude Code")
            .setContentText(shortText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setContentIntent(GoalIntents.openApp(context))
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        if (ongoing) {
            builder.setOngoing(true)
                .setAutoCancel(false)
                .setSilent(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
        } else {
            builder.setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        }
        notifySafely(context, STATUS_NOTIFICATION_ID, builder.build())
    }

    fun cancelStatusNotification(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancel(STATUS_NOTIFICATION_ID) }
    }

    fun cancelAll(context: Context) {
        runCatching {
            val manager = NotificationManagerCompat.from(context)
            manager.cancel(STATUS_NOTIFICATION_ID)
            manager.cancel(LIMIT_NOTIFICATION_ID)
            manager.cancel(RESET_5H_NOTIFICATION_ID)
            manager.cancel(RESET_WEEKLY_NOTIFICATION_ID)
        }
    }

    fun resetSentence(windowKey: String, resetsAtMillis: Long?): String {
        if (resetsAtMillis == null || resetsAtMillis <= 0L) return "Hora de reinicio desconocida"
        if (resetsAtMillis <= System.currentTimeMillis()) return "Reinicio pendiente de actualizar"
        return if (windowKey == "5h") {
            "Se reinicia a las ${clockFormat(resetsAtMillis)}"
        } else {
            "Se reinicia el ${dateTimeFormat(resetsAtMillis)}"
        }
    }

    private fun windowLabel(windowKey: String): String =
        if (windowKey == "5h") "límite de 5 horas" else "límite semanal"

    private fun clockFormat(millis: Long): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(millis))

    private fun dateTimeFormat(millis: Long): String =
        SimpleDateFormat("EEE d MMM HH:mm", Locale.getDefault()).format(Date(millis))

    private fun notifySafely(
        context: Context,
        id: Int,
        notification: android.app.Notification
    ) {
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // Sin permiso POST_NOTIFICATIONS no se puede mostrar.
        }
    }
}
