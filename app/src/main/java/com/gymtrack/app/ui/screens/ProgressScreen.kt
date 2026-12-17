package com.gymtrack.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.gymtrack.app.data.*
import com.gymtrack.app.ui.components.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val dmy = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val dm = DateTimeFormatter.ofPattern("dd MMM yy", PtBr)
internal fun ProgressEntry.localDate(): LocalDate = LocalDate.parse(date)

/** Foto de progresso salva no armazenamento interno. */
@Composable
fun ProgressPhoto(vm: AppViewModel, name: String?, modifier: Modifier = Modifier, contentScale: ContentScale = ContentScale.Crop) {
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest), contentAlignment = Alignment.Center) {
        if (name == null) Icon(Icons.Filled.Person, null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(36.dp))
        else AsyncImage(model = vm.photos.file(name), contentDescription = null, contentScale = contentScale, modifier = Modifier.fillMaxSize())
    }
}

private fun signed(v: Float): String = (if (v > 0) "+" else if (v < 0) "−" else "") + fmtWeight(Math.round(kotlin.math.abs(v) * 10) / 10f)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProgressScreen(vm: AppViewModel, data: AppData, onBack: () -> Unit, onEdit: (String?) -> Unit) {
    val entries = data.progress.sortedBy { it.date }
    var viewer by remember { mutableStateOf<Pair<ProgressEntry, String>?>(null) }
    var toDelete by remember { mutableStateOf<ProgressEntry?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Evolução do corpo") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { onEdit(null) }, icon = { Icon(Icons.Filled.AddAPhoto, null) }, text = { Text("Novo registro") })
        },
    ) { pad ->
        if (entries.isEmpty()) {
            Box(Modifier.padding(pad).fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(Icons.Filled.PhotoCamera, "Nenhum registro ainda",
                    "Tire fotos de frente, lado e costas e anote suas medidas a cada 2–4 semanas para ver a sua evolução.") {
                    Button(onClick = { onEdit(null) }) { Text("Criar primeiro registro") }
                }
            }
            return@Scaffold
        }
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SummaryCard(entries)
            ChartCard(entries, data.profile.goalWeight)
            CompareCard(vm, entries) { e, pose -> viewer = e to pose }

            SectionTitle("Histórico (${entries.size})")
            entries.reversed().forEach { e ->
                EntryCard(vm, e, onPhoto = { pose -> viewer = e to pose }, onEdit = { onEdit(e.id) }, onDelete = { toDelete = e })
            }
        }
    }

    viewer?.let { (e, pose) -> PhotoViewer(vm, e, pose) { viewer = null } }
    toDelete?.let { e ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            icon = { Icon(Icons.Filled.DeleteOutline, null) },
            title = { Text("Excluir registro?") },
            text = { Text("O registro de ${e.localDate().format(dmy)} e suas fotos serão apagados do aparelho.") },
            confirmButton = { Button(onClick = { vm.deleteProgress(e); toDelete = null }) { Text("Excluir") } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun SummaryCard(entries: List<ProgressEntry>) {
    val first = entries.first()
    val last = entries.last()
    val days = last.localDate().toEpochDay() - first.localDate().toEpochDay()
    AppCard {
        Text(
            if (entries.size == 1) "Primeiro registro em ${first.localDate().format(dmy)}"
            else "${entries.size} registros em $days dias",
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Metric.entries.forEach { m ->
                val a = entries.firstNotNullOfOrNull(m.get)
                val b = entries.lastOrNull { m.get(it) != null }?.let(m.get)
                if (b != null) {
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(m.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${fmtWeight(b)} ${m.unit}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (a != null && entries.size > 1) {
                                val d = b - a
                                Text(signed(d), style = MaterialTheme.typography.labelSmall,
                                    color = if (d == 0f) MaterialTheme.colorScheme.onSurfaceVariant else if (d < 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChartCard(entries: List<ProgressEntry>, goalWeight: Float?) {
    val available = Metric.entries.filter { m -> entries.any { m.get(it) != null } }
    if (available.isEmpty()) return
    var metric by rememberSaveable { mutableStateOf(available.first()) }
    if (metric !in available) metric = available.first()
    SectionTitle("Gráfico de evolução")
    AppCard {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            available.forEach { m -> FilterChip(selected = m == metric, onClick = { metric = m }, label = { Text(m.label) }) }
        }
        Spacer(Modifier.height(8.dp))
        val pts = entries.mapNotNull { e -> metric.get(e)?.let { e.localDate() to it } }
        if (pts.size >= 2) {
            val d = pts.last().second - pts.first().second
            Text("${signed(d)} ${metric.unit} desde ${pts.first().first.format(dm)}", style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
        }
        LineChart(pts, metric.unit, goal = if (metric == Metric.WEIGHT) goalWeight else null)
        if (pts.size < 2) Text("Adicione mais registros com ${metric.label.lowercase()} para ver a linha de evolução.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun CompareCard(vm: AppViewModel, entries: List<ProgressEntry>, onOpen: (ProgressEntry, String) -> Unit) {
    val poses = POSES.filter { p -> entries.count { p in it.photos } >= 1 }
    if (poses.isEmpty()) return
    var pose by rememberSaveable { mutableStateOf(poses.first()) }
    if (pose !in poses) pose = poses.first()
    val withPose = entries.filter { pose in it.photos }
    var beforeId by rememberSaveable(pose) { mutableStateOf(withPose.first().id) }
    var afterId by rememberSaveable(pose) { mutableStateOf(withPose.last().id) }
    val before = withPose.firstOrNull { it.id == beforeId } ?: withPose.first()
    val after = withPose.firstOrNull { it.id == afterId } ?: withPose.last()

    SectionTitle("Antes e depois")
    AppCard {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            poses.forEach { p -> FilterChip(selected = p == pose, onClick = { pose = p }, label = { Text(p) }) }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(Triple("Antes", before) { id: String -> beforeId = id }, Triple("Depois", after) { id: String -> afterId = id })
                .forEach { (label, e, set) ->
                    Column(Modifier.weight(1f)) {
                        ProgressPhoto(vm, e.photos[pose], Modifier.fillMaxWidth().aspectRatio(0.75f).clip(RoundedCornerShape(18.dp))
                            .clickable { onOpen(e, pose) })
                        Spacer(Modifier.height(6.dp))
                        DatePickerChip(label, e, withPose, set)
                        e.weight?.let { Text("${fmtWeight(it)} kg", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp)) }
                    }
                }
        }
        if (before.weight != null && after.weight != null && before.id != after.id) {
            val days = after.localDate().toEpochDay() - before.localDate().toEpochDay()
            Text("${signed(after.weight - before.weight)} kg em $days dias", style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
private fun DatePickerChip(label: String, sel: ProgressEntry, options: List<ProgressEntry>, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        AssistChip(
            onClick = { open = true },
            label = { Text("$label · ${sel.localDate().format(dm)}", maxLines = 1) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null, Modifier.size(18.dp)) },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.reversed().forEach { e ->
                DropdownMenuItem(text = { Text(e.localDate().format(dmy)) }, onClick = { onPick(e.id); open = false },
                    leadingIcon = if (e.id == sel.id) ({ Icon(Icons.Filled.Check, null) }) else null)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EntryCard(vm: AppViewModel, e: ProgressEntry, onPhoto: (String) -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    AppCard(onClick = onEdit) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(e.localDate().format(DateTimeFormatter.ofPattern("dd 'de' MMMM 'de' yyyy", PtBr)), style = MaterialTheme.typography.titleMedium)
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "Opções") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Editar") }, leadingIcon = { Icon(Icons.Filled.Edit, null) }, onClick = { menu = false; onEdit() })
                    DropdownMenuItem(text = { Text("Excluir") }, leadingIcon = { Icon(Icons.Filled.DeleteOutline, null) }, onClick = { menu = false; onDelete() })
                }
            }
        }
        if (e.photos.isNotEmpty()) {
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                POSES.filter { it in e.photos }.forEach { pose ->
                    Column(Modifier.weight(1f).widthIn(max = 120.dp)) {
                        ProgressPhoto(vm, e.photos[pose], Modifier.fillMaxWidth().aspectRatio(0.75f).clip(RoundedCornerShape(14.dp)).clickable { onPhoto(pose) })
                        Text(pose, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp, start = 2.dp))
                    }
                }
                repeat(3 - e.photos.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        val values = Metric.entries.mapNotNull { m -> m.get(e)?.let { "${m.label}: ${fmtWeight(it)} ${m.unit}" } }
        if (values.isNotEmpty()) {
            FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                values.forEach { v ->
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                        Text(v, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                }
            }
        }
        if (e.notes.isNotBlank()) Text(e.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun PhotoViewer(vm: AppViewModel, e: ProgressEntry, startPose: String, onDismiss: () -> Unit) {
    var pose by remember { mutableStateOf(startPose) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            ProgressPhoto(vm, e.photos[pose], Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, "Fechar", tint = Color.White) }
                Text("${e.localDate().format(dmy)} · $pose", color = Color.White, style = MaterialTheme.typography.titleMedium)
            }
            Row(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                POSES.filter { it in e.photos }.forEach { p ->
                    FilterChip(selected = p == pose, onClick = { pose = p }, label = { Text(p) },
                        colors = FilterChipDefaults.filterChipColors(containerColor = Color.Black.copy(alpha = 0.5f), labelColor = Color.White))
                }
            }
        }
    }
}
