package com.chicoestudioso.listapp.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.updates.AppUpdater
import com.chicoestudioso.listapp.updates.InstallAttempt
import com.chicoestudioso.listapp.updates.UpdateException
import com.chicoestudioso.listapp.updates.UpdateInfo
import com.chicoestudioso.listapp.updates.attemptInstallUpdate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.File

private sealed interface PromptUpdateState {
    data object Idle : PromptUpdateState
    data class Downloading(val progress: Int) : PromptUpdateState
    data class Ready(
        val file: File,
        val permissionNeeded: Boolean = false
    ) : PromptUpdateState
    data object Installing : PromptUpdateState
    data class Error(val message: String) : PromptUpdateState
}

/**
 * Aviso mostrado al abrir la app cuando hay una versión nueva publicada en GitHub Releases.
 * Permite descargar e instalar la actualización directamente desde el aviso.
 */
@Composable
fun UpdateAvailableDialog(
    info: UpdateInfo,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val comic = LocalComicColors.current
    val currentVersion = remember { AppUpdater.currentVersion(context) }
    var state by remember(info.tag) { mutableStateOf<PromptUpdateState>(PromptUpdateState.Idle) }
    val scope = rememberCoroutineScope()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val current = state
        if (current is PromptUpdateState.Ready) {
            state = when (val attempt = attemptInstallUpdate(context, current.file)) {
                InstallAttempt.Started -> PromptUpdateState.Installing
                InstallAttempt.NeedsPermission -> current.copy(permissionNeeded = true)
                is InstallAttempt.Failed -> PromptUpdateState.Error(attempt.message)
            }
        }
    }

    val launchPermissionSettings: () -> Unit = {
        runCatching { permissionLauncher.launch(AppUpdater.installPermissionIntent(context)) }
            .onFailure {
                state = PromptUpdateState.Error(
                    "No se pudo abrir el permiso para instalar aplicaciones."
                )
            }
    }

    val startUpdate: () -> Unit = {
        if (state !is PromptUpdateState.Downloading) {
            scope.launch {
                state = PromptUpdateState.Downloading(0)
                try {
                    val file = AppUpdater.downloadUpdate(context, info) { percent ->
                        state = PromptUpdateState.Downloading(percent)
                    }
                    when (val attempt = attemptInstallUpdate(context, file)) {
                        InstallAttempt.Started -> state = PromptUpdateState.Installing
                        InstallAttempt.NeedsPermission -> {
                            state = PromptUpdateState.Ready(file, permissionNeeded = true)
                            launchPermissionSettings()
                        }
                        is InstallAttempt.Failed ->
                            state = PromptUpdateState.Error(attempt.message)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: UpdateException) {
                    state = PromptUpdateState.Error(
                        e.message ?: "No se pudo descargar la actualización."
                    )
                } catch (e: Exception) {
                    state = PromptUpdateState.Error(
                        "No se pudo descargar la actualización: ${e.message ?: "error desconocido"}"
                    )
                }
            }
        }
    }

    val retryInstall: () -> Unit = {
        val current = state
        if (current is PromptUpdateState.Ready) {
            when (val attempt = attemptInstallUpdate(context, current.file)) {
                InstallAttempt.Started -> state = PromptUpdateState.Installing
                InstallAttempt.NeedsPermission -> {
                    state = current.copy(permissionNeeded = true)
                    launchPermissionSettings()
                }
                is InstallAttempt.Failed -> state = PromptUpdateState.Error(attempt.message)
            }
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (state !is PromptUpdateState.Downloading) onDismiss()
        },
        title = { Text("Nueva versión disponible") },
        text = {
            Column {
                Text(
                    "ListApp ${info.version} ya está disponible.",
                    style = MaterialTheme.typography.titleSmall,
                    color = comic.ink,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Tienes instalada la versión $currentVersion. Se instalará encima sin borrar tus datos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )

                val notes = info.notes.trim()
                if (notes.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 140.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = comic.ink
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                when (val current = state) {
                    PromptUpdateState.Idle -> {
                        Text(
                            "¿Quieres descargarla e instalarla ahora?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = comic.ink
                        )
                    }

                    is PromptUpdateState.Downloading -> {
                        LinearProgressIndicator(
                            progress = { current.progress.coerceIn(0, 100) / 100f },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Descargando… ${current.progress} %",
                            style = MaterialTheme.typography.bodyMedium,
                            color = comic.ink
                        )
                    }

                    is PromptUpdateState.Ready -> {
                        Text(
                            "Descarga completada. Pulsa «Instalar actualización» para abrir el instalador.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = comic.ink
                        )
                        if (current.permissionNeeded) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Activa «Instalar aplicaciones desconocidas» para ListApp. Al volver, el instalador se abrirá automáticamente.",
                                style = MaterialTheme.typography.bodySmall,
                                color = comic.danger,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                            )
                        }
                    }

                    PromptUpdateState.Installing -> {
                        Text(
                            "Se ha abierto el instalador del sistema. Confirma la instalación; tus datos se conservarán.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = comic.ink,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }

                    is PromptUpdateState.Error -> {
                        Text(
                            current.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = comic.danger,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (state) {
                PromptUpdateState.Idle -> {
                    Button(onClick = startUpdate) { Text("Actualizar") }
                }

                is PromptUpdateState.Downloading -> {
                    Button(onClick = {}, enabled = false) { Text("Descargando…") }
                }

                is PromptUpdateState.Ready -> {
                    Button(onClick = retryInstall) { Text("Instalar actualización") }
                }

                PromptUpdateState.Installing -> {
                    Button(onClick = onDismiss) { Text("Cerrar") }
                }

                is PromptUpdateState.Error -> {
                    Button(onClick = startUpdate) { Text("Reintentar") }
                }
            }
        },
        dismissButton = {
            if (state !is PromptUpdateState.Installing) {
                TextButton(onClick = onDismiss) {
                    Text(
                        if (state is PromptUpdateState.Downloading) {
                            "Cancelar"
                        } else {
                            "Ahora no"
                        }
                    )
                }
            }
        }
    )
}
