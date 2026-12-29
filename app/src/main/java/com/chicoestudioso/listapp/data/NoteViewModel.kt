package com.chicoestudioso.listapp.data

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import com.chicoestudioso.listapp.notifications.ItemReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class NoteViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = NoteRepository(application)
    private val app: Application get() = getApplication()

    private val _notes = MutableStateFlow(repository.loadNotes())
    val notes: StateFlow<List<Note>> = _notes.asStateFlow()

    /**
     * Guarda una nota. Si está protegida, cifra título, contenido, checklist, etiquetas y
     * adjuntos con AES-GCM usando [password] (obligatoria para notas protegidas nuevas o
     * editadas). Las notas sin contraseña se guardan en claro.
     */
    fun saveNote(note: Note, password: String? = null) {
        val now = System.currentTimeMillis()
        val exists = _notes.value.any { it.id == note.id }
        val prepared = prepareForStorage(note, password)
        val saved = if (exists) {
            prepared.copy(updatedAt = now)
        } else {
            prepared.copy(createdAt = now, updatedAt = now)
        }
        val updated = if (exists) {
            _notes.value.map { if (it.id == saved.id) saved else it }
        } else {
            _notes.value + saved
        }
        persist(updated)
        syncReminder(saved)
    }

    /** Descifra una nota protegida para editarla durante esta sesión. */
    fun unlockNote(noteId: String, password: String): Note? {
        val stored = _notes.value.firstOrNull { it.id == noteId } ?: return null
        if (!NoteSecurity.verify(password, stored.passwordSalt, stored.passwordHash)) return null
        if (stored.encryptedPayload == null) {
            // Nota antigua protegida sin cifrar: se migra a cifrada al desbloquearla.
            val encrypted = prepareForStorage(stored, password)
            persist(_notes.value.map { if (it.id == noteId) encrypted else it })
            return NoteCrypto.decryptSensitive(encrypted, password)
                ?.let { NoteCrypto.decryptAttachments(app, it, password) }
                ?.copy(encryptedPayload = null)
        }
        val decrypted = NoteCrypto.decryptSensitive(stored, password) ?: return null
        return NoteCrypto.decryptAttachments(app, decrypted.copy(encryptedPayload = null), password)
    }

    fun deleteNote(noteId: String) {
        val target = _notes.value.firstOrNull { it.id == noteId } ?: return
        TrashStore.move(
            context = app,
            type = TrashType.NOTE,
            itemId = target.id,
            title = if (target.isProtected) "Nota protegida" else target.title.ifBlank { "Sin título" },
            payload = NoteJson.encode(listOf(target)),
            filePaths = target.attachments.map { it.localPath }
        )
        ItemReminderScheduler.cancel(app, ReminderItemType.NOTE, noteId)
        persist(_notes.value.filterNot { it.id == noteId })
    }

    fun restoreNote(note: Note) {
        val updated = if (_notes.value.any { it.id == note.id }) {
            _notes.value.map { if (it.id == note.id) note else it }
        } else {
            _notes.value + note
        }
        persist(updated)
        syncReminder(note)
    }

    fun duplicateNote(note: Note, password: String? = null) {
        val now = System.currentTimeMillis()
        val stored = prepareForStorage(note, password)
        val copy = stored.copy(
            id = UUID.randomUUID().toString(),
            title = if (stored.isProtected) {
                stored.title
            } else if (stored.title.isBlank()) {
                "Sin título (copia)"
            } else {
                "${stored.title} (copia)"
            },
            createdAt = now,
            updatedAt = now,
            reminderAt = null,
            attachments = stored.attachments.mapNotNull { NoteFileStore.duplicate(app, it) }
        )
        persist(_notes.value + copy)
    }

    fun replaceAll(notes: List<Note>) {
        val oldIds = _notes.value.map { it.id }.toSet()
        val newIds = notes.map { it.id }.toSet()
        (oldIds - newIds).forEach { ItemReminderScheduler.cancel(app, ReminderItemType.NOTE, it) }
        persist(notes)
        notes.forEach { syncReminder(it) }
    }

    fun importAttachment(uri: Uri): NoteAttachment? = NoteFileStore.import(app, uri)

    fun duplicateFile(attachment: NoteAttachment): NoteAttachment? =
        NoteFileStore.duplicate(app, attachment)

    fun deleteFile(path: String) = NoteFileStore.delete(path)

    fun refresh() {
        _notes.value = repository.loadNotes()
    }

    private fun prepareForStorage(note: Note, password: String?): Note {
        if (!note.isProtected) {
            val materialized = NoteCrypto.materializeAttachments(app, note)
            return materialized.copy(
                encryptedPayload = null,
                passwordHash = null,
                passwordSalt = null
            )
        }
        if (note.encryptedPayload != null && password == null) {
            return note
        }
        val cleanPlain = note.copy(encryptedPayload = null)
        val salt = cleanPlain.passwordSalt ?: NoteSecurity.newSalt()
        val hash = cleanPlain.passwordHash ?: password?.let { NoteSecurity.hash(it, salt) }
        val withSecurity = cleanPlain.copy(passwordSalt = salt, passwordHash = hash)
        if (password == null) return withSecurity
        val encrypted = NoteCrypto.encryptSensitive(withSecurity, password)
        return NoteCrypto.encryptAttachments(app, encrypted, password)
    }

    private fun syncReminder(note: Note) {
        val reminder = note.reminderAt
        if (reminder != null) {
            ItemReminderScheduler.schedule(app, ReminderItemType.NOTE, note.id, reminder)
        } else {
            ItemReminderScheduler.cancel(app, ReminderItemType.NOTE, note.id)
        }
    }

    private fun persist(notes: List<Note>) {
        _notes.value = notes
        repository.saveNotes(notes)
    }
}
