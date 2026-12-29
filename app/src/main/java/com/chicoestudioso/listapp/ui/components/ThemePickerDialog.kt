package com.chicoestudioso.listapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.data.CustomPaletteColors
import com.chicoestudioso.listapp.data.CustomTheme
import com.chicoestudioso.listapp.data.DefaultCustomTheme
import com.chicoestudioso.listapp.data.ThemeMode
import com.chicoestudioso.listapp.data.parseHexColor
import com.chicoestudioso.listapp.data.toHexRgb
import com.chicoestudioso.listapp.ui.theme.ComicPalette
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.ui.theme.comicColorsFor
import com.chicoestudioso.listapp.ui.theme.onColor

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
    customTheme: CustomTheme,
    themeMode: ThemeMode = ThemeMode.MANUAL,
    themeDarkStart: Int = 20 * 60,
    themeLightStart: Int = 7 * 60,
    onThemeChange: (Boolean, ComicPalette) -> Unit,
    onThemeModeChange: (ThemeMode, Int, Int) -> Unit = { _, _, _ -> },
    onCustomThemeChange: (CustomTheme) -> Unit,
    onDismiss: () -> Unit
) {
    val comic = LocalComicColors.current
    var darkState by remember(darkMode) { mutableStateOf(darkMode) }
    var paletteState by remember(palette) { mutableStateOf(palette) }
    var customState by remember(customTheme) { mutableStateOf(customTheme) }
    var themeModeState by remember(themeMode) { mutableStateOf(themeMode) }
    var darkStartState by remember(themeDarkStart) { mutableIntStateOf(themeDarkStart) }
    var lightStartState by remember(themeLightStart) { mutableIntStateOf(themeLightStart) }
    var showCustomEditor by remember { mutableStateOf(false) }

    if (showCustomEditor) {
        CustomThemeEditorDialog(
            theme = customState,
            onThemeChange = { updated ->
                customState = updated
                onCustomThemeChange(updated)
            },
            onDismiss = { showCustomEditor = false }
        )
    }

    ComicAlertDialog(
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
                    val preview = comicColorsFor(option, darkState, highContrast = false, customTheme = customState)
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

                if (paletteState == ComicPalette.CUSTOM) {
                    Spacer(Modifier.height(4.dp))
                    ComicOutlinedButton(
                        onClick = { showCustomEditor = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("🎨 Editar colores personalizados")
                    }
                }

                Spacer(Modifier.height(12.dp))
                ThemeModeControls(
                    themeMode = themeModeState,
                    darkStartMinute = darkStartState,
                    lightStartMinute = lightStartState,
                    onThemeModeChange = { mode, darkStart, lightStart ->
                        themeModeState = mode
                        darkStartState = darkStart
                        lightStartState = lightStart
                        onThemeModeChange(mode, darkStart, lightStart)
                    }
                )

                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Modo oscuro",
                            style = MaterialTheme.typography.bodyLarge,
                            color = comic.ink
                        )
                        Text(
                            if (themeModeState == ThemeMode.MANUAL) {
                                "Paleta nocturna para ver mejor de noche"
                            } else {
                                "Se usa como referencia; cambia el modo arriba para elegirlo a mano"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = comic.muted
                        )
                    }
                    Switch(
                        checked = darkState,
                        onCheckedChange = { checked ->
                            if (themeModeState != ThemeMode.MANUAL) {
                                themeModeState = ThemeMode.MANUAL
                                onThemeModeChange(ThemeMode.MANUAL, darkStartState, lightStartState)
                            }
                            darkState = checked
                            onThemeChange(checked, paletteState)
                        },
                        modifier = Modifier.semantics { contentDescription = "Modo oscuro" }
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text("Vista previa", style = MaterialTheme.typography.titleMedium, color = comic.ink)
                Spacer(Modifier.height(6.dp))
                val live = comicColorsFor(paletteState, darkState, highContrast = false, customTheme = customState)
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
                        PreviewChip("Hecho", live.green, live.onColor(live.green))
                        PreviewChip("Prioridad", live.pink, live.onColor(live.pink))
                        PreviewChip("Nota", live.yellow, live.onColor(live.yellow))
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
            ComicButton(onClick = onDismiss) { Text("Listo") }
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

private enum class CustomColorSlot(val label: String) {
    PAPER("Fondo"),
    CARD("Tarjeta"),
    INK("Texto"),
    YELLOW("Cabecera / acento"),
    BLUE("Principal"),
    PINK("Secundaria"),
    GREEN("Éxito"),
    DANGER("Peligro")
}

private fun CustomPaletteColors.colorFor(slot: CustomColorSlot): Color = when (slot) {
    CustomColorSlot.PAPER -> paper
    CustomColorSlot.CARD -> card
    CustomColorSlot.INK -> ink
    CustomColorSlot.YELLOW -> yellow
    CustomColorSlot.BLUE -> blue
    CustomColorSlot.PINK -> pink
    CustomColorSlot.GREEN -> green
    CustomColorSlot.DANGER -> danger
}

private fun CustomPaletteColors.withColor(slot: CustomColorSlot, color: Color): CustomPaletteColors =
    when (slot) {
        CustomColorSlot.PAPER -> copy(paper = color)
        CustomColorSlot.CARD -> copy(card = color)
        CustomColorSlot.INK -> copy(ink = color)
        CustomColorSlot.YELLOW -> copy(yellow = color)
        CustomColorSlot.BLUE -> copy(blue = color)
        CustomColorSlot.PINK -> copy(pink = color)
        CustomColorSlot.GREEN -> copy(green = color)
        CustomColorSlot.DANGER -> copy(danger = color)
    }

/** Editor de paleta propia con selector HSV (tono, saturación y brillo). */
@Composable
fun CustomThemeEditorDialog(
    theme: CustomTheme,
    onThemeChange: (CustomTheme) -> Unit,
    onDismiss: () -> Unit
) {
    val comic = LocalComicColors.current
    var current by remember(theme) { mutableStateOf(theme) }
    var editingDark by remember { mutableStateOf(false) }
    var pickingSlot by remember { mutableStateOf<CustomColorSlot?>(null) }

    val active = if (editingDark) current.dark else current.light
    val preview = comicColorsFor(
        ComicPalette.CUSTOM,
        editingDark,
        highContrast = false,
        customTheme = current
    )

    fun update(colors: CustomPaletteColors) {
        current = if (editingDark) current.copy(dark = colors) else current.copy(light = colors)
        onThemeChange(current)
    }

    ComicAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mi paleta", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !editingDark,
                        onClick = { editingDark = false },
                        label = { Text("Variante clara") }
                    )
                    FilterChip(
                        selected = editingDark,
                        onClick = { editingDark = true },
                        label = { Text("Variante oscura") }
                    )
                }
                Spacer(Modifier.height(8.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(preview.paper)
                        .border(2.dp, preview.ink, RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        "Vista previa",
                        style = MaterialTheme.typography.titleMedium,
                        color = preview.ink
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PreviewChip("Hecho", preview.green, preview.onColor(preview.green))
                        PreviewChip("Acento", preview.yellow, preview.onColor(preview.yellow))
                        PreviewChip("Nota", preview.pink, preview.onColor(preview.pink))
                    }
                }
                Spacer(Modifier.height(10.dp))

                Text(
                    "Toca un color para cambiarlo",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
                Spacer(Modifier.height(4.dp))

                CustomColorSlot.entries.forEach { slot ->
                    val color = active.colorFor(slot)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { pickingSlot = slot }
                            .semantics {
                                contentDescription = "Cambiar color ${slot.label}"
                                stateDescription = color.toHexRgb()
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(1.dp, comic.ink.copy(alpha = 0.5f), CircleShape)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            slot.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = comic.ink,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            color.toHexRgb(),
                            style = MaterialTheme.typography.labelSmall,
                            color = comic.muted
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = {
                        current = DefaultCustomTheme
                        onThemeChange(current)
                    }
                ) {
                    Text("Restablecer colores predeterminados")
                }
            }
        },
        confirmButton = {
            ComicButton(onClick = onDismiss) { Text("Listo") }
        },
        dismissButton = {
            TextButton(onClick = {
                current = if (editingDark) {
                    current.copy(dark = DefaultCustomTheme.dark)
                } else {
                    current.copy(light = DefaultCustomTheme.light)
                }
                onThemeChange(current)
            }) {
                Text("Restablecer variante")
            }
        }
    )

    pickingSlot?.let { slot ->
        key(slot) {
            val initial = active.colorFor(slot)
            ColorPickerDialog(
                title = "${slot.label} (${if (editingDark) "oscura" else "clara"})",
                initial = initial,
                onColorChange = { color ->
                    update(active.withColor(slot, color))
                },
                onDismiss = { pickingSlot = null }
            )
        }
    }
}

/** Selector de color HSV sencillo con vista previa y campo hexadecimal. */
@Composable
fun ColorPickerDialog(
    title: String,
    initial: Color,
    onColorChange: (Color) -> Unit,
    onDismiss: () -> Unit
) {
    val comic = LocalComicColors.current
    val hsv = remember {
        val array = FloatArray(3)
        android.graphics.Color.colorToHSV(initial.toArgb(), array)
        array
    }
    var hue by remember { mutableFloatStateOf(hsv[0]) }
    var saturation by remember { mutableFloatStateOf(hsv[1]) }
    var value by remember { mutableFloatStateOf(hsv[2].coerceAtLeast(0.08f)) }
    var hexInput by remember { mutableStateOf(initial.toHexRgb()) }
    var hexError by remember { mutableStateOf(false) }

    val color = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value)))

    ComicAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(color)
                        .border(2.dp, comic.ink, RoundedCornerShape(16.dp))
                        .semantics { contentDescription = "Vista previa del color ${color.toHexRgb()}" }
                )

                Text("Tono", style = MaterialTheme.typography.labelLarge, color = comic.ink)
                Slider(
                    value = hue,
                    onValueChange = {
                        hue = it
                        hexError = false
                        onColorChange(Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value))))
                    },
                    valueRange = 0f..360f,
                    modifier = Modifier.semantics { contentDescription = "Tono" }
                )
                Text("Saturación", style = MaterialTheme.typography.labelLarge, color = comic.ink)
                Slider(
                    value = saturation,
                    onValueChange = {
                        saturation = it
                        hexError = false
                        onColorChange(Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value))))
                    },
                    valueRange = 0f..1f,
                    modifier = Modifier.semantics { contentDescription = "Saturación" }
                )
                Text("Brillo", style = MaterialTheme.typography.labelLarge, color = comic.ink)
                Slider(
                    value = value,
                    onValueChange = {
                        value = it
                        hexError = false
                        onColorChange(Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value))))
                    },
                    valueRange = 0f..1f,
                    modifier = Modifier.semantics { contentDescription = "Brillo" }
                )

                val currentHex = color.toHexRgb()
                LaunchedEffect(currentHex) {
                    if (!hexError) hexInput = currentHex
                }
                androidx.compose.material3.OutlinedTextField(
                    value = hexInput,
                    onValueChange = { text ->
                        hexInput = text.uppercase()
                        val parsed = parseHexColor(hexInput, Color.Transparent)
                        if (parsed != Color.Transparent && text.removePrefix("#").length == 6) {
                            hexError = false
                            val converted = FloatArray(3)
                            android.graphics.Color.colorToHSV(parsed.toArgb(), converted)
                            hue = converted[0]
                            saturation = converted[1]
                            value = converted[2].coerceAtLeast(0.08f)
                            onColorChange(parsed)
                        } else {
                            hexError = true
                        }
                    },
                    label = { Text("Hexadecimal") },
                    isError = hexError,
                    supportingText = if (hexError) {
                        { Text("Usa el formato #RRGGBB") }
                    } else {
                        null
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            ComicButton(onClick = onDismiss) { Text("Aceptar") }
        }
    )
}
