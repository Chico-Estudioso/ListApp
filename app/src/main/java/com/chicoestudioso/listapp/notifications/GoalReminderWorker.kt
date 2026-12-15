package com.chicoestudioso.listapp.notifications

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.chicoestudioso.listapp.data.GoalRepository

class GoalReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        val goalId = inputData.getString(KEY_GOAL_ID) ?: return Result.success()
        val goal = GoalRepository(applicationContext).loadGoals()
            .firstOrNull { it.id == goalId } ?: return Result.success()
        if (!goal.completed) {
            NotificationHelper.showGoalNotification(applicationContext, goal)
        }
        return Result.success()
    }

    companion object {
        const val KEY_GOAL_ID = "goal_id"
    }
}
