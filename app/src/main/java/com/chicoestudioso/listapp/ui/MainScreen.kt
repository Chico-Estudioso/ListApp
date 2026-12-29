package com.chicoestudioso.listapp.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chicoestudioso.listapp.actions.OcrHelper
import com.chicoestudioso.listapp.actions.QuickAction
import com.chicoestudioso.listapp.actions.QuickActionExecutor
import com.chicoestudioso.listapp.actions.SharedPayload
import com.chicoestudioso.listapp.claude.ClaudeUsageRepository
import com.chicoestudioso.listapp.claude.ClaudeUsageService
import com.chicoestudioso.listapp.data.AiProjectJson
import com.chicoestudioso.listapp.data.AiProjectViewModel
import com.chicoestudioso.listapp.data.AiTemplateJson
import com.chicoestudioso.listapp.data.AiTemplateViewModel
import com.chicoestudioso.listapp.data.AppSettings
import com.chicoestudioso.listapp.data.BackupData
import com.chicoestudioso.listapp.data.BackupJson
import com.chicoestudioso.listapp.data.BackupMerger
import com.chicoestudioso.listapp.data.BackupSettings
import com.chicoestudioso.listapp.data.CustomTheme
import com.chicoestudioso.listapp.data.Goal
import com.chicoestudioso.listapp.data.GoalJson
import com.chicoestudioso.listapp.data.GuideJson
import com.chicoestudioso.listapp.data.GoalViewModel
import com.chicoestudioso.listapp.data.GuideViewModel
import com.chicoestudioso.listapp.data.Note
import com.chicoestudioso.listapp.data.NoteJson
import com.chicoestudioso.listapp.data.TrashEntry
import com.chicoestudioso.listapp.data.NoteCheckItem
import com.chicoestudioso.listapp.data.NoteColor
import com.chicoestudioso.listapp.data.NoteViewModel
import com.chicoestudioso.listapp.data.PortfolioViewModel
import com.chicoestudioso.listapp.data.RecipeJson
import com.chicoestudioso.listapp.data.RecipeViewModel
import com.chicoestudioso.listapp.data.SubTask
import com.chicoestudioso.listapp.data.TrashType
import com.chicoestudioso.listapp.data.ThemeMode
import com.chicoestudioso.listapp.notifications.NotificationHelper
import com.chicoestudioso.listapp.repos.RepoNewsViewModel
import com.chicoestudioso.listapp.ui.components.FocusDialog
import com.chicoestudioso.listapp.ui.components.GlobalSearchDialog
import com.chicoestudioso.listapp.ui.components.GoalCard
import com.chicoestudioso.listapp.ui.components.GoalEditorDialog
import com.chicoestudioso.listapp.ui.components.QuickActionButton
import com.chicoestudioso.listapp.ui.components.QuickActionDialog
import com.chicoestudioso.listapp.ui.components.SettingsDialog
import com.chicoestudioso.listapp.ui.components.SubtasksDialog
import com.chicoestudioso.listapp.ui.components.ThemePickerDialog
import com.chicoestudioso.listapp.ui.components.ThemeQuickButton
import com.chicoestudioso.listapp.ui.components.UpdateAvailableDialog
import com.chicoestudioso.listapp.ui.theme.ComicPalette
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.ui.theme.onColor
import com.chicoestudioso.listapp.ui.theme.LocalCompactMode
import com.chicoestudioso.listapp.ui.theme.comicInkLine
import com.chicoestudioso.listapp.ui.theme.comicShadow
import com.chicoestudioso.listapp.updates.AppUpdater
import com.chicoestudioso.listapp.updates.UpdateInfo
import com.chicoestudioso.listapp.ui.components.ComicAlertDialog
import com.chicoestudioso.listapp.ui.components.ComicButton
import com.chicoestudioso.listapp.ui.components.ComicFloatingActionButton
import com.chicoestudioso.listapp.ui.components.ComicTopAppBar

enum class GoalFilter(val label: String) {
    ALL("Todas"),
    PENDING("Pendientes"),
    DONE("Hechas")
}

enum class SortMode(val label: String) {
    MANUAL("Manual"),
    PRIORITY("Prioridad"),
    DUE_DATE("Fecha"),
    TITLE("Título")
}

enum class MainTab(val label: String) {
    GOALS("Objetivos"),
    NOTES("Notas"),
    AI("Proyectos"),
    RECIPES("Recetas"),
    GUIDES("Guías"),
    REPOS("Repos")
}

@Composable
fun MainScreen(
    darkMode: Boolean,
    palette: ComicPalette,
    customTheme: CustomTheme,
    compactMode: Boolean,
    largeText: Boolean,
    highContrast: Boolean,
    themeMode: ThemeMode = ThemeMode.MANUAL,
    themeDarkStart: Int = 20 * 60,
    themeLightStart: Int = 7 * 60,
    onThemeChange: (Boolean, ComicPalette) -> Unit,
    onThemeModeChange: (ThemeMode, Int, Int) -> Unit = { _, _, _ -> },
    onSettingsRestored: () -> Unit = {},
    onCustomThemeChange: (CustomTheme) -> Unit,
    onCompactModeChange: (Boolean) -> Unit,
    onAccessibilityChange: (Boolean, Boolean) -> Unit,
    viewModel: GoalViewModel = viewModel(),
    noteViewModel: NoteViewModel = viewModel(),
    aiProjectViewModel: AiProjectViewModel = viewModel(),
    aiTemplateViewModel: AiTemplateViewModel = viewModel(),
    recipeViewModel: RecipeViewModel = viewModel(),
    guideViewModel: GuideViewModel = viewModel(),
    portfolioViewModel: PortfolioViewModel = viewModel(),
    repoViewModel: RepoNewsViewModel = viewModel(),
    openReposRequest: Boolean = false,
    onOpenReposHandled: () -> Unit = {},
    // Contador que incrementa cada toque del widget: al cambiar, abre el diálogo con dictado automático.
    openQuickActionRequestId: Int = 0,
    sharedPayload: SharedPayload? = null,
    onSharedPayloadHandled: () -> Unit = {}
) {
    val context = LocalContext.current
    val comic = LocalComicColors.current
    val portfolioState by portfolioViewModel.state.collectAsState()
    val repoState by repoViewModel.state.collectAsState()
    val goals by viewModel.goals.collectAsState()
    val notes by noteViewModel.notes.collectAsState()
    val aiProjects by aiProjectViewModel.projects.collectAsState()
    val aiTemplates by aiTemplateViewModel.templates.collectAsState()
    val recipes by recipeViewModel.recipes.collectAsState()
    val guides by guideViewModel.guides.collectAsState()
    val mealPlan by recipeViewModel.mealPlan.collectAsState()

    var tab by rememberSaveable { mutableStateOf(MainTab.GOALS) }
    val tabHistory = remember { mutableStateListOf<MainTab>() }
    val selectTab: (MainTab) -> Unit = { newTab ->
        if (newTab != tab) {
            tabHistory.add(tab)
            if (tabHistory.size > 20) tabHistory.removeAt(0)
            tab = newTab
        }
    }
    BackHandler(enabled = tabHistory.isNotEmpty()) {
        tab = tabHistory.removeAt(tabHistory.lastIndex)
    }
    var filter by rememberSaveable { mutableStateOf(GoalFilter.ALL) }
    var categoryFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var sortMode by rememberSaveable { mutableStateOf(SortMode.MANUAL) }
    var showStats by rememberSaveable { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Goal?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showFocusDialog by remember { mutableStateOf(false) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var showForum by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Goal?>(null) }
    var subtasksGoalId by remember { mutableStateOf<String?>(null) }
    var pendingNoteId by remember { mutableStateOf<String?>(null) }
    var pendingProjectId by remember { mutableStateOf<String?>(null) }
    var pendingRecipeId by remember { mutableStateOf<String?>(null) }
    var pendingGuideId by remember { mutableStateOf<String?>(null) }
    var pendingBackup by remember { mutableStateOf<BackupData?>(null) }
    var pendingBackupConflict by remember { mutableStateOf(false) }
    var pendingBackupSource by remember { mutableStateOf("") }
    var autoUpdateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    var showQuickAction by remember { mutableStateOf(false) }
    var quickActionInitialText by remember { mutableStateOf("") }
    var quickActionImageUri by remember { mutableStateOf<Uri?>(null) }
    var quickActionSession by remember { mutableStateOf(0) }
    var ocrLoading by remember { mutableStateOf(false) }
    var quickActionAutoStart by remember { mutableStateOf(false) }

    val openQuickAction: (String, Uri?) -> Unit = { text, imageUri ->
        quickActionInitialText = text
        quickActionImageUri = imageUri
        quickActionSession += 1
        showQuickAction = true
    }

    // Si se abrió la app desde el widget de acción rápida por voz, muestra el diálogo
    // con el micrófono activado automáticamente.
    LaunchedEffect(openQuickActionRequestId) {
        if (openQuickActionRequestId > 0) {
            quickActionAutoStart = true
            openQuickAction("", null)
        }
    }

    val saveQuickNote: (QuickAction.CreateNote, Uri?) -> Unit = { note, imageUri ->
        val attachment = imageUri?.let { noteViewModel.importAttachment(it) }
        noteViewModel.saveNote(
            Note(
                title = note.title,
                content = note.content,
                attachments = listOfNotNull(attachment),
                color = if (attachment != null) NoteColor.YELLOW else NoteColor.DEFAULT
            )
        )
        selectTab(MainTab.NOTES)
        Toast.makeText(
            context,
            if (attachment != null) "Nota creada con imagen" else "Nota creada",
            Toast.LENGTH_SHORT
        ).show()
        quickActionImageUri = null
    }

    val executeQuickAction: (QuickAction) -> Unit = { action ->
        when (action) {
            is QuickAction.CreateGoal -> {
                viewModel.addGoal(
                    Goal(
                        title = action.title,
                        dueDate = action.dueDate,
                        reminderAt = action.reminderAt
                    )
                )
                selectTab(MainTab.GOALS)
                Toast.makeText(
                    context,
                    if (action.reminderAt != null) {
                        "Recordatorio creado: ${action.title}"
                    } else {
                        "Objetivo creado: ${action.title}"
                    },
                    Toast.LENGTH_SHORT
                ).show()
            }
            is QuickAction.CreateNote -> saveQuickNote(action, quickActionImageUri)
            else -> {
                val outcome = QuickActionExecutor.execute(context, action)
                Toast.makeText(
                    context,
                    outcome.message,
                    if (outcome.success) Toast.LENGTH_SHORT else Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    LaunchedEffect(sharedPayload) {
        val payload = sharedPayload ?: return@LaunchedEffect
        when (payload) {
            is SharedPayload.Text -> {
                openQuickAction(payload.text.trim(), null)
                onSharedPayloadHandled()
            }
            is SharedPayload.Image -> {
                ocrLoading = true
                val recognized = runCatching { OcrHelper.recognizeText(context, payload.uri) }
                    .getOrNull()
                    .orEmpty()
                    .trim()
                ocrLoading = false
                openQuickAction(recognized, payload.uri)
                onSharedPayloadHandled()
                if (recognized.isBlank()) {
                    Toast.makeText(
                        context,
                        "No se reconoció texto en la imagen; puedes guardarla como nota",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    val createNoteFromList: (String, List<String>) -> Unit = { title, items ->
        val clean = items.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (clean.isNotEmpty()) {
            noteViewModel.saveNote(
                Note(
                    title = title,
                    isChecklist = true,
                    checklist = clean.map { NoteCheckItem(text = it) },
                    color = NoteColor.YELLOW,
                    tags = listOf("receta", "compra")
                )
            )
            Toast.makeText(
                context,
                "Nota creada con ${clean.size} elemento(s)",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val createGoalFromList: (String, List<String>) -> Unit = { title, items ->
        val clean = items.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (clean.isNotEmpty()) {
            viewModel.addGoal(
                Goal(
                    title = title,
                    category = "Compras",
                    subtasks = clean.map { SubTask(title = it) },
                    tags = listOf("receta", "compra")
                )
            )
            Toast.makeText(
                context,
                "Objetivo creado con ${clean.size} subtarea(s)",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    LaunchedEffect(showSettings) {
        if (showSettings) portfolioViewModel.syncSession()
    }

    LaunchedEffect(Unit) {
        val info = runCatching { AppUpdater.checkForUpdate(context) }.getOrNull()
        if (info != null && AppSettings.dismissedUpdateTag(context) != info.tag) {
            autoUpdateInfo = info
        }
    }

    LaunchedEffect(Unit) {
        if (ClaudeUsageRepository.isEnabled(context)) {
            runCatching { ClaudeUsageService.refreshIfStale(context, 5 * 60_000L) }
        }
    }

    LaunchedEffect(openReposRequest) {
        if (openReposRequest) {
            selectTab(MainTab.REPOS)
            onOpenReposHandled()
        }
    }

    val localSnapshot: () -> BackupData = {
        BackupData(
            goals = goals,
            notes = notes,
            aiProjects = aiProjects,
            aiTemplates = aiTemplates,
            recipes = recipes,
            mealPlan = mealPlan,
            guides = guides,
            settings = BackupSettings.capture(context),
            exportedAt = System.currentTimeMillis()
        )
    }

    val applyBackup: (BackupData) -> Unit = { imported ->
        viewModel.replaceAll(imported.goals)
        noteViewModel.replaceAll(imported.notes)
        aiProjectViewModel.replaceAll(imported.aiProjects)
        imported.aiTemplates?.let { aiTemplateViewModel.replaceAll(it) }
        imported.recipes?.let { recipeViewModel.replaceAll(it) }
        imported.mealPlan?.let { recipeViewModel.replaceMealPlan(it) }
        imported.guides?.let { guideViewModel.replaceAll(it) }
        imported.settings?.apply(context)
        onSettingsRestored()
    }

    val restoreTrashEntry: (TrashEntry) -> Boolean = { entry ->
        when (entry.type) {
            TrashType.GOAL -> GoalJson.decode(entry.payload).firstOrNull()?.let {
                viewModel.restoreGoal(it)
                true
            } ?: false
            TrashType.NOTE -> NoteJson.decode(entry.payload).firstOrNull()?.let {
                noteViewModel.restoreNote(it)
                true
            } ?: false
            TrashType.RECIPE -> RecipeJson.decode(entry.payload).firstOrNull()?.let {
                recipeViewModel.restoreRecipe(it)
                true
            } ?: false
            TrashType.GUIDE -> GuideJson.decode(entry.payload).firstOrNull()?.let {
                guideViewModel.restore(it)
                true
            } ?: false
            TrashType.AI_PROJECT -> AiProjectJson.decode(entry.payload).firstOrNull()?.let {
                aiProjectViewModel.restoreProject(it)
                true
            } ?: false
            TrashType.AI_TEMPLATE -> AiTemplateJson.decode(entry.payload).firstOrNull()?.let {
                aiTemplateViewModel.saveTemplate(it)
                true
            } ?: false
        }
    }

    val stageBackup: (BackupData, String) -> Unit = { imported, source ->
        val materialized = BackupJson.materializeAttachments(context, imported)
        val local = localSnapshot()
        val conflict = BackupMerger.hasConflict(
            BackupMerger.latestChangeAt(local),
            materialized.exportedAt,
            AppSettings.listAppLastSyncAt(context)
        ) || (
            materialized.exportedAt != null &&
                materialized.exportedAt < BackupMerger.latestChangeAt(local)
            )
        pendingBackup = materialized
        pendingBackupSource = source
        pendingBackupConflict = conflict
    }

    val currentBackupJson: (Long?) -> String = { maxAttachmentBytes ->
        BackupJson.buildFromContext(
            context = context,
            goals = goals,
            notes = notes,
            aiProjects = aiProjects,
            aiTemplates = aiTemplates,
            recipes = recipes,
            mealPlan = mealPlan,
            guides = guides,
            includeAttachments = true,
            maxDecodedAttachmentBytes = maxAttachmentBytes
        )
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val result = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    output.write(
                        BackupJson.encode(goals, notes, aiProjects, aiTemplates, recipes, mealPlan, guides)
                            .toByteArray(Charsets.UTF_8)
                    )
                } ?: error("Sin salida")
            }
            Toast.makeText(
                context,
                if (result.isSuccess) {
                    "Copia exportada (datos, ajustes y adjuntos)"
                } else {
                    "No se pudo exportar"
                },
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val imported = runCatching {
                context.contentResolver.openInputStream(uri)
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    ?.let { BackupJson.decode(it) }
            }.getOrNull()
            if (imported == null) {
                Toast.makeText(context, "Archivo no válido", Toast.LENGTH_SHORT).show()
            } else {
                stageBackup(imported, "archivo")
            }
        }
    }

    val categories = remember(goals) { goals.map { it.category }.distinct().sorted() }
    val filtered = remember(goals, filter, categoryFilter, query, sortMode) {
        val base = goals.filter { goal ->
            val matchesFilter = when (filter) {
                GoalFilter.ALL -> true
                GoalFilter.PENDING -> !goal.completed
                GoalFilter.DONE -> goal.completed
            }
            val matchesCategory = categoryFilter == null || goal.category == categoryFilter
            matchesFilter && matchesCategory && matchesQuery(goal, query)
        }
        when (sortMode) {
            SortMode.MANUAL -> base.sortedBy { it.order }
            SortMode.PRIORITY -> base.sortedWith(
                compareBy<Goal> { it.completed }
                    .thenByDescending { it.priority.ordinal }
                    .thenBy { it.dueDate ?: Long.MAX_VALUE }
            )
            SortMode.DUE_DATE -> base.sortedWith(
                compareBy<Goal> { it.completed }
                    .thenBy { it.dueDate ?: Long.MAX_VALUE }
            )
            SortMode.TITLE -> base.sortedWith(
                compareBy<Goal> { it.completed }
                    .thenBy { it.title.lowercase() }
            )
        }
    }

    if (showStats) {
        StatsScreen(
            goals = goals,
            notes = notes,
            projects = aiProjects,
            recipes = recipes,
            onBack = { showStats = false }
        )
        return
    }

    if (showForum) {
        ForumScreen(onBack = { showForum = false })
        return
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar(
                modifier = Modifier.comicInkLine(comic.ink, atTop = true),
                containerColor = comic.card
            ) {
                val itemColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = comic.onColor(comic.yellow),
                    selectedTextColor = comic.ink,
                    indicatorColor = comic.yellow,
                    unselectedIconColor = comic.muted,
                    unselectedTextColor = comic.muted
                )
                NavigationBarItem(
                    selected = tab == MainTab.GOALS,
                    onClick = { selectTab(MainTab.GOALS) },
                    icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                    label = { Text(MainTab.GOALS.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = itemColors
                )
                NavigationBarItem(
                    selected = tab == MainTab.NOTES,
                    onClick = { selectTab(MainTab.NOTES) },
                    icon = { Icon(Icons.Default.Edit, contentDescription = null) },
                    label = { Text(MainTab.NOTES.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = itemColors
                )
                NavigationBarItem(
                    selected = tab == MainTab.AI,
                    onClick = { selectTab(MainTab.AI) },
                    icon = { Icon(Icons.Default.Build, contentDescription = null) },
                    label = { Text(MainTab.AI.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = itemColors
                )
                NavigationBarItem(
                    selected = tab == MainTab.RECIPES,
                    onClick = { selectTab(MainTab.RECIPES) },
                    icon = { Icon(Icons.Default.Favorite, contentDescription = null) },
                    label = { Text(MainTab.RECIPES.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = itemColors
                )
                NavigationBarItem(
                    selected = tab == MainTab.GUIDES,
                    onClick = { selectTab(MainTab.GUIDES) },
                    icon = { Icon(Icons.Default.Info, contentDescription = null) },
                    label = { Text(MainTab.GUIDES.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = itemColors
                )
                NavigationBarItem(
                    selected = tab == MainTab.REPOS,
                    onClick = { selectTab(MainTab.REPOS) },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (repoState.unreadCount > 0) {
                                    Badge(
                                        containerColor = comic.pink,
                                        contentColor = comic.onColor(comic.pink)
                                    ) {
                                        Text(
                                            if (repoState.unreadCount > 99) "99+" else repoState.unreadCount.toString()
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = null)
                        }
                    },
                    label = { Text(MainTab.REPOS.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = itemColors
                )
            }
        }
    ) { rootPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(rootPadding)
        ) {
            when (tab) {
                MainTab.GOALS -> {
                    Scaffold(
                        containerColor = Color.Transparent,
                        topBar = {
                            ComicTopBar(
                                onQuickAction = { openQuickAction("", null) },
                                onNotify = { NotificationHelper.showGoalsNotification(context, goals) },
                                onStats = { showStats = true },
                                onThemePicker = { showThemePicker = true },
                                onSettings = { showSettings = true },
                                onGlobalSearch = { showGlobalSearch = true },
                                onFocus = { showFocusDialog = true },
                                onClearCompleted = { showClearConfirm = true }
                            )
                        },
                        floatingActionButton = {
                            ComicFloatingActionButton(
                                onClick = {
                                    editing = null
                                    showEditor = true
                                },
                                containerColor = comic.pink,
                                contentColor = comic.onColor(comic.pink)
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
                            if (!LocalCompactMode.current) {
                                StatsCard(goals)
                            }
                            SearchField(query = query, onQueryChange = { query = it })
                            FiltersRow(
                                filter = filter,
                                onFilter = { filter = it },
                                categories = categories,
                                categoryFilter = categoryFilter,
                                onCategory = { categoryFilter = it },
                                sortMode = sortMode,
                                onSortMode = { sortMode = it }
                            )

                            if (filtered.isEmpty()) {
                                EmptyState(isSearching = query.isNotBlank())
                            } else {
                                ReorderableGoalsList(
                                    goals = filtered,
                                    reorderEnabled = sortMode == SortMode.MANUAL,
                                    onMove = { from, to -> viewModel.moveGoal(from, to) },
                                    onToggle = { viewModel.toggleGoal(it.id) },
                                    onEdit = {
                                        editing = it
                                        showEditor = true
                                    },
                                    onDelete = { deleting = it },
                                    onSubtasks = { subtasksGoalId = it.id }
                                )
                            }
                        }
                    }
                }

                MainTab.NOTES -> {
                    NotesScreen(
                        viewModel = noteViewModel,
                        onThemePicker = { showThemePicker = true },
                        onSettings = { showSettings = true },
                        onGlobalSearch = { showGlobalSearch = true },
                        onQuickAction = { openQuickAction("", null) },
                        openNoteId = pendingNoteId,
                        onOpenNoteHandled = { pendingNoteId = null }
                    )
                }

                MainTab.AI -> {
                    AiProjectsScreen(
                        viewModel = aiProjectViewModel,
                        templateViewModel = aiTemplateViewModel,
                        onThemePicker = { showThemePicker = true },
                        onSettings = { showSettings = true },
                        onGlobalSearch = { showGlobalSearch = true },
                        onQuickAction = { openQuickAction("", null) },
                        openProjectId = pendingProjectId,
                        onOpenProjectHandled = { pendingProjectId = null }
                    )
                }

                MainTab.RECIPES -> {
                    RecipesScreen(
                        viewModel = recipeViewModel,
                        onThemePicker = { showThemePicker = true },
                        onSettings = { showSettings = true },
                        onCreateNote = createNoteFromList,
                        onCreateGoal = createGoalFromList,
                        onGlobalSearch = { showGlobalSearch = true },
                        onQuickAction = { openQuickAction("", null) },
                        openRecipeId = pendingRecipeId,
                        onOpenRecipeHandled = { pendingRecipeId = null }
                    )
                }

                MainTab.GUIDES -> {
                    GuidesScreen(
                        viewModel = guideViewModel,
                        onThemePicker = { showThemePicker = true },
                        onSettings = { showSettings = true },
                        onQuickAction = { openQuickAction("", null) },
                        pendingGuideId = pendingGuideId,
                        onGuideHandled = { pendingGuideId = null }
                    )
                }

                MainTab.REPOS -> {
                    ReposScreen(
                        viewModel = repoViewModel,
                        onThemePicker = { showThemePicker = true },
                        onSettings = { showSettings = true },
                        onQuickAction = { openQuickAction("", null) }
                    )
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
            }
        )
    }

    autoUpdateInfo?.let { info ->
        UpdateAvailableDialog(
            info = info,
            onDismiss = {
                AppSettings.setDismissedUpdateTag(context, info.tag)
                autoUpdateInfo = null
            }
        )
    }

    if (showFocusDialog) {
        FocusDialog(
            goals = goals,
            onDismiss = { showFocusDialog = false }
        )
    }

    if (ocrLoading) {
        ComicAlertDialog(
            onDismissRequest = {},
            title = {
                Text("Leyendo imagen", style = MaterialTheme.typography.headlineMedium)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text("Reconociendo el texto de la imagen…")
                }
            },
            confirmButton = {},
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false
            )
        )
    }

    if (showQuickAction) {
        key(quickActionSession) {
            QuickActionDialog(
                initialText = quickActionInitialText,
                initialImageUri = quickActionImageUri,
                onDismiss = {
                    showQuickAction = false
                    quickActionImageUri = null
                    quickActionAutoStart = false
                },
                onExecute = executeQuickAction,
                onCreateNote = saveQuickNote,
                autoStartDictation = quickActionAutoStart
            )
        }
    }

    if (showGlobalSearch) {
        GlobalSearchDialog(
            goals = goals,
            notes = notes,
            projects = aiProjects,
            recipes = recipes,
            guides = guides,
            repos = repoState.repos,
            repoNews = repoState.news,
            onOpenRepo = {
                selectTab(MainTab.REPOS)
            },
            onOpenGoal = { goal ->
                showGlobalSearch = false
                selectTab(MainTab.GOALS)
                editing = goal
                showEditor = true
            },
            onOpenNote = { note ->
                showGlobalSearch = false
                selectTab(MainTab.NOTES)
                pendingNoteId = note.id
            },
            onOpenProject = { project ->
                showGlobalSearch = false
                selectTab(MainTab.AI)
                pendingProjectId = project.id
            },
            onOpenRecipe = { recipe ->
                showGlobalSearch = false
                selectTab(MainTab.RECIPES)
                pendingRecipeId = recipe.id
            },
            onOpenGuide = { guide ->
                showGlobalSearch = false
                selectTab(MainTab.GUIDES)
                pendingGuideId = guide.id
            },
            onDismiss = { showGlobalSearch = false }
        )
    }

    if (showThemePicker) {
        ThemePickerDialog(
            darkMode = darkMode,
            palette = palette,
            highContrast = highContrast,
            customTheme = customTheme,
            themeMode = themeMode,
            themeDarkStart = themeDarkStart,
            themeLightStart = themeLightStart,
            onThemeChange = onThemeChange,
            onThemeModeChange = onThemeModeChange,
            onCustomThemeChange = onCustomThemeChange,
            onDismiss = { showThemePicker = false }
        )
    }

    if (showSettings) {
        SettingsDialog(
            darkMode = darkMode,
            palette = palette,
            customTheme = customTheme,
            compactMode = compactMode,
            largeText = largeText,
            highContrast = highContrast,
            themeMode = themeMode,
            themeDarkStart = themeDarkStart,
            themeLightStart = themeLightStart,
            onThemeChange = onThemeChange,
            onThemeModeChange = onThemeModeChange,
            onCustomThemeChange = onCustomThemeChange,
            onCompactModeChange = onCompactModeChange,
            onAccessibilityChange = onAccessibilityChange,
            onExport = {
                showSettings = false
                exportLauncher.launch("listapp-backup-${System.currentTimeMillis()}.json")
            },
            onImport = {
                showSettings = false
                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onOpenForum = {
                showSettings = false
                showForum = true
            },
            portfolioState = portfolioState,
            onUploadListApp = {
                portfolioViewModel.uploadListApp(currentBackupJson(600_000L))
            },
            onDownloadListApp = {
                portfolioViewModel.downloadListApp { raw ->
                    val downloaded = BackupJson.decode(raw)
                    if (downloaded == null) {
                        Toast.makeText(
                            context,
                            "La copia de la web no es un backup válido",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        stageBackup(downloaded, "web")
                    }
                }
            },
            onRestoreTrash = { entry: TrashEntry ->
                restoreTrashEntry(entry)
            },
            onDismiss = { showSettings = false }
        )
    }

    pendingBackup?.let { backup ->
        val sourceLabel = if (pendingBackupSource == "web") "la web" else "el archivo"
        ComicAlertDialog(
            onDismissRequest = { pendingBackup = null },
            title = {
                Text(if (pendingBackupConflict) "Conflicto con la copia" else "Aplicar copia de seguridad")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (pendingBackupConflict) {
                            "Hay cambios locales y en la copia de  posteriores a la última sincronización. Elige si prefieres fusionar ambos o reemplazar los datos locales."
                        } else {
                            "Copia de : ${backup.goals.size} objetivos, ${backup.notes.size} notas, ${backup.aiProjects.size} proyectos IA y ${backup.guides?.size ?: 0} guías."
                        }
                    )
                    Text("Fusionar conserva lo local y añade lo nuevo o más reciente de la copia. Reemplazar sustituye todos los datos actuales.")
                }
            },
            confirmButton = {
                ComicButton(onClick = {
                    applyBackup(BackupMerger.merge(localSnapshot(), backup))
                    pendingBackup = null
                    Toast.makeText(context, "Copias fusionadas", Toast.LENGTH_SHORT).show()
                }) { Text("Fusionar") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        applyBackup(backup)
                        pendingBackup = null
                        Toast.makeText(context, "Datos reemplazados", Toast.LENGTH_SHORT).show()
                    }) { Text("Reemplazar") }
                    TextButton(onClick = { pendingBackup = null }) { Text("Cancelar") }
                }
            }
        )
    }

    subtasksGoalId?.let { id ->
        goals.firstOrNull { it.id == id }?.let { goal ->
            SubtasksDialog(
                goal = goal,
                onToggle = { subtaskId -> viewModel.toggleSubtask(goal.id, subtaskId) },
                onDismiss = { subtasksGoalId = null }
            )
        }
    }

    if (showClearConfirm) {
        ComicAlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("¿Limpiar completados?") },
            text = { Text("Se eliminarán los objetivos que ya has marcado como hechos.") },
            confirmButton = {
                ComicButton(onClick = {
                    viewModel.clearCompleted()
                    showClearConfirm = false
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
        ComicAlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("¿Borrar objetivo?") },
            text = { Text("“${goal.title}” se eliminará para siempre.") },
            confirmButton = {
                ComicButton(onClick = {
                    viewModel.deleteGoal(goal.id)
                    deleting = null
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
    onQuickAction: () -> Unit,
    onNotify: () -> Unit,
    onStats: () -> Unit,
    onThemePicker: () -> Unit,
    onSettings: () -> Unit,
    onGlobalSearch: () -> Unit,
    onFocus: () -> Unit,
    onClearCompleted: () -> Unit
) {
    val comic = LocalComicColors.current
    var menuOpen by remember { mutableStateOf(false) }

    ComicTopAppBar(
        title = { Text("Mis Objetivos", style = MaterialTheme.typography.titleLarge) },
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
            ThemeQuickButton(onClick = onThemePicker)
            IconButton(onClick = onSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Ajustes")
            }
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = "Más opciones")
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Estadísticas") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                    onClick = {
                        menuOpen = false
                        onStats()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Modo enfoque / Pomodoro") },
                    leadingIcon = { Icon(Icons.Default.Star, contentDescription = null) },
                    onClick = {
                        menuOpen = false
                        onFocus()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Mostrar notificación") },
                    leadingIcon = { Icon(Icons.Default.Notifications, contentDescription = null) },
                    onClick = {
                        menuOpen = false
                        onNotify()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Limpiar completados") },
                    leadingIcon = { Icon(Icons.Default.Check, contentDescription = null) },
                    onClick = {
                        menuOpen = false
                        onClearCompleted()
                    }
                )
            }
        }
    )
}

@Composable
private fun StatsCard(goals: List<Goal>) {
    val comic = LocalComicColors.current
    val total = goals.size
    val done = goals.count { it.completed }
    val fraction = if (total == 0) 0f else done.toFloat() / total

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .comicShadow(comic.ink, RoundedCornerShape(22.dp), 4.dp, 4.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = comic.card),
        border = BorderStroke(2.5.dp, comic.ink),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Progreso",
                    style = MaterialTheme.typography.titleLarge,
                    color = comic.ink,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$done/$total",
                    style = MaterialTheme.typography.titleLarge,
                    color = comic.blue
                )
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .semantics {
                        contentDescription = "Progreso de objetivos: $done de $total completados"
                    },
                color = comic.green,
                trackColor = comic.yellow.copy(alpha = 0.35f)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = when {
                    total == 0 -> "Aún no tienes objetivos. ¡Crea el primero! 💪"
                    done == total -> "¡Toma ya! Todos los objetivos completados 🎉"
                    else -> "${total - done} pendiente(s) por conquistar"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = comic.ink.copy(alpha = 0.75f)
            )
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        label = { Text("Buscar objetivos") },
        placeholder = { Text("Título, etiqueta, categoría...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Default.Clear, contentDescription = "Limpiar búsqueda")
                }
            }
        },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    )
}

@Composable
private fun FiltersRow(
    filter: GoalFilter,
    onFilter: (GoalFilter) -> Unit,
    categories: List<String>,
    categoryFilter: String?,
    onCategory: (String?) -> Unit,
    sortMode: SortMode,
    onSortMode: (SortMode) -> Unit
) {
    val comic = LocalComicColors.current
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Orden:",
                style = MaterialTheme.typography.labelSmall,
                color = comic.muted
            )
            SortMode.entries.forEach { option ->
                FilterChip(
                    selected = sortMode == option,
                    onClick = { onSortMode(option) },
                    label = { Text(option.label) }
                )
            }
        }
    }
}

@Composable
private fun ReorderableGoalsList(
    goals: List<Goal>,
    reorderEnabled: Boolean,
    onMove: (String, String) -> Unit,
    onToggle: (Goal) -> Unit,
    onEdit: (Goal) -> Unit,
    onDelete: (Goal) -> Unit,
    onSubtasks: (Goal) -> Unit
) {
    val listState = rememberLazyListState()
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val latestGoals by rememberUpdatedState(goals)
    val latestOnMove by rememberUpdatedState(onMove)

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        itemsIndexed(goals, key = { _, goal -> goal.id }) { index, goal ->
            val isDragging = draggingId == goal.id
            val dragHandleModifier = if (reorderEnabled) {
                Modifier.pointerInput(goal.id) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            draggingId = goal.id
                            dragOffset = 0f
                        },
                        onDragCancel = {
                            draggingId = null
                            dragOffset = 0f
                        },
                        onDragEnd = {
                            draggingId = null
                            dragOffset = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dragOffset += dragAmount.y
                            val layoutInfo = listState.layoutInfo
                            val currentInfo = layoutInfo.visibleItemsInfo
                                .firstOrNull { it.key == goal.id } ?: return@detectDragGesturesAfterLongPress
                            val threshold = currentInfo.size / 2f
                            val currentGoals = latestGoals
                            if (dragOffset > threshold) {
                                val next = layoutInfo.visibleItemsInfo
                                    .firstOrNull { it.index == currentInfo.index + 1 }
                                val nextGoal = currentGoals.getOrNull(currentInfo.index + 1)
                                if (next != null && nextGoal != null) {
                                    latestOnMove(goal.id, nextGoal.id)
                                    dragOffset -= (next.offset - currentInfo.offset).coerceAtLeast(1)
                                } else {
                                    dragOffset = threshold
                                }
                            } else if (dragOffset < -threshold) {
                                val prev = layoutInfo.visibleItemsInfo
                                    .firstOrNull { it.index == currentInfo.index - 1 }
                                val prevGoal = currentGoals.getOrNull(currentInfo.index - 1)
                                if (prev != null && prevGoal != null) {
                                    latestOnMove(goal.id, prevGoal.id)
                                    dragOffset += (currentInfo.offset - prev.offset).coerceAtLeast(1)
                                } else {
                                    dragOffset = -threshold
                                }
                            }
                        }
                    )
                }
            } else {
                Modifier
            }

            GoalCard(
                goal = goal,
                onToggle = { onToggle(goal) },
                onEdit = { onEdit(goal) },
                onDelete = { onDelete(goal) },
                onSubtasks = { onSubtasks(goal) },
                onMoveUp = if (reorderEnabled && index > 0) {
                    { onMove(goal.id, goals[index - 1].id) }
                } else {
                    null
                },
                onMoveDown = if (reorderEnabled && index < goals.lastIndex) {
                    { onMove(goal.id, goals[index + 1].id) }
                } else {
                    null
                },
                showDragHandle = reorderEnabled,
                dragHandleModifier = dragHandleModifier,
                modifier = Modifier
                    .zIndex(if (isDragging) 1f else 0f)
                    .graphicsLayer {
                        translationY = if (isDragging) dragOffset else 0f
                    }
            )
        }
    }
}

@Composable
private fun EmptyState(isSearching: Boolean) {
    val comic = LocalComicColors.current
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
            tint = comic.yellow,
            modifier = Modifier.size(72.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (isSearching) "Sin resultados" else "¡Aquí no hay nada!",
            style = MaterialTheme.typography.headlineMedium,
            color = comic.ink
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (isSearching) {
                "Prueba con otra búsqueda o cambia los filtros."
            } else {
                "Pulsa el botón + para apuntar un objetivo."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = comic.ink.copy(alpha = 0.7f)
        )
    }
}

private fun matchesQuery(goal: Goal, query: String): Boolean {
    val text = query.trim().lowercase()
    if (text.isEmpty()) return true
    return goal.title.lowercase().contains(text) ||
        goal.category.lowercase().contains(text) ||
        goal.tags.any { it.lowercase().contains(text) } ||
        goal.subtasks.any { it.title.lowercase().contains(text) }
}
