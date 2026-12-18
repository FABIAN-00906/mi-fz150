package com.fabian.mifz150.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Palette {
    val Blue = Color(0xFF1F4BFF)
    val BlueBright = Color(0xFF6A8DFF)
    val Cyan = Color(0xFF00E5FF)
    val CyanDeep = Color(0xFF0096B4)
    val Magenta = Color(0xFFFF2E93)
    val MagentaDeep = Color(0xFFD1006A)
    val Lime = Color(0xFFB6FF3B)
    val Orange = Color(0xFFFF8A00)
    val Ok = Color(0xFF16D982)
    val Soon = Color(0xFFFFB300)
    val Overdue = Color(0xFFFF3D5A)
    val Night = Color(0xFF070A14)
    val NightSurface = Color(0xFF0E1324)
    val NightSurfaceHigh = Color(0xFF161D36)
}

/** Colores propios de la app que Material no trae. */
@Immutable
data class MotoColors(
    val outlineStart: Color,
    val outlineEnd: Color,
    val glow: Color,
    val hidden: Color,
    val floor: Color,
    val ok: Color,
    val soon: Color,
    val overdue: Color,
    val neutral: Color,
    val heroGradient: List<Color>,
)

private val DarkMotoColors = MotoColors(
    outlineStart = Palette.Cyan,
    outlineEnd = Palette.Magenta,
    glow = Palette.Cyan.copy(alpha = 0.35f),
    hidden = Color.White.copy(alpha = 0.35f),
    floor = Palette.Cyan.copy(alpha = 0.18f),
    ok = Palette.Ok,
    soon = Palette.Soon,
    overdue = Palette.Overdue,
    neutral = Palette.BlueBright,
    heroGradient = listOf(Color(0xFF10183A), Palette.Night),
)

private val LightMotoColors = MotoColors(
    outlineStart = Palette.Blue,
    outlineEnd = Palette.MagentaDeep,
    glow = Palette.Blue.copy(alpha = 0.18f),
    hidden = Color(0xFF1B2240).copy(alpha = 0.35f),
    floor = Palette.Blue.copy(alpha = 0.12f),
    ok = Color(0xFF00A862),
    soon = Color(0xFFE08A00),
    overdue = Color(0xFFE0203F),
    neutral = Palette.Blue,
    heroGradient = listOf(Color(0xFFE3E9FF), Color(0xFFF6F8FF)),
)

private val DarkScheme: ColorScheme = darkColorScheme(
    primary = Palette.BlueBright,
    onPrimary = Color(0xFF00105C),
    primaryContainer = Color(0xFF1A2F8F),
    onPrimaryContainer = Color(0xFFDDE3FF),
    secondary = Palette.Cyan,
    onSecondary = Color(0xFF00363F),
    secondaryContainer = Color(0xFF004E5B),
    onSecondaryContainer = Color(0xFFB4F4FF),
    tertiary = Palette.Magenta,
    onTertiary = Color(0xFF3E0020),
    tertiaryContainer = Color(0xFF6A0036),
    onTertiaryContainer = Color(0xFFFFD9E4),
    background = Palette.Night,
    onBackground = Color(0xFFE6E8F4),
    surface = Palette.Night,
    onSurface = Color(0xFFE6E8F4),
    surfaceVariant = Palette.NightSurfaceHigh,
    onSurfaceVariant = Color(0xFFB9BED6),
    surfaceContainerLowest = Color(0xFF05070F),
    surfaceContainerLow = Color(0xFF0B1020),
    surfaceContainer = Palette.NightSurface,
    surfaceContainerHigh = Palette.NightSurfaceHigh,
    surfaceContainerHighest = Color(0xFF1E2645),
    outline = Color(0xFF4A5275),
    outlineVariant = Color(0xFF262E4D),
    error = Palette.Overdue,
)

private val LightScheme: ColorScheme = lightColorScheme(
    primary = Palette.Blue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE3FF),
    onPrimaryContainer = Color(0xFF00105C),
    secondary = Palette.CyanDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFB4F4FF),
    onSecondaryContainer = Color(0xFF001F25),
    tertiary = Palette.MagentaDeep,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFD9E4),
    onTertiaryContainer = Color(0xFF3E0020),
    background = Color(0xFFF6F8FF),
    onBackground = Color(0xFF11152A),
    surface = Color(0xFFF6F8FF),
    onSurface = Color(0xFF11152A),
    surfaceVariant = Color(0xFFE2E6F7),
    onSurfaceVariant = Color(0xFF454B66),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF0F3FF),
    surfaceContainer = Color(0xFFEAEEFC),
    surfaceContainerHigh = Color(0xFFE4E9FA),
    surfaceContainerHighest = Color(0xFFDDE3F7),
    outline = Color(0xFF767C99),
    outlineVariant = Color(0xFFC6CBE0),
    error = Color(0xFFE0203F),
)

private val AppTypography = Typography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

/** Números grandes del tablero (kilometraje, totales). */
val NumberStyle = TextStyle(fontWeight = FontWeight.Black, fontSize = 34.sp, letterSpacing = (-1).sp)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

val LocalMotoColors = staticCompositionLocalOf { DarkMotoColors }

@Composable
fun MiFzTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalMotoColors provides if (darkTheme) DarkMotoColors else LightMotoColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}

object MiFzTheme {
    val moto: MotoColors
        @Composable get() = LocalMotoColors.current
}
