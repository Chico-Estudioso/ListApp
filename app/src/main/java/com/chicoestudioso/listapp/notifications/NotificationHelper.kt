package com.chicoestudioso.listapp.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.chicoestudioso.listapp.R
import com.chicoestudioso.listapp.data.Goal
import com.chicoestudioso.listapp.data.GoalRepository
import com.chicoestudioso.listapp.data.Priority
import com.chicoestudioso.listapp.data.Recurrence
import com.chicoestudioso.listapp.data.RecurrenceSchedule
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object NotificationHelper {

    const val CHANNEL_GOALS = "goals_channel"
    const val NOTIFICATION_ID = 1001

    const val ACTION_TOGGLE = "com.chicoestudioso.listapp.action.TOGGLE"
    const val ACTION_REFRESH = "com.chicoestudioso.listapp.action.REFRESH"
    const val ACTION_DISMISS = "com.chicoestudioso.listapp.action.DISMISS"
    const val ACTION_MARK_DONE = "com.chicoestudioso.listapp.action.MARK_DONE"
    const val ACTION_SNOOZE = "com.chicoestudioso.listapp.action.SNOOZE"
    const val EXTRA_GOAL_ID = "extra_goal_id"

    const val SNOOZE_MINUTES = 10L

    private const val PREFS = "listapp_notifications"
    private const val KEY_ACTIVE = "active"
    private const val MAX_ROWS = 8

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_GOALS,
                context.getString(R.string.channel_goals_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_goals_desc)
                setShowBadge(true)
            }
            context.getSystemService(NotificationManager::class.java)
                ?.createNotificationChannel(channel)
        }
    }

    fun isActive(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ACTIVE, false)

    /** Si la notificación resumen está visible, la regenera con los objetivos actuales. */
    fun syncIfActive(context: Context) {
        if (isActive(context)) {
            showGoalsNotification(context, GoalRepository(context).loadGoals())
        }
    }

    fun showGoalsNotification(context: Context, goals: List<Goal>) {
        createChannels(context)
        if (!canNotify(context)) return

        val pending = goals.filterNot { it.completed }
        val done = goals.count { it.completed }
        val subtitle = summaryText(context, pending.size, done, goals.size)

        val small = RemoteViews(context.packageName, R.layout.notification_goals_small).apply {
            setTextViewText(R.id.small_title, context.getString(R.string.notification_title))
            setTextViewText(R.id.small_subtitle, subtitle)
        }

        val ink = ContextCompat.getColor(context, R.color.notification_ink)
        val muted = ContextCompat.getColor(context, R.color.notification_muted)

        val big = RemoteViews(context.packageName, R.layout.notification_goals_big).apply {
            setTextViewText(R.id.notification_title, context.getString(R.string.notification_title))
            setTextViewText(R.id.notification_subtitle, subtitle)
            removeAllViews(R.id.notification_rows)

            val ordered = goals.sortedWith(
                compareBy<Goal> { it.completed }
                    .thenBy { it.order }
                    .thenBy { it.dueDate ?: Long.MAX_VALUE }
                    .thenByDescending { it.priority.ordinal }
            )

            if (ordered.isEmpty()) {
                setViewVisibility(R.id.notification_empty, View.VISIBLE)
            } else {
                setViewVisibility(R.id.notification_empty, View.GONE)
                ordered.take(MAX_ROWS).forEach { goal ->
                    val row = RemoteViews(context.packageName, R.layout.notification_goal_row).apply {
                        setTextViewText(R.id.goal_title, goal.title)
                        setTextViewText(
                            R.id.goal_meta,
                            if (goal.completed) "Hecho · ${metaText(goal)}" else metaText(goal)
                        )
                        setInt(R.id.goal_title, "setTextColor", if (goal.completed) muted else ink)
                        setImageViewResource(
                            R.id.goal_check,
                            if (goal.completed) R.drawable.ic_checkbox_checked else R.drawable.ic_checkbox_unchecked
                        )
                        setContentDescription(
                            R.id.goal_check,
                            if (goal.completed) {
                                "Marcar ${goal.title} como pendiente"
                            } else {
                                "Marcar ${goal.title} como hecho"
                            }
                        )
                        setContentDescription(
                            R.id.goal_row,
                            "${goal.title}. ${if (goal.completed) "Hecho." else "Pendiente."} ${metaText(goal)}. Doble toque para ${if (goal.completed) "desmarcar" else "marcar como hecho"}."
                        )
                        val toggle = GoalIntents.toggle(context, goal.id)
                        setOnClickPendingIntent(R.id.goal_check, toggle)
                        setOnClickPendingIntent(R.id.goal_row, toggle)
                    }
                    addView(R.id.notification_rows, row)
                }
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_GOALS)
            .setSmallIcon(R.drawable.ic_notification)
            .setCustomContentView(small)
            .setCustomBigContentView(big)
            .setContentIntent(GoalIntents.openApp(context))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setAutoCancel(false)
            .setTicker(context.getString(R.string.notification_title))
            .addAction(0, context.getString(R.string.notification_refresh), GoalIntents.refresh(context))
            .addAction(0, context.getString(R.string.notification_open), GoalIntents.openApp(context))
            .addAction(0, context.getString(R.string.notification_dismiss), GoalIntents.dismiss(context))
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_ACTIVE, true)
                .apply()
        } catch (_: SecurityException) {
            // Sin permiso POST_NOTIFICATIONS no se puede mostrar.
        }
    }

    const val FOCUS_NOTIFICATION_ID = 2001

    /** Aviso al terminar una sesión de enfoque / Pomodoro. */
    fun showFocusFinished(context: Context, goalTitle: String, minutes: Int) {
        createChannels(context)
        if (!canNotify(context)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_GOALS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Sesión de enfoque completada")
            .setContentText("¡Buen trabajo! $minutes min enfocado en «$goalTitle».")
            .setContentIntent(GoalIntents.openApp(context))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(FOCUS_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Sin permiso de notificaciones no se muestra.
        }
    }

    /** Notificación individual para un objetivo (recordatorio). */
    fun showGoalNotification(context: Context, goal: Goal) {
        createChannels(context)
        if (!canNotify(context)) return

        val text = metaText(goal)
        val notification = NotificationCompat.Builder(context, CHANNEL_GOALS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(goal.title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(GoalIntents.openApp(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setTicker("Recordatorio: ${goal.title}")
            .addAction(0, "Hecho", GoalIntents.markDone(context, goal.id))
            .addAction(0, "Posponer ${SNOOZE_MINUTES} min", GoalIntents.snooze(context, goal.id))
            .addAction(0, context.getString(R.string.notification_open), GoalIntents.openApp(context))
            .build()

        try {
            NotificationManagerCompat.from(context).notify(goalNotificationId(goal.id), notification)
        } catch (_: SecurityException) {
            // Sin permiso.
        }
    }

    fun cancelGoalNotification(context: Context, goalId: String) {
        NotificationManagerCompat.from(context).cancel(goalNotificationId(goalId))
    }

    fun goalNotificationId(goalId: String): Int = 2000 + (goalId.hashCode() and 0x0FFFFFFF)

    fun cancelGoalsNotification(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ACTIVE, false)
            .apply()
    }

    private fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

    private fun summaryText(context: Context, pending: Int, done: Int, total: Int): String {
        val base = when {
            total == 0 -> "Sin objetivos todavía"
            pending == 0 -> context.getString(R.string.notification_all_done)
            else -> "${plural(pending, "pendiente", "pendientes")} · ${plural(done, "hecho", "hechos")}"
        }
        val extra = if (total > MAX_ROWS) " · +${total - MAX_ROWS} más" else ""
        return base + extra
    }

    private fun plural(count: Int, singular: String, plural: String): String =
        "$count ${if (count == 1) singular else plural}"

    private fun metaText(goal: Goal): String {
        val parts = mutableListOf(goal.category)
        if (goal.subtasks.isNotEmpty()) {
            parts.add("☑ ${goal.subtasks.count { it.done }}/${goal.subtasks.size}")
        }
        if (goal.recurrence != Recurrence.NONE) {
            parts.add("🔁 ${RecurrenceSchedule.label(goal)}")
        }
        if (goal.streak > 0) {
            parts.add("🔥 ${goal.streak}")
        }
        goal.dueDate?.let {
            parts.add("📅 " + SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(it)))
        }
        goal.reminderAt?.let {
            parts.add("⏰ " + SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date(it)))
        }
        if (goal.tags.isNotEmpty()) {
            parts.add("#" + goal.tags.joinToString(" #"))
        }
        parts.add(
            when (goal.priority) {
                Priority.HIGH -> "Prioridad alta"
                Priority.MEDIUM -> "Prioridad media"
                Priority.LOW -> "Prioridad baja"
            }
        )
        return parts.joinToString(" · ")
    }
}
