package com.shdbuilds.app.ui

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shdbuilds.app.data.*

enum class DbKind(val label: String) { WEAPON("Armas"), GEAR("Equipamento"), SET("Marcas e conjuntos"), SKILL("Skills"), TALENT("Talentos") }

/** Item do banco de dados, já pronto para lista e busca. */
class DbItem(val kind: DbKind, val key: String, val name: String, val sub: String, val color: Color, val art: Path, val imageKey: String, val group: String, val rarity: Rarity? = null) {
    val id get() = "$kind/$key"
    val route get() = "item/$kind/${Uri.encode(key)}"
    fun matches(q: String) = q.trim().let { name.contains(it, true) || sub.contains(it, true) }

    companion object {
        private var cache: List<DbItem>? = null
        fun all(): List<DbItem> = cache ?: build().also { cache = it }
        private fun line(vararg s: String) = s.filter { it.isNotBlank() }.joinToString(" · ")
        private fun build() = Catalog.weapons.map { DbItem(DbKind.WEAPON, it.name, it.name, line(it.cls.label, it.rarity.label, it.talent), it.rarity.color(), Art.of(it.cls), it.name, it.cls.label, it.rarity) } +
            Catalog.exoticGear.map { DbItem(DbKind.GEAR, "${it.name}#${it.slot}", it.name, line(it.slot.label, "Exótico", it.talent), Rarity.EXOTIC.color(), Art.of(it.slot), "${it.name}#${it.slot}", it.slot.label, Rarity.EXOTIC) } +
            Catalog.gear.map { DbItem(DbKind.GEAR, "${it.name}#${it.slot}", it.name, line(it.slot.label, it.set.ifBlank { "Sem marca" }, it.talent), it.rarity.color(), Art.of(it.slot), "${it.name}#${it.slot}", it.slot.label, it.rarity) } +
            (Catalog.gearSets + Catalog.brands).map { s -> DbItem(DbKind.SET, s.name, s.name, s.bonuses.joinToString(" · ") { "${it.pieces}: ${it.stat.label}" }, if (s.gearSet) Mint else Rarity.HIGH_END.color(), Art.of(GearSlot.CHEST), s.name, if (s.gearSet) "Conjuntos" else "Marcas") } +
            Catalog.skills.map { s -> Catalog.skillKey(s.platform, s.name).let { DbItem(DbKind.SKILL, it, it, s.platform, Yellow, Art.skill(), it, s.platform) } } +
            Catalog.talents.map { t -> DbItem(DbKind.TALENT, "${t.name}#${t.kind}", t.name, t.text.replace('\n', ' '), Orange, Art.skill(), "", when (t.kind) { "WEAPON" -> "Arma"; "CHEST" -> "Colete"; else -> "Mochila" }) }
    }
}

@Composable
fun DbRow(d: DbItem, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().card(d.color.copy(alpha = .35f)).clickable(onClick = onClick).padding(10.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
) {
    if (d.kind != DbKind.TALENT) ItemImage(d.imageKey, d.art, d.color, Modifier.size(if (d.kind == DbKind.WEAPON) 104.dp else 64.dp, 60.dp))
    Column(Modifier.weight(1f).padding(start = if (d.kind == DbKind.TALENT) 8.dp else 0.dp)) {
        Text(d.name, color = d.color, fontWeight = FontWeight.Bold)
        Text(d.sub, color = Muted, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
    Icon(Icons.Default.ChevronRight, null, tint = Muted)
}

@Composable
fun DatabaseScreen(go: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf(DbKind.WEAPON) }
    var group by rememberSaveable { mutableStateOf<String?>(null) }
    var rarity by rememberSaveable { mutableStateOf<Rarity?>(null) }
    val ofKind = remember(kind) { DbItem.all().filter { it.kind == kind } }
    val shown = remember(ofKind, query, group, rarity) { ofKind.filter { (group == null || it.group == group) && (rarity == null || it.rarity == rarity) && (query.isBlank() || it.matches(query)) } }
    val list = rememberLazyListState()
    LaunchedEffect(kind, group, rarity) { if (list.firstVisibleItemIndex > 3) list.scrollToItem(0) }
    Page("Banco de dados", "${DbItem.all().size} itens", state = list) {
        item(key = "busca") { SearchBar("Buscar por nome, marca ou talento…", query) { query = it } }
        item(key = "filtros") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipRow { DbKind.entries.forEach { k -> Chip(k.label, kind == k) { kind = k; group = null; rarity = null } } }
                ChipRow { ofKind.map { it.group }.distinct().forEach { g -> Chip(g, group == g, Mint) { group = if (group == g) null else g } } }
                val rs = ofKind.mapNotNull { it.rarity }.distinct().sorted()
                if (rs.size > 1) ChipRow { rs.forEach { r -> Chip(r.label, rarity == r, r.color()) { rarity = if (rarity == r) null else r } } }
            }
        }
        item(key = "total") { Caps("${kind.label} – ${shown.size}") }
        items(shown, key = { it.id }) { DbRow(it) { go(it.route) } }
        if (shown.isEmpty()) item { Empty("Nada encontrado.") }
    }
}

@Composable
private fun TalentBlock(title: String, name: String, text: String, color: Color) {
    if (name.isBlank() && text.isBlank()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Caps(title); if (name.isNotBlank()) Text(name, color = color, fontWeight = FontWeight.Bold)
        Text(text.ifBlank { "Descrição não informada pela fonte." }, color = if (text.isBlank()) Muted else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun SetBonuses(name: String, have: Int = 0) = Catalog.setByName[name]?.let { s ->
    s.bonuses.sortedBy { it.pieces }.forEach { b ->
        val on = have >= b.pieces || have == 0
        StatRow("${b.pieces} pç · ${b.stat.label}", b.fmt(), if (on) b.stat.group.color() else Muted)
    }
}

@Composable
fun ItemScreen(kind: DbKind, key: String, onBack: () -> Unit, go: (String) -> Unit) {
    val d = remember(kind, key) { DbItem.all().find { it.kind == kind && it.key == key } } ?: return
    Page(d.name, onBack = onBack, backLabel = kind.label) {
        if (kind != DbKind.TALENT) item { ItemImage(d.imageKey, d.art, d.color, Modifier.fillMaxWidth().height(200.dp)) }
        item {
            Section("Detalhes do item") {
                when (kind) {
                    DbKind.WEAPON -> Catalog.weapons.first { it.name == key }.let { w ->
                        StatRow("Classe", w.cls.label); StatRow("Raridade", w.rarity.label, w.rarity.color())
                        if (w.rpm > 0) StatRow("Tiros por minuto", w.rpm.fmt())
                        if (w.magazine > 0) StatRow("Carregador", w.magazine.fmt())
                        if (w.reload > 0) StatRow("Recarga", w.reload.fmt() + " s")
                        if (w.cls != WeaponClass.SIGNATURE) {
                            Caps("Atributos fixos"); StatName(w.cls.stat); w.cls.second?.let { StatName(it) }
                            if (w.rarity == Rarity.HIGH_END) Text("O talento varia: escolha o que saiu na sua.", color = Muted, style = MaterialTheme.typography.bodySmall)
                            else TalentBlock("Talento", w.talent, w.talentText.ifBlank { Catalog.talentText(WeaponEntry(w.name, w.cls, talent = w.talent)) }, d.color)
                        } else Text("Arma especial da especialização ${Catalog.specializations.first { it.weapon == w.name }.name}.", color = Muted)
                    }
                    DbKind.GEAR -> {
                        val slot = GearSlot.valueOf(key.substringAfterLast('#'))
                        val exo = Catalog.exoticGear.find { it.name == d.name && it.slot == slot }
                        StatRow("Espaço", slot.label); StatRow("Raridade", d.rarity!!.label, d.color)
                        if (exo != null) TalentBlock("Talento", exo.talent, exo.talentText, d.color)
                        else Catalog.gear.first { it.name == d.name && it.slot == slot }.let { g ->
                            StatRow("Marca ou conjunto", g.set.ifBlank { "Sem marca" })
                            if (g.attribute.isNotBlank()) TalentBlock("Atributo próprio", "", g.attribute, d.color)
                            val tal = g.talent.ifBlank { Catalog.setByName[g.set]?.talentFor(slot).orEmpty() }
                            TalentBlock("Talento", tal, if (tal.isBlank()) "" else Catalog.talentText(GearEntry(g.name, g.set, talent = tal), slot), d.color)
                            if (g.set.isNotBlank()) { Caps("Bônus de ${g.set}"); SetBonuses(g.set); TextButton({ go("item/SET/${Uri.encode(g.set)}") }) { Text("Ver ${g.set}") } }
                        }
                    }
                    DbKind.SET -> Catalog.setByName.getValue(key).let { s ->
                        SetBonuses(key)
                        TalentBlock("Talento de 4 peças", s.talent, s.talentText, d.color)
                        TalentBlock("Talento da mochila", s.backpackTalent, s.backpackText, d.color)
                        TalentBlock("Talento do colete", s.chestTalent, s.chestText, d.color)
                    }
                    DbKind.SKILL -> StatRow("Plataforma", d.sub)
                    DbKind.TALENT -> TalentBlock("Talento de ${d.group.lowercase()}", d.name, Catalog.talents.first { "${it.name}#${it.kind}" == key }.text, d.color)
                }
            }
        }
        if (kind == DbKind.SET) {
            item { Heading("Peças") }
            items(DbItem.all().filter { i -> i.kind == DbKind.GEAR && Catalog.gear.any { it.set == key && "${it.name}#${it.slot}" == i.key } }, key = { it.id }) { DbRow(it) { go(it.route) } }
        }
        val uses = Catalog.featured.filter { f ->
            when (kind) {
                DbKind.WEAPON -> f.build.weapons.values.any { it.name == key }
                DbKind.GEAR -> f.build.gear.any { (s, g) -> "${g.name}#$s" == key }
                DbKind.SET -> f.build.gear.values.any { it.set == key }
                DbKind.SKILL -> f.build.skills.values.any { Catalog.skillKey(it.platform, it.variant) == key }
                DbKind.TALENT -> false
            }
        }
        if (uses.isNotEmpty()) {
            item { Heading("Builds prontas que usam") }
            items(uses, key = { "f" + it.build.id }) { f -> FeaturedRow(f) { go("featured/${f.build.id}") } }
        }
    }
}
