package com.chicoestudioso.listapp.backup

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.chicoestudioso.listapp.data.AiProjectRepository
import com.chicoestudioso.listapp.data.AiTemplateRepository
import com.chicoestudioso.listapp.data.AppSettings
import com.chicoestudioso.listapp.data.BackupJson
import com.chicoestudioso.listapp.data.GoalRepository
import com.chicoestudioso.listapp.data.GuideRepository
import com.chicoestudioso.listapp.data.MealPlanRepository
import com.chicoestudioso.listapp.data.NoteRepository
import com.chicoestudioso.listapp.data.RecipeRepository
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Crea copias JSON locales automáticas y permite compartir la última copia. */
object BackupManager {

    private const val DIR_NAME = "backups"
    private const val MAX_BACKUPS = 7

    fun backupsDir(context: Context): File =
        File(context.applicationContext.filesDir, DIR_NAME).apply { mkdirs() }

    fun latestBackup(context: Context): File? =
        backupsDir(context).listFiles { file -> file.isFile && file.name.endsWith(".json") }
            ?.maxByOrNull { it.lastModified() }

    fun createBackup(context: Context): File? {
        val app = context.applicationContext
        return runCatching {
            val json = BackupJson.buildFromContext(
                context = app,
                goals = GoalRepository(app).loadGoals(),
                notes = NoteRepository(app).loadNotes(),
                aiProjects = AiProjectRepository(app).loadProjects(),
                aiTemplates = AiTemplateRepository(app).loadTemplates(),
                recipes = RecipeRepository(app).loadRecipes(),
                mealPlan = MealPlanRepository(app).load(),
                guides = GuideRepository(app).loadGuides(),
                includeAttachments = true
            )
            val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
            val file = File(backupsDir(app), "listapp-backup-$stamp.json")
            file.writeText(json, Charsets.UTF_8)
            AppSettings.setLastBackupAt(app, System.currentTimeMillis())
            pruneOld(app)
            file
        }.getOrNull()
    }

    private fun pruneOld(context: Context) {
        val files = backupsDir(context)
            .listFiles { file -> file.isFile && file.name.endsWith(".json") }
            ?.sortedByDescending { it.lastModified() }
            ?: return
        files.drop(MAX_BACKUPS).forEach { runCatching { it.delete() } }
    }

    /** Abre el selector del sistema para compartir la última copia (Drive, correo, etc.). */
    fun shareLatest(context: Context): Boolean {
        val file = latestBackup(context) ?: createBackup(context) ?: return false
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Copia de seguridad de ListApp")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Compartir copia de seguridad")
            if (context !is android.app.Activity) {
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.isSuccess
    }
}
