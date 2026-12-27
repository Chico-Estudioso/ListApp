package com.chicoestudioso.listapp.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.data.Guide
import com.chicoestudioso.listapp.data.GuideMarkdown
import com.chicoestudioso.listapp.data.GuideViewModel
import com.chicoestudioso.listapp.ui.components.DictationButton
import com.chicoestudioso.listapp.ui.components.LinkifiedText
import com.chicoestudioso.listapp.ui.components.MarkdownText
import com.chicoestudioso.listapp.ui.components.ThemeQuickButton
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.ui.theme.onColor
import com.chicoestudioso.listapp.ui.theme.comicShadow
import com.chicoestudioso.listapp.ui.components.ComicAlertDialog
import com.chicoestudioso.listapp.ui.components.ComicButton
import com.chicoestudioso.listapp.ui.components.ComicOutlinedButton
import com.chicoestudioso.listapp.ui.components.ComicTopAppBar
import com.chicoestudioso.listapp.ui.components.QuickActionButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import androidx.compose.ui.text.input.KeyboardCapitalization

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuidesScreen(
    viewModel: GuideViewModel,
    onThemePicker: () -> Unit = {},
    onSettings: () -> Unit,
    onQuickAction: () -> Unit = {},
    pendingGuideId: String? = null,
    onGuideHandled: () -> Unit = {}
) {
    val context = LocalContext.current
    val comic = LocalComicColors.current
    val guides by viewModel.guides.collectAsState()

    var query by rememberSaveable { mutableStateOf("") }
    var topicFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }
    var editorGuide by remember { mutableStateOf<Guide?>(null) }
    var deletingGuide by remember { mutableStateOf<Guide?>(null) }

    LaunchedEffect(pendingGuideId, guides) {
        if (pendingGuideId != null) {
            detailId = pendingGuideId
            onGuideHandled()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
            }.getOrNull()
            if (text.isNullOrBlank()) {
                Toast.makeText(
                    context,
                    "No se pudo leer el archivo Markdown",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                val parsed = GuideMarkdown.parse(text, fallbackTopic = "Importadas")
                val nextOrder = (guides.maxOfOrNull { it.order } ?: 0) + 1
                editorGuide = parsed.toGuide(
                    id = UUID.randomUUID().toString(),
                    defaultOrder = nextOrder
                )
            }
        }
    }

    editorGuide?.let { editing ->
        GuideEditorScreen(
            guide = editing,
            isNew = guides.none { it.id == editing.id },
            onCancel = { editorGuide = null },
            onSave = { saved ->
                val stored = viewModel.save(saved)
                editorGuide = null
                detailId = stored.id
                Toast.makeText(context, "Guía guardada", Toast.LENGTH_SHORT).show()
            }
        )
        return
    }

    val detailGuide = detailId?.let { id -> guides.firstOrNull { it.id == id } }
    if (detailGuide != null) {
        GuideDetailScreen(
            guide = detailGuide,
            onBack = { detailId = null },
            onEdit = { editorGuide = detailGuide },
            onDelete = { deletingGuide = detailGuide }
        )
    } else {
        GuideListScreen(
            guides = guides,
            query = query,
            onQueryChange = { query = it },
            topicFilter = topicFilter,
            onTopicFilterChange = { topicFilter = it },
            onOpenGuide = { detailId = it.id },
            onNewGuide = {
                editorGuide = Guide(
                    topic = topicFilter.orEmpty(),
                    order = 0
                )
            },
            onImportMarkdown = {
                importLauncher.launch(arrayOf("text/markdown", "text/plain", "*/*"))
            },
            onThemePicker = onThemePicker,
            onSettings = onSettings,
            onQuickAction = onQuickAction
        )
    }

    deletingGuide?.let { target ->
        ComicAlertDialog(
            onDismissRequest = { deletingGuide = null },
            title = { Text("¿Eliminar guía?", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Text(
                    "Se eliminará «${target.title.ifBlank { "Guía sin título" }}». " +
                        "Esta acción no se puede deshacer."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.delete(target.id)
                        deletingGuide = null
                        detailId = null
                        Toast.makeText(context, "Guía eliminada", Toast.LENGTH_SHORT).show()
                    }
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { deletingGuide = null }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GuideListScreen(
    guides: List<Guide>,
    query: String,
    onQueryChange: (String) -> Unit,
    topicFilter: String?,
    onTopicFilterChange: (String?) -> Unit,
    onOpenGuide: (Guide) -> Unit,
    onNewGuide: () -> Unit,
    onImportMarkdown: () -> Unit,
    onThemePicker: () -> Unit,
    onSettings: () -> Unit,
    onQuickAction: () -> Unit
) {
    val comic = LocalComicColors.current

    val topics = remember(guides) {
        guides.map { it.topic.ifBlank { "General" } }.distinct().sorted()
    }
    val filtered = remember(guides, query, topicFilter) {
        guides
            .filter { guide ->
                val topic = guide.topic.ifBlank { "General" }
                val matchesTopic = topicFilter == null || topic == topicFilter
                matchesTopic && matchesGuideQuery(guide, query)
            }
            .sortedWith(compareBy<Guide> { it.order }.thenBy { it.title.lowercase() })
    }
    val grouped = remember(filtered) {
        filtered.groupBy { it.topic.ifBlank { "General" } }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            ComicTopAppBar(
                title = { Text("Guías", style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = comic.yellow,
                    titleContentColor = comic.onColor(comic.yellow),
                    actionIconContentColor = comic.onColor(comic.yellow)
                ),
                actions = {
                    QuickActionButton(onClick = onQuickAction)
                    ThemeQuickButton(onClick = onThemePicker)
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Ajustes")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ComicButton(
                    onClick = onNewGuide,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Nueva guía")
                }
                ComicOutlinedButton(
                    onClick = onImportMarkdown,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Importar .md")
                }
            }

            if (guides.isEmpty()) {
                GuidesEmptyState()
            } else {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    label = { Text("Buscar guías") },
                    placeholder = { Text("Título, tema, etiqueta...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Limpiar búsqueda de guías")
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )

                if (topics.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = topicFilter == null,
                            onClick = { onTopicFilterChange(null) },
                            label = { Text("Todas") }
                        )
                        topics.forEach { topic ->
                            FilterChip(
                                selected = topicFilter == topic,
                                onClick = { onTopicFilterChange(topic) },
                                label = { Text(topic) }
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    GuidesNoResultsState()
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        grouped.forEach { (topic, items) ->
                            item(key = "topic-$topic") {
                                Text(
                                    text = topic,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = comic.ink,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                                )
                            }
                            items(items, key = { it.id }) { guide ->
                                GuideCard(
                                    guide = guide,
                                    onClick = { onOpenGuide(guide) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuidesEmptyState() {
    val comic = LocalComicColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("📚", style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Todavía no hay guías",
            style = MaterialTheme.typography.headlineMedium,
            color = comic.ink
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Pulsa «Nueva guía» para escribir una en Markdown o «Importar .md» para traer una guía desde un archivo.",
            style = MaterialTheme.typography.bodyMedium,
            color = comic.ink.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun GuidesNoResultsState() {
    val comic = LocalComicColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("🔍", style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Sin resultados",
            style = MaterialTheme.typography.headlineMedium,
            color = comic.ink
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Prueba con otra búsqueda o cambia el tema.",
            style = MaterialTheme.typography.bodyMedium,
            color = comic.ink.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun GuideCard(
    guide: Guide,
    onClick: () -> Unit
) {
    val comic = LocalComicColors.current
    val topic = guide.topic.ifBlank { "General" }
    val summary = remember(guide) {
        buildString {
            append(guide.title.ifBlank { "Guía sin título" })
            append(". Tema: $topic")
            if (guide.summary.isNotBlank()) append(". ${guide.summary}")
        }
    }

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = summary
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
                    text = guide.title.ifBlank { "Guía sin título" },
                    style = MaterialTheme.typography.titleMedium,
                    color = comic.ink,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = topic,
                    style = MaterialTheme.typography.labelSmall,
                    color = comic.blue,
                    fontWeight = FontWeight.Bold
                )
            }
            if (guide.summary.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = guide.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = comic.ink.copy(alpha = 0.8f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (guide.tags.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = guide.tags.joinToString(" ") { "#$it" },
                    style = MaterialTheme.typography.labelSmall,
                    color = comic.blue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GuideDetailScreen(
    guide: Guide,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val comic = LocalComicColors.current
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            ComicTopAppBar(
                title = {
                    Text(
                        text = guide.topic.ifBlank { "Guía" },
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver a Guías")
                    }
                },
                actions = {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar guía Markdown")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar guía")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = comic.yellow,
                    titleContentColor = comic.onColor(comic.yellow),
                    navigationIconContentColor = comic.onColor(comic.yellow),
                    actionIconContentColor = comic.onColor(comic.yellow)
                )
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
            Text(
                text = guide.title.ifBlank { "Guía sin título" },
                style = MaterialTheme.typography.headlineMedium,
                color = comic.ink,
                fontWeight = FontWeight.Bold
            )
            if (guide.summary.isNotBlank()) {
                Text(
                    text = guide.summary,
                    style = MaterialTheme.typography.bodyLarge,
                    color = comic.ink.copy(alpha = 0.85f)
                )
            }
            if (guide.tags.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    guide.tags.forEach { tag ->
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelSmall,
                            color = comic.blue,
                            modifier = Modifier
                                .background(comic.blue.copy(alpha = 0.12f), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            if (guide.content.isNotBlank()) {
                MarkdownText(
                    markdown = guide.content,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(
                    "Esta guía todavía no tiene contenido. Pulsa el lápiz para editarla en Markdown.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = comic.muted
                )
            }
            if (guide.sourceUrl.isNotBlank()) {
                LinkifiedText(
                    text = "Fuente: ${guide.sourceUrl}",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
            }
            Text(
                text = "Actualizada: ${dateFormat.format(Date(guide.updatedAt))}",
                style = MaterialTheme.typography.labelSmall,
                color = comic.muted
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GuideEditorScreen(
    guide: Guide,
    isNew: Boolean,
    onCancel: () -> Unit,
    onSave: (Guide) -> Unit
) {
    val comic = LocalComicColors.current
    var title by remember { mutableStateOf(guide.title) }
    var topic by remember { mutableStateOf(guide.topic) }
    var summary by remember { mutableStateOf(guide.summary) }
    var tagsText by remember { mutableStateOf(guide.tags.joinToString(", ")) }
    var sourceUrl by remember { mutableStateOf(guide.sourceUrl) }
    var content by remember { mutableStateOf(guide.content) }
    var preview by remember { mutableStateOf(guide.content.isNotBlank() && !isNew) }

    fun buildGuide(): Guide = guide.copy(
        title = title,
        topic = topic,
        summary = summary,
        tags = tagsText.split(',', ';')
            .map { it.trim().removePrefix("#") }
            .filter { it.isNotBlank() }
            .distinct(),
        sourceUrl = sourceUrl,
        content = content
    )

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            ComicTopAppBar(
                title = {
                    Text(
                        text = if (isNew) "Nueva guía" else "Editar guía",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Default.Close, contentDescription = "Cancelar edición")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onSave(buildGuide()) },
                        enabled = title.isNotBlank()
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Guardar guía")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = comic.yellow,
                    titleContentColor = comic.onColor(comic.yellow),
                    navigationIconContentColor = comic.onColor(comic.yellow),
                    actionIconContentColor = comic.onColor(comic.yellow)
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Título") },
                singleLine = true,
                trailingIcon = {
                    DictationButton(
                        currentText = title,
                        onTextChange = { title = it },
                        fieldDescription = "el título de la guía"
                    )
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = topic,
                onValueChange = { topic = it },
                label = { Text("Tema") },
                placeholder = { Text("Web y Firebase, Compilación, General...") },
                singleLine = true,
                trailingIcon = {
                    DictationButton(
                        currentText = topic,
                        onTextChange = { topic = it },
                        fieldDescription = "el tema de la guía"
                    )
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = summary,
                onValueChange = { summary = it },
                label = { Text("Resumen (opcional)") },
                minLines = 2,
                maxLines = 4,
                trailingIcon = {
                    DictationButton(
                        currentText = summary,
                        onTextChange = { summary = it },
                        fieldDescription = "el resumen de la guía"
                    )
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = tagsText,
                onValueChange = { tagsText = it },
                label = { Text("Etiquetas (separadas por comas)") },
                placeholder = { Text("firebase, hosting, deploy") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = sourceUrl,
                onValueChange = { sourceUrl = it },
                label = { Text("Enlace o fuente (opcional)") },
                placeholder = { Text("https://...") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Contenido Markdown",
                    style = MaterialTheme.typography.titleMedium,
                    color = comic.ink,
                    modifier = Modifier.weight(1f)
                )
                ComicOutlinedButton(onClick = { preview = !preview }) {
                    Text(if (preview) "Editar Markdown" else "Vista previa")
                }
            }

            if (preview) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(comic.card, RoundedCornerShape(14.dp))
                        .border(2.dp, comic.ink.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        .padding(14.dp)
                ) {
                    if (content.isBlank()) {
                        Text(
                            "Nada que previsualizar todavía.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = comic.muted
                        )
                    } else {
                        MarkdownText(
                            markdown = content,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Markdown") },
                    placeholder = { Text("Escribe aquí la guía en Markdown...\n\n# Título\n## Sección\n- Elemento de lista\n\n```bash\ncomando --opcion\n```") },
                    minLines = 12,
                    trailingIcon = {
                        DictationButton(
                            currentText = content,
                            onTextChange = { content = it },
                            fieldDescription = "el contenido Markdown de la guía"
                        )
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "La vista normal muestra el Markdown renderizado. Usa # para títulos, **negrita**, listas con - y bloques de código con ```.",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ComicOutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f)
                ) { Text("Cancelar") }
                ComicButton(
                    onClick = { onSave(buildGuide()) },
                    enabled = title.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) { Text("Guardar guía") }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun matchesGuideQuery(guide: Guide, query: String): Boolean {
    val text = query.trim().lowercase()
    if (text.isEmpty()) return true
    return guide.title.lowercase().contains(text) ||
        guide.topic.lowercase().contains(text) ||
        guide.summary.lowercase().contains(text) ||
        guide.content.lowercase().contains(text) ||
        guide.tags.any { it.lowercase().contains(text) }
}
