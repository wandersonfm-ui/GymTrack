package com.shdbuilds.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shdbuilds.app.data.*

const val MAX_LEVEL = 99999.0

@Composable
fun ProfileForm(title: String, initial: Profile?, onBack: (() -> Unit)?, onSave: (String, String, Int) -> Unit) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var platform by remember { mutableStateOf(initial?.platform ?: "PC") }
    var level by remember { mutableStateOf((initial?.shd?.level ?: 0).toDouble()) }
    Screen(title, onBack) { pad ->
        Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Cada perfil tem as próprias builds e o próprio nível de SHD.", color = Muted)
            TextInput("Nome do agente", name) { name = it }
            Picker("Plataforma", platform, listOf("PC", "PlayStation", "Xbox"), { it }) { platform = it }
            NumberField("Nível de SHD", level, Modifier.fillMaxWidth(), max = MAX_LEVEL) { level = it }
            Button({ onSave(name, platform, level.toInt()) }, Modifier.fillMaxWidth(), enabled = name.isNotBlank()) { Text(if (initial == null) "Criar perfil" else "Salvar") }
        }
    }
}

@Composable
fun ProfilesScreen(vm: AppViewModel, store: Store, onBack: () -> Unit, onWatch: () -> Unit) {
    var creating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Profile?>(null) }
    var deleting by remember { mutableStateOf<Profile?>(null) }
    if (creating || editing != null) {
        val close = { creating = false; editing = null }
        androidx.activity.compose.BackHandler(onBack = close)
        ProfileForm(if (creating) "Novo perfil" else "Editar perfil", editing, close) { n, p, l ->
            val e = editing
            if (e == null) vm.addProfile(n, p, l) else vm.updateProfile(e.id) { it.copy(name = n.trim(), platform = p, shd = it.shd.copy(level = l)) }
            close()
        }
        return
    }
    deleting?.let { p ->
        ConfirmDialog("Excluir ${p.name}?", "As builds deste perfil (${p.builds.size}) também serão excluídas.", "Excluir", { deleting = null }) { vm.deleteProfile(p.id) }
    }
    Screen("Perfis", onBack, fab = { ExtendedFloatingActionButton({ creating = true }, containerColor = Orange) { Icon(Icons.Default.PersonAdd, null); Spacer(Modifier.width(8.dp)); Text("Novo perfil") } }) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(store.profiles, key = { it.id }) { p ->
                val active = p.id == store.active?.id
                Section(p.name, { if (active) Tag("Ativo", Orange) }) {
                    Text("${p.platform} · SHD ${p.shd.level} · ${buildCount(p.builds.size)}", color = Muted)
                    Row {
                        if (active) TextButton(onWatch) { Text("Relógio SHD") } else TextButton({ vm.selectProfile(p.id) }) { Text("Usar este perfil") }
                        Spacer(Modifier.weight(1f))
                        IconButton({ editing = p }) { Icon(Icons.Default.Edit, "Editar ${p.name}") }
                        IconButton({ deleting = p }) { Icon(Icons.Default.Delete, "Excluir ${p.name}") }
                    }
                }
            }
        }
    }
}

@Composable
fun WatchEditor(w: ShdWatch, onChange: (ShdWatch) -> Unit) {
    Section("Nível de SHD") {
        NumberField("Nível", w.level.toDouble(), Modifier.fillMaxWidth(), max = MAX_LEVEL) { onChange(w.copy(level = it.toInt())) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton({ onChange(w.copy(points = Watch.allMaxed)) }) { Text("Tudo no máximo") }
            TextButton({ onChange(w.copy(points = emptyMap())) }) { Text("Zerar pontos") }
        }
        Text("Com cerca de 1.000 níveis, todos os atributos ficam no máximo (50 pontos cada).", color = Muted, style = MaterialTheme.typography.bodySmall)
    }
    Watch.categories.forEach { (g, stats) ->
        Section(g.label) {
            stats.forEach { s ->
                val p = w.points[s] ?: 0
                Column {
                    StatRow("${s.label} · $p/${Watch.MAX_POINTS}", "+" + Watch.bonus(s, p).fmt() + "%", g.color())
                    Slider(p.toFloat(), { v -> onChange(w.copy(points = w.points + (s to Math.round(v)))) }, valueRange = 0f..50f,
                        colors = SliderDefaults.colors(thumbColor = g.color(), activeTrackColor = g.color()))
                }
            }
        }
    }
}

@Composable
fun ProfileWatchScreen(vm: AppViewModel, p: Profile, onBack: () -> Unit) = Screen("Relógio SHD · ${p.name}", onBack) { pad ->
    Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WatchEditor(p.shd) { w -> vm.updateProfile(p.id) { it.copy(shd = w) } }
    }
}

@Composable
fun SetsScreen(vm: AppViewModel, store: Store, onBack: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var open by remember { mutableStateOf<String?>(null) }
    val used = store.profiles.flatMap { it.builds }.flatMap { it.gear.values }.map { it.set }.filter { it.isNotBlank() }
    val names = (Catalog.brands.map { it.name } + Catalog.gearSets.map { it.name } + store.setOverrides.keys + used).distinct().filter { it.contains(query, true) }.sorted()
    Screen("Marcas e conjuntos", onBack) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text("Estes bônus entram no cálculo das builds. O jogo muda valores a cada temporada: toque em um conjunto para corrigir.", color = Muted, style = MaterialTheme.typography.bodySmall)
                Text("Dados e imagens: The Division Wiki (Fandom, CC BY-SA). Imagens © Ubisoft. App de fã, sem vínculo com a Ubisoft.", color = Muted, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp)); TextInput("Buscar", query) { query = it }
            }
            items(names, key = { it }) { n ->
                val bonuses = Calc.bonusesOf(n, store)
                val def = Catalog.setByName[n]
                Section(n, { TextButton({ open = if (open == n) null else n }) { Text(if (open == n) "Fechar" else "Editar") } }) {
                    if (open != n) {
                        if (bonuses.isEmpty()) Text("Sem bônus cadastrado", color = Muted)
                        bonuses.sortedBy { it.pieces }.forEach { StatRow("${it.pieces} pç · ${it.line.stat.label}", it.line.fmt(), it.line.stat.group.color()) }
                        if (!def?.talent.isNullOrBlank()) StatRow("4 pç · talento", def!!.talent)
                    } else {
                        bonuses.forEachIndexed { i, b ->
                            key(i, bonuses.size) {
                                fun put(nb: SetBonus) = vm.setSetBonuses(n, bonuses.mapIndexed { j, o -> if (j == i) nb else o })
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    (1..4).forEach { k -> FilterChip(b.pieces == k, { put(b.copy(pieces = k)) }, { Text("$k pç") }) }
                                }
                                StatLineEditor(b.line, Stat.entries, { 0.0 }, { vm.setSetBonuses(n, bonuses.filterIndexed { j, _ -> j != i }) }) { put(b.copy(line = it)) }
                            }
                        }
                        AddButton("Adicionar bônus") { vm.setSetBonuses(n, bonuses + SetBonus((bonuses.maxOfOrNull { it.pieces } ?: 0).plus(1).coerceAtMost(4), StatLine(Stat.WEAPON_DAMAGE))) }
                        if (n in store.setOverrides) TextButton({ vm.setSetBonuses(n, null) }) { Text("Restaurar valores do catálogo") }
                    }
                }
            }
        }
    }
}
