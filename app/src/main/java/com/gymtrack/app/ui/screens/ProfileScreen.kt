package com.gymtrack.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.gymtrack.app.data.*
import com.gymtrack.app.ui.components.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private fun Float?.str() = this?.let { fmtWeight(it) } ?: ""
private fun String.toF() = replace(',', '.').toFloatOrNull()

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(vm: AppViewModel, data: AppData, store: Store, onOpenSettings: () -> Unit, onOpenProgress: () -> Unit = {}, onNewProgress: () -> Unit = {}, onOpenStats: () -> Unit = {}) {
    var switcher by remember { mutableStateOf(false) }
    val p = data.profile
    var name by remember(p) { mutableStateOf(p.name) }
    var birth by remember(p) { mutableStateOf(p.birthDate) }
    var sex by remember(p) { mutableStateOf(p.sex) }
    var height by remember(p) { mutableStateOf(p.heightCm.str()) }
    var weight by remember(p) { mutableStateOf(p.currentWeight.str()) }
    var goalW by remember(p) { mutableStateOf(p.goalWeight.str()) }
    var biotype by remember(p) { mutableStateOf(p.biotype) }
    var goal by remember(p) { mutableStateOf(p.goal) }
    var activity by remember(p) { mutableStateOf(p.activityLevel) }
    var phone by remember(p) { mutableStateOf(p.phone) }
    var email by remember(p) { mutableStateOf(p.email) }
    var gym by remember(p) { mutableStateOf(p.gym) }
    var weightDialog by remember { mutableStateOf(false) }
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun save() {
        vm.saveProfile(p.copy(
            name = name.trim(), birthDate = birth.trim(), sex = sex, heightCm = height.toF(), currentWeight = weight.toF(),
            goalWeight = goalW.toF(), biotype = biotype, goal = goal, activityLevel = activity,
            phone = phone.trim(), email = email.trim(), gym = gym.trim(),
        ))
        scope.launch { snack.showSnackbar("Perfil salvo") }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Meu perfil") }, actions = {
                IconButton(onClick = { switcher = true }) { Icon(Icons.Filled.Group, "Trocar perfil") }
                IconButton(onClick = onOpenSettings) { Icon(Icons.Filled.Settings, "Ajustes") }
                TextButton(onClick = ::save) { Text("Salvar") }
            })
        },
        snackbarHost = { SnackbarHost(snack) },
    ) { pad ->
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Perfil ativo
            Surface(onClick = { switcher = true }, shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(data, store.users.indexOfFirst { it.id == data.id })
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(data.displayName(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text(if (store.users.size > 1) "${store.users.size} perfis salvos · toque para trocar" else "Toque para adicionar outro perfil",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                    Icon(Icons.Filled.SwapHoriz, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }

            // Indicadores
            val bmi = Fitness.bmi(p)
            if (bmi != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBox("IMC · ${Fitness.bmiLabel(bmi)}", String.format(PtBr, "%.1f", bmi), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    Fitness.tdee(p)?.let { StatBox("kcal/dia (gasto)", "$it", MaterialTheme.colorScheme.secondary, Modifier.weight(1f)) }
                }
                Fitness.healthyRange(p)?.let { (a, b) ->
                    Text("Faixa de peso saudável para sua altura: ${fmtWeight((a * 10).toInt() / 10f)} – ${fmtWeight((b * 10).toInt() / 10f)} kg" +
                        (Fitness.bmr(p)?.let { " · Metabolismo basal: $it kcal" } ?: ""),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            JourneyProfileSection(vm, data, onOpenStats)
            SectionTitle("Dados pessoais")
            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Nome completo") }, leadingIcon = { Icon(Icons.Filled.Person, null) },
                        singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(birth, { v -> birth = maskDate(v) }, label = { Text("Nascimento (dd/mm/aaaa)") },
                        leadingIcon = { Icon(Icons.Filled.Cake, null) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        supportingText = { Fitness.age(birth)?.let { Text("$it anos") } }, modifier = Modifier.fillMaxWidth())
                    Text("Sexo", style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf("Masculino", "Feminino").forEachIndexed { i, s ->
                            SegmentedButton(selected = sex == s, onClick = { sex = s }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(s) }
                        }
                    }
                    OutlinedTextField(phone, { phone = it }, label = { Text("Telefone") }, leadingIcon = { Icon(Icons.Filled.Phone, null) },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(email, { email = it }, label = { Text("E-mail") }, leadingIcon = { Icon(Icons.Filled.Email, null) },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(gym, { gym = it }, label = { Text("Academia") }, leadingIcon = { Icon(Icons.Filled.FitnessCenter, null) },
                        singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }

            SectionTitle("Medidas e meta de peso")
            AppCard {
                val dec = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(height, { height = it }, label = { Text("Altura (cm)") }, singleLine = true, keyboardOptions = dec, modifier = Modifier.weight(1f))
                    OutlinedTextField(weight, { weight = it }, label = { Text("Peso atual (kg)") }, singleLine = true, keyboardOptions = dec, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(goalW, { goalW = it }, label = { Text("Meta de peso (kg)") }, leadingIcon = { Icon(Icons.Filled.Flag, null) },
                    singleLine = true, keyboardOptions = dec, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Text("Objetivo", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Fitness.goals.forEach { g -> FilterChip(goal == g, { goal = g }, { Text(g) }) }
                }
                Text("Nível de atividade", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Fitness.activityLevels.forEach { (a, _) -> FilterChip(activity == a, { activity = a }, { Text(a) }) }
                }
            }

            SectionTitle("Biotipo")
            Fitness.biotypes.forEach { b ->
                val sel = biotype == b.name
                OutlinedCard(
                    onClick = { biotype = b.name },
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.outlinedCardColors(containerColor = if (sel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(b.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            RadioButton(selected = sel, onClick = { biotype = b.name })
                        }
                        Text(b.description, style = MaterialTheme.typography.bodyMedium)
                        if (sel) {
                            Spacer(Modifier.height(8.dp))
                            Row {
                                Icon(Icons.Filled.TipsAndUpdates, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(b.advice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            Button(onClick = ::save, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Icon(Icons.Filled.Save, null); Spacer(Modifier.width(8.dp)); Text("Salvar perfil")
            }

            SectionTitle("Fotos e medidas do corpo")
            BodyProgressCard(vm, data, onOpenProgress, onNewProgress)

            SectionTitle("Evolução do peso") {
                FilledTonalButton(onClick = { weightDialog = true }) { Icon(Icons.Filled.Add, null); Spacer(Modifier.width(4.dp)); Text("Registrar") }
            }
            AppCard {
                if (data.weights.size < 2) {
                    Text("Registre seu peso ao longo das semanas para acompanhar a evolução até a meta.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else LineChart(data.weights.map { LocalDate.parse(it.date) to it.weight }, "kg", goal = p.goalWeight)
                val fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")
                data.weights.takeLast(6).reversed().forEach { w ->
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(LocalDate.parse(w.date).format(fmt), modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${fmtWeight(w.weight)} kg", style = MaterialTheme.typography.titleSmall)
                        IconButton(onClick = { vm.deleteWeight(w) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Filled.Close, "Remover", Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }

    if (switcher) ProfileSwitcherSheet(vm, store) { switcher = false }
    if (weightDialog) {
        var v by remember { mutableStateOf(p.currentWeight.str()) }
        AlertDialog(
            onDismissRequest = { weightDialog = false },
            title = { Text("Registrar peso de hoje") },
            text = { OutlinedTextField(v, { v = it }, label = { Text("Peso (kg)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)) },
            confirmButton = { Button(onClick = { v.toF()?.let { vm.logWeight(it) }; weightDialog = false }) { Text("Salvar") } },
            dismissButton = { TextButton(onClick = { weightDialog = false }) { Text("Cancelar") } },
        )
    }
}

private fun maskDate(input: String): String {
    val d = input.filter(Char::isDigit).take(8)
    return buildString {
        d.forEachIndexed { i, c -> if (i == 2 || i == 4) append('/'); append(c) }
    }
}

@Composable
private fun BodyProgressCard(vm: AppViewModel, data: AppData, onOpen: () -> Unit, onNew: () -> Unit) {
    val last = data.progress.maxByOrNull { it.date }
    AppCard {
        if (last == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.PhotoCamera, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                Spacer(Modifier.width(12.dp))
                Text("Registre fotos de frente, lado e costas e suas medidas para acompanhar a transformação do corpo.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            Text("Último registro: ${LocalDate.parse(last.date).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))} · ${data.progress.size} no total",
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                POSES.forEach { pose ->
                    ProgressPhoto(vm, last.photos[pose], Modifier.weight(1f).aspectRatio(0.75f).clip(RoundedCornerShape(14.dp)))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = onNew, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.AddAPhoto, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Novo registro")
            }
            OutlinedButton(onClick = onOpen, modifier = Modifier.weight(1f), enabled = last != null) {
                Icon(Icons.Filled.Insights, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Histórico")
            }
        }
    }
}
