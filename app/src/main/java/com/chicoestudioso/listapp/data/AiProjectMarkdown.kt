package com.chicoestudioso.listapp.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * "Script" de conversión a Markdown: genera un documento legible con todo el
 * contexto del proyecto listo para pegar en un asistente de código IA.
 */
object AiProjectMarkdown {

    fun build(
        project: AiProject,
        templates: List<AiStructureTemplate> = emptyList()
    ): String = buildString {
        val dateFormat = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault())
        appendLine("# ${project.title.ifBlank { "Proyecto IA" }}")
        appendLine()
        appendLine("- **Estado:** ${project.status.label}")
        appendLine("- **Creado:** ${dateFormat.format(Date(project.createdAt))}")
        appendLine("- **Actualizado:** ${dateFormat.format(Date(project.updatedAt))}")
        if (project.tags.isNotEmpty()) {
            appendLine("- **Etiquetas:** ${project.tags.joinToString(" ") { "#$it" }}")
        }
        if (project.steps.isNotEmpty()) {
            appendLine("- **Progreso:** ${project.stepsDone}/${project.steps.size} pasos")
        }
        appendLine()

        if (project.description.isNotBlank()) {
            appendLine("## Descripción")
            appendLine()
            appendLine(project.description.trim())
            appendLine()
        }

        if (project.prompt.isNotBlank()) {
            appendLine("## Instrucciones para IA / Prompt")
            appendLine()
            appendLine(project.prompt.trim())
            appendLine()
        }

        appendLine("## Pasos")
        appendLine()
        if (project.steps.isEmpty()) {
            appendLine("_Sin pasos todavía._")
        } else {
            project.steps.forEach { step ->
                appendLine("- [${if (step.done) "x" else " "}] ${step.title}")
            }
        }
        appendLine()

        appendLine("## Ideas y mejoras")
        appendLine()
        if (project.ideas.isEmpty()) {
            appendLine("_Sin ideas todavía._")
        } else {
            project.ideas.forEach { idea -> appendLine("- $idea") }
        }
        appendLine()

        appendLine("## Archivos")
        appendLine()
        if (project.files.isEmpty()) {
            appendLine("_Sin archivos adjuntos._")
        } else {
            project.files.forEach { file ->
                val size = NoteFileStore.formatSize(file.sizeBytes)
                appendLine("- `${file.name}`${if (size.isNotBlank()) " ($size)" else ""} · ${file.mimeType}")
            }
        }
        appendLine()

        appendLine("## Transcripciones y notas de voz")
        appendLine()
        if (project.transcripts.isEmpty()) {
            appendLine("_Sin transcripciones todavía._")
        } else {
            project.transcripts.forEach { transcript ->
                appendLine("### ${dateFormat.format(Date(transcript.createdAt))}")
                appendLine()
                if (transcript.text.isNotBlank()) {
                    appendLine(transcript.text.trim())
                    appendLine()
                }
                transcript.audio?.let { audio ->
                    appendLine("_Audio adjunto: `${audio.name}`_")
                    appendLine()
                }
            }
        }
        appendLine()

        if (templates.isNotEmpty()) {
            appendLine("## Plantillas de estructura vinculadas")
            appendLine()
            templates.forEach { template ->
                appendLine("### ${template.title.ifBlank { "Plantilla de estructura" }}")
                appendLine()
                appendLine(template.content.trim())
                appendLine()
            }
        }
    }

    fun fileName(project: AiProject): String {
        val base = project.title.ifBlank { "proyecto-ia" }
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .take(48)
            .ifBlank { "proyecto-ia" }
        return "$base.md"
    }
}
