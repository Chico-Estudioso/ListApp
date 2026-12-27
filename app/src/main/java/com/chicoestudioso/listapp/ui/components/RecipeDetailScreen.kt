package com.chicoestudioso.listapp.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.data.NoteAttachment
import com.chicoestudioso.listapp.data.NoteFileStore
import com.chicoestudioso.listapp.data.Recipe
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.ui.theme.onColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization

private val RECIPE_PAGES = listOf("Resumen", "Compra", "Pasos", "Consejos", "Notas")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeDetailScreen(
    recipe: Recipe,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMarkCooked: () -> Unit,
    onAddSuggestion: (String) -> Unit,
    onDeleteSuggestion: (String) -> Unit,
    onCreateNoteFromIngredients: () -> Unit = {},
    onCreateGoalFromIngredients: () -> Unit = {},
    onAddStepPhoto: (Int, Uri) -> Unit = { _, _ -> },
    onRemoveStepPhoto: (String) -> Unit = {}
) {
    val comic = LocalComicColors.current
    val context = LocalContext.current
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()) }
    var page by rememberSaveable(recipe.id) { mutableIntStateOf(0) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var checkedIngredients by remember(recipe.id) { mutableStateOf(emptySet<Int>()) }
    var suggestionInput by remember(recipe.id) { mutableStateOf("") }
    var pendingPhotoStep by remember(recipe.id) { mutableStateOf<Int?>(null) }

    val stepPhotoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        val step = pendingPhotoStep
        if (uri != null && step != null) {
            onAddStepPhoto(step, uri)
        }
        pendingPhotoStep = null
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            ComicTopAppBar(
                title = { Text(recipe.title.ifBlank { "Receta" }, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver al recetario")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = comic.yellow,
                    titleContentColor = comic.onColor(comic.yellow),
                    navigationIconContentColor = comic.onColor(comic.yellow),
                    actionIconContentColor = comic.onColor(comic.yellow)
                ),
                actions = {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (recipe.favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = if (recipe.favorite) {
                                "Quitar de favoritas"
                            } else {
                                "Marcar como favorita"
                            },
                            tint = if (recipe.favorite) comic.pink else comic.ink
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar receta")
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar receta", tint = comic.danger)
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
            ScrollableTabRow(
                selectedTabIndex = page,
                edgePadding = 0.dp,
                containerColor = comic.card,
                contentColor = comic.ink
            ) {
                RECIPE_PAGES.forEachIndexed { index, label ->
                    Tab(
                        selected = page == index,
                        onClick = { page = index },
                        text = { Text(label) },
                        selectedContentColor = comic.ink,
                        unselectedContentColor = comic.muted
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (page) {
                    0 -> RecipeSummaryPage(
                        recipe = recipe,
                        onMarkCooked = onMarkCooked
                    )
                    1 -> RecipeShoppingPage(
                        recipe = recipe,
                        checkedIngredients = checkedIngredients,
                        onToggleIngredient = { index ->
                            checkedIngredients = if (index in checkedIngredients) {
                                checkedIngredients - index
                            } else {
                                checkedIngredients + index
                            }
                        },
                        onCopyList = {
                            val clipboard =
                                context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(
                                ClipData.newPlainText(
                                    "Lista de la compra",
                                    recipe.ingredients.joinToString("\n") { "• $it" }
                                )
                            )
                            Toast.makeText(context, "Lista de la compra copiada", Toast.LENGTH_SHORT).show()
                        },
                        onCreateNote = onCreateNoteFromIngredients,
                        onCreateGoal = onCreateGoalFromIngredients
                    )
                    2 -> RecipeStepsPage(
                        recipe = recipe,
                        onPickPhoto = { stepIndex ->
                            pendingPhotoStep = stepIndex
                            stepPhotoLauncher.launch("image/*")
                        },
                        onRemovePhoto = onRemoveStepPhoto
                    )
                    3 -> RecipeRecommendationsPage(recipe)
                    else -> RecipeNotesPage(
                        recipe = recipe,
                        dateFormat = dateFormat,
                        suggestionInput = suggestionInput,
                        onSuggestionInputChange = { suggestionInput = it },
                        onAddSuggestion = {
                            if (suggestionInput.isNotBlank()) {
                                onAddSuggestion(suggestionInput)
                                suggestionInput = ""
                            }
                        },
                        onDeleteSuggestion = onDeleteSuggestion,
                        onMarkCooked = onMarkCooked
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        ComicAlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("¿Eliminar receta?") },
            text = { Text("“${recipe.title.ifBlank { "Sin título" }}” y sus sugerencias se eliminarán para siempre.") },
            confirmButton = {
                ComicButton(onClick = {
                    showDeleteConfirm = false
                    onDelete()
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun RecipeSummaryPage(
    recipe: Recipe,
    onMarkCooked: () -> Unit
) {
    val comic = LocalComicColors.current
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    recipe.coverImage?.let { cover ->
        val bitmap = remember(cover.localPath) { NoteFileStore.imageThumbnail(cover, 900) }
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Foto de portada de ${recipe.title.ifBlank { "la receta" }}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(18.dp))
            )
        }
    }

    if (recipe.description.isNotBlank()) {
        LinkifiedText(
            text = recipe.description,
            style = MaterialTheme.typography.bodyLarge,
            color = comic.ink
        )
    }

    val metadata = buildList {
        if (recipe.servings.isNotBlank()) add("🍽️ ${recipe.servings} porciones")
        if (recipe.prepTime.isNotBlank()) add("⏱️ Preparación: ${recipe.prepTime}")
        if (recipe.cookTime.isNotBlank()) add("🔥 Cocción: ${recipe.cookTime}")
        if (recipe.difficulty.isNotBlank()) add("📊 ${recipe.difficulty}")
    }
    if (metadata.isNotEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            metadata.forEach { item -> MetaPill(item) }
        }
    }

    if (recipe.tags.isNotEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            recipe.tags.forEach { tag ->
                MetaPill("#$tag", accent = comic.blue)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(comic.card, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            "Tu historial con esta receta",
            style = MaterialTheme.typography.titleMedium,
            color = comic.ink,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (recipe.cookCount == 0) {
                "Todavía no la has cocinado."
            } else {
                "La has cocinado ${recipe.cookCount} ${if (recipe.cookCount == 1) "vez" else "veces"}" +
                    (recipe.lastCookedAt?.let { " · última: ${dateFormat.format(Date(it))}" } ?: "")
            },
            style = MaterialTheme.typography.bodyMedium,
            color = comic.ink
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${recipe.ingredients.size} ingredientes · ${recipe.steps.size} pasos · " +
                "${recipe.recommendations.size} recomendaciones · ${recipe.suggestions.size} sugerencias",
            style = MaterialTheme.typography.bodySmall,
            color = comic.muted
        )
        Spacer(Modifier.height(8.dp))
        ComicButton(
            onClick = onMarkCooked,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("✅ He cocinado esta receta")
        }
    }
}

@Composable
private fun MetaPill(text: String, accent: Color? = null) {
    val comic = LocalComicColors.current
    val color = accent ?: comic.ink
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun RecipeShoppingPage(
    recipe: Recipe,
    checkedIngredients: Set<Int>,
    onToggleIngredient: (Int) -> Unit,
    onCopyList: () -> Unit,
    onCreateNote: () -> Unit,
    onCreateGoal: () -> Unit
) {
    val comic = LocalComicColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Lista de la compra",
            style = MaterialTheme.typography.titleLarge,
            color = comic.ink,
            modifier = Modifier.weight(1f)
        )
        if (recipe.ingredients.isNotEmpty()) {
            ComicOutlinedButton(onClick = onCopyList) {
                Text("Copiar lista")
            }
        }
    }
    Text(
        "Marca lo que ya tengas o lo que vayas metiendo en la cesta.",
        style = MaterialTheme.typography.bodySmall,
        color = comic.muted
    )
    if (recipe.ingredients.isEmpty()) {
        Text(
            "Esta receta no tiene ingredientes todavía.",
            style = MaterialTheme.typography.bodyMedium,
            color = comic.muted
        )
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ComicOutlinedButton(
                onClick = onCreateNote,
                modifier = Modifier.weight(1f)
            ) {
                Text("📝 A nota")
            }
            ComicOutlinedButton(
                onClick = onCreateGoal,
                modifier = Modifier.weight(1f)
            ) {
                Text("🎯 A objetivo")
            }
        }
        recipe.ingredients.forEachIndexed { index, ingredient ->
            val checked = index in checkedIngredients
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onToggleIngredient(index) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { onToggleIngredient(index) },
                    modifier = Modifier.semantics {
                        contentDescription = if (checked) {
                            "Desmarcar $ingredient"
                        } else {
                            "Marcar $ingredient en la lista de la compra"
                        }
                        stateDescription = if (checked) "En la cesta" else "Pendiente"
                    },
                    colors = CheckboxDefaults.colors(
                        checkedColor = comic.green,
                        checkmarkColor = comic.onColor(comic.green),
                        uncheckedColor = comic.ink
                    )
                )
                Text(
                    text = ingredient,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (checked) comic.muted else comic.ink,
                    textDecoration = if (checked) TextDecoration.LineThrough else null,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RecipeStepsPage(
    recipe: Recipe,
    onPickPhoto: (Int) -> Unit,
    onRemovePhoto: (String) -> Unit
) {
    val comic = LocalComicColors.current
    Text(
        "Pasos",
        style = MaterialTheme.typography.titleLarge,
        color = comic.ink
    )
    if (recipe.steps.isEmpty()) {
        Text(
            "Esta receta no tiene pasos todavía.",
            style = MaterialTheme.typography.bodyMedium,
            color = comic.muted
        )
    } else {
        recipe.steps.forEachIndexed { index, step ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(comic.card, RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(comic.yellow),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = (index + 1).toString(),
                            style = MaterialTheme.typography.titleSmall,
                            color = comic.ink,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    LinkifiedText(
                        text = step,
                        style = MaterialTheme.typography.bodyLarge,
                        color = comic.ink,
                        modifier = Modifier.weight(1f)
                    )
                }
                val photos = recipe.stepPhotos.filter { it.stepIndex == index }
                if (photos.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        photos.forEach { photo ->
                            StepPhotoThumbnail(
                                attachment = photo.attachment,
                                onRemove = { onRemovePhoto(photo.id) }
                            )
                        }
                    }
                }
                ComicOutlinedButton(
                    onClick = { onPickPhoto(index) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (photos.isEmpty()) "📷 Añadir foto al paso" else "📷 Añadir otra foto")
                }
            }
        }
    }
}

@Composable
private fun StepPhotoThumbnail(
    attachment: NoteAttachment,
    onRemove: () -> Unit
) {
    val comic = LocalComicColors.current
    val bitmap = remember(attachment.localPath) { NoteFileStore.imageThumbnail(attachment, 420) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Foto del paso: ${attachment.name}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(110.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
        } else {
            Text("🖼️", style = MaterialTheme.typography.displaySmall)
        }
        TextButton(onClick = onRemove) {
            Text("Quitar", color = comic.danger)
        }
    }
}

@Composable
private fun RecipeRecommendationsPage(recipe: Recipe) {
    val comic = LocalComicColors.current
    Text(
        "Recomendaciones",
        style = MaterialTheme.typography.titleLarge,
        color = comic.ink
    )
    if (recipe.recommendations.isEmpty()) {
        Text(
            "Esta receta no tiene recomendaciones todavía.",
            style = MaterialTheme.typography.bodyMedium,
            color = comic.muted
        )
    } else {
        recipe.recommendations.forEach { recommendation ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(comic.card, RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text("💡", style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.width(8.dp))
                LinkifiedText(
                    text = recommendation,
                    style = MaterialTheme.typography.bodyLarge,
                    color = comic.ink,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RecipeNotesPage(
    recipe: Recipe,
    dateFormat: SimpleDateFormat,
    suggestionInput: String,
    onSuggestionInputChange: (String) -> Unit,
    onAddSuggestion: () -> Unit,
    onDeleteSuggestion: (String) -> Unit,
    onMarkCooked: () -> Unit
) {
    val comic = LocalComicColors.current
    Text(
        "Sugerencias para la próxima vez",
        style = MaterialTheme.typography.titleLarge,
        color = comic.ink
    )
    Text(
        "Cuando termines de cocinar, apunta aquí qué cambiarías o qué te ha funcionado para tenerlo en cuenta la próxima vez.",
        style = MaterialTheme.typography.bodySmall,
        color = comic.muted
    )
    ComicButton(
        onClick = onMarkCooked,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("✅ He cocinado esta receta")
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = suggestionInput,
            onValueChange = onSuggestionInputChange,
            label = { Text("Nueva sugerencia") },
            placeholder = { Text("Ej.: La próxima vez añadir menos sal") },
            trailingIcon = {
                DictationButton(
                    currentText = suggestionInput,
                    onTextChange = onSuggestionInputChange,
                    fieldDescription = "la nueva sugerencia"
                )
            },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(6.dp))
        ComicButton(onClick = onAddSuggestion) { Text("Añadir") }
    }
    if (recipe.suggestions.isEmpty()) {
        Text(
            "Todavía no has apuntado sugerencias de esta receta.",
            style = MaterialTheme.typography.bodyMedium,
            color = comic.muted
        )
    } else {
        recipe.suggestions.sortedByDescending { it.createdAt }.forEach { suggestion ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(comic.card, RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    LinkifiedText(
                        text = "📝 ${suggestion.text}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = comic.ink
                    )
                    Text(
                        text = dateFormat.format(Date(suggestion.createdAt)),
                        style = MaterialTheme.typography.labelSmall,
                        color = comic.muted
                    )
                }
                IconButton(
                    onClick = { onDeleteSuggestion(suggestion.id) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Eliminar sugerencia ${suggestion.text}",
                        tint = comic.danger
                    )
                }
            }
        }
    }
}
