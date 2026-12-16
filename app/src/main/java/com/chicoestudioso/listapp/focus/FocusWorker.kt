package com.chicoestudioso.listapp.focus

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.chicoestudioso.listapp.data.GoalRepository

/** Avisa al terminar el temporizador de enfoque aunque la app esté en segundo plano. */
class FocusWorker(
    context: Context,
    params: WorkerParameters
) : Worker(context, params) {

    override fun doWork(): Result {
        val context = applicationContext
        val session = FocusManager.active(context) ?: return Result.success()
        if (session.remainingMillis() > 0L) {
            FocusManager.scheduleWorker(context, session.remainingMillis())
            return Result.success()
        }
        val goalTitle = GoalRepository(context)
            .loadGoals()
            .firstOrNull { it.id == session.goalId }
            ?.title
        FocusManager.complete(context, goalTitle)
        return Result.success()
    }
}
