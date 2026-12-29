package com.chicoestudioso.listapp.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.data.AutoCapitalize
import com.chicoestudioso.listapp.data.NoteFileStore
import com.chicoestudioso.listapp.data.Recipe
import com.chicoestudioso.listapp.data.RecipeImport
import com.chicoestudioso.listapp.data.RecipePrompt
import com.chicoestudioso.listapp.data.RecipeViewModel
import com.chicoestudioso.listapp.ui.components.RecipeDetailScreen
import com.chicoestudioso.listapp.ui.components.RecipeEditorScreen
import com.chicoestudioso.listapp.ui.components.ThemeQuickButton
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.ui.theme.LocalCompactMode
import com.chicoestudioso.listapp.ui.theme.onColor
import com.chicoestudioso.listapp.ui.theme.comicShadow
import com.chicoestudioso.listapp.ui.components.ComicAlertDialog
import com.chicoestudioso.listapp.ui.components.ComicButton
import com.chicoestudioso.listapp.ui.components.ComicOutlinedButton
import com.chicoestudioso.listapp.ui.components.ComicFloatingActionButton
import com.chicoestudioso.listapp.ui.components.ComicTopAppBar
import com.chicoestudioso.listapp.ui.components.QuickActionButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class RecipeFilter(val label: String) {
    ALL("Todas"),
    FAVORITES("Favoritas"),
    COOKED("Cocinadas"),
    UNCOOKED("Por cocinar")
}

enum class RecipeSort(val label: String) {
    UPDATED("Recientes"),
    TITLE("Título"),
    COOKED("Más cocinadas")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipesScreen(
    viewModel: RecipeViewModel,
    onThemePicker: () -> Unit,
    onSettings: () -> Unit,
    onCreateNote: (String, List<String>) -> Unit = { _, _ -> },
    onCreateGoal: (String, List<String>) -> Unit = { _, _ -> },
    onGlobalSearch: () -> Unit = {},
    onQuickAction: () -> Unit = {},
    openRecipeId: String? = null,
    onOpenRecipeHandled: () -> Unit = {}
) {
    val comic = LocalComicColors.current
    val context = LocalContext.current
    val recipes by viewModel.recipes.collectAsState()
    val mealPlan by viewModel.mealPlan.collectAsState()

    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(RecipeFilter.ALL) }
    var sort by rememberSaveable { mutableStateOf(RecipeSort.UPDATED) }
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }
    var editorVisible by remember { mutableStateOf(false) }
    var editorRecipe by remember { mutableStateOf<Recipe?>(null) }
    var showPromptDialog by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var showPlanner by remember { mutableStateOf(false) }
    var pasteText by remember { mutableStateOf("") }
    var pasteError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(openRecipeId, recipes) {
        if (openRecipeId != null) {
            val exists = recipes.any { it.id == openRecipeId }
            onOpenRecipeHandled()
            if (exists) {
                showPlanner = false
                editorVisible = false
                detailId = openRecipeId
            }
        }
    }

    if (showPlanner) {
        MealPlannerScreen(
            recipes = recipes,
            mealPlan = mealPlan,
            onAssign = { date, recipeId -> viewModel.assignMeal(date, recipeId) },
            onRemove = { date -> viewModel.removeMeal(date) },
            onMarkCooked = { recipeId ->
                viewModel.markCooked(recipeId)
                Toast.makeText(context, "Receta marcada como cocinada", Toast.LENGTH_SHORT).show()
            },
            onCreateNote = onCreateNote,
            onCreateGoal = onCreateGoal,
            onBack = { showPlanner = false }
        )
        return
    }

    if (editorVisible) {
        RecipeEditorScreen(
            recipe = editorRecipe,
            onBack = {
                editorVisible = false
                editorRecipe = null
            },
            onSave = { saved ->
                viewModel.saveRecipe(saved)
                editorVisible = false
                editorRecipe = null
                Toast.makeText(context, "Receta guardada", Toast.LENGTH_SHORT).show()
            }
        )
        return
    }

    val detailRecipe = detailId?.let { id -> recipes.firstOrNull { it.id == id } }
    if (detailRecipe != null) {
        RecipeDetailScreen(
            recipe = detailRecipe,
            onBack = { detailId = null },
            onEdit = {
                editorRecipe = detailRecipe
                editorVisible = true
            },
            onDelete = {
                viewModel.deleteRecipe(detailRecipe.id)
                detailId = null
                Toast.makeText(context, "Receta eliminada", Toast.LENGTH_SHORT).show()
            },
            onToggleFavorite = { viewModel.toggleFavorite(detailRecipe.id) },
            onMarkCooked = { viewModel.markCooked(detailRecipe.id) },
            onAddSuggestion = { text -> viewModel.addSuggestion(detailRecipe.id, text) },
            onDeleteSuggestion = { suggestionId ->
                viewModel.deleteSuggestion(detailRecipe.id, suggestionId)
            },
            onCreateNoteFromIngredients = {
                onCreateNote(
                    "Compra: ${detailRecipe.title.ifBlank { "receta" }}",
                    detailRecipe.ingredients
                )
            },
            onCreateGoalFromIngredients = {
                onCreateGoal(
                    "Compra: ${detailRecipe.title.ifBlank { "receta" }}",
                    detailRecipe.ingredients
                )
            },
            onAddStepPhoto = { stepIndex, uri ->
                viewModel.addStepPhoto(detailRecipe.id, stepIndex, uri)
            },
            onRemoveStepPhoto = { photoId ->
                viewModel.removeStepPhoto(detailRecipe.id, photoId)
            }
        )
        return
    }

    val filtered = remember(recipes, query, filter, sort) {
        val base = recipes.filter { recipe ->
            val matchesFilter = when (filter) {
                RecipeFilter.ALL -> true
                RecipeFilter.FAVORITES -> recipe.favorite
                RecipeFilter.COOKED -> recipe.cookCount > 0
                RecipeFilter.UNCOOKED -> recipe.cookCount == 0
            }
            matchesFilter && matchesRecipeQuery(recipe, query)
        }
        when (sort) {
            RecipeSort.UPDATED -> base.sortedWith(
                compareByDescending<Recipe> { it.favorite }.thenByDescending { it.updatedAt }
            )
            RecipeSort.TITLE -> base.sortedWith(
                compareByDescending<Recipe> { it.favorite }.thenBy { it.title.lowercase() }
            )
            RecipeSort.COOKED -> base.sortedWith(
                compareByDescending<Recipe> { it.favorite }
                    .thenByDescending { it.cookCount }
                    .thenByDescending { it.updatedAt }
            )
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            ComicTopAppBar(
                title = { Text("Recetas", style = MaterialTheme.typography.titleLarge) },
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
                    IconButton(onClick = { showPlanner = true }) {
                        Text(
                            "📅",
                            modifier = Modifier.semantics { contentDescription = "Menú semanal" }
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
                    editorRecipe = null
                    editorVisible = true
                },
                containerColor = comic.pink,
                contentColor = comic.onColor(comic.pink)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Añadir receta")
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
                label = { Text("Buscar recetas") },
                placeholder = { Text("Título, ingrediente, paso, etiqueta...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Limpiar búsqueda de recetas")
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
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ComicOutlinedButton(
                    onClick = { showPromptDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = "Ver y copiar prompt para IA" }
                ) {
                    Text("📋 Prompt IA")
                }
                ComicButton(
                    onClick = {
                        pasteText = ""
                        pasteError = null
                        showPasteDialog = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = "Pegar receta generada por IA" }
                ) {
                    Text("🤖 Pegar receta IA")
                }
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RecipeFilter.entries.forEach { option ->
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
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Orden:",
                    style = MaterialTheme.typography.labelSmall,
                    color = comic.muted
                )
                RecipeSort.entries.forEach { option ->
                    FilterChip(
                        selected = sort == option,
                        onClick = { sort = option },
                        label = { Text(option.label) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                RecipesEmptyState(
                    hasQueryOrFilter = query.isNotBlank() || filter != RecipeFilter.ALL
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { recipe ->
                        RecipeCard(
                            recipe = recipe,
                            onClick = { detailId = recipe.id }
                        )
                    }
                }
            }
        }
    }

    if (showPromptDialog) {
        ComicAlertDialog(
            onDismissRequest = { showPromptDialog = false },
            title = { Text("Prompt para transformar recetas") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Copia este prompt, pégalo en tu IA junto con la receta y después pega aquí su respuesta con «Pegar receta IA».",
                        style = MaterialTheme.typography.bodySmall,
                        color = comic.muted
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        SelectionContainer {
                            Text(
                                text = RecipePrompt.TEXT,
                                style = MaterialTheme.typography.bodySmall,
                                color = comic.ink
                            )
                        }
                    }
                }
            },
            confirmButton = {
                ComicButton(onClick = {
                    val clipboard =
                        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText("Prompt recetas", RecipePrompt.TEXT))
                    Toast.makeText(context, "Prompt copiado", Toast.LENGTH_SHORT).show()
                }) { Text("Copiar prompt") }
            },
            dismissButton = {
                TextButton(onClick = { showPromptDialog = false }) { Text("Cerrar") }
            }
        )
    }

    if (showPasteDialog) {
        ComicAlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text("Importar receta con IA") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Pega aquí la receta con el formato del prompt. Podrás revisarla y editarla antes de guardarla.",
                        style = MaterialTheme.typography.bodySmall,
                        color = comic.muted
                    )
                    OutlinedTextField(
                        value = pasteText,
                        onValueChange = {
                            pasteText = AutoCapitalize.apply(pasteText, it)
                            pasteError = null
                        },
                        label = { Text("Receta generada por IA") },
                        placeholder = { Text("# Título de la receta\n## Lista de la compra\n...") },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        ),
                        minLines = 8,
                        isError = pasteError != null,
                        supportingText = pasteError?.let { message ->
                            {
                                Text(
                                    message,
                                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                ComicButton(onClick = {
                    val parsed = RecipeImport.parse(pasteText)
                    if (parsed == null) {
                        pasteError = "No se pudo interpretar la receta. Usa el formato del prompt."
                    } else {
                        showPasteDialog = false
                        pasteText = ""
                        pasteError = null
                        editorRecipe = parsed
                        editorVisible = true
                    }
                }) { Text("Estructurar receta") }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun RecipeCard(recipe: Recipe, onClick: () -> Unit) {
    val comic = LocalComicColors.current
    val compact = LocalCompactMode.current
    val coverBitmap = remember(recipe.coverImage?.localPath) {
        recipe.coverImage?.let { NoteFileStore.imageThumbnail(it, 600) }
    }
    val dateFormat = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }
    val summary = remember(recipe) {
        buildString {
            append(recipe.title.ifBlank { "Receta sin título" })
            if (recipe.favorite) append(". Favorita")
            if (recipe.description.isNotBlank()) append(". ${recipe.description.take(120)}")
            if (recipe.cookCount > 0) append(". Cocinada ${recipe.cookCount} veces")
            if (recipe.suggestions.isNotEmpty()) append(". ${recipe.suggestions.size} sugerencias")
        }
    }

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = summary
                stateDescription = if (recipe.favorite) "Favorita" else "Normal"
            }
            .comicShadow(comic.ink, RoundedCornerShape(20.dp), 4.dp, 4.dp),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(2.5.dp, comic.ink),
        colors = CardDefaults.cardColors(containerColor = comic.card),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(if (compact) 10.dp else 16.dp)) {
            if (coverBitmap != null) {
                Image(
                    bitmap = coverBitmap.asImageBitmap(),
                    contentDescription = "Foto de portada de ${recipe.title.ifBlank { "la receta" }}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Spacer(Modifier.height(10.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = recipe.title.ifBlank { "Receta sin título" },
                    style = MaterialTheme.typography.titleMedium,
                    color = comic.ink,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (recipe.favorite) {
                    Spacer(Modifier.size(8.dp))
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = comic.pink,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (!compact) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = recipe.description.ifBlank { "Sin descripción" }.replace('\n', ' ').take(170),
                    style = MaterialTheme.typography.bodyMedium,
                    color = comic.ink.copy(alpha = 0.82f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val metadata = buildList {
                if (recipe.servings.isNotBlank()) add("🍽️ ${recipe.servings}")
                if (recipe.prepTime.isNotBlank()) add("⏱️ ${recipe.prepTime}")
                else if (recipe.cookTime.isNotBlank()) add("⏱️ ${recipe.cookTime}")
                if (recipe.difficulty.isNotBlank()) add("📊 ${recipe.difficulty}")
            }
            if (metadata.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = metadata.joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = comic.blue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (recipe.tags.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = recipe.tags.joinToString(" ") { "#$it" },
                    style = MaterialTheme.typography.labelSmall,
                    color = comic.purple,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!compact) {
                Spacer(Modifier.height(8.dp))
                val meta = buildList {
                    add("🕒 " + dateFormat.format(Date(recipe.updatedAt)))
                    if (recipe.ingredients.isNotEmpty()) add("🛒 ${recipe.ingredients.size}")
                    if (recipe.steps.isNotEmpty()) add("👣 ${recipe.steps.size}")
                    if (recipe.suggestions.isNotEmpty()) add("📝 ${recipe.suggestions.size}")
                    if (recipe.cookCount > 0) add("✅ ${recipe.cookCount}")
                }.joinToString(" · ")
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = comic.muted
                )
            }
        }
    }
}

@Composable
private fun RecipesEmptyState(hasQueryOrFilter: Boolean) {
    val comic = LocalComicColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (hasQueryOrFilter) "🔍" else "🍳",
            style = MaterialTheme.typography.displaySmall
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (hasQueryOrFilter) "Sin resultados" else "Tu recetario está vacío",
            style = MaterialTheme.typography.headlineMedium,
            color = comic.ink
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (hasQueryOrFilter) {
                "Prueba con otra búsqueda o cambia los filtros."
            } else {
                "Pulsa + para crear una receta o usa «Prompt IA» y «Pegar receta IA» para estructurar una receta con ayuda de una IA."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = comic.ink.copy(alpha = 0.7f)
        )
    }
}

private fun matchesRecipeQuery(recipe: Recipe, query: String): Boolean {
    val text = query.trim().lowercase()
    if (text.isEmpty()) return true
    return recipe.title.lowercase().contains(text) ||
        recipe.description.lowercase().contains(text) ||
        recipe.servings.lowercase().contains(text) ||
        recipe.tags.any { it.lowercase().contains(text) } ||
        recipe.ingredients.any { it.lowercase().contains(text) } ||
        recipe.steps.any { it.lowercase().contains(text) } ||
        recipe.recommendations.any { it.lowercase().contains(text) } ||
        recipe.suggestions.any { it.text.lowercase().contains(text) }
}
