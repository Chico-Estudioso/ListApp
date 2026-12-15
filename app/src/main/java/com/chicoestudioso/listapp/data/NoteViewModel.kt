package com.chicoestudioso.listapp.data

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class NoteViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = NoteRepository(application)
    private val app: Application get() = getApplication()

    private val _notes = MutableStateFlow(repository.loadNotes())
    val notes: StateFlow<List<Note>> = _notes.asStateFlow()

    fun saveNote(note: Note) {
        val now = System.currentTimeMillis()
        val exists = _notes.value.any { it.id == note.id }
        val saved = if (exists) {
            note.copy(updatedAt = now)
        } else {
            note.copy(createdAt = now, updatedAt = now)
        }
        val updated = if (exists) {
            _notes.value.map { if (it.id == saved.id) saved else it }
        } else {
            _notes.value + saved
        }
        persist(updated)
    }

    fun deleteNote(noteId: String) {
        val target = _notes.value.firstOrNull { it.id == noteId }
        target?.attachments?.forEach { NoteFileStore.deleteAttachment(it) }
        persist(_notes.value.filterNot { it.id == noteId })
    }

    fun duplicateNote(note: Note) {
        val now = System.currentTimeMillis()
        val copy = note.copy(
            id = UUID.randomUUID().toString(),
            title = if (note.title.isBlank()) "Sin título (copia)" else "${note.title} (copia)",
            createdAt = now,
            updatedAt = now,
            attachments = note.attachments.mapNotNull { NoteFileStore.duplicate(app, it) }
        )
        persist(_notes.value + copy)
    }

    fun replaceAll(notes: List<Note>) {
        persist(notes)
    }

    fun importAttachment(uri: Uri): NoteAttachment? = NoteFileStore.import(app, uri)

    fun duplicateFile(attachment: NoteAttachment): NoteAttachment? =
        NoteFileStore.duplicate(app, attachment)

    fun deleteFile(path: String) = NoteFileStore.delete(path)

    fun refresh() {
        _notes.value = repository.loadNotes()
    }

    private fun persist(notes: List<Note>) {
        _notes.value = notes
        repository.saveNotes(notes)
    }
}
