package com.chicoestudioso.listapp.ui

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.repos.RepoNewsItem
import com.chicoestudioso.listapp.repos.RepoNewsViewModel
import com.chicoestudioso.listapp.repos.WatchedRepo
import com.chicoestudioso.listapp.ui.components.ComicAlertDialog
import com.chicoestudioso.listapp.ui.components.ComicButton
import com.chicoestudioso.listapp.ui.components.ComicTopAppBar
import com.chicoestudioso.listapp.ui.components.DictationButton
import com.chicoestudioso.listapp.ui.components.LinkifiedText
import com.chicoestudioso.listapp.ui.components.QuickActionButton
import com.chicoestudioso.listapp.ui.components.ThemeQuickButton
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.ui.theme.comicShadow
import com.chicoestudioso.listapp.ui.theme.onColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReposScreen(
    viewModel: RepoNewsViewModel,
    onThemePicker: () -> Unit = {},
    onSettings: () -> Unit = {},
    onQuickAction: () -> Unit = {}
) {
    val context = LocalContext.current
    val comic = LocalComicColors.current
    val state by viewModel.state.collectAsState()

    var repoInput by rememberSaveable { mutableStateOf("") }
    var filterRepo by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingRepo by remember { mutableStateOf<WatchedRepo?>(null) }

    LaunchedEffect(state.repos.map { it.fullName to it.lastCheckedAtMillis }) {
        if (state.repos.isNotEmpty()) viewModel.refreshIfStale()
        if (filterRepo != null && state.repos.none { it.fullName == filterRepo }) filterRepo = null
    }

    LaunchedEffect(state.message) {
        if (state.message?.startsWith("Repositorio añadido") == true) repoInput = ""
    }

    val openItem: (RepoNewsItem) -> Unit = { item ->
        viewModel.setRead(item.id, true)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(item.url))
        runCatching { context.startActivity(intent) }.onFailure {
            Toast.makeText(context, "No se pudo abrir el enlace", Toast.LENGTH_SHORT).show()
        }
    }

    val filteredNews = remember(state.news, filterRepo) {
        if (filterRepo == null) state.news else state.news.filter { it.repoFullName == filterRepo }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            ComicTopAppBar(
                title = { Text("Repos", style = MaterialTheme.typography.titleLarge) },
                actions = {
                    QuickActionButton(onClick = onQuickAction)
                    IconButton(
                        onClick = { viewModel.refreshNow() },
                        enabled = !state.refreshing && !state.adding,
                        modifier = Modifier.semantics {
                            contentDescription = "Actualizar repositorios"
                        }
                    ) {
                        if (state.refreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = comic.onColor(comic.yellow)
                            )
                        } else {
                            Text(
                                text = "↻",
                                style = MaterialTheme.typography.titleLarge,
                                color = comic.onColor(comic.yellow)
                            )
                        }
                    }
                    ThemeQuickButton(onClick = onThemePicker)
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Ajustes")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "add_repo") {
                val shape = RoundedCornerShape(18.dp)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .comicShadow(comic.ink, shape, 4.dp, 4.dp),
                    shape = shape,
                    border = BorderStroke(2.5.dp, comic.ink),
                    colors = CardDefaults.cardColors(containerColor = comic.card),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Añadir repositorio", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Pega un enlace de GitHub. Los repos públicos funcionan sin configurar nada; para privados, añade un token en Ajustes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = comic.muted
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = repoInput,
                            onValueChange = { repoInput = it },
                            label = { Text("Repositorio de GitHub") },
                            placeholder = { Text("https://github.com/usuario/repo") },
                            singleLine = true,
                            trailingIcon = {
                                DictationButton(
                                    currentText = repoInput,
                                    onTextChange = { repoInput = it },
                                    fieldDescription = "Enlace del repositorio"
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        ComicButton(
                            onClick = { viewModel.addRepo(repoInput) },
                            enabled = !state.adding && !state.refreshing,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (state.adding) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = comic.onColor(comic.blue)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Consultando GitHub…")
                            } else {
                                Text("Añadir repositorio")
                            }
                        }
                    }
                }
            }

            if (state.message != null || state.error != null) {
                item(key = "messages") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        state.message?.let { message ->
                            Text(
                                message,
                                style = MaterialTheme.typography.bodySmall,
                                color = comic.ink,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                            )
                        }
                        state.error?.let { error ->
                            Text(
                                error,
                                style = MaterialTheme.typography.bodySmall,
                                color = comic.danger,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                            )
                        }
                    }
                }
            }

            if (state.repos.isNotEmpty()) {
                item(key = "repos_header") {
                    Text(
                        "Repositorios (${state.repos.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                item(key = "repos_card") {
                    val shape = RoundedCornerShape(18.dp)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .comicShadow(comic.ink, shape, 4.dp, 4.dp),
                        shape = shape,
                        border = BorderStroke(2.5.dp, comic.ink),
                        colors = CardDefaults.cardColors(containerColor = comic.card),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            state.repos.forEach { repo ->
                                val unread = state.news.count { it.repoFullName == repo.fullName && !it.read }
                                RepoRow(
                                    repo = repo,
                                    unread = unread,
                                    onDelete = { deletingRepo = repo }
                                )
                            }
                        }
                    }
                }
            } else {
                item(key = "empty_repos") {
                    val shape = RoundedCornerShape(18.dp)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .comicShadow(comic.ink, shape, 4.dp, 4.dp),
                        shape = shape,
                        border = BorderStroke(2.5.dp, comic.ink),
                        colors = CardDefaults.cardColors(containerColor = comic.card),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Todavía no sigues ningún repositorio", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Añade uno arriba y te avisaré de releases, pull requests, issues, commits y forks nuevos, traducidos y resumidos al español.",
                                style = MaterialTheme.typography.bodySmall,
                                color = comic.muted
                            )
                        }
                    }
                }
            }

            item(key = "news_header") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Novedades",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    if (state.unreadCount > 0) {
                        TextButton(onClick = { viewModel.markAllRead() }) {
                            Text("Marcar todo leído")
                        }
                    }
                }
            }

            if (state.repos.size > 1) {
                item(key = "news_filters") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = filterRepo == null,
                            onClick = { filterRepo = null },
                            label = { Text("Todos") }
                        )
                        state.repos.forEach { repo ->
                            FilterChip(
                                selected = filterRepo == repo.fullName,
                                onClick = { filterRepo = repo.fullName },
                                label = { Text(repo.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            }

            if (filteredNews.isEmpty()) {
                item(key = "empty_news") {
                    Text(
                        if (state.news.isEmpty()) {
                            "Aún no hay novedades. Cuando aparezca algo nuevo en tus repositorios lo verás aquí traducido y resumido."
                        } else {
                            "No hay novedades en este repositorio."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = comic.muted
                    )
                }
            } else {
                items(filteredNews, key = { it.id }) { item ->
                    RepoNewsCard(
                        item = item,
                        onOpen = { openItem(item) },
                        onMarkRead = { viewModel.setRead(item.id, true) }
                    )
                }
            }
        }
    }

    deletingRepo?.let { repo ->
        ComicAlertDialog(
            onDismissRequest = { deletingRepo = null },
            title = { Text("Quitar repositorio") },
            text = {
                Text("¿Quitar ${repo.fullName} de tu lista? También se borrarán sus novedades guardadas.")
            },
            confirmButton = {
                ComicButton(
                    onClick = {
                        deletingRepo = null
                        viewModel.removeRepo(repo.fullName)
                    }
                ) { Text("Quitar") }
            },
            dismissButton = {
                TextButton(onClick = { deletingRepo = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun RepoRow(
    repo: WatchedRepo,
    unread: Int,
    onDelete: () -> Unit
) {
    val comic = LocalComicColors.current
    val dateFormat = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                repo.fullName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
            if (repo.description.isNotBlank()) {
                Text(
                    repo.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val status = when {
                repo.lastError != null -> "Error: ${repo.lastError}"
                repo.lastCheckedAtMillis > 0L ->
                    "Comprobado: ${dateFormat.format(Date(repo.lastCheckedAtMillis))}"
                else -> "Sin comprobar"
            }
            Text(
                status,
                style = MaterialTheme.typography.bodySmall,
                color = if (repo.lastError != null) comic.danger else comic.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (unread > 0) {
                Text(
                    "$unread sin leer",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.pink,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = "Quitar ${repo.fullName}")
        }
    }
}

@Composable
private fun RepoNewsCard(
    item: RepoNewsItem,
    onOpen: () -> Unit,
    onMarkRead: () -> Unit
) {
    val comic = LocalComicColors.current
    val dateFormat = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }
    val shape = RoundedCornerShape(18.dp)
    val timestamp = if (item.createdAtMillis > 0L) item.createdAtMillis else item.fetchedAtMillis
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .comicShadow(comic.ink, shape, 3.dp, 3.dp),
        shape = shape,
        border = BorderStroke(
            if (item.read) 2.dp else 2.5.dp,
            if (item.read) comic.ink else comic.pink
        ),
        colors = CardDefaults.cardColors(containerColor = comic.card),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${item.kind.emoji} ${item.kind.label} · ${item.actionLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted,
                    modifier = Modifier.weight(1f)
                )
                if (!item.read) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(comic.pink)
                            .semantics { contentDescription = "No leída" }
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                item.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (item.read) FontWeight.SemiBold else FontWeight.Bold,
                color = comic.ink
            )
            if (item.summary.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                LinkifiedText(
                    text = item.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = comic.ink,
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "${item.repoFullName} · por ${item.actor}",
                style = MaterialTheme.typography.bodySmall,
                color = comic.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${dateFormat.format(Date(timestamp))} · ${if (item.aiGenerated) "Resumen IA" else "Traducción local"}",
                style = MaterialTheme.typography.bodySmall,
                color = comic.muted
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onOpen) { Text("Abrir en GitHub") }
                if (!item.read) {
                    TextButton(onClick = onMarkRead) { Text("Marcar leída") }
                }
            }
        }
    }
}
