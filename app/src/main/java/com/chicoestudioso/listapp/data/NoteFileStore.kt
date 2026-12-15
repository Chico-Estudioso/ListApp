package com.chicoestudioso.listapp.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.util.UUID

/** Gestiona la copia local de adjuntos (notas y proyectos IA) y su apertura. */
object NoteFileStore {

    private const val DIR_NAME = "note_attachments"

    fun attachmentsDir(context: Context): File =
        File(context.filesDir, DIR_NAME).apply { mkdirs() }

    fun import(context: Context, uri: Uri): NoteAttachment? {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        val displayName = queryDisplayName(context, uri) ?: "archivo_${System.currentTimeMillis()}"
        val safeName = sanitize(displayName)
        val destination = File(attachmentsDir(context), "${UUID.randomUUID()}_$safeName")
        val copied = runCatching {
            resolver.openInputStream(uri)?.use { input ->
                destination.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
        }.isSuccess
        if (!copied) {
            runCatching { destination.delete() }
            return null
        }
        return NoteAttachment(
            id = UUID.randomUUID().toString(),
            name = displayName,
            mimeType = mime,
            localPath = destination.absolutePath,
            sizeBytes = destination.length()
        )
    }

    fun createAudioFile(context: Context): File {
        val dir = attachmentsDir(context)
        return File(dir, "${UUID.randomUUID()}_audio_${System.currentTimeMillis()}.m4a")
    }

    fun attachmentFromAudioFile(file: File, name: String): NoteAttachment =
        NoteAttachment(
            id = UUID.randomUUID().toString(),
            name = name,
            mimeType = "audio/mp4",
            localPath = file.absolutePath,
            sizeBytes = file.length()
        )

    fun duplicate(context: Context, attachment: NoteAttachment): NoteAttachment? {
        val source = File(attachment.localPath)
        if (!source.exists()) return null
        val safeName = sanitize(attachment.name)
        val destination = File(attachmentsDir(context), "${UUID.randomUUID()}_$safeName")
        val copied = runCatching {
            source.inputStream().use { input ->
                destination.outputStream().use { output -> input.copyTo(output) }
            }
        }.isSuccess
        if (!copied) {
            runCatching { destination.delete() }
            return null
        }
        return attachment.copy(
            id = UUID.randomUUID().toString(),
            localPath = destination.absolutePath,
            sizeBytes = destination.length()
        )
    }

    fun delete(path: String) {
        runCatching { File(path).delete() }
    }

    fun deleteAttachment(attachment: NoteAttachment) = delete(attachment.localPath)

    fun formatSize(bytes: Long): String = when {
        bytes <= 0 -> ""
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format("%.1f KB", bytes / 1024.0)
        else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    }

    /** Miniatura para imágenes locales; null si no es imagen o falla. */
    fun imageThumbnail(attachment: NoteAttachment, maxSize: Int = 220): android.graphics.Bitmap? {
        if (!attachment.mimeType.startsWith("image/")) return null
        val file = File(attachment.localPath)
        if (!file.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > maxSize || bounds.outHeight / sample > maxSize) {
                sample *= 2
            }
            BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            )
        }.getOrNull()
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
    }

    private fun sanitize(name: String): String {
        val cleaned = name.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80)
        return cleaned.ifBlank { "archivo" }
    }
}
