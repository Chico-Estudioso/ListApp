package com.chicoestudioso.listapp.focus

import android.content.Context
import com.chicoestudioso.listapp.data.AppSettings
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

data class ActiveFocus(
    val goalId: String,
    val minutes: Int,
    val startedAt: Long
) {
    val durationMillis: Long get() = minutes * 60_000L
    val endsAt: Long get() = startedAt + durationMillis
    fun remainingMillis(now: Long = System.currentTimeMillis()): Long =
        (endsAt - now).coerceAtLeast(0L)
}

object FocusManager {

    private const val WORK_NAME = "focus_session_timer"

    fun active(context: Context): ActiveFocus? {
        val goalId = AppSettings.activeFocusGoalId(context) ?: return null
        val startedAt = AppSettings.focusStartedAt(context)
        if (startedAt <= 0L) return null
        return ActiveFocus(
            goalId = goalId,
            minutes = AppSettings.focusDurationMinutes(context),
            startedAt = startedAt
        )
    }

    fun start(context: Context, goalId: String, minutes: Int) {
        val now = System.currentTimeMillis()
        AppSettings.startFocus(context, goalId, minutes, now)
        scheduleWorker(context, minutes * 60_000L)
    }

    fun cancel(context: Context) {
        AppSettings.clearFocus(context)
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    fun complete(context: Context, goalTitle: String? = null) {
        val session = active(context) ?: return
        AppSettings.recordFocusSession(context, session.minutes)
        AppSettings.clearFocus(context)
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        com.chicoestudioso.listapp.notifications.NotificationHelper.showFocusFinished(
            context,
            goalTitle ?: "tu objetivo",
            session.minutes
        )
    }

    /** Completa automáticamente la sesión si ya pasó su hora de fin (p. ej. al volver a la app). */
    fun syncFinished(context: Context) {
        val session = active(context) ?: return
        if (session.remainingMillis() <= 0L) {
            val goalTitle = com.chicoestudioso.listapp.data.GoalRepository(context)
                .loadGoals()
                .firstOrNull { it.id == session.goalId }
                ?.title
            complete(context, goalTitle)
        }
    }

    internal fun scheduleWorker(context: Context, delayMillis: Long) {
        val request = OneTimeWorkRequestBuilder<FocusWorker>()
            .setInitialDelay(delayMillis.coerceAtLeast(0L), TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

}
