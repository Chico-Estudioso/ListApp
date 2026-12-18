package com.chicoestudioso.listapp.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.chicoestudioso.listapp.data.CustomTheme
import com.chicoestudioso.listapp.data.DefaultCustomTheme
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
    pink = Color(0xFFFF5D8F), blue = Color(0xFF3D5AFE), green = Color(0xFF2EC4B6),
    orange = Color(0xFFFF7A00), purple = Color(0xFF9B5DE5), danger = Color(0xFFD7263D),
    card = Color(0xFFFFFFFF), cardCompleted = Color(0xFFF1F1F4), muted = Color(0xFF6B6B80),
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
    card = Color(0xFFFFFFFF), cardCompleted = Color(0xFFE8E5F5), muted = Color(0xFF6E6A85),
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
    ink = Color(0xFF3B3A4A), paper = Color(0xFFFFF9FB), yellow = Color(0xFFFFE29A),
    pink = Color(0xFFFFB3C7), blue = Color(0xFFA9C7FF), green = Color(0xFFA8E6CF),
    orange = Color(0xFFFFC59A), purple = Color(0xFFD8B4FE), danger = Color(0xFFEF6F7A),
    card = Color(0xFFFFFFFF), cardCompleted = Color(0xFFF3EEF6), muted = Color(0xFF8A879B),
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

private val ComicTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Cursive,
        fontWeight = FontWeight.Black,
        fontSize = 34.sp,
        lineHeight = 38.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Cursive,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Cursive,
        fontWeight = FontWeight.Bold,
        fontSize = 23.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp
    ),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    bodySmall = TextStyle(fontSize = 12.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 11.sp)
)

private val ComicShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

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

    val colorScheme = if (darkMode) {
        darkColorScheme(
            primary = comic.blue,
            onPrimary = Color.White,
            secondary = comic.pink,
            onSecondary = Color.White,
            tertiary = comic.green,
            onTertiary = Color.White,
            background = comic.paper,
            onBackground = comic.ink,
            surface = comic.card,
            onSurface = comic.ink,
            surfaceVariant = comic.cardCompleted,
            onSurfaceVariant = comic.ink,
            outline = comic.ink,
            error = comic.danger
        )
    } else {
        lightColorScheme(
            primary = comic.blue,
            onPrimary = Color.White,
            secondary = comic.pink,
            onSecondary = Color.White,
            tertiary = comic.green,
            onTertiary = Color.White,
            background = comic.paper,
            onBackground = comic.ink,
            surface = comic.card,
            onSurface = comic.ink,
            surfaceVariant = comic.cardCompleted,
            onSurfaceVariant = comic.ink,
            outline = comic.ink,
            error = comic.danger
        )
    }

    CompositionLocalProvider(
        LocalComicColors provides comic,
        LocalCompactMode provides compactMode
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ComicTypography,
            shapes = ComicShapes,
            content = content
        )
    }
}
