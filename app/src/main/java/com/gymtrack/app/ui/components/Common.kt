package com.gymtrack.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.format.TextStyle
import java.util.Locale

val PtBr: Locale = Locale.forLanguageTag("pt-BR")

fun dayShort(d: Int): String = java.time.DayOfWeek.of(d).getDisplayName(TextStyle.SHORT, PtBr)
    .replace(".", "").replaceFirstChar { it.uppercase() }

fun dayFull(d: Int): String = java.time.DayOfWeek.of(d).getDisplayName(TextStyle.FULL, PtBr)
    .replaceFirstChar { it.uppercase() }

fun fmtWeight(w: Float): String = if (w % 1f == 0f) w.toInt().toString() else String.format(PtBr, "%.1f", w)

fun groupIcon(group: String): ImageVector = when (group) {
    "Cardio" -> Icons.Filled.DirectionsRun
    "Abdômen" -> Icons.Filled.SelfImprovement
    "Alongamento" -> Icons.Filled.AccessibilityNew
    "Pernas", "Posterior", "Glúteos", "Panturrilha" -> Icons.Filled.AirlineSeatLegroomExtra
    else -> Icons.Filled.FitnessCenter
}

@Composable
fun groupColor(group: String): Color = when (group) {
    "Peito" -> Color(0xFFFF7A59)
    "Costas" -> Color(0xFF5AD1FF)
    "Ombros" -> Color(0xFFFFC145)
    "Bíceps" -> Color(0xFFB98CFF)
    "Tríceps" -> Color(0xFFFF6FB5)
    "Pernas" -> Color(0xFF7DE37A)
    "Posterior" -> Color(0xFF3FC1A5)
    "Glúteos" -> Color(0xFFFF8FA3)
    "Panturrilha" -> Color(0xFF9AD35B)
    "Abdômen" -> Color(0xFFFFE066)
    "Cardio" -> Color(0xFFFF5D5D)
    "Alongamento" -> Color(0xFF8FD3C8)
    else -> MaterialTheme.colorScheme.primary
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        action?.invoke()
    }
}

@Composable
fun GroupAvatar(group: String, size: Int = 44) {
    val c = groupColor(group)
    Box(
        Modifier.size(size.dp).clip(RoundedCornerShape(14.dp)).background(c.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
    ) { Icon(groupIcon(group), null, tint = c, modifier = Modifier.size((size * 0.55).dp)) }
}

@Composable
fun CodeBadge(code: String) {
    Text(
        code,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
fun StatPill(icon: ImageVector, text: String) {
    Row(
        Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun AppCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    val shape = RoundedCornerShape(22.dp)
    if (onClick != null) Card(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = shape, colors = colors) {
        Column(Modifier.padding(16.dp), content = content)
    } else Card(modifier = modifier.fillMaxWidth(), shape = shape, colors = colors) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, subtitle: String, action: (@Composable () -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp)) }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (action != null) { Spacer(Modifier.height(16.dp)); action() }
    }
}
