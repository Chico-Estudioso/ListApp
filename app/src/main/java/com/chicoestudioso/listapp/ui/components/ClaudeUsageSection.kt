package com.chicoestudioso.listapp.ui.components

import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.chicoestudioso.listapp.claude.ClaudeUsageNotifier
import com.chicoestudioso.listapp.claude.ClaudeUsageParser
import com.chicoestudioso.listapp.claude.ClaudeUsageRepository
import com.chicoestudioso.listapp.claude.ClaudeUsageScheduler
import com.chicoestudioso.listapp.claude.ClaudeUsageService
import com.chicoestudioso.listapp.claude.ClaudeUsageSnapshot
import com.chicoestudioso.listapp.claude.ClaudeUsageWindow
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ClaudeUsageSection() {
    val context = LocalContext.current
    val comic = LocalComicColors.current
    val scope = rememberCoroutineScope()

    var hasCredentials by remember { mutableStateOf(ClaudeUsageRepository.hasCredentials(context)) }
    var enabled by remember { mutableStateOf(ClaudeUsageRepository.isEnabled(context)) }
    var snapshot by remember { mutableStateOf(ClaudeUsageRepository.loadSnapshot(context)) }
    var subscription by remember { mutableStateOf(ClaudeUsageRepository.subscriptionType(context)) }
    var notifyThresholds by remember { mutableStateOf(ClaudeUsageRepository.notifyThresholds(context)) }
    var notifyReset by remember { mutableStateOf(ClaudeUsageRepository.notifyReset(context)) }
    var ongoing by remember { mutableStateOf(ClaudeUsageRepository.ongoingNotification(context)) }
    var showCredentials by remember { mutableStateOf(!hasCredentials) }
    var credentialInput by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf(ClaudeUsageRepository.lastError(context)) }
    var exactAllowed by remember { mutableStateOf(ClaudeUsageScheduler.canScheduleExactAlarms(context)) }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.onSuccess { content ->
                if (content.isNullOrBlank()) {
                    errorMessage = "El archivo está vacío."
                } else {
                    credentialInput = content.trim()
                    showCredentials = true
                    errorMessage = null
                    statusMessage = "Archivo cargado. Pulsa «Guardar y consultar»."
                }
            }.onFailure { error ->
                errorMessage = "No se pudo leer el archivo: ${error.message ?: "error desconocido"}"
            }
        }
    }

    fun refreshNow() {
        scope.launch {
            busy = true
            statusMessage = null
            try {
                val updated = ClaudeUsageService.refresh(context)
                snapshot = updated
                errorMessage = null
                statusMessage = "Uso actualizado"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessage = e.message ?: "No se pudo consultar el uso de Claude."
            } finally {
                busy = false
            }
        }
    }

    fun saveAndConsult() {
        val credentials = ClaudeUsageParser.parseCredentials(credentialInput)
        if (credentials == null) {
            errorMessage = "No se reconocen las credenciales. Pega el archivo ~/.claude/.credentials.json o un token OAuth."
            statusMessage = null
            return
        }
        if (!ClaudeUsageRepository.saveCredentials(context, credentials)) {
            errorMessage = "No se pudieron guardar las credenciales de forma segura en este dispositivo."
            statusMessage = null
            return
        }
        credentialInput = ""
        showCredentials = false
        hasCredentials = true
        subscription = ClaudeUsageRepository.subscriptionType(context)
        enabled = true
        ClaudeUsageRepository.setEnabled(context, true)
        ClaudeUsageScheduler.apply(context)
        refreshNow()
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Uso de Claude Code", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            "Consulta el uso compartido de tu cuenta (límite de 5 horas y semanal) y avisa al acercarte al límite y cuando vuelves a tener uso. Usa las credenciales OAuth de Claude Code; se guardan cifradas solo en este móvil y no entran en backups ni en la sincronización web.",
            style = MaterialTheme.typography.bodySmall,
            color = comic.muted
        )
        Spacer(Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Monitor activo", style = MaterialTheme.typography.bodyLarge)
                Text(
                    if (hasCredentials) {
                        "Comprueba el uso cada 30 min y programa avisos de reinicio"
                    } else {
                        "Guarda primero tus credenciales de Claude Code"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
            }
            Switch(
                checked = enabled && hasCredentials,
                enabled = hasCredentials && !busy,
                onCheckedChange = { checked ->
                    if (checked) {
                        ClaudeUsageRepository.setEnabled(context, true)
                        enabled = true
                        ClaudeUsageScheduler.apply(context)
                        refreshNow()
                    } else {
                        ClaudeUsageRepository.setEnabled(context, false)
                        enabled = false
                        ClaudeUsageScheduler.apply(context)
                        statusMessage = "Monitor desactivado"
                        errorMessage = null
                    }
                },
                modifier = Modifier.semantics { contentDescription = "Monitor de uso de Claude activo" }
            )
        }

        if (hasCredentials) {
            Spacer(Modifier.height(4.dp))
            val subscriptionText = subscription?.let { " · plan $it" }.orEmpty()
            Text(
                "Credenciales guardadas$subscriptionText",
                style = MaterialTheme.typography.bodySmall,
                color = comic.muted
            )
        }

        if (showCredentials) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = credentialInput,
                onValueChange = { credentialInput = it },
                label = { Text("Credenciales de Claude Code") },
                placeholder = { Text("{ \"claudeAiOauth\": { … } } o token OAuth") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "En el PC suele estar en ~/.claude/.credentials.json (Windows: %USERPROFILE%\\.claude\\.credentials.json). Pega su contenido o impórtalo como archivo.",
                style = MaterialTheme.typography.bodySmall,
                color = comic.muted
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ComicButton(
                    onClick = { saveAndConsult() },
                    enabled = credentialInput.isNotBlank() && !busy,
                    modifier = Modifier.weight(1f)
                ) { Text("Guardar y consultar") }
                ComicOutlinedButton(
                    onClick = { filePicker.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    enabled = !busy,
                    modifier = Modifier.weight(1f)
                ) { Text("Importar archivo") }
            }
        }

        if (hasCredentials) {
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ComicOutlinedButton(
                    onClick = {
                        showCredentials = !showCredentials
                        credentialInput = ""
                    },
                    enabled = !busy,
                    modifier = Modifier.weight(1f)
                ) { Text(if (showCredentials) "Ocultar campo" else "Cambiar credenciales") }
                ComicOutlinedButton(
                    onClick = {
                        ClaudeUsageRepository.clearCredentials(context)
                        ClaudeUsageScheduler.apply(context)
                        hasCredentials = false
                        enabled = false
                        snapshot = null
                        subscription = null
                        showCredentials = true
                        credentialInput = ""
                        errorMessage = null
                        statusMessage = "Credenciales borradas"
                    },
                    enabled = !busy,
                    modifier = Modifier.weight(1f)
                ) { Text("Borrar") }
            }
        }

        if (busy) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Consultando uso…", style = MaterialTheme.typography.bodySmall, color = comic.muted)
            }
        }

        statusMessage?.let { message ->
            Spacer(Modifier.height(6.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                color = comic.ink,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        errorMessage?.let { message ->
            Spacer(Modifier.height(6.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                color = comic.danger,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }

        if (snapshot != null) {
            Spacer(Modifier.height(10.dp))
            ClaudeUsageRow("Límite de 5 horas", "5h", snapshot!!.fiveHour)
            Spacer(Modifier.height(8.dp))
            ClaudeUsageRow("Límite semanal", "7d", snapshot!!.weekly)
            snapshot!!.opusWeekly?.let { window ->
                Spacer(Modifier.height(4.dp))
                Text(
                    "Semanal Opus: queda un ${window.remainingPercent} %",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
            }
            snapshot!!.sonnetWeekly?.let { window ->
                Spacer(Modifier.height(2.dp))
                Text(
                    "Semanal Sonnet: queda un ${window.remainingPercent} %",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Última consulta: " + SimpleDateFormat("dd MMM HH:mm", Locale.getDefault())
                    .format(Date(snapshot!!.fetchedAtMillis)),
                style = MaterialTheme.typography.bodySmall,
                color = comic.muted
            )
        } else if (hasCredentials) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Todavía no hay datos de uso. Pulsa «Actualizar ahora».",
                style = MaterialTheme.typography.bodySmall,
                color = comic.muted
            )
        }

        if (!hasCredentials && !showCredentials) {
            Spacer(Modifier.height(6.dp))
            ComicOutlinedButton(
                onClick = { showCredentials = true },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Añadir credenciales de Claude Code") }
        }

        if (hasCredentials) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ComicOutlinedButton(
                    onClick = { refreshNow() },
                    enabled = !busy,
                    modifier = Modifier.weight(1f)
                ) { Text("Actualizar ahora") }
                ComicOutlinedButton(
                    onClick = {
                        snapshot?.let {
                            ClaudeUsageNotifier.showStatusNotification(context, it, ongoing = false)
                            statusMessage = "Notificación de uso mostrada"
                        }
                    },
                    enabled = snapshot != null && !busy,
                    modifier = Modifier.weight(1f)
                ) { Text("Mostrar uso") }
            }
        }

        Spacer(Modifier.height(10.dp))
        ClaudeSwitchRow(
            title = "Avisar al acercarme al límite",
            subtitle = "Avisa una vez al alcanzar el 80 %, 95 % y 100 % de uso, con el porcentaje restante",
            checked = notifyThresholds,
            description = "Avisos de umbral de uso de Claude",
            onCheckedChange = {
                notifyThresholds = it
                ClaudeUsageRepository.setNotifyThresholds(context, it)
            }
        )
        ClaudeSwitchRow(
            title = "Avisar al reiniciarse el límite",
            subtitle = "Notificación cuando vuelves a tener uso (5 horas y semanal)",
            checked = notifyReset,
            description = "Aviso de reinicio de límite de Claude",
            onCheckedChange = {
                notifyReset = it
                ClaudeUsageRepository.setNotifyReset(context, it)
                ClaudeUsageScheduler.rescheduleResetAlarms(context)
            }
        )
        ClaudeSwitchRow(
            title = "Notificación fija con el uso actual",
            subtitle = "Muestra el porcentaje restante de forma permanente mientras el monitor esté activo",
            checked = ongoing,
            description = "Notificación fija de uso de Claude",
            onCheckedChange = {
                ongoing = it
                ClaudeUsageRepository.setOngoingNotification(context, it)
                if (it) {
                    snapshot?.let { current ->
                        ClaudeUsageNotifier.showStatusNotification(context, current, ongoing = true)
                    }
                } else {
                    ClaudeUsageNotifier.cancelStatusNotification(context)
                }
            }
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !exactAllowed) {
            Spacer(Modifier.height(6.dp))
            Text(
                "Para avisar justo a la hora de reinicio, permite las alarmas exactas en los ajustes del sistema.",
                style = MaterialTheme.typography.bodySmall,
                color = comic.muted
            )
            Spacer(Modifier.height(4.dp))
            ComicOutlinedButton(
                onClick = {
                    runCatching {
                        context.startActivity(
                            android.content.Intent(
                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:${context.packageName}")
                            )
                        )
                    }
                    exactAllowed = ClaudeUsageScheduler.canScheduleExactAlarms(context)
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Permitir alarmas exactas") }
        }
    }
}

@Composable
private fun ClaudeUsageRow(
    title: String,
    windowKey: String,
    window: ClaudeUsageWindow?
) {
    val comic = LocalComicColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                color = comic.ink,
                modifier = Modifier.weight(1f)
            )
            Text(
                if (window != null) "Queda ${window.remainingPercent} %" else "Sin datos",
                style = MaterialTheme.typography.bodyMedium,
                color = when {
                    window == null -> comic.muted
                    window.remainingPercent <= 5 -> comic.danger
                    window.remainingPercent <= 20 -> comic.orange
                    else -> comic.ink
                },
                fontWeight = FontWeight.Bold
            )
        }
        if (window != null) {
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { window.remainingFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .semantics {
                        contentDescription = "$title: queda ${window.remainingPercent} %"
                    },
                color = when {
                    window.remainingPercent <= 5 -> comic.danger
                    window.remainingPercent <= 20 -> comic.orange
                    else -> comic.green
                },
                trackColor = comic.muted.copy(alpha = 0.25f)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                ClaudeUsageNotifier.resetSentence(windowKey, window.resetsAtMillis) + ".",
                style = MaterialTheme.typography.bodySmall,
                color = comic.muted
            )
        }
    }
}

@Composable
private fun ClaudeSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    description: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val comic = LocalComicColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = comic.muted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.semantics { contentDescription = description }
        )
    }
}
