package com.chicoestudioso.listapp.ui.components

import android.app.TimePickerDialog
import android.content.Context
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.chicoestudioso.listapp.data.AppSettings
import com.chicoestudioso.listapp.data.DictationLanguage
import com.chicoestudioso.listapp.data.GoalRepository
import com.chicoestudioso.listapp.notifications.NotificationHelper
import com.chicoestudioso.listapp.notifications.ReminderScheduler
import com.chicoestudioso.listapp.ui.theme.ComicPalette
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.updates.AppUpdater
import com.chicoestudioso.listapp.updates.UpdateException
import com.chicoestudioso.listapp.updates.UpdateInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun SettingsDialog(
    darkMode: Boolean,
    palette: ComicPalette,
    largeText: Boolean,
    highContrast: Boolean,
    onThemeChange: (Boolean, ComicPalette) -> Unit,
    onAccessibilityChange: (Boolean, Boolean) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val comic = LocalComicColors.current

    var reminderEnabled by remember { mutableStateOf(AppSettings.isReminderEnabled(context)) }
    var hour by remember { mutableIntStateOf(AppSettings.reminderHour(context)) }
    var minute by remember { mutableIntStateOf(AppSettings.reminderMinute(context)) }
    var darkModeState by remember { mutableStateOf(darkMode) }
    var paletteState by remember { mutableStateOf(palette) }
    var largeTextState by remember { mutableStateOf(largeText) }
    var highContrastState by remember { mutableStateOf(highContrast) }
    var dictationLanguage by remember { mutableStateOf(AppSettings.dictationLanguage(context)) }
    var dictationVocabulary by remember {
        mutableStateOf(AppSettings.dictationVocabulary(context).joinToString("\n"))
    }

    val currentVersion = remember { AppUpdater.currentVersion(context) }
    var updateState by remember { mutableStateOf<UpdateUiState>(UpdateUiState.Idle) }
    val scope = rememberCoroutineScope()

    val installPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val state = updateState
        if (state is UpdateUiState.Ready) {
            updateState = when (val attempt = attemptInstall(context, state.file)) {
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
                when (val attempt = attemptInstall(context, file)) {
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajustes", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                UpdatesSection(
                    currentVersion = currentVersion,
                    state = updateState,
                    onCheck = startCheck,
                    onDownload = startDownload,
                    onInstall = { info, file ->
                        when (val attempt = attemptInstall(context, file)) {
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

                OutlinedButton(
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

                Button(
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

                OutlinedButton(
                    onClick = { NotificationHelper.cancelGoalsNotification(context) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ocultar notificación")
                }

                Spacer(Modifier.height(16.dp))
                Text("Apariencia", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Modo oscuro", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Switch(checked = darkModeState, onCheckedChange = { darkModeState = it })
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
                            onClick = { paletteState = option },
                            label = { Text(option.label) }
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
                        onCheckedChange = { largeTextState = it },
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
                        onCheckedChange = { highContrastState = it },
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
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onExport, modifier = Modifier.weight(1f)) { Text("Exportar") }
                    OutlinedButton(onClick = onImport, modifier = Modifier.weight(1f)) { Text("Importar") }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Exportar guarda un JSON con objetivos, notas, proyectos y plantillas IA, recetas y guías; importar reemplaza los datos actuales. Los adjuntos no se copian dentro del JSON; las plantillas vinculadas sí se incluyen en el Markdown exportado de cada proyecto.",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )

                Spacer(Modifier.height(8.dp))
                Text(
                    "Toca los checkboxes de la notificación desplegada para marcar objetivos completados. La notificación y el widget incluyen descripciones para TalkBack.",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                AppSettings.setReminder(context, reminderEnabled, hour, minute)
                ReminderScheduler.apply(context)
                AppSettings.setDictationLanguage(context, dictationLanguage)
                AppSettings.setDictationVocabulary(context, dictationVocabulary.lines())
                onThemeChange(darkModeState, paletteState)
                onAccessibilityChange(largeTextState, highContrastState)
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

private sealed interface InstallAttempt {
    data object Started : InstallAttempt
    data object NeedsPermission : InstallAttempt
    data class Failed(val message: String) : InstallAttempt
}

private fun attemptInstall(context: Context, file: File): InstallAttempt {
    if (!AppUpdater.canInstallPackages(context)) return InstallAttempt.NeedsPermission
    return runCatching { AppUpdater.launchInstaller(context, file) }.fold(
        onSuccess = { InstallAttempt.Started },
        onFailure = { error ->
            InstallAttempt.Failed(
                "No se pudo abrir el instalador: ${error.message ?: "error desconocido"}"
            )
        }
    )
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
            OutlinedButton(
                onClick = onCheck,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Buscar actualización")
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Comprueba en GitHub si hay una versión nueva y descárgala sin salir de la app.",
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
            OutlinedButton(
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
            Button(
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
            Button(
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
                Button(
                    onClick = { onDownload(state.info) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reintentar descarga")
                }
            } else {
                OutlinedButton(
                    onClick = onCheck,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reintentar")
                }
            }
        }
    }
}
