package com.chicoestudioso.listapp.notifications

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.chicoestudioso.listapp.data.AiProjectRepository
import com.chicoestudioso.listapp.data.GuideRepository
import com.chicoestudioso.listapp.data.NoteRepository
import com.chicoestudioso.listapp.data.RecipeRepository
import com.chicoestudioso.listapp.data.ReminderItemType

class ItemReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        val type = inputData.getString(KEY_TYPE)?.let { name ->
            runCatching { ReminderItemType.valueOf(name) }.getOrNull()
        } ?: return Result.success()
        val itemId = inputData.getString(KEY_ITEM_ID) ?: return Result.success()
        val app = applicationContext
        val (title, body) = when (type) {
            ReminderItemType.NOTE -> {
                val note = NoteRepository(app).loadNotes().firstOrNull { it.id == itemId }
                    ?: return Result.success()
                val displayTitle = if (note.isProtected && note.encryptedPayload != null) {
                    "Nota protegida"
                } else {
                    note.title.ifBlank { "Nota sin título" }
                }
                displayTitle to note.content.replace('\n', ' ').take(160)
                    .ifBlank { if (note.isChecklist) "Lista con ${note.checklist.size} tareas" else "Recordatorio de nota" }
            }
            ReminderItemType.RECIPE -> {
                val recipe = RecipeRepository(app).loadRecipes().firstOrNull { it.id == itemId }
                    ?: return Result.success()
                recipe.title.ifBlank { "Receta sin título" } to
                    (recipe.description.ifBlank { "Recordatorio de receta" }).take(160)
            }
            ReminderItemType.GUIDE -> {
                val guide = GuideRepository(app).loadGuides().firstOrNull { it.id == itemId }
                    ?: return Result.success()
                guide.title.ifBlank { "Guía sin título" } to
                    (guide.summary.ifBlank { guide.topic.ifBlank { "Recordatorio de guía" } }).take(160)
            }
            ReminderItemType.AI_PROJECT -> {
                val project = AiProjectRepository(app).loadProjects().firstOrNull { it.id == itemId }
                    ?: return Result.success()
                project.title.ifBlank { "Proyecto IA sin título" } to
                    (project.description.ifBlank { "Recordatorio de proyecto IA" }).take(160)
            }
        }
        ItemReminderScheduler.showNotification(
            context = app,
            type = type,
            itemId = itemId,
            title = title,
            body = body.ifBlank { "Recordatorio de ${type.label.lowercase()}" }
        )
        return Result.success()
    }

    companion object {
        const val KEY_TYPE = "item_type"
        const val KEY_ITEM_ID = "item_id"
    }
}
