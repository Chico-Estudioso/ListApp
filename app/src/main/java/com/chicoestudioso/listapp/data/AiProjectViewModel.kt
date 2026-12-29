package com.chicoestudioso.listapp.data

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import com.chicoestudioso.listapp.notifications.ItemReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class AiProjectViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AiProjectRepository(application)
    private val app: Application get() = getApplication()

    private val _projects = MutableStateFlow(repository.loadProjects())
    val projects: StateFlow<List<AiProject>> = _projects.asStateFlow()

    fun saveProject(project: AiProject) {
        val now = System.currentTimeMillis()
        val exists = _projects.value.any { it.id == project.id }
        val saved = if (exists) {
            project.copy(updatedAt = now)
        } else {
            project.copy(createdAt = now, updatedAt = now)
        }
        val updated = if (exists) {
            _projects.value.map { if (it.id == saved.id) saved else it }
        } else {
            _projects.value + saved
        }
        persist(updated)
        syncReminder(saved)
    }

    fun deleteProject(projectId: String) {
        val target = _projects.value.firstOrNull { it.id == projectId } ?: return
        val filePaths = buildList {
            target.files.forEach { add(it.localPath) }
            target.transcripts.forEach { transcript ->
                transcript.audio?.let { add(it.localPath) }
            }
        }
        TrashStore.move(
            context = app,
            type = TrashType.AI_PROJECT,
            itemId = target.id,
            title = target.title.ifBlank { "Proyecto IA sin título" },
            payload = AiProjectJson.encode(listOf(target)),
            filePaths = filePaths
        )
        ItemReminderScheduler.cancel(app, ReminderItemType.AI_PROJECT, projectId)
        persist(_projects.value.filterNot { it.id == projectId })
    }

    fun restoreProject(project: AiProject) {
        val exists = _projects.value.any { it.id == project.id }
        val updated = if (exists) {
            _projects.value.map { if (it.id == project.id) project else it }
        } else {
            _projects.value + project
        }
        persist(updated)
        syncReminder(project)
    }

    fun duplicateProject(project: AiProject) {
        val now = System.currentTimeMillis()
        val copy = project.copy(
            id = UUID.randomUUID().toString(),
            title = if (project.title.isBlank()) "Proyecto IA (copia)" else "${project.title} (copia)",
            reminderAt = null,
            createdAt = now,
            updatedAt = now,
            files = project.files.mapNotNull { NoteFileStore.duplicate(app, it) },
            transcripts = project.transcripts.map { transcript ->
                transcript.copy(
                    id = UUID.randomUUID().toString(),
                    audio = transcript.audio?.let { NoteFileStore.duplicate(app, it) }
                )
            }
        )
        persist(_projects.value + copy)
        syncReminder(copy)
    }

    fun replaceAll(projects: List<AiProject>) {
        val oldIds = _projects.value.map { it.id }.toSet()
        persist(projects)
        (oldIds - projects.map { it.id }.toSet()).forEach {
            ItemReminderScheduler.cancel(app, ReminderItemType.AI_PROJECT, it)
        }
        projects.forEach { syncReminder(it) }
    }

    private fun syncReminder(project: AiProject) {
        val reminder = project.reminderAt
        if (reminder != null) {
            ItemReminderScheduler.schedule(app, ReminderItemType.AI_PROJECT, project.id, reminder)
        } else {
            ItemReminderScheduler.cancel(app, ReminderItemType.AI_PROJECT, project.id)
        }
    }

    fun refresh() {
        _projects.value = repository.loadProjects()
    }

    fun importFile(uri: Uri): NoteAttachment? = NoteFileStore.import(app, uri)

    fun deleteFile(path: String) = NoteFileStore.delete(path)

    fun newAudioFile(): java.io.File = NoteFileStore.createAudioFile(app)

    fun audioAttachment(file: java.io.File, name: String): NoteAttachment =
        NoteFileStore.attachmentFromAudioFile(file, name)

    private fun persist(projects: List<AiProject>) {
        _projects.value = projects
        repository.saveProjects(projects)
    }
}
