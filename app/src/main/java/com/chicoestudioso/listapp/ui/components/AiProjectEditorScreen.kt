package com.chicoestudioso.listapp.ui.components

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.chicoestudioso.listapp.audio.AudioRecorder
import com.chicoestudioso.listapp.data.AiProject
import com.chicoestudioso.listapp.data.AiProjectMarkdown
import com.chicoestudioso.listapp.data.AiProjectStatus
import com.chicoestudioso.listapp.data.AiStep
import com.chicoestudioso.listapp.data.AiStructureTemplate
import com.chicoestudioso.listapp.data.AiTranscript
import com.chicoestudioso.listapp.data.NoteAttachment
import com.chicoestudioso.listapp.data.NoteFileStore
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.ui.theme.onColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiProjectEditorScreen(
    project: AiProject?,
    templates: List<AiStructureTemplate>,
    onBack: () -> Unit,
    onSave: (AiProject) -> Unit,
    onDelete: (AiProject) -> Unit,
    onDuplicate: (AiProject) -> Unit
) {
    val context = LocalContext.current
    val comic = LocalComicColors.current
    val scope = rememberCoroutineScope()
    val dateFormat = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }
    val audioRecorder = remember { AudioRecorder(context) }

    var title by remember(project?.id) { mutableStateOf(project?.title ?: "") }
    var description by remember(project?.id) { mutableStateOf(project?.description ?: "") }
    var prompt by remember(project?.id) { mutableStateOf(project?.prompt ?: "") }
    var status by remember(project?.id) { mutableStateOf(project?.status ?: AiProjectStatus.IDEA) }
    var steps by remember(project?.id) { mutableStateOf(project?.steps ?: emptyList()) }
    var stepInput by remember(project?.id) { mutableStateOf("") }
    var ideas by remember(project?.id) { mutableStateOf(project?.ideas ?: emptyList()) }
    var ideaInput by remember(project?.id) { mutableStateOf("") }
    var tags by remember(project?.id) { mutableStateOf(project?.tags ?: emptyList()) }
    var tagInput by remember(project?.id) { mutableStateOf("") }
    var structureTemplateIds by remember(project?.id) {
        mutableStateOf(project?.structureTemplateIds ?: emptyList())
    }
    var files by remember(project?.id) { mutableStateOf(project?.files ?: emptyList()) }
    var transcripts by remember(project?.id) { mutableStateOf(project?.transcripts ?: emptyList()) }
    var newAttachmentPaths by remember(project?.id) { mutableStateOf(emptySet<String>()) }
    var removedFiles by remember(project?.id) { mutableStateOf(emptyList<NoteAttachment>()) }

    var showTitleError by remember(project?.id) { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var showMarkdownPreview by remember { mutableStateOf(false) }
    var markdownPreview by remember { mutableStateOf("") }
    var pendingExportMarkdown by remember { mutableStateOf("") }
    var editingTranscript by remember { mutableStateOf<AiTranscript?>(null) }
    var transcriptEditText by remember { mutableStateOf("") }
    var transcriptInput by remember(project?.id) { mutableStateOf("") }

    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var hasRecordPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    DisposableEffect(Unit) {
        onDispose { audioRecorder.cancel() }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSeconds = 0
            while (isRecording) {
                delay(1000)
                recordingSeconds += 1
            }
        }
    }

    fun buildProject(): AiProject {
        val finalSteps = if (stepInput.isNotBlank()) {
            steps + AiStep(title = stepInput.trim())
        } else {
            steps
        }
        val finalIdeas = if (ideaInput.isNotBlank()) ideas + ideaInput.trim() else ideas
        val finalTags = if (tagInput.isNotBlank()) {
            (tags + tagInput.trim().removePrefix("#")).distinct()
        } else {
            tags
        }
        val now = System.currentTimeMillis()
        return AiProject(
            id = project?.id ?: UUID.randomUUID().toString(),
            title = title.trim(),
            description = description.trim(),
            prompt = prompt.trim(),
            status = status,
            steps = finalSteps,
            ideas = finalIdeas,
            files = files,
            transcripts = transcripts,
            tags = finalTags,
            structureTemplateIds = structureTemplateIds,
            createdAt = project?.createdAt ?: now,
            updatedAt = now
        )
    }

    fun toggleTemplate(templateId: String) {
        structureTemplateIds = if (templateId in structureTemplateIds) {
            structureTemplateIds - templateId
        } else {
            structureTemplateIds + templateId
        }
    }

    fun removeAttachment(attachment: NoteAttachment) {
        if (attachment.localPath in newAttachmentPaths) {
            NoteFileStore.deleteAttachment(attachment)
            newAttachmentPaths = newAttachmentPaths - attachment.localPath
        } else {
            removedFiles = removedFiles + attachment
        }
        files = files.filterNot { it.id == attachment.id }
    }

    fun removeTranscript(transcript: AiTranscript) {
        transcript.audio?.let { audio ->
            if (audio.localPath in newAttachmentPaths) {
                NoteFileStore.deleteAttachment(audio)
                newAttachmentPaths = newAttachmentPaths - audio.localPath
            } else {
                removedFiles = removedFiles + audio
            }
        }
        transcripts = transcripts.filterNot { it.id == transcript.id }
    }

    fun save(duplicate: Boolean = false) {
        if (title.isBlank()) {
            showTitleError = true
            return
        }
        val updated = buildProject()
        removedFiles.forEach { NoteFileStore.deleteAttachment(it) }
        removedFiles = emptyList()
        newAttachmentPaths = emptySet()
        if (duplicate) onDuplicate(updated) else onSave(updated)
    }

    fun discard() {
        newAttachmentPaths.forEach { NoteFileStore.delete(it) }
        onBack()
    }

    fun startRecording() {
        val file = audioRecorder.start()
        if (file == null) {
            Toast.makeText(context, "No se pudo iniciar la grabación", Toast.LENGTH_SHORT).show()
        } else {
            isRecording = true
            recordingSeconds = 0
        }
    }

    fun stopRecording() {
        val file = audioRecorder.stop()
        isRecording = false
        if (file != null) {
            val name = "Grabación " + SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date()) + ".m4a"
            val attachment = NoteFileStore.attachmentFromAudioFile(file, name)
            transcripts = transcripts + AiTranscript(audio = attachment)
            newAttachmentPaths = newAttachmentPaths + attachment.localPath
            Toast.makeText(context, "Audio grabado y añadido", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Grabación demasiado corta o no válida", Toast.LENGTH_SHORT).show()
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val imported = withContext(Dispatchers.IO) {
                    uris.mapNotNull { uri -> NoteFileStore.import(context, uri) }
                }
                files = files + imported
                newAttachmentPaths = newAttachmentPaths + imported.map { it.localPath }
                Toast.makeText(
                    context,
                    if (imported.isEmpty()) "No se pudieron añadir archivos" else "Añadidos ${imported.size} archivos",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val recordPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasRecordPermission = granted
        if (granted) {
            startRecording()
        } else {
            Toast.makeText(
                context,
                "Sin permiso de micrófono no se puede grabar audio",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val markdownExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    output.write(pendingExportMarkdown.toByteArray(Charsets.UTF_8))
                } ?: error("Sin salida")
            }.isSuccess
            Toast.makeText(
                context,
                if (ok) "Markdown exportado" else "No se pudo exportar",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun exportMarkdown() {
        if (title.isBlank()) {
            showTitleError = true
            return
        }
        val current = buildProject()
        pendingExportMarkdown = AiProjectMarkdown.build(
            current,
            templates.filter { it.id in structureTemplateIds }
        )
        markdownExportLauncher.launch(AiProjectMarkdown.fileName(current))
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            ComicTopAppBar(
                title = {
                    Text(
                        if (project == null) "Nuevo proyecto IA" else "Editar proyecto IA",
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
                    IconButton(onClick = { exportMarkdown() }) {
                        Icon(Icons.Default.Share, contentDescription = "Exportar Markdown del proyecto")
                    }
                    IconButton(onClick = { save() }) {
                        Icon(Icons.Default.Check, contentDescription = "Guardar proyecto IA")
                    }
                    if (project != null) {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Más opciones del proyecto")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Duplicar proyecto") },
                                leadingIcon = { Icon(Icons.Default.Check, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    save(duplicate = true)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Eliminar proyecto") },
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
                    showTitleError = false
                },
                label = { Text("Nombre del proyecto IA") },
                isError = showTitleError,
                supportingText = if (showTitleError) {
                    {
                        Text(
                            "Ponle un nombre al proyecto",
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
                            showTitleError = false
                        },
                        fieldDescription = "el nombre del proyecto"
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Descripción / objetivo del proyecto") },
                trailingIcon = {
                    DictationButton(
                        currentText = description,
                        onTextChange = { description = it },
                        fieldDescription = "la descripción del proyecto"
                    )
                },
                minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            Text("Estado", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AiProjectStatus.entries.forEach { option ->
                    FilterChip(
                        selected = status == option,
                        onClick = { status = option },
                        label = { Text(option.label) }
                    )
                }
            }

            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("Instrucciones para IA code / prompt") },
                placeholder = { Text("Contexto, stack, requisitos, cosas a tener en cuenta...") },
                trailingIcon = {
                    DictationButton(
                        currentText = prompt,
                        onTextChange = { prompt = it },
                        fieldDescription = "las instrucciones para la IA"
                    )
                },
                minLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            Text("Plantillas de estructura vinculadas", style = MaterialTheme.typography.titleMedium)
            Text(
                "Las plantillas marcadas se añadirán automáticamente al exportar el Markdown de este proyecto.",
                style = MaterialTheme.typography.bodySmall,
                color = comic.muted
            )
            if (templates.isEmpty()) {
                Text(
                    "No hay plantillas todavía. Créalas desde Proyectos IA → Plantillas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
            } else {
                templates.forEach { template ->
                    val selected = template.id in structureTemplateIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { toggleTemplate(template.id) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = selected,
                            onCheckedChange = { toggleTemplate(template.id) },
                            modifier = Modifier.semantics {
                                contentDescription = "Vincular plantilla ${template.title}"
                                stateDescription = if (selected) "Vinculada" else "No vinculada"
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = comic.green,
                                checkmarkColor = comic.onColor(comic.green),
                                uncheckedColor = comic.ink
                            )
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = template.title.ifBlank { "Plantilla sin título" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = comic.ink,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = template.content.replace('\n', ' ').take(90),
                                style = MaterialTheme.typography.bodySmall,
                                color = comic.muted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Text("Etiquetas", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = tagInput,
                    onValueChange = { tagInput = it },
                    label = { Text("Añadir etiqueta") },
                    trailingIcon = {
                        DictationButton(
                            currentText = tagInput,
                            onTextChange = { tagInput = it },
                            fieldDescription = "la nueva etiqueta"
                        )
                    },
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

            Text("Pasos", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = stepInput,
                    onValueChange = { stepInput = it },
                    label = { Text("Añadir paso") },
                    trailingIcon = {
                        DictationButton(
                            currentText = stepInput,
                            onTextChange = { stepInput = it },
                            fieldDescription = "el nuevo paso"
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                ComicButton(onClick = {
                    val text = stepInput.trim()
                    if (text.isNotEmpty()) {
                        steps = steps + AiStep(title = text)
                        stepInput = ""
                    }
                }) { Text("Añadir") }
            }
            if (steps.isEmpty()) {
                Text(
                    "Sin pasos todavía. Añade los que se te ocurran.",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
            }
            steps.forEach { step ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = step.done,
                        onCheckedChange = { checked ->
                            steps = steps.map { if (it.id == step.id) it.copy(done = checked) else it }
                        },
                        modifier = Modifier.semantics {
                            contentDescription = "Paso ${step.title}"
                            stateDescription = if (step.done) "Hecho" else "Pendiente"
                        },
                        colors = CheckboxDefaults.colors(
                            checkedColor = comic.green,
                            checkmarkColor = comic.onColor(comic.green),
                            uncheckedColor = comic.ink
                        )
                    )
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = comic.ink,
                        fontWeight = if (step.done) FontWeight.Normal else FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { steps = steps.filterNot { it.id == step.id } },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Quitar paso ${step.title}",
                            tint = comic.danger
                        )
                    }
                }
            }

            Text("Ideas y mejoras", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = ideaInput,
                    onValueChange = { ideaInput = it },
                    label = { Text("Añadir idea") },
                    trailingIcon = {
                        DictationButton(
                            currentText = ideaInput,
                            onTextChange = { ideaInput = it },
                            fieldDescription = "la nueva idea"
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                ComicButton(onClick = {
                    val text = ideaInput.trim()
                    if (text.isNotEmpty()) {
                        ideas = ideas + text
                        ideaInput = ""
                    }
                }) { Text("Añadir") }
            }
            if (ideas.isEmpty()) {
                Text(
                    "Sin ideas todavía. Apunta aquí cualquier mejora futura.",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
            }
            ideas.forEach { idea ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "💡 $idea",
                        style = MaterialTheme.typography.bodyMedium,
                        color = comic.ink,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        steps = steps + AiStep(title = idea)
                        ideas = ideas - idea
                    }) {
                        Text("→ Paso")
                    }
                    IconButton(
                        onClick = { ideas = ideas - idea },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Quitar idea $idea",
                            tint = comic.danger
                        )
                    }
                }
            }

            Text("Archivos del proyecto", style = MaterialTheme.typography.titleMedium)
            ComicOutlinedButton(
                onClick = { filePicker.launch(arrayOf("*/*")) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("📎 Añadir archivos")
            }
            if (files.isEmpty()) {
                Text(
                    "Sin archivos adjuntos",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
            } else {
                files.forEach { attachment ->
                    AttachmentRow(
                        attachment = attachment,
                        onRemove = { removeAttachment(attachment) }
                    )
                }
            }

            Text("Voz y transcripción", style = MaterialTheme.typography.titleMedium)
            Text(
                "Pulsa el micrófono de cualquier campo para dictar directamente sobre él. Aquí puedes añadir una transcripción suelta o grabar una nota de audio reproducible.",
                style = MaterialTheme.typography.bodySmall,
                color = comic.muted
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = transcriptInput,
                    onValueChange = { transcriptInput = it },
                    label = { Text("Texto dictado o pegado") },
                    trailingIcon = {
                        DictationButton(
                            currentText = transcriptInput,
                            onTextChange = { transcriptInput = it },
                            fieldDescription = "la nueva transcripción"
                        )
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                ComicButton(onClick = {
                    val text = transcriptInput.trim()
                    if (text.isNotEmpty()) {
                        transcripts = transcripts + AiTranscript(text = text)
                        transcriptInput = ""
                        Toast.makeText(context, "Transcripción añadida", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Añadir") }
            }
            ComicOutlinedButton(
                onClick = {
                    if (isRecording) {
                        stopRecording()
                    } else if (hasRecordPermission) {
                        startRecording()
                    } else {
                        recordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isRecording) {
                    val minutes = recordingSeconds / 60
                    val seconds = recordingSeconds % 60
                    Text("⏹ Detener grabación (%d:%02d)".format(minutes, seconds))
                } else {
                    Text("⏺️ Grabar audio")
                }
            }
            if (transcripts.isNotEmpty()) {
                transcripts.forEach { transcript ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        if (transcript.text.isNotBlank()) {
                            LinkifiedText(
                                text = transcript.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = comic.ink
                            )
                        }
                        transcript.audio?.let { audio ->
                            AttachmentRow(
                                attachment = audio,
                                onRemove = { removeTranscript(transcript) }
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = dateFormat.format(Date(transcript.createdAt)),
                                style = MaterialTheme.typography.labelSmall,
                                color = comic.muted,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    editingTranscript = transcript
                                    transcriptEditText = transcript.text
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = "Editar texto de la transcripción",
                                    tint = comic.blue
                                )
                            }
                            IconButton(
                                onClick = { removeTranscript(transcript) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Quitar transcripción",
                                    tint = comic.danger
                                )
                            }
                        }
                    }
                }
            }

            ComicOutlinedButton(
                onClick = {
                    val current = buildProject()
                    markdownPreview = AiProjectMarkdown.build(
                        current,
                        templates.filter { it.id in structureTemplateIds }
                    )
                    showMarkdownPreview = true
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("📄 Vista previa y exportar Markdown")
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showMarkdownPreview) {
        ComicAlertDialog(
            onDismissRequest = { showMarkdownPreview = false },
            title = { Text("Markdown del proyecto") },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    SelectionContainer {
                        LinkifiedText(
                            text = markdownPreview,
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalComicColors.current.ink
                        )
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("Proyecto IA", markdownPreview))
                        Toast.makeText(context, "Markdown copiado", Toast.LENGTH_SHORT).show()
                    }) { Text("Copiar") }
                    ComicButton(onClick = {
                        val current = buildProject()
                        pendingExportMarkdown = markdownPreview
                        showMarkdownPreview = false
                        markdownExportLauncher.launch(AiProjectMarkdown.fileName(current))
                    }) { Text("Guardar .md") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showMarkdownPreview = false }) { Text("Cerrar") }
            }
        )
    }

    editingTranscript?.let { transcript ->
        ComicAlertDialog(
            onDismissRequest = { editingTranscript = null },
            title = { Text("Transcripción") },
            text = {
                OutlinedTextField(
                    value = transcriptEditText,
                    onValueChange = { transcriptEditText = it },
                    label = { Text("Texto transcrito") },
                    trailingIcon = {
                        DictationButton(
                            currentText = transcriptEditText,
                            onTextChange = { transcriptEditText = it },
                            fieldDescription = "el texto transcrito"
                        )
                    },
                    minLines = 4,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                ComicButton(onClick = {
                    transcripts = transcripts.map {
                        if (it.id == transcript.id) it.copy(text = transcriptEditText.trim()) else it
                    }
                    editingTranscript = null
                }) { Text("Guardar texto") }
            },
            dismissButton = {
                TextButton(onClick = { editingTranscript = null }) { Text("Cancelar") }
            }
        )
    }

    if (showDeleteConfirm && project != null) {
        ComicAlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("¿Eliminar proyecto IA?") },
            text = { Text("“${project.title}” y sus archivos se eliminarán para siempre.") },
            confirmButton = {
                ComicButton(onClick = {
                    newAttachmentPaths.forEach { NoteFileStore.delete(it) }
                    newAttachmentPaths = emptySet()
                    showDeleteConfirm = false
                    onDelete(project)
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancelar") }
            }
        )
    }
}
