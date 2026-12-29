package com.chicoestudioso.listapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.data.AiProject
import com.chicoestudioso.listapp.data.Goal
import com.chicoestudioso.listapp.data.Guide
import com.chicoestudioso.listapp.data.Note
import com.chicoestudioso.listapp.data.Recipe
import com.chicoestudioso.listapp.repos.RepoNewsItem
import com.chicoestudioso.listapp.repos.WatchedRepo
import com.chicoestudioso.listapp.ui.theme.LocalComicColors

/** Buscador global que consulta a la vez objetivos, notas, proyectos IA, recetas, guías y repos. */
@Composable
fun GlobalSearchDialog(
    goals: List<Goal>,
    notes: List<Note>,
    projects: List<AiProject>,
    recipes: List<Recipe>,
    guides: List<Guide>,
    repos: List<WatchedRepo> = emptyList(),
    repoNews: List<RepoNewsItem> = emptyList(),
    onOpenGoal: (Goal) -> Unit,
    onOpenNote: (Note) -> Unit,
    onOpenProject: (AiProject) -> Unit,
    onOpenRecipe: (Recipe) -> Unit,
    onOpenGuide: (Guide) -> Unit,
    onOpenRepo: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val comic = LocalComicColors.current
    var query by remember { mutableStateOf("") }
    val text = query.trim().lowercase()

    val goalResults = remember(goals, text) {
        if (text.isEmpty()) emptyList() else goals.filter { goal ->
            goal.title.lowercase().contains(text) ||
                goal.category.lowercase().contains(text) ||
                goal.tags.any { it.lowercase().contains(text) }
        }
    }
    val noteResults = remember(notes, text) {
        if (text.isEmpty()) emptyList() else notes.filter { note ->
            note.title.lowercase().contains(text) ||
                (!note.isProtected && note.content.lowercase().contains(text)) ||
                note.tags.any { it.lowercase().contains(text) } ||
                (!note.isProtected && note.checklist.any { it.text.lowercase().contains(text) })
        }
    }
    val projectResults = remember(projects, text) {
        if (text.isEmpty()) emptyList() else projects.filter { project ->
            project.title.lowercase().contains(text) ||
                project.description.lowercase().contains(text) ||
                project.tags.any { it.lowercase().contains(text) } ||
                project.steps.any { it.title.lowercase().contains(text) } ||
                project.ideas.any { it.lowercase().contains(text) }
        }
    }
    val recipeResults = remember(recipes, text) {
        if (text.isEmpty()) emptyList() else recipes.filter { recipe ->
            recipe.title.lowercase().contains(text) ||
                recipe.description.lowercase().contains(text) ||
                recipe.tags.any { it.lowercase().contains(text) } ||
                recipe.ingredients.any { it.lowercase().contains(text) }
        }
    }
    val guideResults = remember(guides, text) {
        if (text.isEmpty()) emptyList() else guides.filter { guide ->
            guide.title.lowercase().contains(text) ||
                guide.topic.lowercase().contains(text) ||
                guide.summary.lowercase().contains(text) ||
                guide.content.lowercase().contains(text) ||
                guide.tags.any { it.lowercase().contains(text) }
        }
    }
    val repoResults = remember(repos, text) {
        if (text.isEmpty()) emptyList() else repos.filter { repo ->
            repo.fullName.lowercase().contains(text) ||
                repo.description.lowercase().contains(text) ||
                repo.name.lowercase().contains(text)
        }
    }
    val repoNewsResults = remember(repoNews, text) {
        if (text.isEmpty()) emptyList() else repoNews.filter { item ->
            item.title.lowercase().contains(text) ||
                item.summary.lowercase().contains(text) ||
                item.repoFullName.lowercase().contains(text) ||
                item.kind.label.lowercase().contains(text)
        }
    }
    val total = goalResults.size + noteResults.size + projectResults.size + recipeResults.size +
        guideResults.size + repoResults.size + repoNewsResults.size

    ComicAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Búsqueda global", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Buscar en todo ListApp") },
                    placeholder = { Text("Objetivos, notas, proyectos, recetas, guías, repos...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                if (text.isEmpty()) {
                    Text(
                        "Escribe para buscar a la vez en objetivos, notas, proyectos IA, recetas, guías y repositorios.",
                        style = MaterialTheme.typography.bodySmall,
                        color = comic.muted
                    )
                } else if (total == 0) {
                    Text(
                        "Sin resultados para «$query».",
                        style = MaterialTheme.typography.bodyMedium,
                        color = comic.muted
                    )
                } else {
                    Text(
                        "$total resultado(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = comic.muted
                    )
                    if (goalResults.isNotEmpty()) {
                        SearchSection("Objetivos (${goalResults.size})")
                        goalResults.take(6).forEach { goal ->
                            SearchResultRow(
                                title = goal.title,
                                subtitle = "${goal.category}${if (goal.completed) " · Hecho" else ""}",
                                onClick = {
                                    onDismiss()
                                    onOpenGoal(goal)
                                }
                            )
                        }
                    }
                    if (noteResults.isNotEmpty()) {
                        SearchSection("Notas (${noteResults.size})")
                        noteResults.take(6).forEach { note ->
                            SearchResultRow(
                                title = if (note.isProtected) "🔒 ${note.title.ifBlank { "Nota protegida" }}" else note.title.ifBlank { "Sin título" },
                                subtitle = when {
                                    note.isProtected -> "Protegida con contraseña"
                                    note.isChecklist -> "${note.checklistDone}/${note.checklist.size} tareas"
                                    else -> note.content.replace('\n', ' ').take(80)
                                },
                                onClick = {
                                    onDismiss()
                                    onOpenNote(note)
                                }
                            )
                        }
                    }
                    if (projectResults.isNotEmpty()) {
                        SearchSection("Proyectos IA (${projectResults.size})")
                        projectResults.take(6).forEach { project ->
                            SearchResultRow(
                                title = project.title.ifBlank { "Proyecto sin título" },
                                subtitle = "${project.status.label} · ${project.stepsDone}/${project.steps.size} pasos",
                                onClick = {
                                    onDismiss()
                                    onOpenProject(project)
                                }
                            )
                        }
                    }
                    if (recipeResults.isNotEmpty()) {
                        SearchSection("Recetas (${recipeResults.size})")
                        recipeResults.take(6).forEach { recipe ->
                            SearchResultRow(
                                title = recipe.title.ifBlank { "Receta sin título" },
                                subtitle = recipe.description.ifBlank {
                                    "${recipe.ingredients.size} ingredientes"
                                }.replace('\n', ' ').take(80),
                                onClick = {
                                    onDismiss()
                                    onOpenRecipe(recipe)
                                }
                            )
                        }
                    }
                    if (guideResults.isNotEmpty()) {
                        SearchSection("Guías (${guideResults.size})")
                        guideResults.take(6).forEach { guide ->
                            SearchResultRow(
                                title = guide.title.ifBlank { "Guía sin título" },
                                subtitle = "${guide.topic.ifBlank { "General" }} · ${guide.summary}"
                                    .replace('\n', ' ').take(80),
                                onClick = {
                                    onDismiss()
                                    onOpenGuide(guide)
                                }
                            )
                        }
                    }
                    if (repoResults.isNotEmpty()) {
                        SearchSection("Repositorios (${repoResults.size})")
                        repoResults.take(6).forEach { repo ->
                            SearchResultRow(
                                title = "📦 ${repo.fullName}",
                                subtitle = repo.description.ifBlank { "Repositorio vigilado" }
                                    .replace('\n', ' ').take(80),
                                onClick = {
                                    onDismiss()
                                    onOpenRepo()
                                }
                            )
                        }
                    }
                    if (repoNewsResults.isNotEmpty()) {
                        SearchSection("Novedades de Repos (${repoNewsResults.size})")
                        repoNewsResults.take(6).forEach { item ->
                            SearchResultRow(
                                title = "${item.kind.emoji} ${item.title}",
                                subtitle = "${item.repoFullName} · ${item.summary}"
                                    .replace('\n', ' ').take(80),
                                onClick = {
                                    onDismiss()
                                    onOpenRepo()
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            ComicButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@Composable
private fun SearchSection(title: String) {
    val comic = LocalComicColors.current
    Spacer(Modifier.height(10.dp))
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        color = comic.blue,
        fontWeight = FontWeight.Bold
    )
    Spacer(Modifier.height(2.dp))
}

@Composable
private fun SearchResultRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val comic = LocalComicColors.current
    TextButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "$title. $subtitle" }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = comic.ink,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
