package com.gymtrack.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Gráfico de linha com datas no eixo X (espaçadas pelo tempo real) e linha de meta opcional. */
@Composable
fun LineChart(
    points: List<Pair<LocalDate, Float>>,
    unit: String,
    modifier: Modifier = Modifier,
    goal: Float? = null,
    color: Color = MaterialTheme.colorScheme.primary,
    height: Int = 170,
) {
    if (points.isEmpty()) return
    val goalColor = MaterialTheme.colorScheme.secondary
    val grid = MaterialTheme.colorScheme.outlineVariant
    val label = MaterialTheme.colorScheme.onSurfaceVariant
    val values = points.map { it.second }
    val all = values + listOfNotNull(goal)
    val pad = ((all.max() - all.min()) * 0.15f).coerceAtLeast(1f)
    val min = all.min() - pad
    val max = all.max() + pad
    val t0 = points.first().first.toEpochDay()
    val span = (points.last().first.toEpochDay() - t0).coerceAtLeast(1)
    Column(modifier) {
        Row {
            Column(Modifier.height(height.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Text(fmtWeight(Math.round(max * 10) / 10f), style = MaterialTheme.typography.labelSmall, color = label)
                Text(fmtWeight(Math.round(min * 10) / 10f), style = MaterialTheme.typography.labelSmall, color = label)
            }
            Spacer(Modifier.width(6.dp))
            Canvas(Modifier.fillMaxWidth().height(height.dp)) {
                val r = 8f
                fun y(v: Float) = r + (size.height - 2 * r) * (1 - (v - min) / (max - min))
                fun x(i: Int) = if (points.size == 1) size.width / 2
                    else r + (size.width - 2 * r) * (points[i].first.toEpochDay() - t0).toFloat() / span
                for (k in 0..3) drawLine(grid, Offset(0f, size.height * k / 3), Offset(size.width, size.height * k / 3), 1f)
                goal?.let {
                    drawLine(goalColor, Offset(0f, y(it)), Offset(size.width, y(it)), 3f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)))
                }
                if (points.size > 1) {
                    val path = Path()
                    values.forEachIndexed { i, v -> if (i == 0) path.moveTo(x(i), y(v)) else path.lineTo(x(i), y(v)) }
                    val fill = Path().apply {
                        addPath(path); lineTo(x(values.lastIndex), size.height); lineTo(x(0), size.height); close()
                    }
                    drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.28f), Color.Transparent)))
                    drawPath(path, color, style = Stroke(width = 6f, cap = StrokeCap.Round))
                }
                values.forEachIndexed { i, v -> drawCircle(color, r, Offset(x(i), y(v))) }
            }
        }
        val fmt = DateTimeFormatter.ofPattern("dd/MM/yy")
        Row(Modifier.fillMaxWidth().padding(start = 28.dp, top = 4.dp)) {
            Text(points.first().first.format(fmt), style = MaterialTheme.typography.labelSmall, color = label, modifier = Modifier.weight(1f))
            if (points.size > 1) Text(points.last().first.format(fmt), style = MaterialTheme.typography.labelSmall, color = label)
        }
        goal?.let {
            Text("- - - Meta: ${fmtWeight(it)} $unit", style = MaterialTheme.typography.labelSmall, color = goalColor, modifier = Modifier.padding(top = 2.dp))
        }
    }
}
