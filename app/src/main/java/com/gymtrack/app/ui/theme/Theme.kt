package com.gymtrack.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Lime = Color(0xFFB8F34A)
val LimeDark = Color(0xFF4E7A00)
val Violet = Color(0xFF8B7BFF)
val Coral = Color(0xFFFF6B6B)
val Success = Color(0xFF3DDC84)
val Warning = Color(0xFFFFB547)

private val Dark = darkColorScheme(
    primary = Lime, onPrimary = Color(0xFF14210A),
    primaryContainer = Color(0xFF2B3B12), onPrimaryContainer = Lime,
    secondary = Violet, onSecondary = Color.White,
    secondaryContainer = Color(0xFF2A2550), onSecondaryContainer = Color(0xFFD9D3FF),
    tertiary = Color(0xFF5AD1FF),
    background = Color(0xFF0E1116), onBackground = Color(0xFFE8EAED),
    surface = Color(0xFF0E1116), onSurface = Color(0xFFE8EAED),
    surfaceVariant = Color(0xFF1F2530), onSurfaceVariant = Color(0xFFA4ACB9),
    surfaceContainerLowest = Color(0xFF0A0C10),
    surfaceContainerLow = Color(0xFF141821),
    surfaceContainer = Color(0xFF181D27),
    surfaceContainerHigh = Color(0xFF1E2430),
    surfaceContainerHighest = Color(0xFF262D3A),
    outline = Color(0xFF3A4352), outlineVariant = Color(0xFF2A313D),
    error = Coral,
)

private val Light = lightColorScheme(
    primary = LimeDark, onPrimary = Color.White,
    primaryContainer = Color(0xFFDDF7B0), onPrimaryContainer = Color(0xFF1C2C00),
    secondary = Color(0xFF5B4BDB), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5E0FF), onSecondaryContainer = Color(0xFF1B1265),
    tertiary = Color(0xFF00749C),
    background = Color(0xFFF6F7F9), surface = Color(0xFFF6F7F9),
    surfaceVariant = Color(0xFFE3E6EC),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF0F2F5),
    surfaceContainerHighest = Color(0xFFE8EBF0),
    error = Color(0xFFD93636),
)

private val AppTypography = Typography().let { t ->
    t.copy(
        headlineLarge = t.headlineLarge.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp),
        headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp),
        headlineSmall = t.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = t.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = t.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

val NumberStyle = TextStyle(fontWeight = FontWeight.Black, fontSize = 28.sp, letterSpacing = (-0.5).sp)

@Composable
fun GymTrackTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, typography = AppTypography, content = content)
}
