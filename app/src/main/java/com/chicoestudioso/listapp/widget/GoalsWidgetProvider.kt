package com.chicoestudioso.listapp.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.chicoestudioso.listapp.R
import com.chicoestudioso.listapp.data.AppSettings
import com.chicoestudioso.listapp.data.Goal
import com.chicoestudioso.listapp.data.GoalRepository
import com.chicoestudioso.listapp.notifications.GoalIntents

class GoalsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val views = buildRemoteViews(context)
        appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, views) }
    }

    companion object {

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(
                ComponentName(context, GoalsWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            val views = buildRemoteViews(context)
            ids.forEach { manager.updateAppWidget(it, views) }
        }

        private fun buildRemoteViews(context: Context): RemoteViews {
            val goals = GoalRepository(context).loadGoals()
            val categoryFilter = AppSettings.widgetCategory(context)
            val tagFilter = AppSettings.widgetTag(context)
            val pendingOnly = AppSettings.widgetPendingOnly(context)
            val maxRows = AppSettings.widgetMaxRows(context)
            val visibleGoals = goals.filter { goal ->
                val matchesCategory = categoryFilter == null || goal.category.equals(categoryFilter, ignoreCase = true)
                val matchesTag = tagFilter == null ||
                    goal.tags.any { it.equals(tagFilter, ignoreCase = true) }
                val matchesPending = !pendingOnly || !goal.completed
                matchesCategory && matchesTag && matchesPending
            }
            val ink = ContextCompat.getColor(context, R.color.notification_ink)
            val muted = ContextCompat.getColor(context, R.color.notification_muted)

            val views = RemoteViews(context.packageName, R.layout.widget_goals)
            views.setOnClickPendingIntent(R.id.widget_title, GoalIntents.openApp(context))
            views.removeAllViews(R.id.widget_rows)

            val ordered = visibleGoals.sortedWith(
                compareBy<Goal> { it.completed }
                    .thenBy { it.order }
                    .thenBy { it.dueDate ?: Long.MAX_VALUE }
            )

            if (ordered.isEmpty()) {
                views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.widget_empty, View.GONE)
                ordered.take(maxRows).forEach { goal ->
                    val row = RemoteViews(context.packageName, R.layout.widget_goal_row).apply {
                        setTextViewText(R.id.widget_goal_title, goal.title)
                        setTextViewText(R.id.widget_goal_meta, widgetMeta(goal))
                        setViewVisibility(
                            R.id.widget_goal_meta,
                            if (widgetMeta(goal).isBlank()) View.GONE else View.VISIBLE
                        )
                        setInt(
                            R.id.widget_goal_title,
                            "setTextColor",
                            if (goal.completed) muted else ink
                        )
                        setImageViewResource(
                            R.id.widget_goal_check,
                            if (goal.completed) R.drawable.ic_checkbox_checked else R.drawable.ic_checkbox_unchecked
                        )
                        setContentDescription(
                            R.id.widget_goal_check,
                            if (goal.completed) {
                                "Marcar ${goal.title} como pendiente"
                            } else {
                                "Marcar ${goal.title} como hecho"
                            }
                        )
                        setContentDescription(
                            R.id.widget_goal_row,
                            "${goal.title}. ${if (goal.completed) "Hecho" else "Pendiente"}. Doble toque para alternar."
                        )
                        val toggle = GoalIntents.toggle(context, goal.id, goal.id.hashCode() + 5000)
                        setOnClickPendingIntent(R.id.widget_goal_check, toggle)
                        setOnClickPendingIntent(R.id.widget_goal_row, toggle)
                    }
                    views.addView(R.id.widget_rows, row)
                }
            }
            return views
        }

        private fun widgetMeta(goal: Goal): String {
            val parts = mutableListOf<String>()
            if (goal.recurrence.label != "No se repite") parts.add(com.chicoestudioso.listapp.data.RecurrenceSchedule.label(goal))
            if (goal.streak > 0) parts.add("🔥 ${goal.streak}")
            if (goal.subtasks.isNotEmpty()) {
                parts.add("☑ ${goal.subtasks.count { it.done }}/${goal.subtasks.size}")
            }
            return parts.joinToString(" · ")
        }
    }
}
