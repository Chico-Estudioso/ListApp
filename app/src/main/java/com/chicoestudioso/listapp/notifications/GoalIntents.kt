package com.chicoestudioso.listapp.notifications

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.chicoestudioso.listapp.MainActivity

object GoalIntents {

    fun openApp(context: Context): PendingIntent {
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

    fun toggle(context: Context, goalId: String, requestCode: Int = goalId.hashCode()): PendingIntent =
        broadcast(context, NotificationHelper.ACTION_TOGGLE, requestCode, goalId)

    fun refresh(context: Context): PendingIntent =
        broadcast(context, NotificationHelper.ACTION_REFRESH, 10)

    fun dismiss(context: Context): PendingIntent =
        broadcast(context, NotificationHelper.ACTION_DISMISS, 11)

    fun markDone(context: Context, goalId: String): PendingIntent =
        broadcast(context, NotificationHelper.ACTION_MARK_DONE, goalId.hashCode() + 1, goalId)

    fun snooze(context: Context, goalId: String): PendingIntent =
        broadcast(context, NotificationHelper.ACTION_SNOOZE, goalId.hashCode() + 2, goalId)

    private fun broadcast(
        context: Context,
        action: String,
        requestCode: Int,
        goalId: String? = null
    ): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            if (goalId != null) putExtra(NotificationHelper.EXTRA_GOAL_ID, goalId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
