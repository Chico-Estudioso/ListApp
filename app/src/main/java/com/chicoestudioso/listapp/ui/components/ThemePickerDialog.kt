package com.chicoestudioso.listapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.ui.theme.ComicPalette
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.ui.theme.comicColorsFor

/** Botón rápido para abrir el selector de colores y tema desde la barra superior. */
@Composable
fun ThemeQuickButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Text(
            text = "🎨",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.clearAndSetSemantics {
                contentDescription = "Cambiar colores y tema"
            }
        )
    }
}

/** Selector visual de paletas y modo oscuro con vista previa en directo. */
@Composable
fun ThemePickerDialog(
    darkMode: Boolean,
    palette: ComicPalette,
    highContrast: Boolean,
    onThemeChange: (Boolean, ComicPalette) -> Unit,
    onDismiss: () -> Unit
) {
    val comic = LocalComicColors.current
    var darkState by remember(darkMode) { mutableStateOf(darkMode) }
    var paletteState by remember(palette) { mutableStateOf(palette) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Colores y tema", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text("Elige una paleta", style = MaterialTheme.typography.titleMedium, color = comic.ink)
                Spacer(Modifier.height(6.dp))

                ComicPalette.entries.forEach { option ->
                    val selected = paletteState == option
                    val preview = comicColorsFor(option, darkState, highContrast = false)
                    Card(
                        onClick = {
                            paletteState = option
                            onThemeChange(darkState, option)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .semantics {
                                stateDescription = if (selected) {
                                    "Paleta seleccionada"
                                } else {
                                    "Paleta no seleccionada"
                                }
                            },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) comic.blue else comic.muted.copy(alpha = 0.4f)
                        ),
                        colors = CardDefaults.cardColors(containerColor = preview.paper),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(
                                    preview.ink,
                                    preview.yellow,
                                    preview.pink,
                                    preview.blue,
                                    preview.green
                                ).forEach { swatch ->
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(
                                                1.dp,
                                                preview.ink.copy(alpha = 0.25f),
                                                CircleShape
                                            )
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = preview.ink,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Seleccionada",
                                    tint = preview.ink
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Modo oscuro",
                            style = MaterialTheme.typography.bodyLarge,
                            color = comic.ink
                        )
                        Text(
                            "Paleta nocturna para ver mejor de noche",
                            style = MaterialTheme.typography.bodySmall,
                            color = comic.muted
                        )
                    }
                    Switch(
                        checked = darkState,
                        onCheckedChange = { checked ->
                            darkState = checked
                            onThemeChange(checked, paletteState)
                        },
                        modifier = Modifier.semantics { contentDescription = "Modo oscuro" }
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text("Vista previa", style = MaterialTheme.typography.titleMedium, color = comic.ink)
                Spacer(Modifier.height(6.dp))
                val live = comicColorsFor(paletteState, darkState, highContrast = false)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(live.paper)
                        .border(2.dp, live.ink, RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "Mis Objetivos",
                        style = MaterialTheme.typography.titleMedium,
                        color = live.ink
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PreviewChip("Hecho", live.green, Color.White)
                        PreviewChip("Prioridad", live.pink, Color.White)
                        PreviewChip("Nota", live.yellow, live.ink)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Así se verán tus tarjetas y botones.",
                        style = MaterialTheme.typography.bodySmall,
                        color = live.muted
                    )
                }

                if (highContrast) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "El alto contraste está activado en Ajustes y tiene prioridad sobre las paletas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = comic.danger
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Listo") }
        }
    )
}

@Composable
private fun PreviewChip(text: String, background: Color, foreground: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = foreground,
            fontWeight = FontWeight.Bold
        )
    }
}
