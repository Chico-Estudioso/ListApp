package com.chicoestudioso.listapp.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.data.Note
import com.chicoestudioso.listapp.data.NoteAttachment
import com.chicoestudioso.listapp.data.NoteCheckItem
import com.chicoestudioso.listapp.data.NoteColor
import com.chicoestudioso.listapp.data.NoteFileStore
import com.chicoestudioso.listapp.data.NoteSecurity
import com.chicoestudioso.listapp.data.TextToMarkdown
import com.chicoestudioso.listapp.ui.noteColorAccent
import com.chicoestudioso.listapp.ui.noteColorContainer
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.ui.theme.onColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import androidx.compose.ui.text.input.KeyboardCapitalization

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    note: Note?,
    onBack: () -> Unit,
    onSave: (Note) -> Unit,
    onDelete: (Note) -> Unit,
    onDuplicate: (Note) -> Unit
) {
    val context = LocalContext.current
    val comic = LocalComicColors.current
    val scope = rememberCoroutineScope()

    var title by remember(note?.id) { mutableStateOf(note?.title ?: "") }
    var content by remember(note?.id) { mutableStateOf(note?.content ?: "") }
    var color by remember(note?.id) { mutableStateOf(note?.color ?: NoteColor.DEFAULT) }
    var pinned by remember(note?.id) { mutableStateOf(note?.pinned ?: false) }
    var isChecklist by remember(note?.id) { mutableStateOf(note?.isChecklist ?: false) }
    var checklist by remember(note?.id) { mutableStateOf(note?.checklist ?: emptyList()) }
    var checklistInput by remember(note?.id) { mutableStateOf("") }
    var tags by remember(note?.id) { mutableStateOf(note?.tags ?: emptyList()) }
    var tagInput by remember(note?.id) { mutableStateOf("") }
    var attachments by remember(note?.id) { mutableStateOf(note?.attachments ?: emptyList()) }
    var newAttachmentPaths by remember(note?.id) { mutableStateOf(emptySet<String>()) }
    var removedAttachments by remember(note?.id) { mutableStateOf(emptyList<NoteAttachment>()) }
    var passwordHash by remember(note?.id) { mutableStateOf(note?.passwordHash) }
    var passwordSalt by remember(note?.id) { mutableStateOf(note?.passwordSalt) }
    var showEmptyError by remember(note?.id) { mutableStateOf(false) }
    var showPasswordSetup by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    val attachmentPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val imported = withContext(Dispatchers.IO) {
                    uris.mapNotNull { uri -> NoteFileStore.import(context, uri) }
                }
                attachments = attachments + imported
                newAttachmentPaths = newAttachmentPaths + imported.map { it.localPath }
                Toast.makeText(
                    context,
                    if (imported.isEmpty()) "No se pudieron añadir archivos" else "Añadidos ${imported.size} archivos",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun removeAttachment(attachment: NoteAttachment) {
        if (attachment.localPath in newAttachmentPaths) {
            NoteFileStore.deleteAttachment(attachment)
            newAttachmentPaths = newAttachmentPaths - attachment.localPath
        } else {
            removedAttachments = removedAttachments + attachment
        }
        attachments = attachments.filterNot { it.id == attachment.id }
    }

    fun save(duplicate: Boolean = false) {
        val finalChecklist = if (isChecklist && checklistInput.isNotBlank()) {
            checklist + NoteCheckItem(text = checklistInput.trim())
        } else {
            checklist
        }
        val finalTags = if (tagInput.isNotBlank()) {
            (tags + tagInput.trim().removePrefix("#")).distinct()
        } else {
            tags
        }
        val finalContent = content.trim()
        if (title.isBlank() && finalContent.isBlank() && finalChecklist.isEmpty() && attachments.isEmpty()) {
            showEmptyError = true
            return
        }
        val now = System.currentTimeMillis()
        val updated = Note(
            id = note?.id ?: UUID.randomUUID().toString(),
            title = title.trim(),
            content = finalContent,
            createdAt = note?.createdAt ?: now,
            updatedAt = now,
            color = color,
            pinned = pinned,
            isChecklist = isChecklist,
            checklist = finalChecklist,
            tags = finalTags,
            attachments = attachments,
            passwordHash = passwordHash,
            passwordSalt = passwordSalt
        )
        removedAttachments.forEach { NoteFileStore.deleteAttachment(it) }
        removedAttachments = emptyList()
        newAttachmentPaths = emptySet()
        if (duplicate) onDuplicate(updated) else onSave(updated)
    }

    fun discard() {
        newAttachmentPaths.forEach { NoteFileStore.delete(it) }
        onBack()
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            ComicTopAppBar(
                title = {
                    Text(
                        if (note == null) "Nueva nota" else "Editar nota",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { discard() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver sin guardar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = comic.yellow,
                    titleContentColor = comic.onColor(comic.yellow),
                    navigationIconContentColor = comic.onColor(comic.yellow),
                    actionIconContentColor = comic.onColor(comic.yellow)
                ),
                actions = {
                    if (!isChecklist) {
                        TextButton(
                            onClick = {
                                content = TextToMarkdown.convert(content)
                                Toast.makeText(context, "Texto convertido a Markdown", Toast.LENGTH_SHORT).show()
                            },
                            enabled = content.isNotBlank(),
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = comic.onColor(comic.yellow),
                                disabledContentColor = comic.onColor(comic.yellow).copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .semantics { contentDescription = "Convertir texto a Markdown" }
                        ) {
                            Text("MD")
                        }
                    }
                    IconButton(onClick = { save() }) {
                        Icon(Icons.Default.Check, contentDescription = "Guardar nota")
                    }
                    if (note != null) {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Más opciones de la nota")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Duplicar nota") },
                                leadingIcon = { Icon(Icons.Default.Check, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    save(duplicate = true)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Eliminar nota") },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    showDeleteConfirm = true
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    showEmptyError = false
                },
                label = { Text("Título") },
                isError = showEmptyError,
                supportingText = if (showEmptyError) {
                    {
                        Text(
                            "Añade un título o algo de contenido",
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }
                } else {
                    null
                },
                trailingIcon = {
                    DictationButton(
                        currentText = title,
                        onTextChange = {
                            title = it
                            showEmptyError = false
                        },
                        fieldDescription = "el título de la nota"
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Lista de tareas", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Convierte la nota en un checklist",
                        style = MaterialTheme.typography.bodySmall,
                        color = comic.muted
                    )
                }
                Switch(
                    checked = isChecklist,
                    onCheckedChange = { isChecklist = it },
                    modifier = Modifier.semantics { contentDescription = "Lista de tareas" }
                )
            }

            if (isChecklist) {
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Descripción (opcional)") },
                    trailingIcon = {
                        DictationButton(
                            currentText = content,
                            onTextChange = { content = it },
                            fieldDescription = "la descripción de la nota"
                        )
                    },
                    minLines = 2,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = checklistInput,
                        onValueChange = { checklistInput = it },
                        label = { Text("Añadir tarea") },
                        trailingIcon = {
                            DictationButton(
                                currentText = checklistInput,
                                onTextChange = { checklistInput = it },
                                fieldDescription = "la nueva tarea"
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    ComicButton(onClick = {
                        val text = checklistInput.trim()
                        if (text.isNotEmpty()) {
                            checklist = checklist + NoteCheckItem(text = text)
                            checklistInput = ""
                        }
                    }) { Text("Añadir") }
                }
                checklist.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = item.done,
                            onCheckedChange = { checked ->
                                checklist = checklist.map {
                                    if (it.id == item.id) it.copy(done = checked) else it
                                }
                            },
                            modifier = Modifier.semantics {
                                contentDescription = "Tarea ${item.text}"
                                stateDescription = if (item.done) "Hecha" else "Pendiente"
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = comic.green,
                                checkmarkColor = comic.onColor(comic.green),
                                uncheckedColor = comic.ink
                            )
                        )
                        Text(
                            text = item.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = comic.ink,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { checklist = checklist.filterNot { it.id == item.id } },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Quitar tarea ${item.text}",
                                tint = comic.danger
                            )
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Escribe tu nota...") },
                    trailingIcon = {
                        DictationButton(
                            currentText = content,
                            onTextChange = { content = it },
                            fieldDescription = "el contenido de la nota"
                        )
                    },
                    minLines = 8,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Text("Color", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NoteColor.entries.forEach { option ->
                    FilterChip(
                        selected = color == option,
                        onClick = { color = option },
                        label = { Text(option.label) },
                        leadingIcon = {
                            Box(
                                Modifier
                                    .size(12.dp)
                                    .background(noteColorAccent(option), CircleShape)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = noteColorContainer(option)
                        )
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Fijar arriba",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = pinned,
                    onCheckedChange = { pinned = it },
                    modifier = Modifier.semantics { contentDescription = "Fijar nota arriba" }
                )
            }

            Text("Etiquetas", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = tagInput,
                    onValueChange = { tagInput = it },
                    label = { Text("Añadir etiqueta") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                ComicButton(onClick = {
                    val tag = tagInput.trim().removePrefix("#")
                    if (tag.isNotEmpty() && !tags.contains(tag)) {
                        tags = tags + tag
                        tagInput = ""
                    }
                }) { Text("Añadir") }
            }
            if (tags.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tags.forEach { tag ->
                        FilterChip(
                            selected = false,
                            onClick = { tags = tags.filterNot { it == tag } },
                            label = { Text("#$tag ✕") }
                        )
                    }
                }
            }

            Text("Contraseña", style = MaterialTheme.typography.titleMedium)
            if (passwordHash != null) {
                Text(
                    "🔒 Nota protegida: se pedirá la contraseña para verla.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = comic.ink
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ComicOutlinedButton(onClick = { showPasswordSetup = true }) {
                        Text("Cambiar contraseña")
                    }
                    TextButton(onClick = {
                        passwordHash = null
                        passwordSalt = null
                    }) {
                        Text("Quitar contraseña")
                    }
                }
            } else {
                ComicOutlinedButton(onClick = { showPasswordSetup = true }) {
                    Text("🔒 Proteger con contraseña")
                }
            }

            Text("Archivos adjuntos", style = MaterialTheme.typography.titleMedium)
            ComicOutlinedButton(
                onClick = { attachmentPicker.launch(arrayOf("*/*")) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("📎 Añadir archivos")
            }
            if (attachments.isEmpty()) {
                Text(
                    "Sin archivos adjuntos",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
            } else {
                attachments.forEach { attachment ->
                    AttachmentRow(
                        attachment = attachment,
                        onRemove = { removeAttachment(attachment) }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showPasswordSetup) {
        PasswordSetupDialog(
            onDismiss = { showPasswordSetup = false },
            onConfirm = { password ->
                val salt = NoteSecurity.newSalt()
                passwordSalt = salt
                passwordHash = NoteSecurity.hash(password, salt)
                showPasswordSetup = false
            }
        )
    }

    if (showDeleteConfirm && note != null) {
        ComicAlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("¿Eliminar nota?") },
            text = { Text("“${note.title.ifBlank { "Sin título" }}” se eliminará para siempre.") },
            confirmButton = {
                ComicButton(onClick = {
                    newAttachmentPaths.forEach { NoteFileStore.delete(it) }
                    newAttachmentPaths = emptySet()
                    showDeleteConfirm = false
                    onDelete(note)
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun PasswordSetupDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    ComicAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Proteger nota") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Escribe una contraseña de al menos 4 caracteres. La nota quedará bloqueada al cerrarla.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        error = null
                    },
                    label = { Text("Contraseña") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmation,
                    onValueChange = {
                        confirmation = it
                        error = null
                    },
                    label = { Text("Repetir contraseña") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let { message ->
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
            }
        },
        confirmButton = {
            ComicButton(onClick = {
                when {
                    password.length < 4 -> error = "Usa al menos 4 caracteres"
                    password != confirmation -> error = "Las contraseñas no coinciden"
                    else -> onConfirm(password)
                }
            }) { Text("Proteger") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
