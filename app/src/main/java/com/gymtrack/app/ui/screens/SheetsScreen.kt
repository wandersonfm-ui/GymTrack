package com.gymtrack.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.gymtrack.app.data.AppData
import com.gymtrack.app.data.AppViewModel
import com.gymtrack.app.data.Exercise
import com.gymtrack.app.data.WorkoutItem
import com.gymtrack.app.ui.components.*
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SheetsScreen(
    vm: AppViewModel,
    data: AppData,
    selectedDay: Int,
    onSelectDay: (Int) -> Unit,
    onAddExercise: (Int) -> Unit,
    onHowTo: (String) -> Unit,
) {
    var editing by remember { mutableStateOf<WorkoutItem?>(null) }
    var menu by remember { mutableStateOf(false) }
    var showTemplates by remember { mutableStateOf(false) }
    var copyDialog by remember { mutableStateOf(false) }
    var editTitle by remember { mutableStateOf(false) }
    val plan = data.plans[selectedDay] ?: vm.plan(selectedDay)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Fichas de treino") },
                actions = {
                    IconButton(onClick = { showTemplates = true }) { Icon(Icons.Filled.AutoAwesome, "Modelos prontos") }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "Mais") }
                        DropdownMenu(menu, { menu = false }) {
                            DropdownMenuItem(text = { Text("Copiar ficha para…") }, leadingIcon = { Icon(Icons.Filled.ContentCopy, null) },
                                onClick = { menu = false; copyDialog = true })
                            DropdownMenuItem(text = { Text("Limpar ficha do dia") }, leadingIcon = { Icon(Icons.Filled.DeleteSweep, null) },
                                onClick = { menu = false; vm.clearPlan(selectedDay) })
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { onAddExercise(selectedDay) }, icon = { Icon(Icons.Filled.Add, null) }, text = { Text("Exercício") })
        },
    ) { pad ->
        Column(Modifier.padding(pad)) {
            // Seletor de dias da semana
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..7).forEach { d ->
                    val count = data.plans[d]?.items?.size ?: 0
                    val isToday = LocalDate.now().dayOfWeek.value == d
                    val sel = d == selectedDay
                    Surface(
                        onClick = { onSelectDay(d) },
                        shape = MaterialTheme.shapes.large,
                        color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(dayShort(d), style = MaterialTheme.typography.labelLarge,
                                color = if (sel) MaterialTheme.colorScheme.onPrimary else if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                            Text(if (count == 0) "–" else "$count", style = MaterialTheme.typography.labelSmall,
                                color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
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
    if (copyDialog) {
        AlertDialog(
            onDismissRequest = { copyDialog = false },
            title = { Text("Copiar ficha de ${dayFull(selectedDay)} para") },
            text = {
                Column {
                    (1..7).filter { it != selectedDay }.forEach { d ->
                        TextButton(onClick = { vm.copyPlan(selectedDay, d); copyDialog = false; onSelectDay(d) }, modifier = Modifier.fillMaxWidth()) {
                            Text(dayFull(d), modifier = Modifier.weight(1f))
                            Text("${data.plans[d]?.items?.size ?: 0} ex.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { copyDialog = false }) { Text("Fechar") } },
        )
    }
    if (showTemplates) {
        ModalBottomSheet(onDismissRequest = { showTemplates = false }) {
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Modelos prontos", style = MaterialTheme.typography.titleLarge)
                Text("Substitui as fichas de toda a semana. Depois ajuste pesos e códigos dos aparelhos.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                vm.templates.forEach { t ->
                    AppCard(onClick = { vm.applyTemplate(t); showTemplates = false }) {
                        Text(t.name, style = MaterialTheme.typography.titleMedium)
                        Text(t.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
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
