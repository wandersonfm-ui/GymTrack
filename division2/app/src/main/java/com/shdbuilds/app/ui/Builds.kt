package com.shdbuilds.app.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shdbuilds.app.data.*

@Composable
fun BuildsScreen(vm: AppViewModel, profile: Profile, store: Store, onOpen: (String) -> Unit, onProfiles: () -> Unit, onSets: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf<Role?>(null) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Build?>(null) }
    if (creating) {
        NewBuildScreen({ creating = false }) { n, r -> creating = false; onOpen(vm.addBuild(n, r)) }
        return
    }
    deleting?.let { b -> ConfirmDialog("Excluir build?", "\"${b.name}\" será removida.", "Excluir", { deleting = null }) { vm.deleteBuild(b.id) } }
    val shown = profile.builds.filter { b ->
        (role == null || b.role == role) && (query.isBlank() || b.name.contains(query, true) || b.weapons.values.any { it.name.contains(query, true) } ||
            b.gear.values.any { it.name.contains(query, true) || it.set.contains(query, true) })
    }.sortedWith(compareByDescending<Build> { it.favorite }.thenByDescending { it.updatedAt })
    Screen("SHD Builds", null, {
        IconButton(onSets) { Icon(Icons.Default.Category, "Marcas e conjuntos") }
        IconButton(onProfiles) { Icon(Icons.Default.ManageAccounts, "Perfis") }
    }, { ExtendedFloatingActionButton({ creating = true }, containerColor = Orange) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text("Nova build") } }) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Panel).clickable(onClick = onProfiles).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(profile.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("${profile.platform} · ${buildCount(profile.builds.size)}", color = Muted)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("SHD", color = Orange, style = MaterialTheme.typography.labelMedium)
                        Text(profile.shd.level.toString(), color = Orange, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (profile.builds.isNotEmpty()) item {
                TextInput("Buscar build, arma ou conjunto", query) { query = it }
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Role.entries.forEach { r -> FilterChip(role == r, { role = if (role == r) null else r }, { Text(r.label) }) }
                }
            }
            if (shown.isEmpty()) item {
                Text(if (profile.builds.isEmpty()) "Nenhuma build ainda.\nToque em \"Nova build\" para montar a primeira." else "Nenhuma build encontrada.",
                    Modifier.fillMaxWidth().padding(40.dp), color = Muted, textAlign = TextAlign.Center)
            }
            items(shown, key = { it.id }) { b -> BuildCard(b, profile, store, { onOpen(b.id) },
                { vm.updateBuild(b.id) { it.copy(favorite = !it.favorite) } }, { vm.duplicateBuild(b.id) }, { deleting = b }) }
        }
    }
}

@Composable
private fun BuildCard(b: Build, p: Profile, store: Store, onOpen: () -> Unit, onFav: () -> Unit, onCopy: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val s = remember(b, p.shd, store.setOverrides) { Calc.stats(b, p, store) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Panel).clickable(onClick = onOpen).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(b.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(listOf(b.role.label, b.specialization.substringBefore(" (")).filter { it.isNotBlank() }.joinToString(" · "), color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onFav) { Icon(if (b.favorite) Icons.Default.Star else Icons.Default.StarBorder, if (b.favorite) "Desfavoritar" else "Favoritar", tint = if (b.favorite) Orange else Muted) }
            Box {
                IconButton({ menu = true }) { Icon(Icons.Default.MoreVert, "Opções de ${b.name}") }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem({ Text("Duplicar") }, { menu = false; onCopy() })
                    DropdownMenuItem({ Text("Excluir") }, { menu = false; onDelete() })
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WeaponSlot.entries.forEach { slot ->
                val w = b.weapons[slot]
                Box(Modifier.weight(1f).height(46.dp)) {
                    if (w != null) ItemImage(w.name, Art.of(w.cls), w.rarity.color(), Modifier.fillMaxSize())
                    else Box(Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(Panel2))
                }
            }
        }
        if (s.sets.isNotEmpty()) Text(s.sets.joinToString(" · ") { "${it.pieces}× ${it.set}" }, color = Muted, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        CoreStrip(s)
    }
}

@Composable
private fun CoreStrip(s: BuildStats) = Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    @Composable fun cell(l: String, v: String, c: androidx.compose.ui.graphics.Color) = Column {
        Text(v, color = c, fontWeight = FontWeight.Bold); Text(l, color = Muted, style = MaterialTheme.typography.labelSmall)
    }
    cell("Dano de arma", "+" + s[Stat.WEAPON_DAMAGE].fmt() + "%", Red)
    cell("Armadura", Math.round(s.armor).toDouble().fmt(), Blue)
    cell("Habilidade", "Nível ${s.skillTier}", Yellow)
    cell("Chance crít.", s[Stat.CRIT_CHANCE].fmt() + "%", MaterialTheme.colorScheme.onSurface)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewBuildScreen(onBack: () -> Unit, onCreate: (String, Role) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf(Role.DPS) }
    androidx.activity.compose.BackHandler(onBack = onBack)
    Screen("Nova build", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            TextInput("Nome da build", name) { name = it }
            Text("Função", color = Muted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Role.entries.forEach { r -> FilterChip(role == r, { role = r }, { Text(r.label) }) }
            }
            Button({ onCreate(name, role) }, Modifier.fillMaxWidth(), enabled = name.isNotBlank()) { Text("Criar") }
        }
    }
}

@Composable
fun BuildScreen(vm: AppViewModel, profile: Profile, store: Store, b: Build, onBack: () -> Unit, onEdit: (String) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val stats = remember(b, profile.shd, store.setOverrides) { Calc.stats(b, profile, store) }
    val ctx = LocalContext.current
    fun edit(f: (Build) -> Build) = vm.updateBuild(b.id, f)
    Screen(b.name, onBack, {
        IconButton({
            ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText(b, profile, stats)), "Compartilhar build"))
        }) { Icon(Icons.Default.Share, "Compartilhar") }
    }) { pad ->
        Column(Modifier.padding(pad)) {
            ScrollableTabRow(tab, containerColor = Bg, edgePadding = 8.dp) {
                listOf("Resumo", "Armas", "Equipamento", "Skills", "SHD").forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) }
            }
            key(tab) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (tab) {
                        0 -> Summary(b, stats, ::edit)
                        1 -> WeaponsTab(b, stats, ::edit, onEdit)
                        2 -> GearTab(b, ::edit, onEdit)
                        3 -> SkillsTab(b, stats, ::edit, onEdit)
                        4 -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Usar o SHD do perfil", fontWeight = FontWeight.Bold)
                                    Text("Desligue para dar a esta build um nível próprio.", color = Muted, style = MaterialTheme.typography.bodySmall)
                                }
                                Switch(b.shd == null, { on -> edit { it.copy(shd = if (on) null else profile.shd) } })
                            }
                            val own = b.shd
                            if (own != null) WatchEditor(own) { w -> edit { it.copy(shd = w) } }
                            else Section("SHD ${profile.shd.level}") {
                                Watch.maxBonus.keys.forEach { s -> StatRow(s.label, "+" + Watch.bonus(s, profile.shd.points[s] ?: 0).fmt() + "%", s.group.color()) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Summary(b: Build, s: BuildStats, edit: ((Build) -> Build) -> Unit) {
    Section("Visão geral") { CoreStrip(s) }
    b.weapons.filter { it.key != WeaponSlot.SIGNATURE && it.value.damage > 0 }.forEach { (slot, w) ->
        val x = Calc.weapon(w, s)
        Section("${slot.label}: ${w.name}") {
            if (x.dps > 0) StatRow("DPS estimado", Math.round(x.dps).toDouble().fmt(), Orange)
            StatRow("Tiro no corpo", Math.round(x.bodyShot).toDouble().fmt())
            StatRow("Tiro crítico", Math.round(x.critShot).toDouble().fmt())
            StatRow("Headshot crítico", Math.round(x.headCritShot).toDouble().fmt())
            StatRow("Chance crítica (máx. 60%)", x.critChance.fmt() + "%")
            StatRow("Dano crítico (base 25%)", x.critDamage.fmt() + "%")
        }
    }
    if (s.sets.isNotEmpty()) Section("Conjuntos") {
        s.sets.forEach { c ->
            Text("${c.pieces}× ${c.set}", fontWeight = FontWeight.SemiBold)
            c.bonuses.forEach { x -> StatRow("${x.pieces} pç · ${x.line.stat.label}", if (x.pieces <= c.pieces) x.line.fmt() else "inativo", if (x.pieces <= c.pieces) x.line.stat.group.color() else Muted) }
            Catalog.setByName[c.set]?.talent?.takeIf { it.isNotBlank() && c.pieces >= 4 }?.let { StatRow("4 pç · talento", it) }
        }
    }
    Section("Totais (equipamento + mods + conjuntos + SHD)") {
        StatGroup.entries.forEach { g ->
            val l = s.totals.filter { it.key.group == g && it.value > 0 && it.key != Stat.ARMOR }.toSortedMap()
            if (l.isNotEmpty()) { Text(g.label, color = g.color(), fontWeight = FontWeight.SemiBold); l.forEach { (k, v) -> StatRow(k.label, StatLine(k, v).fmt()) } }
        }
        if (s.totals.isEmpty()) Text("Adicione equipamento para ver os totais.", color = Muted)
    }
    Section("Bônus extras") {
        Text("Para bônus da especialização, talentos ou outros que devam entrar na conta.", color = Muted, style = MaterialTheme.typography.bodySmall)
        Mods(b.extras, Stat.entries, { 0.0 }, 20, { l -> edit { it.copy(extras = l) } }, addLabel = "Adicionar bônus")
    }
    Section("Dados da build") {
        TextInput("Nome", b.name) { v -> if (v.isNotBlank()) edit { it.copy(name = v) } }
        Picker("Função", b.role.label, Role.entries, { it.label }) { r -> edit { it.copy(role = r) } }
        TextInput("Anotações", b.notes, lines = 3) { v -> edit { it.copy(notes = v) } }
    }
    Text("Os valores são estimativas a partir do que você digitou. Talentos não entram no cálculo.", color = Muted, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun EmptySlot(label: String, onClick: () -> Unit) = OutlinedButton(onClick, Modifier.fillMaxWidth().height(64.dp), shape = RoundedCornerShape(12.dp)) {
    Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text(label)
}

@Composable
private fun WeaponsTab(b: Build, s: BuildStats, edit: ((Build) -> Build) -> Unit, onEdit: (String) -> Unit) {
    Picker("Especialização", b.specialization, Catalog.specializations, { it.name }) { sp ->
        edit { old ->
            // Cada especialização tem uma única arma especial; só troca se for outra.
            val cur = old.weapons[WeaponSlot.SIGNATURE]
            old.copy(specialization = sp.name, weapons = if (cur?.name == sp.weapon) old.weapons else old.weapons + (WeaponSlot.SIGNATURE to WeaponEntry(sp.weapon, WeaponClass.SIGNATURE)))
        }
    }
    WeaponSlot.entries.forEach { slot ->
        Text(slot.label, color = Muted, style = MaterialTheme.typography.labelLarge)
        val w = b.weapons[slot]
        if (w == null) EmptySlot("Escolher ${slot.label.lowercase()}") { onEdit("weapon/$slot") }
        else {
            val dps = Calc.weapon(w, s).dps
            ItemRow(w.name, listOfNotNull(w.cls.label, w.talent.ifBlank { null }, if (w.damage > 0) "Dano ${w.damage.fmt()}" else null, if (dps > 0) "DPS ~${Math.round(dps).toDouble().fmt()}" else null).joinToString(" · "),
                { ItemImage(w.name, Art.of(w.cls), w.rarity.color(), Modifier.size(104.dp, 58.dp)) }, w.rarity.color(),
                { edit { it.copy(weapons = it.weapons - slot) } }) { onEdit("weapon/$slot") }
        }
    }
}

@Composable
private fun GearTab(b: Build, edit: ((Build) -> Build) -> Unit, onEdit: (String) -> Unit) = GearSlot.entries.forEach { slot ->
    val g = b.gear[slot]
    if (g == null) EmptySlot(slot.label) { onEdit("gear/$slot") }
    else ItemRow(g.name, listOfNotNull(slot.label, g.set.takeIf { it.isNotBlank() && it != g.name }, if (g.armor > 0) "Armadura ${g.armor.fmt()}" else null,
        g.cores.joinToString { it.stat.label }.ifBlank { null }, g.talent.ifBlank { null }).joinToString(" · "),
        { ItemImage(gearImageKey(g, slot), Art.of(slot), g.rarity.color(), Modifier.size(76.dp, 64.dp)) }, g.rarity.color(),
        { edit { it.copy(gear = it.gear - slot) } }) { onEdit("gear/$slot") }
}

@Composable
private fun SkillsTab(b: Build, s: BuildStats, edit: ((Build) -> Build) -> Unit, onEdit: (String) -> Unit) {
    Section("Nível de habilidade ${s.skillTier}/${Calc.MAX_TIER}") {
        listOf(Stat.SKILL_DAMAGE, Stat.SKILL_HASTE, Stat.REPAIR_SKILLS, Stat.SKILL_DURATION, Stat.STATUS_EFFECTS).forEach { StatRow(it.label, "+" + s[it].fmt() + "%", Yellow) }
    }
    (1..2).forEach { i ->
        val k = b.skills[i]
        if (k == null) EmptySlot("Skill $i") { onEdit("skill/$i") }
        else ItemRow("${k.variant} ${k.platform}", listOfNotNull("Skill $i", if (k.damage > 0) "Dano/cura ${k.damage.fmt()}" else null, if (k.cooldown > 0) "Recarga ${k.cooldown.fmt()} s" else null).joinToString(" · "),
            { ItemImage(Catalog.skillKey(k.platform, k.variant), Art.skill(), Yellow, Modifier.size(76.dp, 58.dp)) }, Yellow, { edit { it.copy(skills = it.skills - i) } }) { onEdit("skill/$i") }
    }
}

fun shareText(b: Build, p: Profile, s: BuildStats) = buildString {
    appendLine("${b.name} — ${b.role.label} (The Division 2)")
    appendLine("SHD ${(b.shd ?: p.shd).level}" + if (b.specialization.isBlank()) "" else " · ${b.specialization}")
    b.weapons.toSortedMap().forEach { (k, w) -> appendLine("${k.label}: ${w.name}" + (if (w.talent.isBlank()) "" else " [${w.talent}]") + if (w.damage > 0) " · dano ${w.damage.fmt()}" else "") }
    b.gear.toSortedMap().forEach { (k, g) ->
        appendLine("${k.label}: ${g.name}" + (if (g.talent.isBlank()) "" else " [${g.talent}]") + (g.cores + g.attributes + g.mods.map { it.line }).joinToString("") { " · ${it.stat.label} ${it.fmt()}" })
    }
    b.skills.toSortedMap().forEach { (i, k) -> appendLine("Skill $i: ${k.variant} ${k.platform}") }
    append("Totais: dano de arma +${s[Stat.WEAPON_DAMAGE].fmt()}% · armadura ${Math.round(s.armor).toDouble().fmt()} · nível de habilidade ${s.skillTier}")
}
