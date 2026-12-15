package com.chicoestudioso.listapp.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaPlayer
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.chicoestudioso.listapp.data.NoteAttachment
import com.chicoestudioso.listapp.data.NoteFileStore
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import java.io.File

/** Abre un adjunto local con la app del sistema adecuada. */
fun openAttachment(context: Context, attachment: NoteAttachment): Boolean {
    val file = File(attachment.localPath)
    if (!file.exists()) return false
    return runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, attachment.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Abrir ${attachment.name}"))
    }.isSuccess
}

@Composable
fun AttachmentRow(
    attachment: NoteAttachment,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val comic = LocalComicColors.current
    val exists = remember(attachment.localPath) { File(attachment.localPath).exists() }
    val thumbnail = remember(attachment.localPath, attachment.mimeType) {
        NoteFileStore.imageThumbnail(attachment)
    }
    val isAudio = attachment.mimeType.startsWith("audio/")
    var playing by remember(attachment.localPath) { mutableStateOf(false) }
    var player by remember(attachment.localPath) { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(attachment.localPath) {
        onDispose {
            runCatching { player?.release() }
            player = null
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (thumbnail != null) {
            Image(
                bitmap = thumbnail.asImageBitmap(),
                contentDescription = "Vista previa de ${attachment.name}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
        } else {
            Text(
                text = if (isAudio) "🎙️" else "📎",
                fontSize = 24.sp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = attachment.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = comic.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val details = buildList {
                val size = NoteFileStore.formatSize(attachment.sizeBytes)
                if (size.isNotBlank()) add(size)
                if (!exists) add("Archivo no encontrado")
                if (isAudio) add("Audio")
            }.joinToString(" · ")
            if (details.isNotBlank()) {
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (exists) comic.muted else comic.danger
                )
            }
        }
        if (isAudio && exists) {
            IconButton(
                onClick = {
                    if (playing) {
                        runCatching { player?.stop() }
                        runCatching { player?.release() }
                        player = null
                        playing = false
                    } else {
                        runCatching {
                            val mp = MediaPlayer()
                            mp.setDataSource(attachment.localPath)
                            mp.prepare()
                            mp.setOnCompletionListener {
                                playing = false
                                runCatching { it.release() }
                                player = null
                            }
                            mp.start()
                            player = mp
                            playing = true
                        }.onFailure {
                            playing = false
                            player = null
                        }
                    }
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (playing) Icons.Default.Close else Icons.Default.PlayArrow,
                    contentDescription = if (playing) {
                        "Detener audio ${attachment.name}"
                    } else {
                        "Reproducir audio ${attachment.name}"
                    },
                    tint = comic.green
                )
            }
        } else if (exists && !isAudio) {
            IconButton(
                onClick = { openAttachment(context, attachment) },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Abrir ${attachment.name}",
                    tint = comic.blue
                )
            }
        }
        if (onRemove != null) {
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Quitar ${attachment.name}",
                    tint = comic.danger
                )
            }
        }
    }
}
