package com.chicoestudioso.listapp.data

import java.util.UUID

enum class NoteColor(val label: String) {
    DEFAULT("Neutra"),
    YELLOW("Amarilla"),
    PINK("Rosa"),
    BLUE("Azul"),
    GREEN("Verde"),
    PURPLE("Morada")
}

data class NoteCheckItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val done: Boolean = false
)

data class NoteAttachment(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val mimeType: String = "application/octet-stream",
    val localPath: String,
    val sizeBytes: Long = 0L
)

data class Note(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val content: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val color: NoteColor = NoteColor.DEFAULT,
    val pinned: Boolean = false,
    val isChecklist: Boolean = false,
    val checklist: List<NoteCheckItem> = emptyList(),
    val tags: List<String> = emptyList(),
    val attachments: List<NoteAttachment> = emptyList(),
    val passwordHash: String? = null,
    val passwordSalt: String? = null
) {
    val isProtected: Boolean
        get() = !passwordHash.isNullOrBlank() && !passwordSalt.isNullOrBlank()

    val checklistDone: Int get() = checklist.count { it.done }
}
