package com.gymtrack.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.gymtrack.app.data.AppData
import com.gymtrack.app.data.AppViewModel
import com.gymtrack.app.data.DayLog
import com.gymtrack.app.data.DayStatus
import com.gymtrack.app.ui.theme.Coral
import com.gymtrack.app.ui.theme.Success
import java.time.LocalDate

@Composable
fun statusColor(s: DayStatus): Color = when (s) {
    DayStatus.DONE -> Success
    DayStatus.MISSED -> Coral
    DayStatus.PENDING -> MaterialTheme.colorScheme.outline
}

fun statusLabel(s: DayStatus) = when (s) {
    DayStatus.DONE -> "Feito"
    DayStatus.MISSED -> "Não feito"
    DayStatus.PENDING -> "Pendente"
}

/** Botões para marcar o dia como feito / não feito / pendente. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatusSelector(current: DayStatus, onSelect: (DayStatus) -> Unit) {
    val opts = listOf(DayStatus.DONE to Icons.Filled.CheckCircle, DayStatus.MISSED to Icons.Filled.Cancel, DayStatus.PENDING to Icons.Filled.Schedule)
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        opts.forEachIndexed { i, (s, icon) ->
            val c = statusColor(s)
            SegmentedButton(
                selected = current == s,
                onClick = { onSelect(s) },
                shape = SegmentedButtonDefaults.itemShape(i, opts.size),
                icon = { Icon(icon, null, Modifier.size(18.dp), tint = c) },
                colors = SegmentedButtonDefaults.colors(activeContainerColor = c.copy(alpha = 0.2f)),
            ) { Text(statusLabel(s)) }
        }
    }
}

/** Lista de exercícios de uma data, com caixas de seleção e status do dia. */
@Composable
fun DayWorkout(vm: AppViewModel, data: AppData, date: LocalDate, onHowTo: (String) -> Unit, onOpenSheet: () -> Unit) {
    val plan = data.planFor(date.dayOfWeek.value)
    val log = data.logs[date.toString()] ?: DayLog(date.toString())
    if (plan.items.isEmpty()) {
        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Weekend, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Dia de descanso", style = MaterialTheme.typography.titleMedium)
                    Text(if (data.isTrainingDay(date.dayOfWeek.value)) "Nenhum treino programado para ${dayFull(date.dayOfWeek.value).lowercase()}."
                        else "${dayFull(date.dayOfWeek.value)} está fora dos seus dias de treino.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = onOpenSheet) { Text("Montar") }
            }
        }
        return
    }
    val done = plan.items.count { it.id in log.doneItems }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(plan.title.ifBlank { "Treino de ${dayFull(date.dayOfWeek.value).lowercase()}" }, style = MaterialTheme.typography.titleMedium)
                    Text("$done de ${plan.items.size} exercícios concluídos", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("${if (plan.items.isEmpty()) 0 else done * 100 / plan.items.size}%", style = MaterialTheme.typography.titleLarge,
                    color = statusColor(if (log.status == DayStatus.PENDING && done > 0) DayStatus.DONE else log.status))
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { done.toFloat() / plan.items.size }, modifier = Modifier.fillMaxWidth().height(8.dp),
                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round, gapSize = 0.dp, drawStopIndicator = {},
            )
            Spacer(Modifier.height(12.dp))
            StatusSelector(log.status) { vm.setStatus(date, it) }
        }
        plan.items.forEach { item ->
            WorkoutItemCard(
                ex = vm.exercise(item.exerciseCode), item = item,
                onHowTo = { onHowTo(item.exerciseCode) },
                checked = item.id in log.doneItems,
                onCheck = { vm.toggleItem(date, item.id) },
            )
        }
    }
}
