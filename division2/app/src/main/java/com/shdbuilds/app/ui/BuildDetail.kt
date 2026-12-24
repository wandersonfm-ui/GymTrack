package com.shdbuilds.app.ui

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shdbuilds.app.data.*

private fun Stat.coreName() = when (this) { Stat.WEAPON_DAMAGE -> "Núcleo vermelho"; Stat.ARMOR -> "Núcleo azul"; Stat.SKILL_TIER -> "Núcleo amarelo"; else -> label }

/** Ações de quem é dono da build; null nas builds prontas, que são só leitura. */
class BuildEdit(val open: (String) -> Unit, val change: ((Build) -> Build) -> Unit)

@Composable
fun BuildScreen(b: Build, shd: ShdWatch, featured: Featured?, edit: BuildEdit?, onBack: () -> Unit, onUse: () -> Unit = {}) {
    val ctx = LocalContext.current
    val uri = LocalUriHandler.current
    val stats = remember(b, shd) { Calc.stats(b, shd) }
    Page(b.name, onBack = onBack, backLabel = if (featured != null) "Builds" else "Minhas builds", actions = {
        IconButton({ ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText(b, shd)), "Compartilhar build")) }) {
            Icon(Icons.Default.Share, "Compartilhar", tint = Orange)
        }
    }) {
        item(key = "cabecalho") { Header(b, featured) }
        if (featured != null) item(key = "usar") {
            Column(Modifier.fillMaxWidth().card(Orange.copy(alpha = .5f)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${featured.source} · ${featured.author}", fontWeight = FontWeight.Bold)
                Text("${featured.dateKind.replaceFirstChar(Char::uppercase)} ${featured.dateBr}" + if (featured.partial) " · a fonte não informa a build inteira" else "", color = Muted, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onUse, Modifier.weight(1f)) { Text("Usar esta build") }
                    OutlinedButton({ uri.openUri(featured.url) }) { Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Fonte") }
                }
            }
        }
        item(key = "resumo") { Glance(b, stats) }
        if (b.notes.isNotBlank()) item(key = "dicas") { Section(if (featured != null) "Dicas" else "Anotações") { b.notes.lines().forEach { Text(it, style = MaterialTheme.typography.bodyMedium) } } }
        item(key = "titulo-equip") { RuledTitle("Equipamento completo") }
        WeaponSlot.entries.forEach { s ->
            val w = b.weapons[s]
            if (w != null) item(key = "w$s") { WeaponCard(s, w, edit) }
            else if (edit != null) item(key = "w$s") { EmptySlot("Escolher ${s.label.lowercase()}") { edit.open("weapon/$s") } }
        }
        GearSlot.entries.forEach { s ->
            val g = b.gear[s]
            if (g != null) item(key = "g$s") { GearCard(s, g, stats, edit) }
            else item(key = "g$s") { if (edit != null) EmptySlot("Escolher ${s.label.lowercase()}") { edit.open("gear/$s") } else Missing(s.label) }
        }
        (1..2).forEach { i ->
            val k = b.skills[i]
            if (k != null) item(key = "s$i") { SkillCard(i, k, edit) }
            else if (edit != null) item(key = "s$i") { EmptySlot("Escolher skill $i") { edit.open("skill/$i") } }
        }
        item(key = "totais") { Totals(stats) }
        if (edit != null) {
            item(key = "dados") { BuildData(b, edit) }
            item(key = "shd") { ShdSection(b, shd, edit) }
        } else if (b.weapons.size < 2 || b.skills.isEmpty() || b.specialization.isBlank()) item(key = "faltas") {
            val gaps = listOfNotNull("armas".takeIf { b.weapons.keys.none { it != WeaponSlot.SIGNATURE } }, "skills".takeIf { b.skills.isEmpty() }, "especialização".takeIf { b.specialization.isBlank() })
            if (gaps.isNotEmpty()) Text("Não informado pela fonte: ${gaps.joinToString()}.", color = Muted)
        }
    }
}

@Composable
private fun Header(b: Build, f: Featured?) = Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).card().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
    BuildArt(b, Modifier.size(132.dp, 104.dp))
    Box(Modifier.width(4.dp).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(Orange))
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (b.prototype) Tag("PROTÓTIPO", Purple)
        Text(b.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        Text(listOfNotNull(f?.let { if (it.mode == "PVP") "PvP" else "PvE" }, b.role.label).joinToString(" • "), color = b.role.color(), style = MaterialTheme.typography.labelLarge)
        Text(f?.activities?.joinToString(" • ") ?: b.sourceName.let { if (it.isBlank()) "" else "Baseada em $it" }, color = Muted, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun Glance(b: Build, s: BuildStats) = Column(Modifier.fillMaxWidth().card().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    RuledTitle("Visão geral da build")
    Caps("Armas")
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(WeaponSlot.PRIMARY, WeaponSlot.SECONDARY, WeaponSlot.SIDEARM).forEach { slot ->
            val w = b.weapons[slot]; val c = w?.rarity?.color() ?: Line
            Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(14.dp)).background(c.copy(alpha = .13f)).border(1.dp, c.copy(alpha = .5f), RoundedCornerShape(14.dp)).padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Caps(slot.label)
                if (w != null) ItemImage(w.name, Art.of(w.cls), c, Modifier.fillMaxWidth().height(44.dp), frame = false)
                Text(w?.name ?: "Livre", color = if (w == null) Muted else c, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    if (b.gear.isNotEmpty()) Caps("Conjuntos e marcas")
    // Peças comuns da mesma marca juntas; nomeadas e exóticas em linha própria.
    b.gear.entries.sortedBy { it.key }.groupBy { (_, g) -> if (g.rarity == Rarity.EXOTIC || g.rarity == Rarity.NAMED) "${g.set.ifBlank { g.rarity.label }} / ${g.name}" else g.set.ifBlank { g.name } }
        .entries.sortedByDescending { it.value.size }.forEach { (label, pieces) ->
            val c = pieces.first().value.rarity.color()
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.copy(alpha = .13f)).border(1.dp, c.copy(alpha = .45f), RoundedCornerShape(12.dp)).padding(10.dp, 9.dp), verticalAlignment = Alignment.CenterVertically) {
                pieces.forEach { ArtIcon(Art.of(it.key), c, Modifier.size(22.dp)) }
                Text(label, Modifier.weight(1f).padding(horizontal = 10.dp), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Tag("${pieces.size} PÇ", c)
            }
        }
    if (s.cores.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Stat.core.forEach { c -> s.cores[c]?.let { n -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { StatDot(c); Text("$n×", fontWeight = FontWeight.Bold) } } }
        Text("núcleos", color = Muted)
    }
    b.weapons[WeaponSlot.SIGNATURE]?.let { w ->
        Caps("Especialização")
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Panel2).padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ItemImage(w.name, Art.of(w.cls), Orange, Modifier.size(84.dp, 48.dp))
            Column { Text(b.specialization.ifBlank { "Arma especial" }, fontWeight = FontWeight.Bold); Text(w.name, color = Muted, style = MaterialTheme.typography.bodySmall) }
        }
    }
    if (b.skills.isNotEmpty()) {
        Caps("Skills")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            b.skills.toSortedMap().values.forEach { k ->
                val n = Catalog.skillKey(k.platform, k.variant)
                Row(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Panel2).padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ItemImage(n, Art.skill(), Yellow, Modifier.size(40.dp)); Text(n, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/** Cartão que abre e fecha para mostrar os detalhes do item. */
@Composable
private fun Expandable(id: String, slot: String, name: String, sub: String, color: Color, proto: Boolean, image: @Composable () -> Unit, edit: (() -> Unit)?, remove: (() -> Unit)?, details: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable(id) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().card(color.copy(alpha = .4f))) {
        Row(Modifier.fillMaxWidth().clickable(onClickLabel = if (open) "Fechar detalhes" else "Abrir detalhes") { open = !open }.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            image()
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Caps(slot); if (proto) Tag("PROTÓTIPO", Purple) }
                Text(name, color = color, fontWeight = FontWeight.Bold)
                if (sub.isNotBlank()) Text(sub, color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            Icon(if (open) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null, tint = Orange)
        }
        AnimatedVisibility(open) {
            Column(Modifier.fillMaxWidth().padding(16.dp, 4.dp, 16.dp, 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RuledTitle("Detalhes do item")
                details()
                if (edit != null) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(edit, Modifier.weight(1f)) { Text("Editar") }
                    OutlinedButton(remove!!) { Text("Remover", color = Red) }
                }
            }
        }
    }
}

@Composable
private fun Talent(name: String, text: String, color: Color) {
    if (name.isBlank()) return
    Caps("Talento"); Text(name, color = color, fontWeight = FontWeight.Bold)
    if (text.isNotBlank()) Text(text, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun StatList(title: String, lines: List<Stat>) {
    if (lines.isEmpty()) return
    Caps(title); lines.forEach { StatName(it) }
}

@Composable
private fun Notes(text: String) { if (text.isNotBlank()) { Caps("Observação"); Text(text, color = Muted, style = MaterialTheme.typography.bodyMedium) } }

@Composable
private fun WeaponCard(s: WeaponSlot, w: WeaponEntry, edit: BuildEdit?) = Expandable("w$s", s.label, w.name,
    listOf(w.cls.label.takeIf { s != WeaponSlot.SIGNATURE }.orEmpty(), w.talent).filter { it.isNotBlank() }.joinToString(" · "), w.rarity.color(), w.prototype,
    { ItemImage(w.name, Art.of(w.cls), w.rarity.color(), Modifier.size(104.dp, 62.dp)) },
    edit?.let { e -> { e.open("weapon/$s") } }, edit?.let { e -> { e.change { it.copy(weapons = it.weapons - s) } } }) {
    StatRow("Raridade", w.rarity.label, w.rarity.color())
    StatList("Atributos", w.attributes.map { it.stat })
    if (w.mods.isNotEmpty()) { Caps("Mods"); w.mods.forEach { StatName(it.line.stat, if (it.name.isBlank()) "" else " · ${it.name.substringBefore(" (")}") } }
    Talent(w.talent, Catalog.talentText(w), w.rarity.color())
    Notes(w.notes)
}

@Composable
private fun GearCard(s: GearSlot, g: GearEntry, stats: BuildStats, edit: BuildEdit?) = Expandable("g$s", s.label, g.name,
    listOfNotNull(g.set.takeIf { it.isNotBlank() && it != g.name } ?: g.rarity.label, g.cores.firstOrNull()?.stat?.coreName(), g.talent.ifBlank { null }).joinToString(" · "), g.rarity.color(), g.prototype,
    { ItemImage(gearImageKey(g.name, s), Art.of(s), g.rarity.color(), Modifier.size(78.dp, 72.dp)) },
    edit?.let { e -> { e.open("gear/$s") } }, edit?.let { e -> { e.change { it.copy(gear = it.gear - s) } } }) {
    StatRow("Raridade", g.rarity.label, g.rarity.color())
    StatList("Atributo principal", g.cores.map { it.stat })
    StatList("Atributos", g.attributes.map { it.stat })
    StatList("Mod", g.mods.map { it.line.stat })
    if (g.set.isNotBlank()) { val n = stats.sets.find { it.set == g.set }?.pieces ?: 0; Caps("${g.set} · $n peças"); SetBonuses(g.set, n) }
    Talent(g.talent, Catalog.talentText(g, s), g.rarity.color())
    val set = Catalog.setByName[g.set]
    if (set != null && set.gearSet && (stats.sets.find { it.set == g.set }?.pieces ?: 0) >= 4 && set.talent.isNotBlank()) {
        Caps("Talento de 4 peças"); Text(set.talent, color = Mint, fontWeight = FontWeight.Bold)
        if (set.talentText.isNotBlank()) Text(set.talentText, style = MaterialTheme.typography.bodyMedium)
    }
    Notes(g.notes)
}

@Composable
private fun SkillCard(i: Int, k: SkillEntry, edit: BuildEdit?) = Expandable("s$i", "Skill $i", Catalog.skillKey(k.platform, k.variant), "", Yellow, false,
    { ItemImage(Catalog.skillKey(k.platform, k.variant), Art.skill(), Yellow, Modifier.size(64.dp)) },
    edit?.let { e -> { e.open("skill/$i") } }, edit?.let { e -> { e.change { it.copy(skills = it.skills - i) } } }) {
    StatRow("Plataforma", k.platform.ifBlank { "—" })
    StatList("Mods", k.mods.map { it.line.stat })
    Notes(k.notes)
}

@Composable
private fun EmptySlot(label: String, onClick: () -> Unit) = Row(Modifier.fillMaxWidth().card(fill = Color.Transparent).clickable(onClick = onClick).padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
    Icon(Icons.Default.Add, null, tint = Orange); Spacer(Modifier.width(12.dp)); Text(label, color = Orange)
}

@Composable
private fun Missing(slot: String) = Row(Modifier.fillMaxWidth().card(fill = Color.Transparent).padding(18.dp)) {
    Text(slot, Modifier.weight(1f), fontWeight = FontWeight.Bold); Text("não informado pela fonte", color = Muted, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun Totals(s: BuildStats) {
    if (s.totals.isEmpty()) return
    var open by rememberSaveable { mutableStateOf(false) }
    Section("Totais estimados", { TextButton({ open = !open }) { Text(if (open) "Ocultar" else "Mostrar") } }) {
        Text("Com todos os atributos na rolagem máxima. Inclui equipamento, mods, conjuntos e SHD; talentos e armas ficam de fora.", color = Muted, style = MaterialTheme.typography.bodySmall)
        if (open) StatGroup.entries.forEach { g ->
            val l = s.totals.filter { it.key.group == g }.toSortedMap()
            if (l.isNotEmpty()) { Text(g.label, color = g.color(), fontWeight = FontWeight.SemiBold); l.forEach { (k, v) -> StatRow(k.label, "+" + v.fmt() + k.unit) } }
        }
    }
}

@Composable
private fun BuildData(b: Build, e: BuildEdit) = Section("Dados da build") {
    TextInput("Nome", b.name) { v -> if (v.isNotBlank()) e.change { it.copy(name = v) } }
    Picker("Função", b.role.label, Role.entries, { it.label }) { r -> e.change { it.copy(role = r) } }
    Picker("Especialização", b.specialization, Catalog.specializations, { it.name }) { sp ->
        e.change { old ->
            // Cada especialização tem uma única arma especial; só troca se for outra.
            val cur = old.weapons[WeaponSlot.SIGNATURE]
            old.copy(specialization = sp.name, weapons = if (cur?.name == sp.weapon) old.weapons else old.weapons + (WeaponSlot.SIGNATURE to WeaponEntry(sp.weapon, WeaponClass.SIGNATURE)))
        }
    }
    TextInput("Anotações", b.notes, lines = 3) { v -> e.change { it.copy(notes = v) } }
}

@Composable
private fun ShdSection(b: Build, profile: ShdWatch, e: BuildEdit) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Section("Relógio SHD") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Usar o SHD do perfil (nível ${profile.level})", fontWeight = FontWeight.Bold)
                Text("Desligue para dar a esta build um nível próprio.", color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            Switch(b.shd == null, { on -> e.change { it.copy(shd = if (on) null else profile) } })
        }
    }
    b.shd?.let { own -> WatchEditor(own) { w -> e.change { it.copy(shd = w) } } }
}

fun shareText(b: Build, shd: ShdWatch) = buildString {
    fun stats(l: List<StatLine>) = l.joinToString { it.stat.label }
    fun line(vararg s: String) = appendLine(s.filter { it.isNotBlank() }.joinToString(" · "))
    line("${b.name} — ${b.role.label} (The Division 2)")
    line("SHD ${(b.shd ?: shd).level}", b.specialization)
    b.weapons.toSortedMap().forEach { (k, w) -> line("${k.label}: ${w.name}", w.talent, w.mods.takeIf { it.isNotEmpty() }?.let { m -> "mods: " + stats(m.map { it.line }) }.orEmpty()) }
    b.gear.toSortedMap().forEach { (k, g) ->
        line("${k.label}: ${g.name}", g.set, stats(g.cores), stats(g.attributes), g.mods.takeIf { it.isNotEmpty() }?.let { m -> "mod: " + stats(m.map { it.line }) }.orEmpty(), g.talent)
    }
    b.skills.toSortedMap().forEach { (i, k) -> line("Skill $i: ${Catalog.skillKey(k.platform, k.variant)}") }
    if (b.notes.isNotBlank()) line(b.notes)
    if (b.sourceUrl.isNotBlank()) line("Fonte: ${b.sourceUrl}")
}.trim()
