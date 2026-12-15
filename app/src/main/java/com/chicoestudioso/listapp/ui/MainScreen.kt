package com.chicoestudioso.listapp.ui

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chicoestudioso.listapp.data.Goal
import com.chicoestudioso.listapp.data.GoalViewModel
import com.chicoestudioso.listapp.notifications.NotificationHelper
import com.chicoestudioso.listapp.ui.components.GoalCard
import com.chicoestudioso.listapp.ui.components.GoalEditorDialog
import com.chicoestudioso.listapp.ui.components.SettingsDialog
import com.chicoestudioso.listapp.ui.theme.Ink
import com.chicoestudioso.listapp.ui.theme.Paper
import com.chicoestudioso.listapp.ui.theme.PopBlue
import com.chicoestudioso.listapp.ui.theme.PopGreen
import com.chicoestudioso.listapp.ui.theme.PopPink
import com.chicoestudioso.listapp.ui.theme.PopYellow

enum class GoalFilter(val label: String) {
    ALL("Todas"),
    PENDING("Pendientes"),
    DONE("Hechas")
}

@Composable
fun MainScreen(viewModel: GoalViewModel = viewModel()) {
    val context = LocalContext.current
    val goals by viewModel.goals.collectAsState()

    var filter by rememberSaveable { mutableStateOf(GoalFilter.ALL) }
    var categoryFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Goal?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Goal?>(null) }

    val categories = remember(goals) { goals.map { it.category }.distinct().sorted() }

    val filtered = remember(goals, filter, categoryFilter) {
        goals
            .filter { goal ->
                val matchesFilter = when (filter) {
                    GoalFilter.ALL -> true
                    GoalFilter.PENDING -> !goal.completed
                    GoalFilter.DONE -> goal.completed
                }
                matchesFilter && (categoryFilter == null || goal.category == categoryFilter)
            }
            .sortedWith(
                compareBy<Goal> { it.completed }
                    .thenBy { it.dueDate ?: Long.MAX_VALUE }
                    .thenByDescending { it.priority.ordinal }
            )
    }

    Scaffold(
        containerColor = Paper,
        topBar = {
            ComicTopBar(
                onNotify = { NotificationHelper.showGoalsNotification(context, goals) },
                onSettings = { showSettings = true },
                onClearCompleted = { showClearConfirm = true }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editing = null
                    showEditor = true
                },
                containerColor = PopPink,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Añadir objetivo")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            StatsCard(goals)
            FiltersRow(
                filter = filter,
                onFilter = { filter = it },
                categories = categories,
                categoryFilter = categoryFilter,
                onCategory = { categoryFilter = it }
            )

            if (filtered.isEmpty()) {
                EmptyState()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { goal ->
                        GoalCard(
                            goal = goal,
                            onToggle = {
                                viewModel.toggleGoal(goal.id)
                                NotificationHelper.syncIfActive(context)
                            },
                            onEdit = {
                                editing = goal
                                showEditor = true
                            },
                            onDelete = { deleting = goal }
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        GoalEditorDialog(
            goal = editing,
            onDismiss = {
                showEditor = false
                editing = null
            },
            onSave = { goal ->
                if (editing == null) {
                    viewModel.addGoal(goal)
                } else {
                    viewModel.updateGoal(goal)
                }
                showEditor = false
                editing = null
                NotificationHelper.syncIfActive(context)
            }
        )
    }

    if (showSettings) {
        SettingsDialog(onDismiss = { showSettings = false })
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("¿Limpiar completados?") },
            text = { Text("Se eliminarán los objetivos que ya has marcado como hechos.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.clearCompleted()
                    showClearConfirm = false
                    NotificationHelper.syncIfActive(context)
                }) {
                    Text("Limpiar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancelar") }
            }
        )
    }

    deleting?.let { goal ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("¿Borrar objetivo?") },
            text = { Text("“${goal.title}” se eliminará para siempre.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteGoal(goal.id)
                    deleting = null
                    NotificationHelper.syncIfActive(context)
                }) {
                    Text("Borrar")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ComicTopBar(
    onNotify: () -> Unit,
    onSettings: () -> Unit,
    onClearCompleted: () -> Unit
) {
    TopAppBar(
        title = { Text("Mis Objetivos", style = MaterialTheme.typography.titleLarge) },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = PopYellow,
            titleContentColor = Ink,
            actionIconContentColor = Ink
        ),
        actions = {
            IconButton(onClick = onNotify) {
                Icon(Icons.Default.Notifications, contentDescription = "Mostrar notificación")
            }
            IconButton(onClick = onClearCompleted) {
                Icon(Icons.Default.Check, contentDescription = "Limpiar completados")
            }
            IconButton(onClick = onSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Ajustes")
            }
        }
    )
}

@Composable
private fun StatsCard(goals: List<Goal>) {
    val total = goals.size
    val done = goals.count { it.completed }
    val fraction = if (total == 0) 0f else done.toFloat() / total

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(2.dp, Ink),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Progreso",
                    style = MaterialTheme.typography.titleLarge,
                    color = Ink,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$done/$total",
                    style = MaterialTheme.typography.titleLarge,
                    color = PopBlue
                )
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp),
                color = PopGreen,
                trackColor = PopYellow.copy(alpha = 0.35f)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = when {
                    total == 0 -> "Aún no tienes objetivos. ¡Crea el primero! 💪"
                    done == total -> "¡Toma ya! Todos los objetivos completados 🎉"
                    else -> "${total - done} pendiente(s) por conquistar"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Ink.copy(alpha = 0.75f)
            )
        }
    }
}

@Composable
private fun FiltersRow(
    filter: GoalFilter,
    onFilter: (GoalFilter) -> Unit,
    categories: List<String>,
    categoryFilter: String?,
    onCategory: (String?) -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GoalFilter.entries.forEach { option ->
                FilterChip(
                    selected = filter == option,
                    onClick = { onFilter(option) },
                    label = { Text(option.label) }
                )
            }
        }

        if (categories.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = categoryFilter == null,
                    onClick = { onCategory(null) },
                    label = { Text("Todas las categorías") }
                )
                categories.forEach { category ->
                    FilterChip(
                        selected = categoryFilter == category,
                        onClick = { onCategory(category) },
                        label = { Text(category) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Star,
            contentDescription = null,
            tint = PopYellow,
            modifier = Modifier.size(72.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "¡Aquí no hay nada!",
            style = MaterialTheme.typography.headlineMedium,
            color = Ink
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Pulsa el botón + para apuntar un objetivo.",
            style = MaterialTheme.typography.bodyMedium,
            color = Ink.copy(alpha = 0.7f)
        )
    }
}
