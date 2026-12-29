package com.chicoestudioso.listapp.data

import java.util.UUID

enum class AiProjectStatus(val label: String) {
    IDEA("Idea"),
    PLANNING("Planificando"),
    IN_PROGRESS("En curso"),
    PAUSED("En pausa"),
    DONE("Completado")
}

data class AiStep(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val done: Boolean = false
)

data class AiTranscript(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val audio: NoteAttachment? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class AiProject(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val description: String = "",
    val prompt: String = "",
    val status: AiProjectStatus = AiProjectStatus.IDEA,
    val steps: List<AiStep> = emptyList(),
    val ideas: List<String> = emptyList(),
    val files: List<NoteAttachment> = emptyList(),
    val transcripts: List<AiTranscript> = emptyList(),
    val tags: List<String> = emptyList(),
    val structureTemplateIds: List<String> = emptyList(),
    val reminderAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val stepsDone: Int get() = steps.count { it.done }
    val progress: Float get() = if (steps.isEmpty()) 0f else stepsDone.toFloat() / steps.size
}
