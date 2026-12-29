package com.chicoestudioso.listapp.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.data.Note
import com.chicoestudioso.listapp.data.NoteSecurity
import com.chicoestudioso.listapp.data.NoteViewModel
import com.chicoestudioso.listapp.ui.components.LinkifiedText
import com.chicoestudioso.listapp.ui.components.NoteEditorScreen
import com.chicoestudioso.listapp.ui.components.ThemeQuickButton
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.ui.theme.onColor
import com.chicoestudioso.listapp.ui.theme.comicShadow
import com.chicoestudioso.listapp.ui.components.ComicAlertDialog
import com.chicoestudioso.listapp.ui.components.ComicButton
import com.chicoestudioso.listapp.ui.components.ComicFloatingActionButton
import com.chicoestudioso.listapp.ui.components.ComicTopAppBar
import com.chicoestudioso.listapp.ui.components.QuickActionButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class NoteFilter(val label: String) {
    ALL("Todas"),
    PINNED("Fijadas"),
    PROTECTED("Protegidas"),
    FILES("Con archivos"),
    CHECKLIST("Listas")
}

enum class NoteSort(val label: String) {
    UPDATED("Recientes"),
    CREATED("Creación"),
    TITLE("Título")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(
    viewModel: NoteViewModel,
    onThemePicker: () -> Unit,
    onSettings: () -> Unit,
    onGlobalSearch: () -> Unit = {},
    onQuickAction: () -> Unit = {},
    openNoteId: String? = null,
    onOpenNoteHandled: () -> Unit = {}
) {
    val comic = LocalComicColors.current
    val context = LocalContext.current
    val notes by viewModel.notes.collectAsState()

    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(NoteFilter.ALL) }
    var sort by rememberSaveable { mutableStateOf(NoteSort.UPDATED) }
    var editorNote by remember { mutableStateOf<Note?>(null) }
    var editorVisible by remember { mutableStateOf(false) }
    var editorPassword by remember { mutableStateOf<String?>(null) }
    var unlockingNote by remember { mutableStateOf<Note?>(null) }
    var unlockedIds by remember { mutableStateOf(emptySet<String>()) }
    var unlockedNotes by remember { mutableStateOf<Map<String, Note>>(emptyMap()) }
    var unlockedPasswords by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val scope = rememberCoroutineScope()

    fun clearUnlocked(id: String) {
        unlockedIds = unlockedIds - id
        unlockedNotes = unlockedNotes - id
        unlockedPasswords = unlockedPasswords - id
    }

    fun openNote(note: Note) {
        if (note.isProtected && note.id !in unlockedIds) {
            unlockingNote = note
        } else {
            editorNote = unlockedNotes[note.id] ?: note
            editorPassword = unlockedPasswords[note.id]
            editorVisible = true
        }
    }

    fun closeEditor() {
        editorNote?.let { note ->
            if (note.isProtected) clearUnlocked(note.id)
        }
        editorPassword = null
        editorNote = null
        editorVisible = false
    }

    LaunchedEffect(openNoteId, notes) {
        if (openNoteId != null) {
            val target = notes.firstOrNull { it.id == openNoteId }
            onOpenNoteHandled()
            if (target != null) openNote(target)
        }
    }

    if (editorVisible) {
        NoteEditorScreen(
            note = editorNote,
            initialPassword = editorPassword,
            onBack = { closeEditor() },
            onSave = { saved, password ->
                viewModel.saveNote(saved, password)
                clearUnlocked(saved.id)
                editorPassword = null
                editorNote = null
                editorVisible = false
                Toast.makeText(context, "Nota guardada", Toast.LENGTH_SHORT).show()
            },
            onDuplicate = { copySource, password ->
                viewModel.saveNote(copySource, password)
                viewModel.duplicateNote(copySource, password)
                clearUnlocked(copySource.id)
                editorPassword = null
                editorNote = null
                editorVisible = false
                Toast.makeText(context, "Nota duplicada", Toast.LENGTH_SHORT).show()
            },
            onDelete = { target ->
                viewModel.deleteNote(target.id)
                clearUnlocked(target.id)
                editorPassword = null
                editorNote = null
                editorVisible = false
                Toast.makeText(context, "Nota movida a la papelera", Toast.LENGTH_SHORT).show()
            }
        )
        return
    }

    val displayNotes = notes.map { unlockedNotes[it.id] ?: it }
    val filtered = remember(displayNotes, query, filter, sort, unlockedIds) {
        val base = displayNotes.filter { note ->
            val locked = note.isProtected && note.id !in unlockedIds
            val matchesFilter = when (filter) {
                NoteFilter.ALL -> true
                NoteFilter.PINNED -> note.pinned
                NoteFilter.PROTECTED -> note.isProtected
                NoteFilter.FILES -> note.attachments.isNotEmpty()
                NoteFilter.CHECKLIST -> note.isChecklist
            }
            val matchesQuery = when {
                query.isBlank() -> true
                locked -> false
                else -> matchesNoteQuery(note, query)
            }
            matchesFilter && matchesQuery
        }
        when (sort) {
            NoteSort.UPDATED -> base.sortedWith(
                compareByDescending<Note> { it.pinned }.thenByDescending { it.updatedAt }
            )
            NoteSort.CREATED -> base.sortedWith(
                compareByDescending<Note> { it.pinned }.thenByDescending { it.createdAt }
            )
            NoteSort.TITLE -> base.sortedWith(
                compareByDescending<Note> { it.pinned }.thenBy { it.title.lowercase() }
            )
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            ComicTopAppBar(
                title = { Text("Mis notas", style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = comic.yellow,
                    titleContentColor = comic.onColor(comic.yellow),
                    actionIconContentColor = comic.onColor(comic.yellow)
                ),
                actions = {
                    QuickActionButton(onClick = onQuickAction)
                    IconButton(onClick = onGlobalSearch) {
                        Icon(Icons.Default.Search, contentDescription = "Búsqueda global")
                    }
                    ThemeQuickButton(onClick = onThemePicker)
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Ajustes")
                    }
                }
            )
        },
        floatingActionButton = {
            ComicFloatingActionButton(
                onClick = {
                    editorNote = null
                    editorVisible = true
                },
                containerColor = comic.pink,
                contentColor = comic.onColor(comic.pink)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Añadir nota")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Buscar notas") },
                placeholder = { Text("Título, texto, etiqueta...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Limpiar búsqueda de notas")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NoteFilter.entries.forEach { option ->
                    FilterChip(
                        selected = filter == option,
                        onClick = { filter = option },
                        label = { Text(option.label) }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Orden:",
                    style = MaterialTheme.typography.labelSmall,
                    color = comic.muted
                )
                NoteSort.entries.forEach { option ->
                    FilterChip(
                        selected = sort == option,
                        onClick = { sort = option },
                        label = { Text(option.label) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                NotesEmptyState(
                    hasQueryOrFilter = query.isNotBlank() || filter != NoteFilter.ALL
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { note ->
                        val locked = note.isProtected && note.id !in unlockedIds
                        NoteCard(
                            note = note,
                            locked = locked,
                            onClick = { openNote(note) }
                        )
                    }
                }
            }
        }
    }

    unlockingNote?.let { note ->
        UnlockNoteDialog(
            note = note,
            onDismiss = { unlockingNote = null },
            onSuccess = { password ->
                scope.launch {
                    val unlocked = withContext(Dispatchers.Default) {
                        viewModel.unlockNote(note.id, password)
                    }
                    if (unlocked != null) {
                        unlockedIds = unlockedIds + note.id
                        unlockedNotes = unlockedNotes + (note.id to unlocked)
                        unlockedPasswords = unlockedPasswords + (note.id to password)
                        unlockingNote = null
                        editorNote = unlocked
                        editorPassword = password
                        editorVisible = true
                    } else {
                        Toast.makeText(
                            context,
                            "No se pudo descifrar la nota",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        )
    }
}

@Composable
private fun NoteCard(
    note: Note,
    locked: Boolean,
    onClick: () -> Unit
) {
    val comic = LocalComicColors.current
    val dateFormat = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }
    val summary = remember(note, locked) {
        buildString {
            if (locked) {
                append("Nota protegida. Toca para introducir la contraseña.")
            } else {
                append(note.title.ifBlank { "Sin título" })
                if (note.pinned) append(". Fijada")
                if (note.isChecklist) {
                    append(". Lista con ${note.checklistDone} de ${note.checklist.size} tareas hechas")
                } else if (note.content.isNotBlank()) {
                    append(". ${note.content.take(120)}")
                }
                if (note.attachments.isNotEmpty()) {
                    append(". ${note.attachments.size} archivos adjuntos")
                }
                if (note.isProtected) append(". Protegida con contraseña")
            }
        }
    }

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = summary
                stateDescription = if (locked) "Bloqueada" else "Desbloqueada"
            }
            .comicShadow(comic.ink, RoundedCornerShape(20.dp), 4.dp, 4.dp),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(2.5.dp, comic.ink),
        colors = CardDefaults.cardColors(containerColor = noteColorContainer(note.color)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (locked) "🔒 Nota protegida" else note.title.ifBlank { "Sin título" },
                    style = MaterialTheme.typography.titleMedium,
                    color = comic.ink,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (note.pinned && !locked) {
                    Text("📌", style = MaterialTheme.typography.bodyLarge)
                }
            }

            Spacer(Modifier.height(4.dp))

            val preview = when {
                locked -> "Toca para introducir la contraseña"
                note.isChecklist -> buildString {
                    append("☑ ${note.checklistDone}/${note.checklist.size} tareas")
                    val pending = note.checklist.firstOrNull { !it.done } ?: note.checklist.firstOrNull()
                    if (pending != null) append(" · ${pending.text}")
                }
                note.content.isNotBlank() -> note.content.replace('\n', ' ').take(160)
                else -> "Sin contenido"
            }
            LinkifiedText(
                text = preview,
                style = MaterialTheme.typography.bodyMedium,
                color = if (locked) comic.muted else comic.ink.copy(alpha = 0.82f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (!locked && note.tags.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = note.tags.joinToString(" ") { "#$it" },
                    style = MaterialTheme.typography.labelSmall,
                    color = comic.ink.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(8.dp))
            val meta = buildList {
                add("🕒 " + dateFormat.format(Date(note.updatedAt)))
                if (note.attachments.isNotEmpty()) add("📎 ${note.attachments.size}")
                if (note.isChecklist) add("☑ ${note.checklist.size}")
                if (note.isProtected) add("🔒 Protegida")
            }.joinToString(" · ")
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = comic.muted
            )
        }
    }
}

@Composable
private fun UnlockNoteDialog(
    note: Note,
    onSuccess: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    ComicAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nota protegida") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Introduce la contraseña para ver esta nota.")
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        error = false
                    },
                    label = { Text("Contraseña") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    isError = error,
                    supportingText = if (error) {
                        {
                            Text(
                                "Contraseña incorrecta",
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                            )
                        }
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            ComicButton(onClick = {
                if (NoteSecurity.verify(password, note.passwordSalt, note.passwordHash)) {
                    val entered = password
                    onSuccess(entered)
                } else {
                    error = true
                    password = ""
                }
            }) { Text("Desbloquear") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun NotesEmptyState(hasQueryOrFilter: Boolean) {
    val comic = LocalComicColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (hasQueryOrFilter) "🔍" else "📝",
            style = MaterialTheme.typography.displaySmall
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (hasQueryOrFilter) "Sin resultados" else "Tu bloc de notas está vacío",
            style = MaterialTheme.typography.headlineMedium,
            color = comic.ink
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (hasQueryOrFilter) {
                "Prueba con otra búsqueda o cambia los filtros."
            } else {
                "Pulsa + para crear una nota, checklist o nota protegida con contraseña."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = comic.ink.copy(alpha = 0.7f)
        )
    }
}

private fun matchesNoteQuery(note: Note, query: String): Boolean {
    val text = query.trim().lowercase()
    if (text.isEmpty()) return true
    return note.title.lowercase().contains(text) ||
        note.content.lowercase().contains(text) ||
        note.tags.any { it.lowercase().contains(text) } ||
        note.checklist.any { it.text.lowercase().contains(text) } ||
        note.attachments.any { it.name.lowercase().contains(text) }
}
