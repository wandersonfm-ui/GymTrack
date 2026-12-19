package com.gymtrack.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gymtrack.app.data.*
import com.gymtrack.app.ui.components.*
import com.gymtrack.app.ui.theme.HeroGradient
import com.gymtrack.app.ui.theme.NavyGradient

/** Detalhe de um plano: progresso, grade de dias e botão para começar. */
@Composable
fun ProgramScreen(vm: AppViewModel, data: AppData, id: String, onBack: () -> Unit, onOpenWorkout: (String) -> Unit) {
    val p = Library.program(id) ?: return
    val pp = data.program?.takeIf { it.programId == id }
    val next = if (pp != null) vm.nextProgramDay(data) else 0
    var confirmSwitch by remember { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(NavyGradient))) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 110.dp)) {
            // Cabeçalho com imagem
            Box(Modifier.fillMaxWidth().height(300.dp)) {
                ExerciseThumb(vm.exercise(p.heroCode), Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x33070B19), Color(0xFF070B19)))))
                Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
                    TagPill(p.place.label, container = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    Text(p.name, style = MaterialTheme.typography.headlineLarge, color = Color.White)
                    Text(p.subtitle, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.8f))
                }
            }
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    PlanStat("${p.weeks}", "semanas"); PlanStat("${p.daysPerWeek}x", "por semana")
                    PlanStat("~${p.minutesPerDay}", "min/dia"); PlanStat(p.level, "nível")
                }
                Text(p.description, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.8f))

                if (pp != null) {
                    val frac = pp.done.size / p.totalDays.toFloat()
                    val minutes = data.sessions.filter { it.source == "programa" }.sumOf { it.durationSec } / 60
                    Surface(shape = RoundedCornerShape(24.dp), color = Color.White.copy(alpha = 0.07f)) {
                        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            ProgressRing(frac, size = 76, label = "${(frac * 100).toInt()}%")
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) {
                                val week = ((next ?: (p.totalDays - 1)) / p.daysPerWeek) + 1
                                Text(if (next == null) "Plano concluído!" else "Semana $week de ${p.weeks}",
                                    style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                    PlanStat("${pp.done.size}", "treinos"); PlanStat(fmtDuration(minutes * 60), "de treino")
                                }
                            }
                        }
                    }
                }

                Text("Dias do plano", style = MaterialTheme.typography.titleLarge, color = Color.White)
                p.days.chunked(p.daysPerWeek).forEachIndexed { w, days ->
                    Text("Semana ${w + 1}", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.7f))
                    days.chunked(4).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { d ->
                                val idx = p.days.indexOf(d)
                                DayTile(idx, d, done = pp != null && idx in pp.done, current = pp != null && idx == next,
                                    modifier = Modifier.weight(1f)) { onOpenWorkout(d.id) }
                            }
                            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                if (pp != null) TextButton(onClick = { confirmLeave = true }) { Text("Sair deste plano", color = Color.White.copy(alpha = 0.7f)) }
            }
        }

        IconButton(onClick = onBack, modifier = Modifier.statusBarsPadding().padding(8.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.35f))) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Color.White)
        }

        // Botão fixo
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xF0070B19)))).navigationBarsPadding().padding(20.dp)) {
            Button(
                onClick = {
                    when {
                        pp != null && next != null -> onOpenWorkout(p.days[next].id)
                        pp != null -> {}
                        data.program != null -> confirmSwitch = true
                        else -> { vm.startProgram(p.id); onOpenWorkout(p.days[0].id) }
                    }
                },
                enabled = !(pp != null && next == null),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(8.dp))
                Text(when {
                    pp == null -> "Começar este plano"
                    next == null -> "Plano concluído"
                    else -> "Começar Dia ${next + 1}"
                }, style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    if (confirmSwitch) AlertDialog(
        onDismissRequest = { confirmSwitch = false },
        title = { Text("Trocar de plano?") },
        text = { Text("Você já tem um plano em andamento. O progresso dele será substituído por este novo plano.") },
        confirmButton = { Button(onClick = { vm.startProgram(p.id); confirmSwitch = false }) { Text("Trocar") } },
        dismissButton = { TextButton(onClick = { confirmSwitch = false }) { Text("Cancelar") } },
    )
    if (confirmLeave) AlertDialog(
        onDismissRequest = { confirmLeave = false },
        title = { Text("Sair do plano?") },
        text = { Text("O progresso deste plano será apagado. Os treinos já feitos continuam nas suas estatísticas.") },
        confirmButton = { Button(onClick = { vm.leaveProgram(); confirmLeave = false }) { Text("Sair") } },
        dismissButton = { TextButton(onClick = { confirmLeave = false }) { Text("Cancelar") } },
    )
}

@Composable
private fun PlanStat(value: String, label: String) {
    Column {
        Text(value, style = MaterialTheme.typography.titleLarge, color = Color.White, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
    }
}

@Composable
private fun DayTile(idx: Int, w: Workout, done: Boolean, current: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Surface(onClick = onClick, shape = RoundedCornerShape(16.dp), modifier = modifier.height(78.dp),
        color = if (current) primary.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f),
        border = if (current) androidx.compose.foundation.BorderStroke(1.5.dp, primary) else null) {
        Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(if (current) "HOJE" else "Dia ${idx + 1}", style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = if (current) 1f else 0.75f), fontWeight = if (current) FontWeight.Bold else null)
            Spacer(Modifier.height(4.dp))
            when {
                done -> Box(Modifier.size(26.dp).clip(CircleShape).background(primary), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
                current -> Icon(Icons.Filled.PlayCircle, null, tint = Color.White, modifier = Modifier.size(26.dp))
                else -> Text(w.title.substringBefore(" —").substringBefore(" ("), style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.55f), maxLines = 2, overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

/** Detalhe de um treino: lista de exercícios e botão Começar. */
@Composable
fun WorkoutScreen(vm: AppViewModel, id: String, onBack: () -> Unit, onStart: () -> Unit, onHowTo: (String) -> Unit) {
    val w = vm.workout(id) ?: return
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 110.dp)) {
            Box(Modifier.fillMaxWidth().height(260.dp)) {
                ExerciseThumb(vm.exercise(w.heroCode), Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.background))))
            }
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TagPill(if (w.place == Place.CASA) "EM CASA" else "ACADEMIA", container = MaterialTheme.colorScheme.primary)
                Text(w.title, style = MaterialTheme.typography.headlineMedium)
                Text(w.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatPill(Icons.Filled.Schedule, "${w.minutes} min")
                    StatPill(Icons.Filled.FormatListBulleted, "${w.exerciseCount} exercícios")
                    StatPill(Icons.Filled.Speed, w.level)
                }
                if (w.rounds > 1) Text("Repita o circuito ${w.rounds} vezes · ${w.restSec} s de descanso entre exercícios",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                SectionTitle("Exercícios")
                w.steps.forEach { s ->
                    val ex = vm.exercise(s.code)
                    Surface(onClick = { onHowTo(s.code) }, shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            ExerciseThumb(ex, Modifier.size(60.dp).clip(RoundedCornerShape(14.dp)))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(ex?.name ?: s.code, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(stepLabel(s), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                if (s.note.isNotBlank()) Text(s.note, style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.Filled.Info, "Como fazer", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        IconButton(onClick = onBack, modifier = Modifier.statusBarsPadding().padding(8.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.35f))) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Color.White)
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(20.dp)) {
            Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(8.dp)); Text("Começar", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

fun stepLabel(s: Step): String = when {
    s.seconds != null && s.seconds >= 120 -> "${s.seconds / 60} min"
    s.seconds != null -> (if (s.sets > 1) "${s.sets} × " else "") + "${s.seconds} s"
    else -> "${s.sets} × ${s.reps}" + if (s.weight > 0) " · ${fmtWeight(s.weight)} kg" else ""
}
