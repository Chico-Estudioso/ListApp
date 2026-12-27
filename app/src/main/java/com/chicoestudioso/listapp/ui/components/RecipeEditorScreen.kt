package com.chicoestudioso.listapp.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.data.NoteAttachment
import com.chicoestudioso.listapp.data.NoteFileStore
import com.chicoestudioso.listapp.data.Recipe
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.ui.theme.onColor
import java.util.UUID
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeEditorScreen(
    recipe: Recipe?,
    onBack: () -> Unit,
    onSave: (Recipe) -> Unit
) {
    val comic = LocalComicColors.current
    val context = LocalContext.current

    var title by remember(recipe?.id) { mutableStateOf(recipe?.title ?: "") }
    var description by remember(recipe?.id) { mutableStateOf(recipe?.description ?: "") }
    var servings by remember(recipe?.id) { mutableStateOf(recipe?.servings ?: "") }
    var prepTime by remember(recipe?.id) { mutableStateOf(recipe?.prepTime ?: "") }
    var cookTime by remember(recipe?.id) { mutableStateOf(recipe?.cookTime ?: "") }
    var difficulty by remember(recipe?.id) { mutableStateOf(recipe?.difficulty ?: "") }
    var favorite by remember(recipe?.id) { mutableStateOf(recipe?.favorite ?: false) }
    var tags by remember(recipe?.id) { mutableStateOf(recipe?.tags ?: emptyList()) }
    var tagInput by remember(recipe?.id) { mutableStateOf("") }
    var ingredients by remember(recipe?.id) { mutableStateOf(recipe?.ingredients ?: emptyList()) }
    var ingredientInput by remember(recipe?.id) { mutableStateOf("") }
    var steps by remember(recipe?.id) { mutableStateOf(recipe?.steps ?: emptyList()) }
    var stepInput by remember(recipe?.id) { mutableStateOf("") }
    var recommendations by remember(recipe?.id) { mutableStateOf(recipe?.recommendations ?: emptyList()) }
    var recommendationInput by remember(recipe?.id) { mutableStateOf("") }
    var showTitleError by remember(recipe?.id) { mutableStateOf(false) }
    var coverImage by remember(recipe?.id) { mutableStateOf(recipe?.coverImage) }
    var newCoverPath by remember(recipe?.id) { mutableStateOf<String?>(null) }

    val coverLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val imported = NoteFileStore.import(context, uri)
            if (imported != null) {
                newCoverPath?.let { NoteFileStore.delete(it) }
                coverImage = imported
                newCoverPath = imported.localPath
            }
        }
    }

    fun cancel() {
        newCoverPath?.let { NoteFileStore.delete(it) }
        onBack()
    }

    fun save() {
        if (title.isBlank()) {
            showTitleError = true
            return
        }
        val finalIngredients = if (ingredientInput.isNotBlank()) {
            ingredients + ingredientInput.trim()
        } else {
            ingredients
        }
        val finalSteps = if (stepInput.isNotBlank()) steps + stepInput.trim() else steps
        val finalRecommendations = if (recommendationInput.isNotBlank()) {
            recommendations + recommendationInput.trim()
        } else {
            recommendations
        }
        val finalTags = if (tagInput.isNotBlank()) {
            (tags + tagInput.trim().removePrefix("#")).distinct()
        } else {
            tags
        }
        val now = System.currentTimeMillis()
        onSave(
            Recipe(
                id = recipe?.id ?: UUID.randomUUID().toString(),
                title = title.trim(),
                description = description.trim(),
                servings = servings.trim(),
                prepTime = prepTime.trim(),
                cookTime = cookTime.trim(),
                difficulty = difficulty.trim(),
                tags = finalTags,
                ingredients = finalIngredients,
                steps = finalSteps,
                recommendations = finalRecommendations,
                suggestions = recipe?.suggestions ?: emptyList(),
                favorite = favorite,
                cookCount = recipe?.cookCount ?: 0,
                lastCookedAt = recipe?.lastCookedAt,
                coverImage = coverImage,
                stepPhotos = recipe?.stepPhotos ?: emptyList(),
                createdAt = recipe?.createdAt ?: now,
                updatedAt = now
            )
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            ComicTopAppBar(
                title = {
                    Text(
                        if (recipe == null) "Nueva receta" else "Editar receta",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { cancel() }) {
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
                    IconButton(onClick = { save() }) {
                        Icon(Icons.Default.Check, contentDescription = "Guardar receta")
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
                label = { Text("Título de la receta") },
                isError = showTitleError,
                supportingText = if (showTitleError) {
                    {
                        Text(
                            "Ponle un título a la receta",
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
                        fieldDescription = "el título de la receta"
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Descripción breve") },
                trailingIcon = {
                    DictationButton(
                        currentText = description,
                        onTextChange = { description = it },
                        fieldDescription = "la descripción de la receta"
                    )
                },
                minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = servings,
                    onValueChange = { servings = it },
                    label = { Text("Porciones") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = difficulty,
                    onValueChange = { difficulty = it },
                    label = { Text("Dificultad") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = prepTime,
                    onValueChange = { prepTime = it },
                    label = { Text("Preparación") },
                    placeholder = { Text("15 min") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = cookTime,
                    onValueChange = { cookTime = it },
                    label = { Text("Cocción") },
                    placeholder = { Text("30 min") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Foto de portada", style = MaterialTheme.typography.titleMedium, color = comic.ink)
            if (coverImage != null) {
                AttachmentRow(
                    attachment = coverImage as NoteAttachment,
                    onRemove = {
                        newCoverPath?.let { NoteFileStore.delete(it) }
                        newCoverPath = null
                        coverImage = null
                    }
                )
            }
            ComicOutlinedButton(
                onClick = { coverLauncher.launch("image/*") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (coverImage == null) "📷 Elegir foto de portada" else "📷 Cambiar foto de portada")
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Marcar como favorita",
                    style = MaterialTheme.typography.bodyLarge,
                    color = comic.ink,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = favorite,
                    onCheckedChange = { favorite = it },
                    modifier = Modifier.semantics { contentDescription = "Receta favorita" }
                )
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

            EditableListSection(
                title = "Lista de la compra / ingredientes",
                inputLabel = "Añadir ingrediente",
                placeholder = "Ej.: 500 g de pasta",
                input = ingredientInput,
                onInputChange = { ingredientInput = it },
                items = ingredients,
                onAdd = {
                    val value = ingredientInput.trim()
                    if (value.isNotEmpty()) {
                        ingredients = ingredients + value
                        ingredientInput = ""
                    }
                },
                onRemoveAt = { index -> ingredients = ingredients.filterIndexed { i, _ -> i != index } }
            )

            EditableListSection(
                title = "Pasos",
                inputLabel = "Añadir paso",
                placeholder = "Describe un paso de la preparación",
                input = stepInput,
                onInputChange = { stepInput = it },
                items = steps,
                onAdd = {
                    val value = stepInput.trim()
                    if (value.isNotEmpty()) {
                        steps = steps + value
                        stepInput = ""
                    }
                },
                onRemoveAt = { index -> steps = steps.filterIndexed { i, _ -> i != index } }
            )

            EditableListSection(
                title = "Recomendaciones",
                inputLabel = "Añadir recomendación",
                placeholder = "Ej.: Añade sal al agua de la pasta",
                input = recommendationInput,
                onInputChange = { recommendationInput = it },
                items = recommendations,
                onAdd = {
                    val value = recommendationInput.trim()
                    if (value.isNotEmpty()) {
                        recommendations = recommendations + value
                        recommendationInput = ""
                    }
                },
                onRemoveAt = { index -> recommendations = recommendations.filterIndexed { i, _ -> i != index } }
            )

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun EditableListSection(
    title: String,
    inputLabel: String,
    placeholder: String,
    input: String,
    onInputChange: (String) -> Unit,
    items: List<String>,
    onAdd: () -> Unit,
    onRemoveAt: (Int) -> Unit
) {
    val comic = LocalComicColors.current
    Text(title, style = MaterialTheme.typography.titleMedium, color = comic.ink)
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = input,
            onValueChange = onInputChange,
            label = { Text(inputLabel) },
            placeholder = { Text(placeholder) },
            trailingIcon = {
                DictationButton(
                    currentText = input,
                    onTextChange = onInputChange,
                    fieldDescription = inputLabel.lowercase()
                )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(6.dp))
        ComicButton(onClick = onAdd) { Text("Añadir") }
    }
    if (items.isEmpty()) {
        Text(
            "Sin elementos todavía",
            style = MaterialTheme.typography.bodySmall,
            color = comic.muted
        )
    } else {
        items.forEachIndexed { index, item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item,
                    style = MaterialTheme.typography.bodyMedium,
                    color = comic.ink,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { onRemoveAt(index) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Quitar $item",
                        tint = comic.danger
                    )
                }
            }
        }
    }
}
