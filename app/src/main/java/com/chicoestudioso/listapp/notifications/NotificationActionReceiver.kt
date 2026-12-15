package com.chicoestudioso.listapp.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.chicoestudioso.listapp.data.GoalRepository

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            NotificationHelper.ACTION_TOGGLE -> {
                val goalId = intent.getStringExtra(NotificationHelper.EXTRA_GOAL_ID) ?: return
                val goals = GoalRepository(context).toggleGoal(goalId)
                NotificationHelper.showGoalsNotification(context, goals)
            }

            NotificationHelper.ACTION_REFRESH -> {
                val goals = GoalRepository(context).loadGoals()
                NotificationHelper.showGoalsNotification(context, goals)
            }

            NotificationHelper.ACTION_DISMISS -> {
                NotificationHelper.cancelGoalsNotification(context)
            }
        }
    }
}
