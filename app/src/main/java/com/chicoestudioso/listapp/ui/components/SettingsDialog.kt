package com.chicoestudioso.listapp.ui.components

import android.app.TimePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.backup.BackupManager
import com.chicoestudioso.listapp.backup.BackupScheduler
import com.chicoestudioso.listapp.data.AppSettings
import com.chicoestudioso.listapp.data.CustomTheme
import com.chicoestudioso.listapp.data.DictationLanguage
import com.chicoestudioso.listapp.data.GoalRepository
import com.chicoestudioso.listapp.data.PortfolioUiState
import com.chicoestudioso.listapp.data.ThemeMode
import com.chicoestudioso.listapp.data.TrashEntry
import com.chicoestudioso.listapp.data.TrashStore
import com.chicoestudioso.listapp.notifications.NotificationHelper
import com.chicoestudioso.listapp.notifications.ReminderScheduler
import com.chicoestudioso.listapp.ui.theme.ComicPalette
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.widget.GoalsWidgetProvider
import com.chicoestudioso.listapp.updates.AppUpdater
import com.chicoestudioso.listapp.updates.InstallAttempt
import com.chicoestudioso.listapp.updates.UpdateException
import com.chicoestudioso.listapp.updates.UpdateInfo
import com.chicoestudioso.listapp.updates.attemptInstallUpdate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsDialog(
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
    onCustomThemeChange: (CustomTheme) -> Unit,
    onCompactModeChange: (Boolean) -> Unit,
    onAccessibilityChange: (Boolean, Boolean) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onOpenForum: () -> Unit,
    portfolioState: PortfolioUiState,
    onUploadListApp: () -> Unit,
    onDownloadListApp: () -> Unit,
    onRestoreTrash: (TrashEntry) -> Boolean = { false },
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val comic = LocalComicColors.current
    val existingGoals = remember { GoalRepository(context).loadGoals() }
    val widgetCategories = remember { existingGoals.map { it.category }.filter { it.isNotBlank() }.distinct().sorted() }
    val widgetTags = remember { existingGoals.flatMap { it.tags }.filter { it.isNotBlank() }.distinct().sorted() }

    var reminderEnabled by remember { mutableStateOf(AppSettings.isReminderEnabled(context)) }
    var hour by remember { mutableIntStateOf(AppSettings.reminderHour(context)) }
    var minute by remember { mutableIntStateOf(AppSettings.reminderMinute(context)) }
    var darkModeState by remember { mutableStateOf(darkMode) }
    var paletteState by remember { mutableStateOf(palette) }
    var customThemeState by remember { mutableStateOf(customTheme) }
    var themeModeState by remember { mutableStateOf(themeMode) }
    var themeDarkStartState by remember { mutableIntStateOf(themeDarkStart) }
    var themeLightStartState by remember { mutableIntStateOf(themeLightStart) }
    var showCustomEditor by remember { mutableStateOf(false) }
    var compactModeState by remember { mutableStateOf(compactMode) }
    var largeTextState by remember { mutableStateOf(largeText) }
    var highContrastState by remember { mutableStateOf(highContrast) }
    var dictationLanguage by remember { mutableStateOf(AppSettings.dictationLanguage(context)) }
    var dictationVocabulary by remember {
        mutableStateOf(AppSettings.dictationVocabulary(context).joinToString("\n"))
    }
    var autoBackupEnabled by remember { mutableStateOf(AppSettings.isAutoBackupEnabled(context)) }
    var lastBackupAt by remember { mutableStateOf(AppSettings.lastBackupAt(context)) }
    var widgetCategory by remember { mutableStateOf(AppSettings.widgetCategory(context)) }
    var widgetTag by remember { mutableStateOf(AppSettings.widgetTag(context)) }
    var widgetPendingOnly by remember { mutableStateOf(AppSettings.widgetPendingOnly(context)) }
    var widgetMaxRows by remember { mutableIntStateOf(AppSettings.widgetMaxRows(context)) }
    var backupMessage by remember { mutableStateOf<String?>(null) }
    var trashEntries by remember { mutableStateOf(TrashStore.list(context)) }
    var trashMessage by remember { mutableStateOf<String?>(null) }
    var showClearTrashConfirm by remember { mutableStateOf(false) }
    var showMarkdownConverter by remember { mutableStateOf(false) }
    val webSession = remember { AppSettings.webSession(context) }

    val currentVersion = remember { AppUpdater.currentVersion(context) }
    var updateState by remember { mutableStateOf<UpdateUiState>(UpdateUiState.Idle) }
    val scope = rememberCoroutineScope()

    val installPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val state = updateState
        if (state is UpdateUiState.Ready) {
            updateState = when (val attempt = attemptInstallUpdate(context, state.file)) {
                InstallAttempt.Started -> UpdateUiState.Installing(state.info)
                InstallAttempt.NeedsPermission -> state.copy(permissionNeeded = true)
                is InstallAttempt.Failed -> UpdateUiState.Error(attempt.message, state.info)
            }
        }
    }

    val startCheck: () -> Unit = {
        scope.launch {
            updateState = UpdateUiState.Checking
            try {
                val info = AppUpdater.checkForUpdate(context)
                updateState = if (info == null) {
                    UpdateUiState.UpToDate(currentVersion)
                } else {
                    UpdateUiState.Available(info)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: UpdateException) {
                updateState = UpdateUiState.Error(
                    e.message ?: "No se pudo comprobar si hay actualizaciones.",
                    null
                )
            } catch (e: Exception) {
                updateState = UpdateUiState.Error(
                    "No se pudo comprobar la actualización: ${e.message ?: "error desconocido"}",
                    null
                )
            }
        }
    }

    val startDownload: (UpdateInfo) -> Unit = { info ->
        scope.launch {
            updateState = UpdateUiState.Downloading(info, 0)
            try {
                val file = AppUpdater.downloadUpdate(context, info) { percent ->
                    updateState = UpdateUiState.Downloading(info, percent)
                }
                when (val attempt = attemptInstallUpdate(context, file)) {
                    InstallAttempt.Started -> updateState = UpdateUiState.Installing(info)
                    InstallAttempt.NeedsPermission -> {
                        updateState = UpdateUiState.Ready(info, file, permissionNeeded = true)
                        runCatching {
                            installPermissionLauncher.launch(AppUpdater.installPermissionIntent(context))
                        }.onFailure {
                            updateState = UpdateUiState.Error(
                                "No se pudo abrir el permiso para instalar aplicaciones.",
                                info
                            )
                        }
                    }
                    is InstallAttempt.Failed -> updateState = UpdateUiState.Error(attempt.message, info)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: UpdateException) {
                updateState = UpdateUiState.Error(
                    e.message ?: "No se pudo descargar la actualización.",
                    info
                )
            } catch (e: Exception) {
                updateState = UpdateUiState.Error(
                    "No se pudo descargar la actualización: ${e.message ?: "error desconocido"}",
                    info
                )
            }
        }
    }

    if (showMarkdownConverter) {
        MarkdownConverterDialog(onDismiss = { showMarkdownConverter = false })
    }

    if (showClearTrashConfirm) {
        ComicAlertDialog(
            onDismissRequest = { showClearTrashConfirm = false },
            title = { Text("¿Vaciar la papelera?") },
            text = {
                Text(
                    "Se borrarán definitivamente ${trashEntries.size} elemento(s) y sus archivos adjuntos. Esta acción no se puede deshacer."
                )
            },
            confirmButton = {
                ComicButton(onClick = {
                    TrashStore.clear(context)
                    trashEntries = TrashStore.list(context)
                    trashMessage = "Papelera vaciada"
                    showClearTrashConfirm = false
                }) { Text("Vaciar") }
            },
            dismissButton = {
                TextButton(onClick = { showClearTrashConfirm = false }) { Text("Cancelar") }
            }
        )
    }

    if (showCustomEditor) {
        CustomThemeEditorDialog(
            theme = customThemeState,
            onThemeChange = { updated ->
                customThemeState = updated
                onCustomThemeChange(updated)
            },
            onDismiss = { showCustomEditor = false }
        )
    }

    ComicAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajustes", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                UpdatesSection(
                    currentVersion = currentVersion,
                    state = updateState,
                    onCheck = startCheck,
                    onDownload = startDownload,
                    onInstall = { info, file ->
                        when (val attempt = attemptInstallUpdate(context, file)) {
                            InstallAttempt.Started -> updateState = UpdateUiState.Installing(info)
                            InstallAttempt.NeedsPermission -> {
                                updateState = UpdateUiState.Ready(
                                    info,
                                    file,
                                    permissionNeeded = true
                                )
                                runCatching {
                                    installPermissionLauncher.launch(
                                        AppUpdater.installPermissionIntent(context)
                                    )
                                }.onFailure {
                                    updateState = UpdateUiState.Error(
                                        "No se pudo abrir el permiso para instalar aplicaciones.",
                                        info
                                    )
                                }
                            }
                            is InstallAttempt.Failed ->
                                updateState = UpdateUiState.Error(attempt.message, info)
                        }
                    }
                )

                Spacer(Modifier.height(16.dp))
                Text("Notificaciones", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Recordatorio diario", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Te avisaré con tus objetivos pendientes",
                            style = MaterialTheme.typography.bodySmall,
                            color = comic.muted
                        )
                    }
                    Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                }

                Spacer(Modifier.height(8.dp))

                ComicOutlinedButton(
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, selectedHour, selectedMinute ->
                                hour = selectedHour
                                minute = selectedMinute
                            },
                            hour,
                            minute,
                            true
                        ).show()
                    },
                    enabled = reminderEnabled,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Hora del recordatorio: %02d:%02d".format(hour, minute))
                }

                Spacer(Modifier.height(8.dp))

                ComicButton(
                    onClick = {
                        NotificationHelper.showGoalsNotification(
                            context,
                            GoalRepository(context).loadGoals()
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Mostrar notificación ahora")
                }

                Spacer(Modifier.height(6.dp))

                ComicOutlinedButton(
                    onClick = { NotificationHelper.cancelGoalsNotification(context) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ocultar notificación")
                }

                Spacer(Modifier.height(16.dp))
                ClaudeUsageSection()

                Spacer(Modifier.height(16.dp))
                ReposSettingsSection()

                Spacer(Modifier.height(16.dp))
                Text("Apariencia", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                ThemeModeControls(
                    themeMode = themeModeState,
                    darkStartMinute = themeDarkStartState,
                    lightStartMinute = themeLightStartState,
                    onThemeModeChange = { mode, darkStart, lightStart ->
                        themeModeState = mode
                        themeDarkStartState = darkStart
                        themeLightStartState = lightStart
                        onThemeModeChange(mode, darkStart, lightStart)
                    }
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Modo oscuro", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Switch(
                        checked = darkModeState,
                        onCheckedChange = { checked ->
                            if (themeModeState != ThemeMode.MANUAL) {
                                themeModeState = ThemeMode.MANUAL
                                onThemeModeChange(
                                    ThemeMode.MANUAL,
                                    themeDarkStartState,
                                    themeLightStartState
                                )
                            }
                            darkModeState = checked
                            onThemeChange(checked, paletteState)
                        },
                        modifier = Modifier.semantics { contentDescription = "Modo oscuro" }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text("Paleta cómic", style = MaterialTheme.typography.bodyMedium, color = comic.muted)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
                ) {
                    ComicPalette.entries.forEach { option ->
                        FilterChip(
                            selected = paletteState == option,
                            onClick = {
                                paletteState = option
                                onThemeChange(darkModeState, option)
                            },
                            label = { Text(option.label) }
                        )
                    }
                }
                if (paletteState == ComicPalette.CUSTOM) {
                    Spacer(Modifier.height(6.dp))
                    ComicOutlinedButton(
                        onClick = { showCustomEditor = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("🎨 Editar colores personalizados")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Modo compacto", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Interfaz más sobria: oculta progreso y descripciones",
                            style = MaterialTheme.typography.bodySmall,
                            color = comic.muted
                        )
                    }
                    Switch(
                        checked = compactModeState,
                        onCheckedChange = {
                            compactModeState = it
                            onCompactModeChange(it)
                        },
                        modifier = Modifier.semantics { contentDescription = "Modo compacto" }
                    )
                }

                Spacer(Modifier.height(16.dp))
                Text("Widget", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Elige qué objetivos muestra el widget en la pantalla de inicio.",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
                Spacer(Modifier.height(6.dp))
                Text("Categoría", style = MaterialTheme.typography.bodySmall, color = comic.muted)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = widgetCategory == null,
                        onClick = { widgetCategory = null },
                        label = { Text("Todas") }
                    )
                    widgetCategories.forEach { category ->
                        FilterChip(
                            selected = widgetCategory == category,
                            onClick = { widgetCategory = category },
                            label = { Text(category) }
                        )
                    }
                }
                Text("Etiqueta", style = MaterialTheme.typography.bodySmall, color = comic.muted)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = widgetTag == null,
                        onClick = { widgetTag = null },
                        label = { Text("Todas") }
                    )
                    widgetTags.forEach { tag ->
                        FilterChip(
                            selected = widgetTag == tag,
                            onClick = { widgetTag = tag },
                            label = { Text("#$tag") }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Solo pendientes",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = widgetPendingOnly,
                        onCheckedChange = { widgetPendingOnly = it },
                        modifier = Modifier.semantics { contentDescription = "Widget solo pendientes" }
                    )
                }
                Text("Filas visibles", style = MaterialTheme.typography.bodySmall, color = comic.muted)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
                ) {
                    listOf(3, 5, 8, 10).forEach { rows ->
                        FilterChip(
                            selected = widgetMaxRows == rows,
                            onClick = { widgetMaxRows = rows },
                            label = { Text("$rows") }
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text("Accesibilidad", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Texto grande", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Aumenta el tamaño del texto un 25 %",
                            style = MaterialTheme.typography.bodySmall,
                            color = comic.muted
                        )
                    }
                    Switch(
                        checked = largeTextState,
                        onCheckedChange = {
                            largeTextState = it
                            onAccessibilityChange(it, highContrastState)
                        },
                        modifier = Modifier.semantics { contentDescription = "Texto grande" }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Alto contraste", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Colores más marcados para ver mejor",
                            style = MaterialTheme.typography.bodySmall,
                            color = comic.muted
                        )
                    }
                    Switch(
                        checked = highContrastState,
                        onCheckedChange = {
                            highContrastState = it
                            onAccessibilityChange(largeTextState, it)
                        },
                        modifier = Modifier.semantics { contentDescription = "Alto contraste" }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Con TalkBack puedes usar las acciones de accesibilidad de cada objetivo para moverlo arriba o abajo sin arrastrar. Los botones tienen objetivos táctiles de 48 dp.",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )

                Spacer(Modifier.height(16.dp))
                Text("Dictado por voz", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Los micrófonos de los campos de texto usan el reconocimiento de voz del sistema con transcripción en directo, vocabulario con nombres propios y detección de español/inglés.",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
                Spacer(Modifier.height(6.dp))
                Text("Idioma del dictado", style = MaterialTheme.typography.bodyMedium, color = comic.muted)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
                ) {
                    DictationLanguage.entries.forEach { option ->
                        FilterChip(
                            selected = dictationLanguage == option,
                            onClick = { dictationLanguage = option },
                            label = { Text(option.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = dictationVocabulary,
                    onValueChange = { dictationVocabulary = it },
                    label = { Text("Vocabulario personalizado") },
                    placeholder = { Text("One Piece\nDragon Ball\nNombre propio...") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Escribe una palabra o nombre propio por línea para que el dictado lo reconozca mejor. Ya se incluyen términos frecuentes como One Piece y se corrigen variantes como «one pis».",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )

                Spacer(Modifier.height(16.dp))
                Text("Copia de seguridad", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Copia automática diaria", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Guarda una copia JSON en la app y conserva las 7 últimas",
                            style = MaterialTheme.typography.bodySmall,
                            color = comic.muted
                        )
                    }
                    Switch(
                        checked = autoBackupEnabled,
                        onCheckedChange = { autoBackupEnabled = it },
                        modifier = Modifier.semantics { contentDescription = "Copia automática diaria" }
                    )
                }
                Spacer(Modifier.height(4.dp))
                val lastBackupText = lastBackupAt?.let { time ->
                    "Última copia: " +
                        SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()).format(Date(time))
                } ?: "Todavía no se ha creado ninguna copia automática."
                Text(lastBackupText, style = MaterialTheme.typography.bodySmall, color = comic.muted)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    ComicOutlinedButton(
                        onClick = {
                            val created = BackupManager.createBackup(context)
                            lastBackupAt = AppSettings.lastBackupAt(context)
                            backupMessage = if (created != null) {
                                "Copia creada: ${created.name}"
                            } else {
                                "No se pudo crear la copia"
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Copia ahora") }
                    ComicOutlinedButton(
                        onClick = {
                            if (!BackupManager.shareLatest(context)) {
                                backupMessage = "No se pudo compartir la copia"
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Compartir") }
                }
                backupMessage?.let { message ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        message,
                        style = MaterialTheme.typography.bodySmall,
                        color = comic.ink,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    "Papelera (${trashEntries.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Objetivos, notas, recetas, guías y proyectos eliminados se conservan aquí 30 días con sus adjuntos para que puedas restaurarlos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
                if (trashEntries.isEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "La papelera está vacía.",
                        style = MaterialTheme.typography.bodySmall,
                        color = comic.muted
                    )
                } else {
                    Spacer(Modifier.height(4.dp))
                    trashEntries.forEach { entry ->
                        val date = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
                            .format(Date(entry.deletedAt))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    entry.title.ifBlank { entry.type.label },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = comic.ink,
                                    maxLines = 1
                                )
                                Text(
                                    "${entry.type.label} · $date",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = comic.muted
                                )
                            }
                            TextButton(
                                onClick = {
                                    if (onRestoreTrash(entry)) {
                                        TrashStore.remove(context, entry.id, deleteFiles = false)
                                        trashMessage = "Restaurado: ${entry.title.ifBlank { entry.type.label }}"
                                    } else {
                                        trashMessage = "No se pudo restaurar ${entry.title.ifBlank { entry.type.label }}"
                                    }
                                    trashEntries = TrashStore.list(context)
                                }
                            ) { Text("Restaurar") }
                            TextButton(
                                onClick = {
                                    TrashStore.remove(context, entry.id, deleteFiles = true)
                                    trashEntries = TrashStore.list(context)
                                    trashMessage = "Eliminado definitivamente"
                                }
                            ) { Text("Borrar") }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    ComicOutlinedButton(
                        onClick = { showClearTrashConfirm = true },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Vaciar papelera") }
                }
                trashMessage?.let { message ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        message,
                        style = MaterialTheme.typography.bodySmall,
                        color = comic.ink,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text("Herramientas", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                ComicOutlinedButton(
                    onClick = { showMarkdownConverter = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("📝 Convertir texto a Markdown")
                }
                Text(
                    "Pega cualquier texto y lo transforma en Markdown ordenado (títulos, listas y enlaces).",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    ComicButton(onClick = onExport, modifier = Modifier.weight(1f)) { Text("Exportar") }
                    ComicOutlinedButton(onClick = onImport, modifier = Modifier.weight(1f)) { Text("Importar") }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Exportar guarda un JSON con objetivos, notas, proyectos y plantillas IA, recetas, menú semanal, guías, ajustes y adjuntos en base64; al importar se detectan conflictos y puedes fusionar o reemplazar los datos actuales.",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )

                Spacer(Modifier.height(16.dp))
                Text("Cuenta web y foro ListApp", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (webSession == null) {
                        "Sin sesión iniciada. Entra con tu cuenta del portfolio para leer y escribir en el foro de la categoría ListApp."
                    } else {
                        "Sesión iniciada como ${webSession.email.ifBlank { "tu cuenta del portfolio" }}."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
                Spacer(Modifier.height(6.dp))
                ComicOutlinedButton(
                    onClick = onOpenForum,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Abrir foro ListApp")
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    "Sincronización con ListApp web",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Tu cuenta de ListApp es la misma del portfolio. Sube tu copia actual (datos, ajustes y adjuntos compatibles con el límite de 1 MB de la web) o descarga la que tengas guardada allí; si hay cambios en ambos lados podrás fusionar o reemplazar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
                val lastSyncText = portfolioState.lastSyncAt?.let { millis ->
                    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                        .format(Date(millis))
                }
                if (lastSyncText != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Última sincronización: $lastSyncText",
                        style = MaterialTheme.typography.bodySmall,
                        color = comic.muted
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                ) {
                    ComicOutlinedButton(
                        onClick = onUploadListApp,
                        enabled = !portfolioState.syncing && webSession != null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (portfolioState.syncing) "Sincronizando…" else "Subir a la web")
                    }
                    ComicOutlinedButton(
                        onClick = onDownloadListApp,
                        enabled = !portfolioState.syncing && webSession != null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Descargar de la web")
                    }
                }
                if (webSession == null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Inicia sesión con tu cuenta del portfolio para sincronizar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = comic.muted
                    )
                }
                portfolioState.syncMessage?.let { message ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        message,
                        style = MaterialTheme.typography.bodySmall,
                        color = comic.muted
                    )
                }
                portfolioState.syncError?.let { message ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    "Toca los checkboxes de la notificación desplegada para marcar objetivos completados. La notificación y el widget incluyen descripciones para TalkBack.",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
            }
        },
        confirmButton = {
            ComicButton(onClick = {
                AppSettings.setReminder(context, reminderEnabled, hour, minute)
                ReminderScheduler.apply(context)
                AppSettings.setDictationLanguage(context, dictationLanguage)
                AppSettings.setDictationVocabulary(context, dictationVocabulary.lines())
                onThemeChange(darkModeState, paletteState)
                onThemeModeChange(themeModeState, themeDarkStartState, themeLightStartState)
                onCustomThemeChange(customThemeState)
                onCompactModeChange(compactModeState)
                onAccessibilityChange(largeTextState, highContrastState)
                val wasAutoBackup = AppSettings.isAutoBackupEnabled(context)
                AppSettings.setAutoBackupEnabled(context, autoBackupEnabled)
                BackupScheduler.apply(context)
                if (autoBackupEnabled && !wasAutoBackup) {
                    BackupManager.createBackup(context)
                }
                AppSettings.setWidgetConfig(
                    context,
                    widgetCategory,
                    widgetTag,
                    widgetPendingOnly,
                    widgetMaxRows
                )
                GoalsWidgetProvider.updateAll(context)
                onDismiss()
            }) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

private sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val version: String) : UpdateUiState
    data class Available(val info: UpdateInfo) : UpdateUiState
    data class Downloading(val info: UpdateInfo, val progress: Int) : UpdateUiState
    data class Ready(
        val info: UpdateInfo,
        val file: File,
        val permissionNeeded: Boolean = false
    ) : UpdateUiState
    data class Installing(val info: UpdateInfo) : UpdateUiState
    data class Error(val message: String, val info: UpdateInfo?) : UpdateUiState
}

@Composable
private fun UpdatesSection(
    currentVersion: String,
    state: UpdateUiState,
    onCheck: () -> Unit,
    onDownload: (UpdateInfo) -> Unit,
    onInstall: (UpdateInfo, File) -> Unit
) {
    val comic = LocalComicColors.current

    Text("Actualizaciones", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(4.dp))
    Text(
        "Versión instalada: $currentVersion",
        style = MaterialTheme.typography.bodySmall,
        color = comic.muted
    )
    Spacer(Modifier.height(6.dp))

    when (state) {
        UpdateUiState.Idle -> {
            ComicOutlinedButton(
                onClick = onCheck,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Buscar actualización")
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Al abrir la app se comprueba automáticamente si hay una versión nueva; aquí puedes hacerlo cuando quieras.",
                style = MaterialTheme.typography.bodySmall,
                color = comic.muted
            )
        }

        UpdateUiState.Checking -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Buscando actualizaciones…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = comic.ink
                )
            }
        }

        is UpdateUiState.UpToDate -> {
            Text(
                "Tienes la última versión ($currentVersion).",
                style = MaterialTheme.typography.bodyMedium,
                color = comic.ink
            )
            Spacer(Modifier.height(6.dp))
            ComicOutlinedButton(
                onClick = onCheck,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Comprobar de nuevo")
            }
        }

        is UpdateUiState.Available -> {
            Text(
                "Nueva versión disponible: ${state.info.version}",
                style = MaterialTheme.typography.titleSmall,
                color = comic.ink,
                fontWeight = FontWeight.Bold
            )
            val notes = state.info.notes.trim()
            if (notes.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = notes.take(320) + if (notes.length > 320) "…" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
            }
            Spacer(Modifier.height(8.dp))
            ComicButton(
                onClick = { onDownload(state.info) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Descargar e instalar")
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Se descarga desde GitHub y se instala encima de tu versión actual sin borrar tus datos.",
                style = MaterialTheme.typography.bodySmall,
                color = comic.muted
            )
        }

        is UpdateUiState.Downloading -> {
            LinearProgressIndicator(
                progress = { state.progress.coerceIn(0, 100) / 100f },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Descargando ${state.info.version}… ${state.progress} %",
                style = MaterialTheme.typography.bodyMedium,
                color = comic.ink
            )
        }

        is UpdateUiState.Ready -> {
            Text(
                "Actualización ${state.info.version} descargada.",
                style = MaterialTheme.typography.bodyMedium,
                color = comic.ink
            )
            if (state.permissionNeeded) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "Activa «Instalar aplicaciones desconocidas» para ListApp. Al volver, el instalador se abrirá automáticamente.",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.danger,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
            Spacer(Modifier.height(8.dp))
            ComicButton(
                onClick = { onInstall(state.info, state.file) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Instalar actualización")
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Se instalará encima de la versión actual sin borrar tus datos.",
                style = MaterialTheme.typography.bodySmall,
                color = comic.muted
            )
        }

        is UpdateUiState.Installing -> {
            Text(
                "Se ha abierto el instalador del sistema. Confirma la actualización; tus datos se conservarán.",
                style = MaterialTheme.typography.bodyMedium,
                color = comic.ink,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }

        is UpdateUiState.Error -> {
            Text(
                state.message,
                style = MaterialTheme.typography.bodyMedium,
                color = comic.danger,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
            Spacer(Modifier.height(6.dp))
            if (state.info != null) {
                ComicButton(
                    onClick = { onDownload(state.info) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reintentar descarga")
                }
            } else {
                ComicOutlinedButton(
                    onClick = onCheck,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reintentar")
                }
            }
        }
    }
}
