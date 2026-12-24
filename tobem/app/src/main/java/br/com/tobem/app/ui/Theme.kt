package br.com.tobem.app.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

val Green = Color(0xFF075130)
val GreenSoft = Color(0xFFDDF0E3)
val Cream = Color(0xFFFFFBF3)
val Ink = Color(0xFF1C1B17)
val Amber = Color(0xFFFFE3A6)
val AmberInk = Color(0xFF4A2F00)

/** Texto e fundo usados no modo idoso. */
val elderColorPairs = listOf(Color.White to Green, Green to GreenSoft, Green to Cream, Ink to Cream, AmberInk to Amber)

fun contrast(a: Color, b: Color): Double {
    val (x, y) = listOf(a.luminance(), b.luminance()).sortedDescending()
    return (x + 0.05) / (y + 0.05)
}

private val colors = lightColorScheme(
    primary = Green, onPrimary = Color.White, primaryContainer = GreenSoft, onPrimaryContainer = Green,
    secondaryContainer = GreenSoft, onSecondaryContainer = Green,
    background = Cream, onBackground = Ink, surface = Cream, onSurface = Ink, onSurfaceVariant = Color(0xFF4B4A43),
    surfaceContainer = Color.White, surfaceContainerHigh = Color.White, surfaceContainerLow = Color.White,
    error = Color(0xFF9B1C1C),
)

@Composable
fun TobemTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = colors, content = content)

private val shape = RoundedCornerShape(20.dp)

@Composable
fun BigButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true) =
    Button(onClick, modifier.heightIn(min = 64.dp), enabled, shape) { Label(text, icon) }

@Composable
fun BigOutlinedButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) =
    OutlinedButton(onClick, modifier.heightIn(min = 64.dp), shape = shape) { Label(text, icon) }

@Composable
private fun Label(text: String, icon: ImageVector?) = Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
    if (icon != null) {
        Icon(icon, null, Modifier.size(28.dp))
        Spacer(Modifier.width(12.dp))
    }
    Text(text, fontSize = 22.sp, lineHeight = 28.sp)
}

const val SAMU = "O Tô bem não substitui o SAMU. Se for urgente, ligue 192."

/** 600 vira "10h"; 492 vira "8h12". */
fun hourText(minutes: Int): String = "${minutes / 60}h" + if (minutes % 60 == 0) "" else "%02d".format(minutes % 60)

fun dayMonth(d: LocalDate): String = "%02d/%02d".format(d.dayOfMonth, d.monthValue)
