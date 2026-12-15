package com.chicoestudioso.listapp.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.chicoestudioso.listapp.data.GoalRepository
import com.chicoestudioso.listapp.widget.GoalsWidgetProvider

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val repository = GoalRepository(context)

        when (intent.action) {
            NotificationHelper.ACTION_TOGGLE,
            NotificationHelper.ACTION_MARK_DONE -> {
                val goalId = intent.getStringExtra(NotificationHelper.EXTRA_GOAL_ID) ?: return
                val current = repository.loadGoals().firstOrNull { it.id == goalId } ?: return

                val goals = if (intent.action == NotificationHelper.ACTION_MARK_DONE) {
                    if (current.completed) repository.loadGoals() else repository.toggleGoal(goalId)
                } else {
                    repository.toggleGoal(goalId)
                }

                val updated = goals.firstOrNull { it.id == goalId }
                if (updated != null) {
                    if (updated.completed) {
                        GoalReminderScheduler.cancel(context, goalId)
                        NotificationHelper.cancelGoalNotification(context, goalId)
                    } else {
                        updated.reminderAt?.let {
                            GoalReminderScheduler.schedule(context, goalId, it)
                        }
                    }
                }
                if (intent.action == NotificationHelper.ACTION_MARK_DONE) {
                    NotificationHelper.cancelGoalNotification(context, goalId)
                }
                refreshAll(context)
            }

            NotificationHelper.ACTION_SNOOZE -> {
                val goalId = intent.getStringExtra(NotificationHelper.EXTRA_GOAL_ID) ?: return
                val snoozeAt = System.currentTimeMillis() + NotificationHelper.SNOOZE_MINUTES * 60_000L
                repository.setReminder(goalId, snoozeAt)
                GoalReminderScheduler.schedule(context, goalId, snoozeAt)
                NotificationHelper.cancelGoalNotification(context, goalId)
                refreshAll(context)
            }

            NotificationHelper.ACTION_REFRESH -> {
                val goals = repository.loadGoals()
                NotificationHelper.showGoalsNotification(context, goals)
                GoalsWidgetProvider.updateAll(context)
            }

            NotificationHelper.ACTION_DISMISS -> {
                NotificationHelper.cancelGoalsNotification(context)
            }
        }
    }

    private fun refreshAll(context: Context) {
        NotificationHelper.syncIfActive(context)
        GoalsWidgetProvider.updateAll(context)
    }
}
