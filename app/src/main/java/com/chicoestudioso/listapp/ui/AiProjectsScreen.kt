package com.chicoestudioso.listapp.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.data.AiProject
import com.chicoestudioso.listapp.data.AiProjectStatus
import com.chicoestudioso.listapp.data.AiProjectViewModel
import com.chicoestudioso.listapp.data.AiTemplateViewModel
import com.chicoestudioso.listapp.ui.components.AiProjectEditorScreen
import com.chicoestudioso.listapp.ui.components.LinkifiedText
import com.chicoestudioso.listapp.ui.components.ThemeQuickButton
import com.chicoestudioso.listapp.ui.theme.ComicColors
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.ui.theme.onColor
import com.chicoestudioso.listapp.ui.theme.comicShadow
import com.chicoestudioso.listapp.ui.components.ComicFloatingActionButton
import com.chicoestudioso.listapp.ui.components.ComicTopAppBar
import com.chicoestudioso.listapp.ui.components.QuickActionButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization

enum class AiProjectFilter(val label: String, val status: AiProjectStatus?) {
    ALL("Todos", null),
    IDEA("Idea", AiProjectStatus.IDEA),
    PLANNING("Planificando", AiProjectStatus.PLANNING),
    IN_PROGRESS("En curso", AiProjectStatus.IN_PROGRESS),
    PAUSED("En pausa", AiProjectStatus.PAUSED),
    DONE("Completados", AiProjectStatus.DONE)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiProjectsScreen(
    viewModel: AiProjectViewModel,
    templateViewModel: AiTemplateViewModel,
    onThemePicker: () -> Unit,
    onSettings: () -> Unit,
    onGlobalSearch: () -> Unit = {},
    onQuickAction: () -> Unit = {},
    openProjectId: String? = null,
    onOpenProjectHandled: () -> Unit = {}
) {
    val comic = LocalComicColors.current
    val context = LocalContext.current
    val projects by viewModel.projects.collectAsState()
    val templates by templateViewModel.templates.collectAsState()

    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(AiProjectFilter.ALL) }
    var editorProject by remember { mutableStateOf<AiProject?>(null) }
    var editorVisible by remember { mutableStateOf(false) }
    var showTemplates by remember { mutableStateOf(false) }

    LaunchedEffect(openProjectId, projects) {
        if (openProjectId != null) {
            val target = projects.firstOrNull { it.id == openProjectId }
            onOpenProjectHandled()
            if (target != null) {
                showTemplates = false
                editorProject = target
                editorVisible = true
            }
        }
    }

    if (showTemplates) {
        AiTemplatesScreen(
            viewModel = templateViewModel,
            onBack = { showTemplates = false }
        )
        return
    }

    if (editorVisible) {
        AiProjectEditorScreen(
            project = editorProject,
            templates = templates,
            onBack = {
                editorVisible = false
                editorProject = null
            },
            onSave = { saved ->
                viewModel.saveProject(saved)
                editorVisible = false
                editorProject = null
                Toast.makeText(context, "Proyecto IA guardado", Toast.LENGTH_SHORT).show()
            },
            onDuplicate = { source ->
                viewModel.saveProject(source)
                viewModel.duplicateProject(source)
                editorVisible = false
                editorProject = null
                Toast.makeText(context, "Proyecto IA duplicado", Toast.LENGTH_SHORT).show()
            },
            onDelete = { target ->
                viewModel.deleteProject(target.id)
                editorVisible = false
                editorProject = null
                Toast.makeText(context, "Proyecto IA eliminado", Toast.LENGTH_SHORT).show()
            }
        )
        return
    }

    val filtered = remember(projects, query, filter) {
        projects
            .filter { project ->
                val matchesFilter = filter.status == null || project.status == filter.status
                matchesFilter && matchesProjectQuery(project, query)
            }
            .sortedByDescending { it.updatedAt }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            ComicTopAppBar(
                title = { Text("Proyectos IA", style = MaterialTheme.typography.titleLarge) },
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
                    IconButton(onClick = { showTemplates = true }) {
                        Text(
                            "🧩",
                            modifier = Modifier.semantics {
                                contentDescription = "Plantillas de estructura"
                            }
                        )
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
                    editorProject = null
                    editorVisible = true
                },
                containerColor = comic.pink,
                contentColor = comic.onColor(comic.pink)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Añadir proyecto IA")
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
                label = { Text("Buscar proyectos IA") },
                placeholder = { Text("Título, idea, paso, archivo...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Limpiar búsqueda de proyectos")
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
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
                AiProjectFilter.entries.forEach { option ->
                    FilterChip(
                        selected = filter == option,
                        onClick = { filter = option },
                        label = { Text(option.label) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                AiProjectsEmptyState(hasQueryOrFilter = query.isNotBlank() || filter != AiProjectFilter.ALL)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { project ->
                        AiProjectCard(
                            project = project,
                            onClick = {
                                editorProject = project
                                editorVisible = true
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiProjectCard(project: AiProject, onClick: () -> Unit) {
    val comic = LocalComicColors.current
    val dateFormat = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }
    val accent = statusColor(project.status, comic)
    val summary = remember(project) {
        buildString {
            append(project.title.ifBlank { "Proyecto IA sin título" })
            append(". Estado: ${project.status.label}")
            if (project.steps.isNotEmpty()) {
                append(". ${project.stepsDone} de ${project.steps.size} pasos hechos")
            }
            if (project.ideas.isNotEmpty()) append(". ${project.ideas.size} ideas")
            if (project.files.isNotEmpty()) append(". ${project.files.size} archivos")
            if (project.transcripts.isNotEmpty()) append(". ${project.transcripts.size} transcripciones")
            if (project.structureTemplateIds.isNotEmpty()) {
                append(". ${project.structureTemplateIds.size} plantillas vinculadas")
            }
        }
    }

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = summary
                stateDescription = project.status.label
            }
            .comicShadow(comic.ink, RoundedCornerShape(20.dp), 4.dp, 4.dp),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(2.5.dp, comic.ink),
        colors = CardDefaults.cardColors(containerColor = comic.card),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = project.title.ifBlank { "Proyecto sin título" },
                    style = MaterialTheme.typography.titleMedium,
                    color = comic.ink,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.size(8.dp))
                Box(
                    modifier = Modifier
                        .background(accent.copy(alpha = 0.18f), RoundedCornerShape(50))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = project.status.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            LinkifiedText(
                text = project.description.ifBlank { "Sin descripción" }.replace('\n', ' ').take(180),
                style = MaterialTheme.typography.bodyMedium,
                color = comic.ink.copy(alpha = 0.8f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (project.steps.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(
                        progress = { project.progress },
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .semantics {
                                contentDescription =
                                    "Progreso: ${project.stepsDone} de ${project.steps.size} pasos hechos"
                            },
                        color = comic.green,
                        trackColor = comic.yellow.copy(alpha = 0.35f)
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = "${project.stepsDone}/${project.steps.size} pasos",
                        style = MaterialTheme.typography.labelSmall,
                        color = comic.muted
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            val meta = buildList {
                add("🕒 " + dateFormat.format(Date(project.updatedAt)))
                if (project.ideas.isNotEmpty()) add("💡 ${project.ideas.size}")
                if (project.files.isNotEmpty()) add("📎 ${project.files.size}")
                if (project.transcripts.isNotEmpty()) add("🎙️ ${project.transcripts.size}")
                if (project.structureTemplateIds.isNotEmpty()) {
                    add("📋 ${project.structureTemplateIds.size}")
                }
            }.joinToString(" · ")
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = comic.muted
            )

            if (project.tags.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = project.tags.joinToString(" ") { "#$it" },
                    style = MaterialTheme.typography.labelSmall,
                    color = comic.blue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AiProjectsEmptyState(hasQueryOrFilter: Boolean) {
    val comic = LocalComicColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (hasQueryOrFilter) "🔍" else "🤖",
            style = MaterialTheme.typography.displaySmall
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (hasQueryOrFilter) "Sin resultados" else "Aún no tienes proyectos IA",
            style = MaterialTheme.typography.headlineMedium,
            color = comic.ink
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (hasQueryOrFilter) {
                "Prueba con otra búsqueda o cambia el filtro de estado."
            } else {
                "Crea uno para juntar ideas, pasos, archivos, voz y Markdown listo para una IA code."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = comic.ink.copy(alpha = 0.7f)
        )
    }
}

private fun statusColor(status: AiProjectStatus, comic: ComicColors): Color = when (status) {
    AiProjectStatus.IDEA -> comic.yellow
    AiProjectStatus.PLANNING -> comic.blue
    AiProjectStatus.IN_PROGRESS -> comic.orange
    AiProjectStatus.PAUSED -> comic.purple
    AiProjectStatus.DONE -> comic.green
}

private fun matchesProjectQuery(project: AiProject, query: String): Boolean {
    val text = query.trim().lowercase()
    if (text.isEmpty()) return true
    return project.title.lowercase().contains(text) ||
        project.description.lowercase().contains(text) ||
        project.prompt.lowercase().contains(text) ||
        project.status.label.lowercase().contains(text) ||
        project.tags.any { it.lowercase().contains(text) } ||
        project.steps.any { it.title.lowercase().contains(text) } ||
        project.ideas.any { it.lowercase().contains(text) } ||
        project.files.any { it.name.lowercase().contains(text) } ||
        project.transcripts.any { it.text.lowercase().contains(text) }
}
