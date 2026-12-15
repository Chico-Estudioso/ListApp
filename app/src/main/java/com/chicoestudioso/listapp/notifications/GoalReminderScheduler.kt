package com.chicoestudioso.listapp.notifications

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

/** Programa recordatorios individuales (uno por objetivo) con WorkManager. */
object GoalReminderScheduler {

    private fun workName(goalId: String) = "goal_reminder_$goalId"

    fun schedule(context: Context, goalId: String, triggerAt: Long) {
        val delay = (triggerAt - System.currentTimeMillis()).coerceAtLeast(0L)
        val request = OneTimeWorkRequestBuilder<GoalReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(GoalReminderWorker.KEY_GOAL_ID to goalId))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            workName(goalId),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancel(context: Context, goalId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(goalId))
    }
}
