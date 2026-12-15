package com.chicoestudioso.listapp.ui.components

import android.app.TimePickerDialog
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.data.AppSettings
import com.chicoestudioso.listapp.data.GoalRepository
import com.chicoestudioso.listapp.notifications.NotificationHelper
import com.chicoestudioso.listapp.notifications.ReminderScheduler
import com.chicoestudioso.listapp.ui.theme.ComicPalette
import com.chicoestudioso.listapp.ui.theme.LocalComicColors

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
                Text("Copia de seguridad", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onExport, modifier = Modifier.weight(1f)) { Text("Exportar") }
                    OutlinedButton(onClick = onImport, modifier = Modifier.weight(1f)) { Text("Importar") }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Exportar guarda un JSON con objetivos, notas, proyectos y plantillas IA y recetas; importar reemplaza los datos actuales. Los adjuntos no se copian dentro del JSON; las plantillas vinculadas sí se incluyen en el Markdown exportado de cada proyecto.",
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
