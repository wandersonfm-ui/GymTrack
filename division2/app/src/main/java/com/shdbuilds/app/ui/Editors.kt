package com.shdbuilds.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import com.shdbuilds.app.data.*
import kotlinx.coroutines.launch

/** Peças do mesmo conjunto têm visual diferente por espaço, então a foto é por conjunto + espaço. */
fun gearImageKey(g: GearEntry, slot: GearSlot) = "${g.name}#$slot"

@Composable
private fun ImageEditor(vm: AppViewModel, key: String, art: Path, tint: Color) {
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) scope.launch { error = !vm.setImage(key, uri) } }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        ItemImage(key, art, tint, Modifier.fillMaxWidth().height(170.dp))
        Row {
            TextButton({ pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("Trocar imagem") }
            if (LocalImages.current(key) != null) TextButton({ vm.clearImage(key) }) { Text("Remover imagem") }
        }
        if (error) Text("Não foi possível abrir essa imagem.", color = Red)
    }
}

private class Choice(val name: String, val sub: String, val color: Color, val art: Path, val imageKey: String, val group: String, val pick: () -> Unit)

@Composable
private fun ChooserScreen(title: String, choices: List<Choice>, onCustom: ((String) -> Unit)?, onBack: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var group by remember { mutableStateOf<String?>(null) }
    val groups = choices.map { it.group }.distinct()
    val shown = choices.filter { (group == null || it.group == group) && (it.name.contains(query, true) || it.sub.contains(query, true)) }
    Screen(title, onBack) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                TextInput(if (onCustom == null) "Buscar" else "Buscar ou digitar outro nome", query) { query = it }
                if (groups.size > 1) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    groups.forEach { g -> FilterChip(group == g, { group = if (group == g) null else g }, { Text(g) }) }
                }
            }
            if (onCustom != null && query.isNotBlank() && choices.none { it.name.equals(query.trim(), true) }) item { AddButton("Usar \"${query.trim()}\"") { onCustom(query.trim()) } }
            items(shown) { c -> ItemRow(c.name, c.sub, { ItemImage(c.imageKey, c.art, c.color, Modifier.size(92.dp, 52.dp)) }, c.color, onClick = c.pick) }
        }
    }
}

@Composable
private fun EditorColumn(pad: PaddingValues, content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)

@Composable
fun WeaponScreen(vm: AppViewModel, b: Build, slot: WeaponSlot, onBack: () -> Unit) {
    val w = b.weapons[slot]
    var choosing by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf<String?>(null) }
    fun set(n: WeaponEntry) { vm.updateBuild(b.id) { it.copy(weapons = it.weapons + (slot to n)) } }
    fun new(name: String, c: WeaponClass, def: WeaponDef? = null) {
        set(WeaponEntry(name, c, def?.rarity ?: Rarity.HIGH_END, rpm = def?.rpm ?: 0.0, magazine = def?.magazine ?: 0.0, reload = def?.reload ?: 0.0, talent = def?.talent.orEmpty(),
            attributes = if (c == WeaponClass.SIGNATURE) emptyList() else listOfNotNull(StatLine(c.stat, 15.0), c.second?.let { StatLine(it) })))
        choosing = false; customName = null
    }
    customName?.let { n ->
        val classes = WeaponClass.entries.filter(slot::accepts)
        if (classes.size == 1) LaunchedEffect(n) { new(n, classes[0]) }
        else AlertDialog({ customName = null }, title = { Text("Classe de $n") }, text = { Column { classes.forEach { c -> TextButton({ new(n, c) }) { Text(c.label) } } } }, confirmButton = {})
    }
    if (w == null || choosing) {
        if (choosing) BackHandler { choosing = false }
        val choices = remember(slot) {
            Catalog.weapons.filter { slot.accepts(it.cls) }.map { d ->
                Choice(d.name, listOf(d.cls.label, d.rarity.label, d.talent).filter { it.isNotBlank() }.joinToString(" · "), d.rarity.color(), Art.of(d.cls), d.name, d.cls.label) { new(d.name, d.cls, d) }
            }
        }
        ChooserScreen(slot.label, choices, { customName = it }) { if (choosing) choosing = false else onBack() }
        return
    }
    Screen(w.name, onBack, { TextButton({ choosing = true }) { Text("Trocar") } }) { pad ->
        EditorColumn(pad) {
            ImageEditor(vm, w.name, Art.of(w.cls), w.rarity.color())
            Section(w.cls.label) {
                Picker("Raridade", w.rarity.label, Rarity.entries.filter { it != Rarity.GEAR_SET }, { it.label }) { set(w.copy(rarity = it)) }
                NumberField("Dano base da arma", w.damage, Modifier.fillMaxWidth()) { set(w.copy(damage = it)) }
                Catalog.weapons.find { it.name == w.name }?.damage?.takeIf { it > 0 && it != w.damage }?.let { ref -> TextButton({ set(w.copy(damage = ref)) }) { Text("Usar referência da wiki: ${ref.fmt()}") } }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField("RPM", w.rpm, Modifier.weight(1f)) { set(w.copy(rpm = it)) }
                    NumberField("Carregador", w.magazine, Modifier.weight(1f)) { set(w.copy(magazine = it)) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField("Recarga", w.reload, Modifier.weight(1f), "s") { set(w.copy(reload = it)) }
                    NumberField("Expertise", w.expertise.toDouble(), Modifier.weight(1f), max = 100.0) { set(w.copy(expertise = it.toInt())) }
                }
                Text("Digite o dano que aparece no jogo já com a expertise.", color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            Section("Atributos") { StatLines(w.attributes, Stat.entries, { if (it == w.cls.stat) 15.0 else 0.0 }, 4, "Adicionar atributo") { set(w.copy(attributes = it)) } }
            Section("Mods") {
                Mods(w.mods, Stat.entries, { 0.0 }, 5, { set(w.copy(mods = it)) }, listOf("Mira (Optics)", "Carregador (Magazine)", "Cano (Muzzle)", "Acoplamento (Underbarrel)"))
            }
            Section("Talento e anotações") {
                if (w.cls != WeaponClass.SIGNATURE) Picker("Talento", w.talent, Catalog.weaponTalents, { it }, free = { set(w.copy(talent = it)) }) { set(w.copy(talent = it)) }
                TextInput("Anotações", w.notes, lines = 2) { set(w.copy(notes = it)) }
            }
        }
    }
}

@Composable
fun GearScreen(vm: AppViewModel, store: Store, b: Build, slot: GearSlot, onBack: () -> Unit) {
    val g = b.gear[slot]
    var choosing by remember { mutableStateOf(false) }
    fun set(n: GearEntry) { vm.updateBuild(b.id) { it.copy(gear = it.gear + (slot to n)) } }
    fun new(name: String, set: String, r: Rarity, talent: String = "") {
        set(GearEntry(name, set, r, cores = listOf(StatLine(Stat.WEAPON_DAMAGE, 15.0)), talent = talent)); choosing = false
    }
    if (g == null || choosing) {
        if (choosing) BackHandler { choosing = false }
        fun img(n: String) = "$n#$slot"
        val choices = Catalog.exoticGear.filter { it.slot == slot }.map { Choice(it.name, "Exótico · ${it.talent}", Rarity.EXOTIC.color(), Art.of(slot), img(it.name), "Exóticos") { new(it.name, "", Rarity.EXOTIC, it.talent) } } +
            Catalog.gearSets.map { Choice(it.name, bonusText(it.name, store), Rarity.GEAR_SET.color(), Art.of(slot), img(it.name), "Conjuntos") { new(it.name, it.name, Rarity.GEAR_SET, it.talentFor(slot)) } } +
            Catalog.brands.map { Choice(it.name, bonusText(it.name, store), Rarity.HIGH_END.color(), Art.of(slot), img(it.name), "Marcas") { new(it.name, it.name, Rarity.HIGH_END) } }
        ChooserScreen(slot.label, choices, { new(it, "", Rarity.NAMED) }) { if (choosing) choosing = false else onBack() }
        return
    }
    Screen("${slot.label}: ${g.name}", onBack, { TextButton({ choosing = true }) { Text("Trocar") } }) { pad ->
        EditorColumn(pad) {
            ImageEditor(vm, gearImageKey(g, slot), Art.of(slot), g.rarity.color())
            Section("Peça") {
                TextInput("Nome da peça", g.name) { if (it.isNotBlank()) set(g.copy(name = it)) }
                Picker("Marca ou conjunto", g.set, (Catalog.brands + Catalog.gearSets).map { it.name }, { it }, free = { set(g.copy(set = it)) }) { set(g.copy(set = it)) }
                Picker("Raridade", g.rarity.label, Rarity.entries, { it.label }) { set(g.copy(rarity = it)) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField("Armadura base", g.armor, Modifier.weight(1.5f)) { set(g.copy(armor = it)) }
                    NumberField("Expertise", g.expertise.toDouble(), Modifier.weight(1f), max = 100.0) { set(g.copy(expertise = it.toInt())) }
                }
                Text("Digite a armadura que aparece no topo da peça, já com a expertise.", color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            Section("Atributo principal") { StatLines(g.cores, Stat.core, { it.coreMax }, 3, "Adicionar principal") { set(g.copy(cores = it)) } }
            Section("Atributos") { StatLines(g.attributes, Stat.gear + (Stat.entries - Stat.gear.toSet()), { it.gearMax }, 3, "Adicionar atributo") { set(g.copy(attributes = it)) } }
            Section("Mods") { Mods(g.mods, Stat.mod, { it.modMax }, 2, { set(g.copy(mods = it)) }) }
            Section("Talento e anotações") {
                Picker("Talento", g.talent, if (slot == GearSlot.CHEST) Catalog.chestTalents else if (slot == GearSlot.BACKPACK) Catalog.backpackTalents else emptyList(), { it }, free = { set(g.copy(talent = it)) }) { set(g.copy(talent = it)) }
                TextInput("Anotações", g.notes, lines = 2) { set(g.copy(notes = it)) }
            }
        }
    }
}

private fun bonusText(set: String, store: Store) = Calc.bonusesOf(set, store).joinToString(" · ") { "${it.pieces}: ${it.line.stat.label} ${it.line.fmt()}" }

@Composable
fun SkillScreen(vm: AppViewModel, b: Build, slot: Int, onBack: () -> Unit) {
    val k = b.skills[slot]
    var choosing by remember { mutableStateOf(false) }
    fun set(n: SkillEntry) { vm.updateBuild(b.id) { it.copy(skills = it.skills + (slot to n)) } }
    if (k == null || choosing) {
        if (choosing) BackHandler { choosing = false }
        val choices = Catalog.skills.map { d -> Catalog.skillKey(d.platform, d.name).let { n -> Choice(n, "", Yellow, Art.skill(), n, d.platform) { set(SkillEntry(d.platform, d.name)); choosing = false } } }
        ChooserScreen("Skill $slot", choices, { set(SkillEntry("", it)); choosing = false }) { if (choosing) choosing = false else onBack() }
        return
    }
    Screen("${k.variant} ${k.platform}", onBack, { TextButton({ choosing = true }) { Text("Trocar") } }) { pad ->
        EditorColumn(pad) {
            ImageEditor(vm, Catalog.skillKey(k.platform, k.variant), Art.skill(), Yellow)
            Section("Dados") {
                NumberField("Dano ou cura", k.damage, Modifier.fillMaxWidth()) { set(k.copy(damage = it)) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField("Recarga", k.cooldown, Modifier.weight(1f), "s") { set(k.copy(cooldown = it)) }
                    NumberField("Duração", k.duration, Modifier.weight(1f), "s") { set(k.copy(duration = it)) }
                }
                NumberField("Expertise", k.expertise.toDouble(), Modifier.fillMaxWidth(), max = 100.0) { set(k.copy(expertise = it.toInt())) }
            }
            Section("Mods da skill") {
                Text("Valem só para esta skill e não entram nos totais.", color = Muted, style = MaterialTheme.typography.bodySmall)
                Mods(k.mods, Stat.entries.filter { it.group == StatGroup.UTILITY } + Stat.HEALTH_PCT + Stat.AMMO, { 0.0 }, 3, { set(k.copy(mods = it)) })
            }
            Section("Anotações") { TextInput("Anotações", k.notes, lines = 2) { set(k.copy(notes = it)) } }
        }
    }
}
