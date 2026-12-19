package com.gymtrack.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.gymtrack.app.data.Exercise
import com.gymtrack.app.ui.theme.NumberStyle

/** Imagem de um exercício (quadro [frame]) sobre fundo branco; ícone do grupo quando não há imagem. */
@Composable
fun ExerciseThumb(ex: Exercise?, modifier: Modifier = Modifier, frame: Int = 0, contentScale: ContentScale = ContentScale.Crop) {
    Box(modifier.background(Color(0xFF1A2140)), contentAlignment = Alignment.Center) {
        val url = ex?.imageUrls?.let { it.getOrNull(frame) ?: it.firstOrNull() }
        val fallback = @Composable {
            Box(Modifier.fillMaxSize().background(groupColor(ex?.group ?: "").copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                Icon(groupIcon(ex?.group ?: ""), null, tint = groupColor(ex?.group ?: ""), modifier = Modifier.fillMaxSize(0.4f))
            }
        }
        if (url == null) fallback()
        else SubcomposeAsyncImage(
            model = url, contentDescription = ex.name, contentScale = contentScale, modifier = Modifier.fillMaxSize(),
            loading = { Box(Modifier.fillMaxSize().background(Color(0xFF1A2140))) },
            error = { fallback() },
        )
    }
}

/** Etiqueta arredondada (ex.: "4 semanas", "15 min/dia"). */
@Composable
fun TagPill(text: String, modifier: Modifier = Modifier, container: Color = Color.White.copy(alpha = 0.12f), content: Color = Color.White) {
    Surface(shape = CircleShape, color = container, modifier = modifier) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = content, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp), maxLines = 1)
    }
}

/** Anel de progresso com texto no centro. */
@Composable
fun ProgressRing(fraction: Float, size: Int = 64, stroke: Float = 10f, color: Color = MaterialTheme.colorScheme.primary,
                 track: Color = Color.White.copy(alpha = 0.12f), label: String? = null, labelColor: Color = Color.White) {
    Box(Modifier.size(size.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val inset = stroke / 2
            val s = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), s, style = Stroke(stroke))
            drawArc(color, -90f, 360f * fraction.coerceIn(0f, 1f), false, Offset(inset, inset), s, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        if (label != null) Text(label, style = MaterialTheme.typography.labelLarge, color = labelColor, fontWeight = FontWeight.Bold)
    }
}

/** Seletor em pílula com duas ou mais opções (ex.: Casa / Academia). */
@Composable
fun PillToggle(options: List<String>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = modifier) {
        Row(Modifier.padding(4.dp)) {
            options.forEach { o ->
                val sel = o == selected
                val bg by animateColorAsState(if (sel) MaterialTheme.colorScheme.primary else Color.Transparent, label = "pill")
                Box(
                    Modifier.weight(1f).clip(CircleShape).background(bg).clickable { onSelect(o) }.padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(o, style = MaterialTheme.typography.titleSmall,
                        color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Bolinha de dia do plano: concluído (✓), hoje (▶) ou número. */
@Composable
fun DayDot(number: Int, done: Boolean, current: Boolean, size: Int = 38, onClick: (() -> Unit)? = null) {
    val primary = MaterialTheme.colorScheme.primary
    Box(
        Modifier.size(size.dp).clip(CircleShape)
            .background(if (done) primary else Color.White.copy(alpha = 0.08f))
            .then(if (current) Modifier.border(2.dp, primary, CircleShape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        when {
            done -> Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size((size * 0.5).dp))
            current -> Icon(Icons.Filled.PlayArrow, null, tint = primary, modifier = Modifier.size((size * 0.55).dp))
            else -> Text("$number", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.7f))
        }
    }
}

/** Número grande + legenda (estatísticas). */
@Composable
fun BigStat(value: String, label: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurface) {
    Column(modifier) {
        Text(value, style = NumberStyle.copy(fontSize = NumberStyle.fontSize * 0.8f), color = color)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

fun fmtDuration(sec: Int): String = when {
    sec >= 3600 -> "${sec / 3600}h${(sec % 3600 / 60).toString().padStart(2, '0')}"
    sec >= 60 -> "${sec / 60} min"
    else -> "$sec s"
}

fun fmtClock(sec: Int): String = "%02d:%02d".format(sec / 60, sec % 60)
