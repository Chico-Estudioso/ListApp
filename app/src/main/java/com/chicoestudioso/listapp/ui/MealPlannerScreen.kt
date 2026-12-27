package com.chicoestudioso.listapp.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.data.MealPlanDates
import com.chicoestudioso.listapp.data.MealPlanEntry
import com.chicoestudioso.listapp.data.Recipe
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.ui.theme.onColor
import com.chicoestudioso.listapp.ui.theme.comicShadow
import com.chicoestudioso.listapp.ui.components.ComicAlertDialog
import com.chicoestudioso.listapp.ui.components.ComicButton
import com.chicoestudioso.listapp.ui.components.ComicOutlinedButton
import com.chicoestudioso.listapp.ui.components.ComicTopAppBar
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealPlannerScreen(
    recipes: List<Recipe>,
    mealPlan: List<MealPlanEntry>,
    onAssign: (String, String) -> Unit,
    onRemove: (String) -> Unit,
    onMarkCooked: (String) -> Unit,
    onCreateNote: (String, List<String>) -> Unit,
    onCreateGoal: (String, List<String>) -> Unit,
    onBack: () -> Unit
) {
    val comic = LocalComicColors.current
    val context = LocalContext.current
    val weekDays = remember { MealPlanDates.weekDays() }
    var pickingDate by remember { mutableStateOf<String?>(null) }
    var pickerQuery by remember { mutableStateOf("") }

    val recipeById = remember(recipes) { recipes.associateBy { it.id } }
    val planByDate = remember(mealPlan) { mealPlan.associateBy { it.date } }
    val plannedRecipes = remember(mealPlan, recipes) {
        mealPlan.mapNotNull { recipeById[it.recipeId] }.distinctBy { it.id }
    }
    val shoppingList = remember(plannedRecipes) {
        plannedRecipes.flatMap { it.ingredients }.map { it.trim() }.filter { it.isNotBlank() }.distinct()
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            ComicTopAppBar(
                title = { Text("Menú semanal", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver al recetario")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = comic.yellow,
                    titleContentColor = comic.onColor(comic.yellow),
                    navigationIconContentColor = comic.onColor(comic.yellow)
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
            Text(
                "Planifica qué receta cocinar cada día de esta semana. La lista de la compra se genera automáticamente.",
                style = MaterialTheme.typography.bodySmall,
                color = comic.muted
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .comicShadow(comic.ink, RoundedCornerShape(20.dp), 4.dp, 4.dp),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(2.5.dp, comic.ink),
                colors = CardDefaults.cardColors(containerColor = comic.card),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Lista de la compra de la semana (${shoppingList.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = comic.ink,
                        fontWeight = FontWeight.Bold
                    )
                    if (shoppingList.isEmpty()) {
                        Text(
                            "Añade recetas al menú para generar la lista de la compra.",
                            style = MaterialTheme.typography.bodySmall,
                            color = comic.muted
                        )
                    } else {
                        Text(
                            shoppingList.take(12).joinToString(" · ") { "• $it" } +
                                if (shoppingList.size > 12) " · +${shoppingList.size - 12} más" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = comic.ink
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ComicOutlinedButton(
                                onClick = {
                                    val clipboard =
                                        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(
                                        ClipData.newPlainText(
                                            "Lista de la compra semanal",
                                            shoppingList.joinToString("\n") { "• $it" }
                                        )
                                    )
                                    Toast.makeText(context, "Lista semanal copiada", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Copiar")
                            }
                            ComicButton(
                                onClick = { onCreateNote("Compra semanal", shoppingList) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("A nota")
                            }
                        }
                        ComicOutlinedButton(
                            onClick = { onCreateGoal("Compra semanal", shoppingList) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Crear objetivo con subtareas")
                        }
                    }
                }
            }

            weekDays.forEach { (date, _) ->
                val entry = planByDate[date]
                val recipe = entry?.let { recipeById[it.recipeId] }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .comicShadow(comic.ink, RoundedCornerShape(18.dp), 3.dp, 3.dp),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(2.dp, comic.ink),
                    colors = CardDefaults.cardColors(containerColor = comic.card),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            MealPlanDates.displayName(date).replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.titleMedium,
                            color = comic.blue,
                            fontWeight = FontWeight.Bold
                        )
                        if (recipe == null) {
                            Text(
                                "Sin receta asignada",
                                style = MaterialTheme.typography.bodySmall,
                                color = comic.muted
                            )
                            ComicOutlinedButton(
                                onClick = {
                                    pickerQuery = ""
                                    pickingDate = date
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Añadir receta")
                            }
                        } else {
                            Text(
                                recipe.title.ifBlank { "Receta sin título" },
                                style = MaterialTheme.typography.bodyLarge,
                                color = comic.ink,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (recipe.ingredients.isNotEmpty()) {
                                Text(
                                    "🛒 ${recipe.ingredients.size} ingredientes · 👣 ${recipe.steps.size} pasos",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = comic.muted
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ComicButton(
                                    onClick = { onMarkCooked(recipe.id) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("✅ Cocinada")
                                }
                                ComicOutlinedButton(
                                    onClick = {
                                        pickerQuery = ""
                                        pickingDate = date
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Cambiar")
                                }
                                IconButton(onClick = { onRemove(date) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Quitar receta de este día",
                                        tint = comic.danger
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    pickingDate?.let { date ->
        val filtered = recipes
            .filter { it.title.lowercase().contains(pickerQuery.trim().lowercase()) }
            .sortedBy { it.title.lowercase() }
        ComicAlertDialog(
            onDismissRequest = { pickingDate = null },
            title = { Text("Elegir receta para ${MealPlanDates.displayName(date)}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pickerQuery,
                        onValueChange = { pickerQuery = it },
                        label = { Text("Buscar receta") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (recipes.isEmpty()) {
                        Text(
                            "Todavía no tienes recetas. Crea alguna primero.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = comic.muted
                        )
                    } else if (filtered.isEmpty()) {
                        Text(
                            "Sin resultados para esa búsqueda.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = comic.muted
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp)
                        ) {
                            items(filtered, key = { it.id }) { recipe ->
                                TextButton(
                                    onClick = {
                                        onAssign(date, recipe.id)
                                        pickingDate = null
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        recipe.title.ifBlank { "Receta sin título" },
                                        color = comic.ink
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickingDate = null }) { Text("Cerrar") }
            }
        )
    }
}
