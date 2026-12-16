package com.gymtrack.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp

/** Região muscular em coordenadas de uma figura de 100 x 200. */
private class Region(val muscle: String?, val l: Float, val t: Float, val r: Float, val b: Float, val oval: Boolean = true)

private fun pair(m: String?, l: Float, t: Float, r: Float, b: Float, oval: Boolean = true) =
    listOf(Region(m, l, t, r, b, oval), Region(m, 100 - r, t, 100 - l, b, oval))

private val silhouette = listOf(
    Region(null, 41f, 5f, 59f, 24f),            // cabeça
    Region(null, 45f, 20f, 55f, 30f, false),    // pescoço
    Region(null, 33f, 28f, 67f, 92f, false),    // tronco
    Region(null, 34f, 84f, 66f, 100f, false),   // quadril
) + pair(null, 21f, 30f, 35f, 70f) + pair(null, 16f, 64f, 29f, 98f) + pair(null, 15f, 94f, 26f, 106f) +
    pair(null, 34f, 92f, 50f, 146f) + pair(null, 36f, 142f, 48f, 190f) + pair(null, 35f, 186f, 48f, 196f)

private val front = pair("Trapézio", 40f, 25f, 48f, 32f) +
    pair("Ombros (deltoides)", 23f, 28f, 38f, 46f) +
    pair("Peitoral", 35f, 32f, 50.5f, 50f) +
    pair("Bíceps", 22f, 45f, 33f, 66f) +
    pair("Antebraços", 17f, 66f, 28f, 94f) +
    listOf(Region("Abdômen", 41f, 52f, 59f, 88f, false)) +
    pair("Abdômen", 35f, 55f, 41f, 84f) +
    pair("Abdutores", 31f, 88f, 37f, 108f) +
    pair("Quadríceps", 35f, 96f, 48f, 142f) +
    pair("Adutores", 44.5f, 98f, 50f, 126f) +
    pair("Panturrilhas", 37f, 150f, 46f, 182f)

private val back = pair("Ombros (deltoides)", 23f, 28f, 38f, 46f) +
    listOf(Region("Trapézio", 37f, 24f, 63f, 50f), Region("Pescoço", 45f, 20f, 55f, 28f, false)) +
    listOf(Region("Meio das costas", 42f, 44f, 58f, 66f)) +
    pair("Dorsais (latíssimo)", 34f, 44f, 46f, 78f) +
    listOf(Region("Lombar", 42f, 68f, 58f, 88f, false)) +
    pair("Tríceps", 22f, 45f, 33f, 66f) +
    pair("Antebraços", 17f, 66f, 28f, 94f) +
    pair("Abdutores", 31f, 86f, 37f, 104f) +
    pair("Glúteos", 35f, 86f, 50.5f, 110f) +
    pair("Posteriores da coxa", 35.5f, 110f, 48.5f, 144f) +
    pair("Panturrilhas", 36.5f, 146f, 47.5f, 182f)

@Composable
fun MuscleMap(primary: List<String>, secondary: List<String>, modifier: Modifier = Modifier) {
    val base = MaterialTheme.colorScheme.surfaceContainerHighest
    val idle = MaterialTheme.colorScheme.outlineVariant
    val pColor = MaterialTheme.colorScheme.primary
    val sColor = MaterialTheme.colorScheme.secondary
    Column(modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("Frente" to front, "Costas" to back).forEach { (label, regions) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(Modifier.width(110.dp).height(220.dp)) {
                        val s = size.height / 200f
                        val ox = (size.width - 100f * s) / 2f
                        silhouette.forEach { drawRegion(it, base, s, ox) }
                        regions.forEach { r ->
                            val c = when (r.muscle) {
                                in primary -> pColor
                                in secondary -> sColor.copy(alpha = 0.85f)
                                else -> idle
                            }
                            drawRegion(r, c, s, ox, inset = 0.8f)
                        }
                    }
                    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Legend(pColor, "Principal"); Spacer(Modifier.width(20.dp)); Legend(sColor, "Secundário")
        }
    }
}

@Composable
private fun Legend(c: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(c))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelMedium)
    }
}

private fun DrawScope.drawRegion(r: Region, c: Color, s: Float, ox: Float, inset: Float = 0f) {
    val tl = Offset(ox + (r.l + inset) * s, (r.t + inset) * s)
    val sz = Size((r.r - r.l - 2 * inset) * s, (r.b - r.t - 2 * inset) * s)
    if (r.oval) drawOval(c, tl, sz) else drawRoundRect(c, tl, sz, CornerRadius(5f * s))
}
