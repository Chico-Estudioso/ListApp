package com.chicoestudioso.listapp.notifications

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.chicoestudioso.listapp.data.GoalRepository

class ReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        val goals = GoalRepository(applicationContext).loadGoals()
        NotificationHelper.showGoalsNotification(applicationContext, goals)
        return Result.success()
    }
}
