package com.gymtrack.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gymtrack.app.data.*
import com.gymtrack.app.ui.components.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

fun achievementIcon(key: String): ImageVector = when (key) {
    "flag" -> Icons.Filled.Flag
    "bolt" -> Icons.Filled.Bolt
    "star" -> Icons.Filled.Star
    "trophy" -> Icons.Filled.EmojiEvents
    "fire" -> Icons.Filled.LocalFireDepartment
    "kcal" -> Icons.Filled.Whatshot
    "timer" -> Icons.Filled.Timer
    "home" -> Icons.Filled.Home
    "plan" -> Icons.Filled.EventAvailable
    "camera" -> Icons.Filled.PhotoCamera
    "target" -> Icons.Filled.TrackChanges
    else -> Icons.Filled.MilitaryTech
}

/** "Minha jornada": quatro números grandes. */
@Composable
fun JourneyCard(j: Journey, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            Triple(Icons.Filled.LocalFireDepartment, if (j.kcal >= 1000) "%.1fk".format(PtBr, j.kcal / 1000f) else "${j.kcal}", "CALORIAS"),
            Triple(Icons.Filled.FitnessCenter, "${j.workouts}", "TREINOS"),
            Triple(Icons.Filled.Timer, if (j.seconds >= 3600) "%.1f".format(PtBr, j.seconds / 3600f) else "${j.seconds / 60}", if (j.seconds >= 3600) "HORAS" else "MINUTOS"),
            Triple(Icons.Filled.Whatshot, "${j.streak}", "SEQUÊNCIA"),
        ).forEachIndexed { i, (icon, v, l) ->
            Surface(Modifier.weight(1f), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                Column(Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(v, style = MaterialTheme.typography.titleLarge, maxLines = 1)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, null, Modifier.size(12.dp), tint = listOf(Color(0xFFFF7A3D), Color(0xFF3DDC84), Color(0xFF4A82FF), Color(0xFFFFB547))[i])
                        Spacer(Modifier.width(2.dp))
                        Text(l, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun AchievementBadge(a: Achievement, size: Int = 72) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width((size + 16).dp)) {
        Box(contentAlignment = Alignment.Center) {
            ProgressRing(a.progress, size = size, stroke = 7f,
                color = if (a.unlocked) Color(0xFFFFC94A) else MaterialTheme.colorScheme.primary,
                track = MaterialTheme.colorScheme.surfaceContainerHighest)
            Box(
                Modifier.size((size - 16).dp).clip(CircleShape).background(
                    if (a.unlocked) Brush.linearGradient(listOf(Color(0xFF1E3A8A), Color(0xFF2F63F0)))
                    else Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.surfaceContainerHigh))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(achievementIcon(a.icon), null, tint = if (a.unlocked) Color(0xFFFFC94A) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size((size * 0.4).dp).alpha(if (a.unlocked) 1f else 0.6f))
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(a.title, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 2,
            fontWeight = if (a.unlocked) FontWeight.Bold else null,
            color = if (a.unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Estatísticas: jornada, semana em barras, histórico de treinos e conquistas. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StatsScreen(vm: AppViewModel, data: AppData, onBack: () -> Unit) {
    val j = Achievements.journey(vm, data)
    val ach = Achievements.list(vm, data)
    val context = LocalContext.current
    var detail by remember { mutableStateOf<Achievement?>(null) }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Estatísticas") }, navigationIcon = {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") }
        }, actions = {
            IconButton(onClick = {
                val text = "Minha jornada no GymTrack: ${j.workouts} treinos, ${j.kcal} kcal, ${j.seconds / 60} minutos de treino e " +
                    "${ach.count { it.unlocked }} conquistas! 💪"
                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Compartilhar"))
            }) { Icon(Icons.Filled.Share, "Compartilhar") }
        })
    }) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle("Minha jornada")
            JourneyCard(j)

            SectionTitle("Esta semana")
            AppCard {
                val mins = Achievements.weekMinutes(data)
                val max = (mins.maxOrNull() ?: 0).coerceAtLeast(30)
                Text("${mins.sum()} minutos de treinos guiados", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth().height(140.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    val todayIdx = LocalDate.now().dayOfWeek.value - 1
                    mins.forEachIndexed { i, m ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            if (m > 0) Text("$m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Box(Modifier.width(22.dp).height((100f * m / max).dp.coerceAtLeast(4.dp)).clip(RoundedCornerShape(8.dp))
                                .background(if (m > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest))
                            Spacer(Modifier.height(6.dp))
                            Text(dayShort(i + 1), style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (i == todayIdx) FontWeight.Bold else null,
                                color = if (i == todayIdx) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            SectionTitle("Conquistas · ${ach.count { it.unlocked }} de ${ach.size}")
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ach.forEach { a -> Box(Modifier.clip(RoundedCornerShape(12.dp)).padding(2.dp)) {
                    Surface(onClick = { detail = a }, color = Color.Transparent) { AchievementBadge(a) }
                } }
            }

            SectionTitle("Histórico de treinos")
            if (data.sessions.isEmpty()) {
                EmptyState(Icons.Filled.History, "Nenhum treino guiado ainda", "Comece um treino na aba Treinos e ele aparece aqui.")
            }
            val fmt = DateTimeFormatter.ofPattern("dd/MM")
            data.sessions.sortedByDescending { it.date }.take(30).forEach { s ->
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                            Icon(if (s.place == "Casa") Icons.Filled.Home else Icons.Filled.FitnessCenter, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                            Text("${LocalDate.parse(s.date).format(fmt)} · ${fmtDuration(s.durationSec)} · ${s.kcal} kcal · ${s.exercises} exercícios",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
    detail?.let { a ->
        AlertDialog(onDismissRequest = { detail = null }, icon = { AchievementBadge(a.copy(title = ""), 84) },
            title = { Text(a.title) },
            text = { Text(a.description + if (a.unlocked) "\n\nConquista desbloqueada! 🎉" else "\n\nProgresso: ${(a.progress * 100).toInt()}%") },
            confirmButton = { TextButton(onClick = { detail = null }) { Text("OK") } })
    }
}

/** Cartão compacto para o Perfil: jornada + conquistas recentes. */
@Composable
fun JourneyProfileSection(vm: AppViewModel, data: AppData, onOpenStats: () -> Unit) {
    val j = Achievements.journey(vm, data)
    val ach = Achievements.list(vm, data)
    SectionTitle("Minha jornada") {
        TextButton(onClick = onOpenStats) { Text("Estatísticas"); Icon(Icons.Filled.ChevronRight, null) }
    }
    JourneyCard(j)
    Surface(onClick = onOpenStats, shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text("Conquistas · ${ach.count { it.unlocked }} de ${ach.size}", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ach.sortedWith(compareByDescending<Achievement> { it.unlocked }.thenByDescending { it.progress }).take(4).forEach { AchievementBadge(it, 58) }
            }
        }
    }
}
