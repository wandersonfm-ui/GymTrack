package com.gymtrack.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.gymtrack.app.R
import androidx.compose.ui.unit.sp

val Lime = Color(0xFFB8F34A)
val LimeDark = Color(0xFF4E7A00)
val Blue = Color(0xFF4A82FF)
val BlueDeep = Color(0xFF2F63F0)
val Navy = Color(0xFF0A1024)
val Violet = Color(0xFF8B7BFF)
val Coral = Color(0xFFFF6B6B)
val Success = Color(0xFF3DDC84)
val Warning = Color(0xFFFFB547)

/** Gradiente dos cartões de destaque (azul-marinho para azul). */
val HeroGradient = listOf(Color(0xFF13214D), Color(0xFF1E3A8A), Color(0xFF2F63F0))
/** Fundo das telas cheias (player, planos). */
val NavyGradient = listOf(Color(0xFF070B19), Color(0xFF0D1838), Color(0xFF15286B))

private val Dark = darkColorScheme(
    primary = Blue, onPrimary = Color.White,
    primaryContainer = Color(0xFF1B2F6B), onPrimaryContainer = Color(0xFFD5E1FF),
    secondary = Lime, onSecondary = Color(0xFF14210A),
    secondaryContainer = Color(0xFF22305C), onSecondaryContainer = Color(0xFFDCE5FF),
    tertiary = Lime, onTertiary = Color(0xFF14210A),
    background = Navy, onBackground = Color(0xFFE9EDF7),
    surface = Navy, onSurface = Color(0xFFE9EDF7),
    surfaceVariant = Color(0xFF1C2647), onSurfaceVariant = Color(0xFFA5B0CF),
    surfaceContainerLowest = Color(0xFF060A17),
    surfaceContainerLow = Color(0xFF0F1630),
    surfaceContainer = Color(0xFF131C3A),
    surfaceContainerHigh = Color(0xFF1A2447),
    surfaceContainerHighest = Color(0xFF223057),
    outline = Color(0xFF34416B), outlineVariant = Color(0xFF222D52),
    error = Coral,
)

private val Light = lightColorScheme(
    primary = BlueDeep, onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE6FF), onPrimaryContainer = Color(0xFF0B1F5C),
    secondary = LimeDark, onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E9FF), onSecondaryContainer = Color(0xFF14286A),
    tertiary = LimeDark, onTertiary = Color.White,
    background = Color(0xFFF3F5FB), onBackground = Color(0xFF111527),
    surface = Color(0xFFF3F5FB), onSurface = Color(0xFF111527),
    surfaceVariant = Color(0xFFE1E6F2), onSurfaceVariant = Color(0xFF5A6380),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEDF0F8),
    surfaceContainerHighest = Color(0xFFE4E8F3),
    outline = Color(0xFFB9C1D9), outlineVariant = Color(0xFFDDE2EF),
    error = Color(0xFFD93636),
)

val Poppins = FontFamily(
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_semibold, FontWeight.SemiBold),
    Font(R.font.poppins_bold, FontWeight.Bold),
    Font(R.font.poppins_bold, FontWeight.Black),
)

private val AppTypography = Typography().let { t ->
    t.copy(
        displayLarge = t.displayLarge.copy(fontFamily = Poppins, fontWeight = FontWeight.Bold),
        displayMedium = t.displayMedium.copy(fontFamily = Poppins, fontWeight = FontWeight.Bold),
        displaySmall = t.displaySmall.copy(fontFamily = Poppins, fontWeight = FontWeight.Bold),
        headlineLarge = t.headlineLarge.copy(fontFamily = Poppins, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
        headlineMedium = t.headlineMedium.copy(fontFamily = Poppins, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
        headlineSmall = t.headlineSmall.copy(fontFamily = Poppins, fontWeight = FontWeight.Bold),
        titleLarge = t.titleLarge.copy(fontFamily = Poppins, fontWeight = FontWeight.SemiBold),
        titleMedium = t.titleMedium.copy(fontFamily = Poppins, fontWeight = FontWeight.SemiBold),
        titleSmall = t.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = t.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

val NumberStyle = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Bold, fontSize = 28.sp, letterSpacing = (-0.5).sp)

@Composable
fun GymTrackTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, typography = AppTypography, content = content)
}
