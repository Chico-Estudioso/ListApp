package com.chicoestudioso.listapp.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.data.AiProject
import com.chicoestudioso.listapp.data.AiProjectStatus
import com.chicoestudioso.listapp.data.AppSettings
import com.chicoestudioso.listapp.data.Goal
import com.chicoestudioso.listapp.data.Note
import com.chicoestudioso.listapp.data.Recipe
import com.chicoestudioso.listapp.data.Recurrence
import com.chicoestudioso.listapp.data.RecurrenceSchedule
import com.chicoestudioso.listapp.ui.theme.ComicColors
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.ui.theme.onColor
import com.chicoestudioso.listapp.ui.theme.comicShadow
import com.chicoestudioso.listapp.ui.components.ComicTopAppBar
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class DayStat(val label: String, val count: Int)

private data class CategoryStat(val category: String, val total: Int, val done: Int)

private data class Achievement(
    val icon: String,
    val title: String,
    val description: String,
    val unlocked: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    goals: List<Goal>,
    notes: List<Note> = emptyList(),
    projects: List<AiProject> = emptyList(),
    recipes: List<Recipe> = emptyList(),
    onBack: () -> Unit
) {
    val comic = LocalComicColors.current
    val context = LocalContext.current
    BackHandler(onBack = onBack)

    val total = goals.size
    val done = goals.count { it.completed }
    val pending = total - done
    val habits = goals.filter { it.recurrence != Recurrence.NONE }
    val maxStreak = goals.maxOfOrNull { it.bestStreak } ?: 0
    val totalCompletions = goals.sumOf { it.completionLog.size }

    val week = remember(goals) { buildWeekStats(goals) }
    val categories = remember(goals) { buildCategoryStats(goals) }
    val maxWeek = week.maxOfOrNull { it.count } ?: 0
    val focusSessions = remember { AppSettings.focusTotalSessions(context) }
    val focusMinutes = remember { AppSettings.focusTotalMinutes(context) }
    val cookedTotal = recipes.sumOf { it.cookCount }
    val doneProjects = projects.count { it.status == AiProjectStatus.DONE }
    val weekCompletions = remember(goals) { countCompletionsSince(goals, 7) }
    val monthCompletions = remember(goals) { countCompletionsSince(goals, 30) }
    val weekRecipes = remember(recipes) { countRecipesCookedSince(recipes, 7) }
    val monthRecipes = remember(recipes) { countRecipesCookedSince(recipes, 30) }
    val achievements = remember(goals, notes, projects, recipes, maxStreak, totalCompletions, focusSessions, cookedTotal, doneProjects) {
        buildAchievements(
            goals = goals,
            notes = notes,
            projects = projects,
            recipes = recipes,
            maxStreak = maxStreak,
            totalCompletions = totalCompletions,
            focusSessions = focusSessions,
            cookedTotal = cookedTotal,
            doneProjects = doneProjects
        )
    }
    val unlockedAchievements = achievements.count { it.unlocked }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            ComicTopAppBar(
                title = { Text("Estadísticas", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .comicShadow(comic.ink, RoundedCornerShape(22.dp), 4.dp, 4.dp),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(2.dp, comic.ink),
                colors = CardDefaults.cardColors(containerColor = comic.card),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile("Objetivos", total.toString(), comic.blue, comic, Modifier.weight(1f))
                        StatTile("Completados", done.toString(), comic.green, comic, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile("Pendientes", pending.toString(), comic.orange, comic, Modifier.weight(1f))
                        StatTile("Racha máxima", "🔥 $maxStreak", comic.pink, comic, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile("Hábitos", habits.size.toString(), comic.purple, comic, Modifier.weight(1f))
                        StatTile("Completados totales", totalCompletions.toString(), comic.green, comic, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile("Enfoque", "$focusSessions sesiones", comic.blue, comic, Modifier.weight(1f))
                        StatTile("Minutos enfoque", focusMinutes.toString(), comic.orange, comic, Modifier.weight(1f))
                    }
                }
            }

            SectionCard("Resumen semanal y mensual", comic) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Esta semana: $weekCompletions objetivo(s) completado(s) · $weekRecipes receta(s) cocinada(s)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = comic.ink
                    )
                    Text(
                        "Últimos 30 días: $monthCompletions objetivo(s) completado(s) · $monthRecipes receta(s) cocinada(s)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = comic.ink
                    )
                    Text(
                        "Logros desbloqueados: $unlockedAchievements de ${achievements.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = comic.muted
                    )
                }
            }

            SectionCard("Logros ($unlockedAchievements/${achievements.size})", comic) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    achievements.forEach { achievement ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (achievement.unlocked) {
                                        comic.green.copy(alpha = 0.14f)
                                    } else {
                                        comic.muted.copy(alpha = 0.10f)
                                    },
                                    RoundedCornerShape(14.dp)
                                )
                                .padding(10.dp)
                                .semantics(mergeDescendants = true) {
                                    contentDescription =
                                        "${achievement.title}: ${achievement.description}. " +
                                        if (achievement.unlocked) "Desbloqueado" else "Bloqueado"
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                achievement.icon,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    achievement.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (achievement.unlocked) comic.ink else comic.muted,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    achievement.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = comic.muted
                                )
                            }
                            Text(
                                if (achievement.unlocked) "✅" else "🔒",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }

            SectionCard("Últimos 7 días", comic) {
                if (week.all { it.count == 0 }) {
                    Text(
                        "Todavía no has completado objetivos esta semana.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = comic.muted
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        week.forEach { stat ->
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Text(
                                    stat.count.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = comic.ink
                                )
                                Spacer(Modifier.height(4.dp))
                                val barHeight = if (maxWeek == 0) 6.dp else (8 + 72 * stat.count / maxWeek).dp
                                Box(
                                    modifier = Modifier
                                        .width(18.dp)
                                        .height(barHeight)
                                        .background(
                                            if (stat.count > 0) comic.green else comic.muted.copy(alpha = 0.3f),
                                            RoundedCornerShape(6.dp)
                                        )
                                        .semantics {
                                            contentDescription =
                                                "${stat.label}: ${stat.count} completado(s)"
                                        }
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    stat.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = comic.muted
                                )
                            }
                        }
                    }
                }
            }

            SectionCard("Por categoría", comic) {
                if (categories.isEmpty()) {
                    Text(
                        "Añade objetivos para ver el desglose.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = comic.muted
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        categories.forEach { stat ->
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        stat.category,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = comic.ink,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        "${stat.done}/${stat.total}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = comic.muted
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { if (stat.total == 0) 0f else stat.done.toFloat() / stat.total },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .semantics {
                                            contentDescription =
                                                "${stat.category}: ${stat.done} de ${stat.total} completados"
                                        },
                                    color = comic.green,
                                    trackColor = comic.yellow.copy(alpha = 0.3f)
                                )
                            }
                        }
                    }
                }
            }

            if (habits.isNotEmpty()) {
                SectionCard("Rachas de hábitos", comic) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        habits.sortedByDescending { it.streak }.forEach { goal ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.semantics(mergeDescendants = true) {
                                    contentDescription =
                                        "${goal.title}, ${RecurrenceSchedule.label(goal)}. Racha actual ${goal.streak}, mejor racha ${goal.bestStreak}"
                                }
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        goal.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = comic.ink,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        RecurrenceSchedule.label(goal),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = comic.muted
                                    )
                                }
                                Text(
                                    "🔥 ${goal.streak} (mejor ${goal.bestStreak})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = comic.pink,
                                    fontWeight = FontWeight.Bold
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
private fun StatTile(label: String, value: String, accent: Color, comic: ComicColors, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(accent.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
            .padding(12.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "$label: $value"
            }
    ) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = accent)
        Text(label, style = MaterialTheme.typography.bodySmall, color = comic.muted)
    }
}

@Composable
private fun SectionCard(
    title: String,
    comic: ComicColors,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .comicShadow(comic.ink, RoundedCornerShape(22.dp), 4.dp, 4.dp),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(2.5.dp, comic.ink),
        colors = CardDefaults.cardColors(containerColor = comic.card),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = comic.ink)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

private fun buildWeekStats(goals: List<Goal>): List<DayStat> {
    val labelFormat = SimpleDateFormat("EEE", Locale.getDefault())
    val todayStart = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val result = mutableListOf<DayStat>()
    for (offset in 6 downTo 0) {
        val dayStart = Calendar.getInstance().apply {
            timeInMillis = todayStart.timeInMillis
            add(Calendar.DAY_OF_YEAR, -offset)
        }.timeInMillis
        val dayEnd = Calendar.getInstance().apply {
            timeInMillis = dayStart
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        val count = goals.sumOf { goal ->
            goal.completionLog.count { it in dayStart until dayEnd }
        }
        result.add(DayStat(labelFormat.format(Date(dayStart)), count))
    }
    return result
}

private fun countCompletionsSince(goals: List<Goal>, days: Int): Int {
    val start = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_YEAR, -(days - 1))
    }.timeInMillis
    return goals.sumOf { goal -> goal.completionLog.count { it >= start } }
}

private fun countRecipesCookedSince(recipes: List<Recipe>, days: Int): Int {
    val start = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_YEAR, -(days - 1))
    }.timeInMillis
    return recipes.count { recipe -> (recipe.lastCookedAt ?: 0L) >= start }
}

private fun buildAchievements(
    goals: List<Goal>,
    notes: List<Note>,
    projects: List<AiProject>,
    recipes: List<Recipe>,
    maxStreak: Int,
    totalCompletions: Int,
    focusSessions: Int,
    cookedTotal: Int,
    doneProjects: Int
): List<Achievement> = listOf(
    Achievement(
        icon = "🎯",
        title = "Primer objetivo",
        description = "Completa tu primer objetivo",
        unlocked = totalCompletions >= 1 || goals.any { it.completed }
    ),
    Achievement(
        icon = "🔥",
        title = "Racha de 3",
        description = "Alcanza una racha de 3 días o semanas seguidas",
        unlocked = maxStreak >= 3
    ),
    Achievement(
        icon = "🏆",
        title = "Racha de 7",
        description = "Alcanza una racha de 7 días o semanas seguidas",
        unlocked = maxStreak >= 7
    ),
    Achievement(
        icon = "💪",
        title = "Constancia",
        description = "Registra 10 objetivos completados",
        unlocked = totalCompletions >= 10
    ),
    Achievement(
        icon = "📝",
        title = "Organizador",
        description = "Crea al menos 5 notas",
        unlocked = notes.size >= 5
    ),
    Achievement(
        icon = "🍳",
        title = "Cocinillas",
        description = "Cocina una receta al menos una vez",
        unlocked = cookedTotal >= 1
    ),
    Achievement(
        icon = "👨‍🍳",
        title = "Chef",
        description = "Cocina recetas un total de 5 veces",
        unlocked = cookedTotal >= 5
    ),
    Achievement(
        icon = "📚",
        title = "Recetario",
        description = "Guarda al menos 3 recetas",
        unlocked = recipes.size >= 3
    ),
    Achievement(
        icon = "🤖",
        title = "Proyecto terminado",
        description = "Completa un proyecto IA",
        unlocked = doneProjects >= 1
    ),
    Achievement(
        icon = "⏳",
        title = "Modo enfoque",
        description = "Completa tu primera sesión de enfoque",
        unlocked = focusSessions >= 1
    )
)

private fun buildCategoryStats(goals: List<Goal>): List<CategoryStat> {
    return goals
        .groupBy { it.category.ifBlank { "General" } }
        .map { (category, list) -> CategoryStat(category, list.size, list.count { it.completed }) }
        .sortedWith(compareByDescending<CategoryStat> { it.total }.thenBy { it.category })
}
