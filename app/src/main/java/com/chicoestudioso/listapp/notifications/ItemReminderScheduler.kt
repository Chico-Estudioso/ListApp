package com.chicoestudioso.listapp.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.chicoestudioso.listapp.MainActivity
import com.chicoestudioso.listapp.R
import com.chicoestudioso.listapp.data.ReminderItemType
import java.util.concurrent.TimeUnit

/** Programa recordatorios individuales para notas, recetas, guías y proyectos IA. */
object ItemReminderScheduler {

    const val CHANNEL_ID = "item_reminders_channel"

    private fun workName(type: ReminderItemType, itemId: String) =
        "item_reminder_${type.name}_$itemId"

    fun schedule(context: Context, type: ReminderItemType, itemId: String, triggerAt: Long?) {
        if (triggerAt == null) {
            cancel(context, type, itemId)
            return
        }
        val delay = (triggerAt - System.currentTimeMillis()).coerceAtLeast(0L)
        val request = OneTimeWorkRequestBuilder<ItemReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    ItemReminderWorker.KEY_TYPE to type.name,
                    ItemReminderWorker.KEY_ITEM_ID to itemId
                )
            )
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            workName(type, itemId),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancel(context: Context, type: ReminderItemType, itemId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(type, itemId))
        NotificationManagerCompat.from(context).cancel(notificationId(type, itemId))
    }

    fun notificationId(type: ReminderItemType, itemId: String): Int =
        6000 + ((type.name + itemId).hashCode() and 0x0FFFFFFF)

    fun showNotification(
        context: Context,
        type: ReminderItemType,
        itemId: String,
        title: String,
        body: String
    ) {
        createChannel(context)
        val open = PendingIntent.getActivity(
            context,
            notificationId(type, itemId),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setTicker("${type.label}: $title")
            .build()
        try {
            NotificationManagerCompat.from(context).notify(notificationId(type, itemId), notification)
        } catch (_: SecurityException) {
            // Sin permiso POST_NOTIFICATIONS no se muestra.
        }
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Recordatorios de notas, recetas, guías y proyectos",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avisos individuales que programes para tus elementos de ListApp"
                setShowBadge(true)
            }
            context.getSystemService(NotificationManager::class.java)
                ?.createNotificationChannel(channel)
        }
    }
}
