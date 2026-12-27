package com.chicoestudioso.listapp.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.chicoestudioso.listapp.R
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chicoestudioso.listapp.actions.CalendarInfo
import com.chicoestudioso.listapp.actions.QuickAction
import com.chicoestudioso.listapp.actions.QuickActionCalendar
import com.chicoestudioso.listapp.actions.QuickActionParser
import com.chicoestudioso.listapp.actions.QuickActionText
import com.chicoestudioso.listapp.data.AppSettings
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.ui.theme.comicShadow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val quickExamples: List<Pair<String, String>> = listOf(
    "Alarma 7:30" to "Alarma a las 7:30",
    "Evento mañana 10:00" to "Evento mañana a las 10:00 reunión de equipo",
    "Recordar mañana 9:00" to "Recordar mañana a las 9:00 llamar al médico",
    "Temporizador 10 min" to "Temporizador de 10 minutos",
    "Nota: ideas" to "Nota: ideas para el proyecto",
    "Abrir WhatsApp" to "Abrir WhatsApp",
    "Cómo llegar" to "Cómo llegar a la Puerta del Sol",
    "Llamar" to "Llamar al 600123123"
)

/**
 * Diálogo de acción rápida: texto o voz → vista previa → ejecución.
 * Para eventos de calendario guarda directo en [android.provider.CalendarContract]
 * (pidiendo permiso y dejando elegir calendario) o abre el formulario prellenado.
 *
 * Si [autoStartDictation] es verdadero, el micrófono se activa al abrir el diálogo
 * (útil al lanzarlo desde un widget para usar ListApp como "Ok Google" rápido).
 */
@Composable
fun QuickActionDialog(
    initialText: String,
    initialImageUri: Uri?,
    onDismiss: () -> Unit,
    onExecute: (QuickAction) -> Unit,
    onCreateNote: (QuickAction.CreateNote, Uri?) -> Unit,
    autoStartDictation: Boolean = false
) {
    val context = LocalContext.current
    val comic = LocalComicColors.current

    // Controlador compartido para poder iniciar el dictado desde fuera (widget).
    val controller = remember { DictationController(context.applicationContext) }

    var command by remember { mutableStateOf(initialText) }
    val parsed: QuickAction? = remember(command) {
        if (command.isBlank()) null else QuickActionParser.parse(command)
    }

    var calendarPermissionGranted by remember { mutableStateOf(QuickActionCalendar.hasPermission(context)) }
    var calendars by remember { mutableStateOf<List<CalendarInfo>>(emptyList()) }
    var calendarsLoaded by remember { mutableStateOf(false) }
    var selectedCalendarId by remember { mutableStateOf<Long?>(null) }
    var calendarMenuOpen by remember { mutableStateOf(false) }
    var pendingInsertAfterGrant by remember { mutableStateOf(false) }
    var autoInsertEvent by remember { mutableStateOf<QuickAction.CalendarEvent?>(null) }
    val latestParsed by rememberUpdatedState(parsed)

    // Arranca el reconocedor si hay micrófono y servicio disponible (asume permiso concedido).
    val startDictationInternal = remember(controller) {
        {
            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                controller.start(
                    initialText = command,
                    onTextChange = { command = it },
                    onStateChange = { /* El botón de micrófono sirve como indicador visual */ },
                    onError = { message ->
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    }
                )
            } else {
                Toast.makeText(
                    context,
                    context.getString(R.string.quick_action_voice_unavailable),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // Pide el permiso de micrófono y, si se concede, arranca el dictado automático del widget.
    val dictationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startDictationInternal()
        else Toast.makeText(
            context,
            context.getString(R.string.quick_action_permission_denied),
            Toast.LENGTH_LONG
        ).show()
    }

    // Pide el permiso si falta y arranca; al concederse se reintenta con el controlador directo.
    val startDictationIfNeeded = remember(dictationPermissionLauncher, startDictationInternal) {
        {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                dictationPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
            } else {
                startDictationInternal()
            }
        }
    }

    // Si se lanzó desde el widget, activa el micrófono automáticamente al mostrar el diálogo.
    LaunchedEffect(autoStartDictation) {
        if (autoStartDictation) startDictationIfNeeded()
    }

    fun openFallbackAndFinish(event: QuickAction.CalendarEvent, message: String) {
        val opened = QuickActionCalendar.openFallback(context, event)
        Toast.makeText(
            context,
            if (opened) message else "No se encontró una app de calendario",
            Toast.LENGTH_LONG
        ).show()
        if (opened) onDismiss()
    }

    fun insertOrFallback(event: QuickAction.CalendarEvent) {
        val list = calendars
        if (list.isEmpty()) {
            openFallbackAndFinish(event, "Abriendo el formulario del calendario")
            return
        }
        val target = list.firstOrNull { it.id == selectedCalendarId } ?: list.first()
        val result = QuickActionCalendar.insertEvent(context, target.id, event)
        if (result.isSuccess) {
            Toast.makeText(
                context,
                "Evento añadido a ${target.label}",
                Toast.LENGTH_SHORT
            ).show()
            onDismiss()
        } else {
            openFallbackAndFinish(
                event,
                "No se pudo guardar directo: se abre el formulario del calendario"
            )
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = QuickActionCalendar.hasPermission(context) ||
            (
                result[Manifest.permission.READ_CALENDAR] == true &&
                    result[Manifest.permission.WRITE_CALENDAR] == true
                )
        calendarPermissionGranted = granted
        if (granted) {
            if (pendingInsertAfterGrant) {
                pendingInsertAfterGrant = false
                autoInsertEvent = latestParsed as? QuickAction.CalendarEvent
            }
        } else {
            pendingInsertAfterGrant = false
            val event = latestParsed as? QuickAction.CalendarEvent
            if (event != null) {
                openFallbackAndFinish(
                    event,
                    "Sin permiso de calendario: se abre el formulario del calendario"
                )
            } else {
                Toast.makeText(context, "Sin permiso de calendario", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(calendarPermissionGranted) {
        if (calendarPermissionGranted) {
            val loaded = withContext(Dispatchers.IO) {
                QuickActionCalendar.writableCalendars(context)
            }
            calendars = loaded
            calendarsLoaded = true
            val savedId = AppSettings.quickCalendarId(context)
            selectedCalendarId = loaded.firstOrNull { it.id == savedId }?.id
                ?: loaded.firstOrNull()?.id
        }
    }

    LaunchedEffect(calendarPermissionGranted, calendarsLoaded, autoInsertEvent) {
        val event = autoInsertEvent ?: return@LaunchedEffect
        if (calendarPermissionGranted && calendarsLoaded) {
            autoInsertEvent = null
            insertOrFallback(event)
        }
    }

    val isCalendarAction = parsed is QuickAction.CalendarEvent
    val canSaveAsNote = command.isNotBlank() && parsed !is QuickAction.CreateNote
    val primaryEnabled = parsed != null && parsed !is QuickAction.Unknown

    fun saveAsNote() {
        val text = command.trim()
        val firstLine = text.lineSequence().firstOrNull()?.trim().orEmpty()
        val note = QuickAction.CreateNote(
            title = firstLine.take(60).ifBlank {
                if (initialImageUri != null) "Nota de captura" else "Nota rápida"
            },
            content = text
        )
        onCreateNote(note, initialImageUri)
        onDismiss()
    }

    ComicAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "⚡ Acción rápida",
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = command,
                    onValueChange = { command = it },
                    label = { Text("¿Qué quieres hacer?") },
                    placeholder = { Text("Alarma a las 7:30, evento mañana a las 10, nota: ideas…") },
                    trailingIcon = {
                        DictationButton(
                            currentText = command,
                            onTextChange = { command = it },
                            fieldDescription = "acción rápida",
                            controller = controller
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickExamples.forEach { (label, example) ->
                        FilterChip(
                            selected = false,
                            onClick = { command = example },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

                if (parsed == null) {
                    Text(
                        text = "Escribe o dicta una orden, o toca un ejemplo. Verás la vista previa antes de ejecutar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = comic.muted
                    )
                } else {
                    val action = parsed
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .comicShadow(comic.ink, RoundedCornerShape(18.dp), 3.dp, 3.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = comic.card),
                        border = BorderStroke(2.dp, comic.ink),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = QuickActionText.glyph(action),
                                    fontSize = 26.sp,
                                    modifier = Modifier.semantics {
                                        contentDescription = "Vista previa"
                                    }
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = QuickActionText.title(action),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = comic.ink
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            QuickActionText.details(action).forEach { line ->
                                Text(
                                    text = "• $line",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = comic.ink.copy(alpha = 0.82f)
                                )
                            }
                        }
                    }

                    if (action is QuickAction.CalendarEvent) {
                        Spacer(Modifier.height(10.dp))
                        if (!calendarPermissionGranted) {
                            Text(
                                text = "La primera vez se pedirá permiso de calendario para guardar el evento directamente. Si no lo das, se abrirá el formulario prellenado.",
                                style = MaterialTheme.typography.bodySmall,
                                color = comic.muted
                            )
                        } else if (calendarsLoaded && calendars.isNotEmpty()) {
                            val selected = calendars.firstOrNull { it.id == selectedCalendarId }
                                ?: calendars.first()
                            Text(
                                text = "Calendario",
                                style = MaterialTheme.typography.labelLarge,
                                color = comic.ink
                            )
                            Spacer(Modifier.height(4.dp))
                            Box(Modifier.fillMaxWidth()) {
                                ComicOutlinedButton(
                                    onClick = { calendarMenuOpen = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("📅 ${selected.label}")
                                }
                                DropdownMenu(
                                    expanded = calendarMenuOpen,
                                    onDismissRequest = { calendarMenuOpen = false }
                                ) {
                                    calendars.forEach { calendar ->
                                        DropdownMenuItem(
                                            text = { Text(calendar.label) },
                                            onClick = {
                                                selectedCalendarId = calendar.id
                                                AppSettings.setQuickCalendarId(context, calendar.id)
                                                calendarMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                        } else if (calendarsLoaded) {
                            Text(
                                text = "No hay calendarios editables en el dispositivo; se abrirá el formulario de tu app de calendario.",
                                style = MaterialTheme.typography.bodySmall,
                                color = comic.muted
                            )
                        } else {
                            Text(
                                text = "Buscando calendarios…",
                                style = MaterialTheme.typography.bodySmall,
                                color = comic.muted
                            )
                        }
                    }
                }

                if (initialImageUri != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "🖼️ Imagen adjunta: si guardas una nota, se añadirá a sus archivos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = comic.muted
                    )
                }

                if (canSaveAsNote) {
                    Spacer(Modifier.height(12.dp))
                    ComicOutlinedButton(
                        onClick = { saveAsNote() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("📝 Guardar como nota")
                    }
                }
            }
        },
        confirmButton = {
            val action = parsed
            val label = when {
                action == null || action is QuickAction.Unknown -> "Ejecutar"
                action is QuickAction.CalendarEvent &&
                    calendarPermissionGranted &&
                    calendarsLoaded &&
                    calendars.isEmpty() -> "Abrir calendario"
                isCalendarAction && !primaryEnabled -> "Ejecutar"
                else -> QuickActionText.primaryLabel(action)
            }
            ComicButton(
                onClick = {
                    val current = parsed ?: return@ComicButton
                    if (current is QuickAction.CalendarEvent) {
                        if (!calendarPermissionGranted) {
                            pendingInsertAfterGrant = true
                            permissionLauncher.launch(QuickActionCalendar.permissions)
                        } else if (!calendarsLoaded) {
                            autoInsertEvent = current
                        } else {
                            insertOrFallback(current)
                        }
                    } else {
                        onExecute(current)
                        onDismiss()
                    }
                },
                enabled = primaryEnabled
            ) {
                Text(label)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
