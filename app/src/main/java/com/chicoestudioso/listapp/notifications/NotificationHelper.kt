package com.chicoestudioso.listapp.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.chicoestudioso.listapp.MainActivity
import com.chicoestudioso.listapp.R
import com.chicoestudioso.listapp.data.Goal
import com.chicoestudioso.listapp.data.GoalRepository
import com.chicoestudioso.listapp.data.Priority
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object NotificationHelper {

    const val CHANNEL_GOALS = "goals_channel"
    const val NOTIFICATION_ID = 1001

    const val ACTION_TOGGLE = "com.chicoestudioso.listapp.action.TOGGLE"
    const val ACTION_REFRESH = "com.chicoestudioso.listapp.action.REFRESH"
    const val ACTION_DISMISS = "com.chicoestudioso.listapp.action.DISMISS"
    const val EXTRA_GOAL_ID = "extra_goal_id"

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

    /** Si la notificación está visible, la regenera con los objetivos actuales. */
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
                        val toggle = toggleIntent(context, goal.id)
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
            .setContentIntent(openAppIntent(context))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setAutoCancel(false)
            .addAction(0, context.getString(R.string.notification_refresh), broadcast(context, ACTION_REFRESH, 10))
            .addAction(0, context.getString(R.string.notification_dismiss), broadcast(context, ACTION_DISMISS, 11))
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
        goal.dueDate?.let {
            parts.add("📅 " + SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(it)))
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

    private fun toggleIntent(context: Context, goalId: String): PendingIntent =
        broadcast(context, ACTION_TOGGLE, goalId.hashCode(), goalId)

    private fun broadcast(
        context: Context,
        action: String,
        requestCode: Int,
        goalId: String? = null
    ): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            if (goalId != null) putExtra(EXTRA_GOAL_ID, goalId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
