package com.chicoestudioso.listapp.repos

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.chicoestudioso.listapp.MainActivity
import com.chicoestudioso.listapp.R

/** Notificación agrupada de novedades de repositorios. */
object ReposNotifier {

    const val CHANNEL_REPOS = "repos_news_channel"
    const val EXTRA_OPEN_REPOS = "open_repos_tab"
    const val ACTION_OPEN_REPOS = "com.chicoestudioso.listapp.repos.action.OPEN"

    private const val NEWS_NOTIFICATION_ID = 4001
    private const val REQUEST_OPEN_REPOS = 4021

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_REPOS) != null) return
        val channel = NotificationChannel(
            CHANNEL_REPOS,
            "Novedades de repos",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Nuevas releases, pull requests, issues, commits y forks de tus repositorios"
            setShowBadge(true)
        }
        manager.createNotificationChannel(channel)
    }

    private fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

    fun openReposIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_REPOS
            putExtra(EXTRA_OPEN_REPOS, true)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            REQUEST_OPEN_REPOS,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showNewsSummary(context: Context, items: List<RepoNewsItem>) {
        if (items.isEmpty()) return
        ensureChannel(context)
        if (!canNotify(context)) return

        val repos = items.map { it.repoFullName }.distinct()
        val title = "Novedades en repos"
        val text = when {
            repos.size == 1 -> "${items.size} novedad(es) en ${repos.first()}"
            else -> "${items.size} novedad(es) en ${repos.size} repositorios"
        }
        val lines = buildList {
            repos.forEach { repo ->
                val repoItems = items.filter { it.repoFullName == repo }
                add("$repo (${repoItems.size}):")
                repoItems.take(2).forEach { item ->
                    add("• [${item.kind.label} · ${item.actionLabel}] ${item.title}")
                }
                if (repoItems.size > 2) add("• y ${repoItems.size - 2} más")
            }
        }
        val maxLines = 8
        val bigText = lines.take(maxLines).joinToString("\n") +
            if (lines.size > maxLines) "\n…" else ""

        val notification = NotificationCompat.Builder(context, CHANNEL_REPOS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setContentIntent(openReposIntent(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NEWS_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Sin permiso POST_NOTIFICATIONS no se puede mostrar.
        }
    }

    fun cancelNews(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancel(NEWS_NOTIFICATION_ID) }
    }
}
