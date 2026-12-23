package com.shdbuilds.app.ui

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.shdbuilds.app.data.*

val Orange = Color(0xFFFF7A1A)
val Bg = Color(0xFF0E1114)
val Panel = Color(0xFF181D22)
val Panel2 = Color(0xFF222930)
val Muted = Color(0xFF9AA7B2)
val Red = Color(0xFFE5574B)
val Blue = Color(0xFF4AA3E8)
val Yellow = Color(0xFFE8C23D)

fun Rarity.color() = when (this) {
    Rarity.HIGH_END -> Color(0xFFE9B949); Rarity.NAMED -> Color(0xFFF2D27A)
    Rarity.GEAR_SET -> Color(0xFF3DD1A0); Rarity.EXOTIC -> Color(0xFFFF5E3A)
}
fun StatGroup.color() = when (this) {
    StatGroup.OFFENSE -> Red; StatGroup.DEFENSE -> Blue; StatGroup.UTILITY -> Yellow; StatGroup.HANDLING -> Color(0xFFB9C4CD)
}

@Composable fun ShdTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = darkColorScheme(
        primary = Orange, onPrimary = Color.Black, secondary = Orange, onSecondary = Color.Black,
        secondaryContainer = Color(0xFF4A2A12), onSecondaryContainer = Color(0xFFFFD9BF),
        primaryContainer = Orange, onPrimaryContainer = Color.Black,
        background = Bg, onBackground = Color(0xFFE8EDF1), surface = Bg, onSurface = Color(0xFFE8EDF1),
        surfaceVariant = Panel2, onSurfaceVariant = Muted, surfaceContainer = Panel, surfaceContainerLow = Panel,
        surfaceContainerHigh = Panel2, surfaceContainerHighest = Panel2, outline = Color(0xFF4A555F), outlineVariant = Color(0xFF2E373F),
        error = Red,
    ), content = content)
