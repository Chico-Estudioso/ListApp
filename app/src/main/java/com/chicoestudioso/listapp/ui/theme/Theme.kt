package com.chicoestudioso.listapp.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chicoestudioso.listapp.R
import com.chicoestudioso.listapp.data.CustomTheme
import com.chicoestudioso.listapp.data.DefaultCustomTheme

enum class ComicPalette(val label: String) {
    CLASSIC("Clásico"),
    NEON("Neón"),
    PASTEL("Pastel"),
    RETRO("Retro"),
    OCEANO("Océano"),
    CUSTOM("Personalizada")
}

data class ComicColors(
    val ink: Color,
    val paper: Color,
    val yellow: Color,
    val pink: Color,
    val blue: Color,
    val green: Color,
    val orange: Color,
    val purple: Color,
    val danger: Color,
    val card: Color,
    val cardCompleted: Color,
    val muted: Color,
    val isDark: Boolean
)

private val ClassicLight = ComicColors(
    ink = Color(0xFF1B1B2F), paper = Color(0xFFFFF8E7), yellow = Color(0xFFFFC93C),
    pink = Color(0xFFFF4D86), blue = Color(0xFF3D5AFE), green = Color(0xFF19BFAE),
    orange = Color(0xFFFF7A00), purple = Color(0xFF9B5DE5), danger = Color(0xFFD7263D),
    card = Color(0xFFFFFFFF), cardCompleted = Color(0xFFF1F1F4), muted = Color(0xFF5C5C74),
    isDark = false
)

private val ClassicDark = ComicColors(
    ink = Color(0xFFF5F1E8), paper = Color(0xFF1A1A24), yellow = Color(0xFFFFC93C),
    pink = Color(0xFFFF5D8F), blue = Color(0xFF7C8CFF), green = Color(0xFF3DDBC9),
    orange = Color(0xFFFF9A3C), purple = Color(0xFFB98CF0), danger = Color(0xFFFF6B7D),
    card = Color(0xFF242436), cardCompleted = Color(0xFF2C2C3E), muted = Color(0xFFA0A0B8),
    isDark = true
)

private val NeonLight = ComicColors(
    ink = Color(0xFF140A2E), paper = Color(0xFFF2F0FF), yellow = Color(0xFFE6FF00),
    pink = Color(0xFFFF2ECC), blue = Color(0xFF00C2FF), green = Color(0xFF39E75F),
    orange = Color(0xFFFF7A00), purple = Color(0xFFB026FF), danger = Color(0xFFFF1744),
    card = Color(0xFFFFFFFF), cardCompleted = Color(0xFFE8E5F5), muted = Color(0xFF5F5B78),
    isDark = false
)

private val NeonDark = ComicColors(
    ink = Color(0xFFF2EEFF), paper = Color(0xFF0D0B1A), yellow = Color(0xFFE6FF00),
    pink = Color(0xFFFF2ECC), blue = Color(0xFF00E5FF), green = Color(0xFF39FF14),
    orange = Color(0xFFFF9E3D), purple = Color(0xFFC44DFF), danger = Color(0xFFFF4D6D),
    card = Color(0xFF1A1630), cardCompleted = Color(0xFF242042), muted = Color(0xFFA29CC0),
    isDark = true
)

private val PastelLight = ComicColors(
    ink = Color(0xFF343242), paper = Color(0xFFFFF7FA), yellow = Color(0xFFFFD76E),
    pink = Color(0xFFFF8FB2), blue = Color(0xFF7FA8FF), green = Color(0xFF74D9BD),
    orange = Color(0xFFFFAE76), purple = Color(0xFFC99BFF), danger = Color(0xFFE55668),
    card = Color(0xFFFFFFFF), cardCompleted = Color(0xFFF3EEF6), muted = Color(0xFF77748A),
    isDark = false
)

private val PastelDark = ComicColors(
    ink = Color(0xFFF4EEF8), paper = Color(0xFF1F1B26), yellow = Color(0xFFF7D98C),
    pink = Color(0xFFF4A6BD), blue = Color(0xFF9FBFFF), green = Color(0xFF9ADFCB),
    orange = Color(0xFFF2B88F), purple = Color(0xFFCDAAF5), danger = Color(0xFFF28B94),
    card = Color(0xFF2B2535), cardCompleted = Color(0xFF352E42), muted = Color(0xFFB0A8BE),
    isDark = true
)

private val RetroLight = ComicColors(
    ink = Color(0xFF2B2118), paper = Color(0xFFF5E6C8), yellow = Color(0xFFE8B931),
    pink = Color(0xFFD9536F), blue = Color(0xFF3B6BA5), green = Color(0xFF4F8A6E),
    orange = Color(0xFFD97A2B), purple = Color(0xFF7D5BA6), danger = Color(0xFFB23A48),
    card = Color(0xFFFFF8EA), cardCompleted = Color(0xFFEADFCB), muted = Color(0xFF7A6A58),
    isDark = false
)

private val RetroDark = ComicColors(
    ink = Color(0xFFF3E7D3), paper = Color(0xFF231C15), yellow = Color(0xFFF2C94C),
    pink = Color(0xFFF27993), blue = Color(0xFF6E9BD1), green = Color(0xFF74B392),
    orange = Color(0xFFE89A52), purple = Color(0xFFA582C9), danger = Color(0xFFE26372),
    card = Color(0xFF2E251C), cardCompleted = Color(0xFF3A2F24), muted = Color(0xFFA79782),
    isDark = true
)

private val OceanoLight = ComicColors(
    ink = Color(0xFF0B2545), paper = Color(0xFFEAF6FF), yellow = Color(0xFFFFD166),
    pink = Color(0xFFFF6B9D), blue = Color(0xFF1E88E5), green = Color(0xFF00BFA6),
    orange = Color(0xFFFF9F43), purple = Color(0xFF6C63FF), danger = Color(0xFFD90429),
    card = Color(0xFFFFFFFF), cardCompleted = Color(0xFFDCEEFF), muted = Color(0xFF5A7184),
    isDark = false
)

private val OceanoDark = ComicColors(
    ink = Color(0xFFE6F1FF), paper = Color(0xFF0A1929), yellow = Color(0xFFFFD166),
    pink = Color(0xFFFF7EB0), blue = Color(0xFF4FC3F7), green = Color(0xFF2DD4BF),
    orange = Color(0xFFFFB067), purple = Color(0xFF9D8DFF), danger = Color(0xFFFF6B6B),
    card = Color(0xFF12304A), cardCompleted = Color(0xFF193C5A), muted = Color(0xFF9DB8CC),
    isDark = true
)

private val HighContrastLight = ComicColors(
    ink = Color(0xFF000000), paper = Color(0xFFFFFFFF), yellow = Color(0xFFFFE600),
    pink = Color(0xFFB0004F), blue = Color(0xFF0033CC), green = Color(0xFF006B54),
    orange = Color(0xFF8A3B00), purple = Color(0xFF4B1D8F), danger = Color(0xFFB00020),
    card = Color(0xFFFFFFFF), cardCompleted = Color(0xFFEDEDED), muted = Color(0xFF2B2B2B),
    isDark = false
)

private val HighContrastDark = ComicColors(
    ink = Color(0xFFFFFFFF), paper = Color(0xFF000000), yellow = Color(0xFFFFEA00),
    pink = Color(0xFFFF80AB), blue = Color(0xFF82B1FF), green = Color(0xFF69F0AE),
    orange = Color(0xFFFFB74D), purple = Color(0xFFCE93D8), danger = Color(0xFFFF5252),
    card = Color(0xFF111111), cardCompleted = Color(0xFF1F1F1F), muted = Color(0xFFD6D6D6),
    isDark = true
)

fun comicColorsFor(
    palette: ComicPalette,
    darkMode: Boolean,
    highContrast: Boolean = false,
    customTheme: CustomTheme? = null
): ComicColors {
    if (highContrast) return if (darkMode) HighContrastDark else HighContrastLight
    return when (palette) {
        ComicPalette.CLASSIC -> if (darkMode) ClassicDark else ClassicLight
        ComicPalette.NEON -> if (darkMode) NeonDark else NeonLight
        ComicPalette.PASTEL -> if (darkMode) PastelDark else PastelLight
        ComicPalette.RETRO -> if (darkMode) RetroDark else RetroLight
        ComicPalette.OCEANO -> if (darkMode) OceanoDark else OceanoLight
        ComicPalette.CUSTOM -> {
            val theme = customTheme ?: DefaultCustomTheme
            (if (darkMode) theme.dark else theme.light).toComicColors(darkMode)
        }
    }
}

val LocalComicColors = staticCompositionLocalOf { ClassicLight }

/** Si está activo, las pantallas usan una interfaz más compacta y sobria. */
val LocalCompactMode = compositionLocalOf { false }

/** Tinta oscura fija para texto sobre colores muy claros (independiente del modo oscuro). */
private val DarkOnBright = Color(0xFF16162A)

private fun readableOn(color: Color): Color =
    if (color.luminance() > 0.2f) DarkOnBright else Color.White

/** Texto o icono legible sobre un color de la paleta (accesos rápidos, botones, chips...). */
fun ComicColors.onColor(background: Color): Color = readableOn(background)

private fun tint(color: Color, base: Color, fraction: Float): Color =
    lerp(base, color, fraction)

private fun contrastRatio(first: Color, second: Color): Float {
    val lighter = maxOf(first.luminance(), second.luminance())
    val darker = minOf(first.luminance(), second.luminance())
    return (lighter + 0.05f) / (darker + 0.05f)
}

/** Oscurece o aclara un acento hasta que se lea bien sobre el fondo indicado. */
private fun readableAccent(accent: Color, background: Color, minContrast: Float = 4.5f): Color {
    if (contrastRatio(accent, background) >= minContrast) return accent
    val target = if (background.luminance() > 0.5f) Color.Black else Color.White
    var low = 0f
    var high = 1f
    repeat(12) {
        val mid = (low + high) / 2f
        if (contrastRatio(lerp(accent, target, mid), background) >= minContrast) {
            high = mid
        } else {
            low = mid
        }
    }
    return lerp(accent, target, high)
}

/** Tipografía de cómic: Bangers para titulares y Nunito para lectura. */
val ComicDisplayFont = FontFamily(
    Font(R.font.bangers_regular, FontWeight.Normal)
)

@OptIn(ExperimentalTextApi::class)
private fun nunito(weight: Int) = Font(
    resId = R.font.nunito_variable,
    weight = when (weight) {
        400 -> FontWeight.Normal
        600 -> FontWeight.SemiBold
        700 -> FontWeight.Bold
        else -> FontWeight.ExtraBold
    },
    variationSettings = FontVariation.Settings(FontVariation.weight(weight))
)

val ComicBodyFont = FontFamily(
    nunito(400),
    nunito(600),
    nunito(700),
    nunito(800)
)

private val ComicTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = ComicDisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 44.sp,
        lineHeight = 46.sp,
        letterSpacing = 0.6.sp
    ),
    displayMedium = TextStyle(
        fontFamily = ComicDisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 38.sp,
        lineHeight = 40.sp,
        letterSpacing = 0.5.sp
    ),
    displaySmall = TextStyle(
        fontFamily = ComicDisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 34.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.5.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = ComicDisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 32.sp,
        lineHeight = 34.sp,
        letterSpacing = 0.5.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = ComicDisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 27.sp,
        lineHeight = 29.sp,
        letterSpacing = 0.4.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = ComicDisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 23.sp,
        lineHeight = 25.sp,
        letterSpacing = 0.4.sp
    ),
    titleLarge = TextStyle(
        fontFamily = ComicDisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 25.sp,
        lineHeight = 27.sp,
        letterSpacing = 0.4.sp
    ),
    titleMedium = TextStyle(
        fontFamily = ComicBodyFont,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 17.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = ComicBodyFont,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = ComicBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = ComicBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = ComicBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = ComicBodyFont,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = ComicBodyFont,
        fontWeight = FontWeight.Bold,
        fontSize = 12.5.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = ComicBodyFont,
        fontWeight = FontWeight.Bold,
        fontSize = 11.5.sp,
        lineHeight = 15.sp
    )
)

private val ComicShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private fun comicColorScheme(comic: ComicColors, darkMode: Boolean) = run {
    // El acento de texto/botones de Material se ajusta para leerse sobre las tarjetas en
    // paletas muy claras (Neón, Pastel) y muy oscuras; `comic.blue` sigue mandando en los
    // componentes de cómic que usan los colores puros de la paleta.
    val primary = readableAccent(comic.blue, comic.card)
    val secondary = comic.pink
    val tertiary = comic.green
    val base = if (darkMode) darkColorScheme() else lightColorScheme()
    base.copy(
        primary = primary,
        onPrimary = readableOn(primary),
        primaryContainer = comic.yellow,
        onPrimaryContainer = readableOn(comic.yellow),
        inversePrimary = comic.yellow,
        secondary = secondary,
        onSecondary = readableOn(secondary),
        secondaryContainer = tint(secondary, comic.card, 0.22f),
        onSecondaryContainer = comic.ink,
        tertiary = tertiary,
        onTertiary = readableOn(tertiary),
        tertiaryContainer = tint(tertiary, comic.card, 0.22f),
        onTertiaryContainer = comic.ink,
        background = comic.paper,
        onBackground = comic.ink,
        surface = comic.card,
        onSurface = comic.ink,
        surfaceVariant = comic.cardCompleted,
        onSurfaceVariant = if (darkMode) comic.ink else comic.muted,
        surfaceTint = Color.Transparent,
        inverseSurface = comic.ink,
        inverseOnSurface = comic.paper,
        error = comic.danger,
        onError = readableOn(comic.danger),
        errorContainer = tint(comic.danger, comic.card, 0.18f),
        onErrorContainer = comic.ink,
        outline = comic.ink,
        outlineVariant = comic.muted.copy(alpha = 0.45f),
        scrim = Color.Black,
        surfaceBright = comic.card,
        surfaceDim = comic.cardCompleted,
        surfaceContainerLowest = comic.card,
        surfaceContainerLow = comic.card,
        surfaceContainer = comic.card,
        surfaceContainerHigh = comic.card,
        surfaceContainerHighest = comic.card
    )
}

/**
 * Fondo de papel de cómic con trama de puntos (halftone) muy suave.
 * Se aplica en la raíz del tema y las pantallas dejan ver el fondo con `Color.Transparent`.
 */
fun Modifier.comicPaper(comic: ComicColors): Modifier = drawBehind {
    drawRect(comic.paper)
    val step = 16.dp.toPx()
    val radius = 1.45.dp.toPx()
    val dotColor = comic.ink.copy(alpha = if (comic.isDark) 0.07f else 0.055f)
    var row = 0
    var y = 0f
    while (y < size.height + step) {
        var x = if (row % 2 == 0) 0f else step / 2f
        while (x < size.width + step) {
            drawCircle(dotColor, radius, Offset(x, y))
            x += step
        }
        y += step * 0.68f
        row++
    }
}

@Composable
fun ListAppTheme(
    darkMode: Boolean = false,
    palette: ComicPalette = ComicPalette.CLASSIC,
    highContrast: Boolean = false,
    customTheme: CustomTheme? = null,
    compactMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val comic = comicColorsFor(palette, darkMode, highContrast, customTheme)
    val colorScheme = comicColorScheme(comic, darkMode)

    CompositionLocalProvider(
        LocalComicColors provides comic,
        LocalCompactMode provides compactMode,
        LocalContentColor provides comic.ink
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ComicTypography,
            shapes = ComicShapes
        ) {
            Box(Modifier.fillMaxSize().comicPaper(comic)) {
                content()
            }
        }
    }
}
