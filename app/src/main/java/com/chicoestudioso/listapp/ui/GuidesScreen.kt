package com.chicoestudioso.listapp.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.data.Guide
import com.chicoestudioso.listapp.data.GuideViewModel
import com.chicoestudioso.listapp.ui.theme.LocalComicColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuidesScreen(
    viewModel: GuideViewModel,
    onSettings: () -> Unit
) {
    val comic = LocalComicColors.current
    val guides by viewModel.guides.collectAsState()

    var query by rememberSaveable { mutableStateOf("") }
    var topicFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }

    val detailGuide = detailId?.let { id -> guides.firstOrNull { it.id == id } }
    if (detailGuide != null) {
        GuideDetailScreen(
            guide = detailGuide,
            onBack = { detailId = null }
        )
        return
    }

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
        containerColor = comic.paper,
        topBar = {
            TopAppBar(
                title = { Text("Guías", style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = comic.yellow,
                    titleContentColor = comic.ink,
                    actionIconContentColor = comic.ink
                ),
                actions = {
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
            if (guides.isEmpty()) {
                GuidesEmptyState()
            } else {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Buscar guías") },
                    placeholder = { Text("Título, tema, etiqueta...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Limpiar búsqueda de guías")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )

                if (topics.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = topicFilter == null,
                            onClick = { topicFilter = null },
                            label = { Text("Todas") }
                        )
                        topics.forEach { topic ->
                            FilterChip(
                                selected = topicFilter == topic,
                                onClick = { topicFilter = topic },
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
                                    onClick = { detailId = guide.id }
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
            text = "Aquí guardaremos las guías organizadas por temas. Próximamente añadiremos las categorías y su contenido, también preparadas para enlazarlas con tu web.",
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
            },
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(2.dp, comic.ink),
        colors = CardDefaults.cardColors(containerColor = comic.card),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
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
    onBack: () -> Unit
) {
    val comic = LocalComicColors.current
    Scaffold(
        containerColor = comic.paper,
        topBar = {
            TopAppBar(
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = comic.yellow,
                    titleContentColor = comic.ink,
                    navigationIconContentColor = comic.ink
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
                color = comic.ink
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
                SelectionContainer {
                    Text(
                        text = guide.content,
                        style = MaterialTheme.typography.bodyLarge,
                        color = comic.ink
                    )
                }
            }
            if (guide.sourceUrl.isNotBlank()) {
                Text(
                    text = "Fuente: ${guide.sourceUrl}",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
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
