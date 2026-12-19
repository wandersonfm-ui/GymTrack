package com.gymtrack.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.gymtrack.app.data.AppData
import com.gymtrack.app.data.AppViewModel
import com.gymtrack.app.data.Exercise
import com.gymtrack.app.data.WorkoutItem
import com.gymtrack.app.ui.components.*
import java.time.LocalDate
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SheetsScreen(
    vm: AppViewModel,
    data: AppData,
    selectedDay: Int,
    onSelectDay: (Int) -> Unit,
    onAddExercise: (Int) -> Unit,
    onHowTo: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onStartWorkout: (Int) -> Unit = {},
) {
    var editing by remember { mutableStateOf<WorkoutItem?>(null) }
    var menu by remember { mutableStateOf(false) }
    var showTemplates by remember { mutableStateOf(false) }
    var applying by remember { mutableStateOf<AppViewModel.Template?>(null) }
    var copyDialog by remember { mutableStateOf(false) }
    var moveDialog by remember { mutableStateOf(false) }
    var organize by remember { mutableStateOf(false) }
    var editTitle by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val training = data.isTrainingDay(selectedDay)
    val plan = data.planFor(selectedDay)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Fichas de treino") },
                actions = {
                    IconButton(onClick = { organize = true }) { Icon(Icons.Filled.SwapVert, "Organizar semana") }
                    IconButton(onClick = { showTemplates = true }) { Icon(Icons.Filled.AutoAwesome, "Modelos prontos") }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "Mais") }
                        DropdownMenu(menu, { menu = false }) {
                            if (training && plan.items.isNotEmpty()) {
                                DropdownMenuItem(text = { Text("Mover para outro dia…") }, leadingIcon = { Icon(Icons.Filled.MoveDown, null) },
                                    onClick = { menu = false; moveDialog = true })
                                DropdownMenuItem(text = { Text("Copiar ficha para…") }, leadingIcon = { Icon(Icons.Filled.ContentCopy, null) },
                                    onClick = { menu = false; copyDialog = true })
                            }
                            DropdownMenuItem(text = { Text("Dias de treino") }, leadingIcon = { Icon(Icons.Filled.EventRepeat, null) },
                                onClick = { menu = false; onOpenSettings() })
                            if (training && plan.items.isNotEmpty()) {
                                DropdownMenuItem(text = { Text("Limpar ficha do dia") }, leadingIcon = { Icon(Icons.Filled.DeleteSweep, null) },
                                    onClick = { menu = false; confirmClear = true })
                            }
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (training) ExtendedFloatingActionButton(onClick = { onAddExercise(selectedDay) }, icon = { Icon(Icons.Filled.Add, null) }, text = { Text("Exercício") })
        },
        snackbarHost = { SnackbarHost(snack) },
    ) { pad ->
        Column(Modifier.padding(pad)) {
            // Seletor de dias da semana
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..7).forEach { d ->
                    val isTraining = data.isTrainingDay(d)
                    val count = data.planFor(d).items.size
                    val isToday = LocalDate.now().dayOfWeek.value == d
                    val sel = d == selectedDay
                    Surface(
                        onClick = { onSelectDay(d) },
                        shape = MaterialTheme.shapes.large,
                        color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.weight(1f).alpha(if (isTraining || sel) 1f else 0.45f),
                    ) {
                        Column(Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(dayShort(d), style = MaterialTheme.typography.labelLarge,
                                color = if (sel) MaterialTheme.colorScheme.onPrimary else if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                            Text(if (!isTraining) "folga" else if (count == 0) "–" else "$count", style = MaterialTheme.typography.labelSmall,
                                color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!training) {
                    item {
                        EmptyState(Icons.Filled.EventBusy, "${dayFull(selectedDay)} é dia de folga",
                            "Este dia está fora da sua semana de treino. Ative-o nos ajustes para montar uma ficha.") {
                            Button(onClick = {
                                if (selectedDay == 6) vm.setTrainSaturday(true) else vm.setTrainSunday(true)
                            }) { Text("Treinar ${if (selectedDay == 6) "aos sábados" else "aos domingos"}") }
                        }
                    }
                    return@LazyColumn
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(dayFull(selectedDay), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(plan.title.ifBlank { if (plan.items.isEmpty()) "Descanso" else "Treino de ${dayFull(selectedDay).lowercase()}" },
                                style = MaterialTheme.typography.headlineSmall)
                            if (plan.items.isNotEmpty()) {
                                val sets = plan.items.sumOf { it.sets }
                                val groups = plan.items.mapNotNull { vm.exercise(it.exerciseCode)?.group }.distinct()
                                Text("${plan.items.size} exercícios · $sets séries · ${groups.joinToString(" · ")}",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { editTitle = true }) { Icon(Icons.Filled.Edit, "Renomear ficha") }
                    }
                    if (plan.items.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onStartWorkout(selectedDay) }) {
                                Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Iniciar treino")
                            }
                            AssistChip(onClick = { moveDialog = true }, label = { Text("Mover de dia") },
                                leadingIcon = { Icon(Icons.Filled.MoveDown, null, Modifier.size(18.dp)) })
                        }
                    }
                }
                if (plan.items.isEmpty()) item {
                    EmptyState(Icons.Filled.Weekend, "Nenhum exercício neste dia",
                        "Adicione exercícios do catálogo ou use um modelo pronto.") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onAddExercise(selectedDay) }) { Text("Adicionar") }
                            OutlinedButton(onClick = { showTemplates = true }) { Text("Modelos") }
                        }
                    }
                }
                itemsIndexed(plan.items, key = { _, it -> it.id }) { i, item ->
                    WorkoutItemCard(
                        ex = vm.exercise(item.exerciseCode), item = item,
                        onHowTo = { onHowTo(item.exerciseCode) },
                        onEdit = { editing = item },
                        onDelete = { vm.removeItem(selectedDay, item.id) },
                        onMoveUp = if (i > 0) ({ vm.moveItem(selectedDay, item.id, -1) }) else null,
                        onMoveDown = if (i < plan.items.lastIndex) ({ vm.moveItem(selectedDay, item.id, 1) }) else null,
                    )
                }
            }
        }
    }

    editing?.let { item ->
        ItemEditorDialog(vm.exercise(item.exerciseCode), item, onDismiss = { editing = null }) {
            vm.upsertItem(selectedDay, it); editing = null
        }
    }
    if (editTitle) {
        var t by remember { mutableStateOf(plan.title) }
        AlertDialog(
            onDismissRequest = { editTitle = false },
            title = { Text("Nome da ficha") },
            text = { OutlinedTextField(t, { t = it }, singleLine = true, placeholder = { Text("Ex.: Treino A — Peito e Tríceps") }) },
            confirmButton = { TextButton(onClick = { vm.setPlanTitle(selectedDay, t.trim()); editTitle = false }) { Text("Salvar") } },
            dismissButton = { TextButton(onClick = { editTitle = false }) { Text("Cancelar") } },
        )
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Limpar ficha?") },
            text = { Text("Remove todos os exercícios de ${dayFull(selectedDay).lowercase()}.") },
            confirmButton = { TextButton(onClick = { vm.clearPlan(selectedDay); confirmClear = false }) { Text("Limpar") } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancelar") } },
        )
    }
    if (copyDialog) {
        DayPickerDialog("Copiar ficha de ${dayFull(selectedDay)} para", data, exclude = selectedDay, note = "O dia escolhido será substituído.",
            onDismiss = { copyDialog = false }) { d ->
            vm.copyPlan(selectedDay, d); copyDialog = false; onSelectDay(d)
        }
    }
    if (moveDialog) {
        DayPickerDialog("Mover treino de ${dayFull(selectedDay).lowercase()} para", data, exclude = selectedDay,
            note = "Se o dia escolhido já tiver treino, os dois trocam de lugar.", onDismiss = { moveDialog = false }) { d ->
            val swapped = data.planFor(d).items.isNotEmpty()
            vm.swapPlans(selectedDay, d); moveDialog = false; onSelectDay(d)
            scope.launch {
                snack.showSnackbar(if (swapped) "Treinos de ${dayShort(selectedDay)} e ${dayShort(d)} trocados" else "Treino movido para ${dayFull(d).lowercase()}")
            }
        }
    }
    if (organize) OrganizeWeekSheet(vm, data, onDismiss = { organize = false }, onOpenDay = { organize = false; onSelectDay(it) })
    if (showTemplates) {
        ModalBottomSheet(onDismissRequest = { showTemplates = false }) {
            LazyColumn(Modifier.padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Text("Modelos prontos", style = MaterialTheme.typography.titleLarge)
                    Text("${vm.templates.size} modelos. Você escolhe os dias e pode trocar os treinos de dia depois.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(vm.templates) { t ->
                    AppCard(onClick = { showTemplates = false; applying = t }) {
                        Text(t.name, style = MaterialTheme.typography.titleMedium)
                        Text(t.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatPill(Icons.Filled.Speed, t.level)
                            StatPill(Icons.Filled.Event, "${t.defaultDays.size}x por semana")
                            StatPill(Icons.Filled.ViewAgenda, "${t.blocks.size} treinos")
                        }
                    }
                }
            }
        }
    }
    applying?.let { t ->
        ApplyTemplateDialog(t, data, onDismiss = { applying = null }) { days ->
            vm.applyTemplate(t, days); applying = null
            onSelectDay(days.minOrNull() ?: 1)
            scope.launch { snack.showSnackbar("Modelo \"${t.name}\" aplicado") }
        }
    }
}

/** Lista de dias de treino para escolher um destino. */
@Composable
private fun DayPickerDialog(title: String, data: AppData, exclude: Int, note: String, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                data.trainingDays.filter { it != exclude }.forEach { d ->
                    val p = data.planFor(d)
                    Surface(onClick = { onPick(d) }, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(dayFull(d), style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(110.dp))
                            Text(if (p.items.isEmpty()) "Livre" else p.title.ifBlank { "${p.items.size} exercícios" },
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** Visão da semana: troca treinos de dia com as setas. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrganizeWeekSheet(vm: AppViewModel, data: AppData, onDismiss: () -> Unit, onOpenDay: (Int) -> Unit) {
    val days = data.trainingDays
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
            Text("Organizar semana", style = MaterialTheme.typography.titleLarge)
            Text("Use as setas para trocar o treino de dia. Ex.: levar pernas de terça para quarta.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            days.forEachIndexed { i, d ->
                val p = data.planFor(d)
                val groups = p.items.mapNotNull { vm.exercise(it.exerciseCode)?.group }.distinct()
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), onClick = { onOpenDay(d) }) {
                    Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(dayShort(d), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.width(44.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (p.items.isEmpty()) "Descanso" else p.title.ifBlank { "Treino" },
                                style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(if (p.items.isEmpty()) "Sem exercícios" else "${p.items.size} ex. · ${groups.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { vm.swapPlans(d, days[i - 1]) }, enabled = i > 0) { Icon(Icons.Filled.KeyboardArrowUp, "Trocar com o dia anterior") }
                        IconButton(onClick = { vm.swapPlans(d, days[i + 1]) }, enabled = i < days.lastIndex) { Icon(Icons.Filled.KeyboardArrowDown, "Trocar com o próximo dia") }
                    }
                }
            }
        }
    }
}

/** Escolha dos dias em que o modelo será distribuído, com prévia. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ApplyTemplateDialog(t: AppViewModel.Template, data: AppData, onDismiss: () -> Unit, onApply: (List<Int>) -> Unit) {
    val initial = t.defaultDays.filter { data.isTrainingDay(it) }.ifEmpty { data.trainingDays.take(t.defaultDays.size) }
    var days by remember { mutableStateOf(initial.toSet()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t.name) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Em quais dias você vai treinar?", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    data.trainingDays.forEach { d ->
                        FilterChip(selected = d in days, onClick = { days = if (d in days) days - d else days + d }, label = { Text(dayShort(d)) })
                    }
                }
                Text("Sugerido: ${t.defaultDays.joinToString { dayShort(it) }}" +
                    if (!data.trainSaturday && 6 in t.defaultDays) " (sábado está desativado)" else "",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Text("Prévia", style = MaterialTheme.typography.labelLarge)
                val sorted = days.sorted()
                if (sorted.isEmpty()) Text("Escolha pelo menos um dia.", color = MaterialTheme.colorScheme.error)
                sorted.forEachIndexed { i, d ->
                    Row(Modifier.padding(vertical = 2.dp)) {
                        Text(dayShort(d), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(40.dp))
                        Text(t.blocks[i % t.blocks.size].title, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("As fichas atuais de toda a semana serão substituídas.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { Button(onClick = { onApply(days.sorted()) }, enabled = days.isNotEmpty()) { Text("Aplicar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
fun ItemEditorDialog(ex: Exercise?, item: WorkoutItem, onDismiss: () -> Unit, onSave: (WorkoutItem) -> Unit) {
    val cardio = ex?.group == "Cardio"
    var code by remember { mutableStateOf(item.equipmentCode) }
    var sets by remember { mutableStateOf(item.sets.toString()) }
    var reps by remember { mutableStateOf(item.reps.toString()) }
    var weight by remember { mutableStateOf(if (item.weight > 0) fmtWeight(item.weight) else "") }
    var rest by remember { mutableStateOf(item.restSec.toString()) }
    var notes by remember { mutableStateOf(item.notes) }
    val num = KeyboardOptions(keyboardType = KeyboardType.Number)
    val dec = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Column { Text(ex?.name ?: "Exercício"); Text(ex?.equipment ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(code, { code = it }, label = { Text("Código do equipamento") }, singleLine = true,
                    supportingText = { Text("Número/código do aparelho na sua academia") },
                    leadingIcon = { Icon(Icons.Filled.QrCode2, null) }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!cardio) OutlinedTextField(sets, { sets = it.filter(Char::isDigit) }, label = { Text("Séries") }, singleLine = true, keyboardOptions = num, modifier = Modifier.weight(1f))
                    OutlinedTextField(reps, { reps = it.filter(Char::isDigit) }, label = { Text(if (cardio) "Minutos" else "Repetições") }, singleLine = true, keyboardOptions = num, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(weight, { weight = it.filter { c -> c.isDigit() || c == ',' || c == '.' } },
                        label = { Text(if (cardio) "Carga/nível" else "Peso (kg)") }, singleLine = true, keyboardOptions = dec, modifier = Modifier.weight(1f))
                    OutlinedTextField(rest, { rest = it.filter(Char::isDigit) }, label = { Text("Descanso (s)") }, singleLine = true, keyboardOptions = num, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(notes, { notes = it }, label = { Text("Observações") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(item.copy(
                    equipmentCode = code.trim(),
                    sets = if (cardio) 1 else sets.toIntOrNull()?.coerceAtLeast(1) ?: item.sets,
                    reps = reps.toIntOrNull()?.coerceAtLeast(1) ?: item.reps,
                    weight = weight.replace(',', '.').toFloatOrNull() ?: 0f,
                    restSec = rest.toIntOrNull() ?: 0,
                    notes = notes.trim(),
                ))
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
