package com.shdbuilds.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shdbuilds.app.data.*

fun Role.color() = when (this) {
    Role.DPS -> Red; Role.TANK -> Blue; Role.SKILL -> Yellow; Role.HEALER -> Mint; Role.HYBRID -> Orange; Role.PVP -> Purple
}

/** Conjunto com mais peças na build, para o emblema. */
fun Build.mainSet() = gear.values.filter { it.set.isNotBlank() }.groupingBy { it.set }.eachCount().maxByOrNull { it.value + if (Catalog.setByName[it.key]?.gearSet == true) 10 else 0 }?.key
fun Build.mainWeapon() = weapons[WeaponSlot.PRIMARY] ?: weapons[WeaponSlot.SECONDARY] ?: weapons[WeaponSlot.SIDEARM]
private fun Build.mainGear() = gear.entries.firstOrNull { it.value.rarity == Rarity.EXOTIC } ?: gear.entries.firstOrNull()

private fun Build.contents() = listOfNotNull(mainSet(), *(weapons.filterKeys { it != WeaponSlot.SIGNATURE }.values.map { it.name }.toTypedArray()),
    *gear.values.filter { it.rarity == Rarity.EXOTIC || it.rarity == Rarity.NAMED }.map { it.name }.toTypedArray())
private fun Build.finds(q: String) = q.isBlank() || q.trim().let { t -> name.contains(t, true) || weapons.values.any { it.name.contains(t, true) } || gear.values.any { it.name.contains(t, true) || it.set.contains(t, true) } }

/** Emblema do conjunto com a arma principal por cima. */
@Composable
fun BuildArt(b: Build, modifier: Modifier = Modifier) = Box(modifier) {
    val set = b.mainSet(); val w = b.mainWeapon()
    if (set != null) ItemImage(set, Art.of(GearSlot.CHEST), Mint, Modifier.align(if (w == null) Alignment.Center else Alignment.TopStart).fillMaxWidth(if (w == null) 1f else .62f).fillMaxHeight(if (w == null) 1f else .74f))
    if (w != null) ItemImage(w.name, Art.of(w.cls), w.rarity.color(), Modifier.align(Alignment.BottomEnd).fillMaxWidth(if (set == null) 1f else .86f).fillMaxHeight(if (set == null) 1f else .56f))
    if (set == null && w == null) {
        val g = b.mainGear()
        ItemImage(g?.let { gearImageKey(it.value.name, it.key) }.orEmpty(), Art.of(g?.key ?: GearSlot.CHEST), Muted, Modifier.fillMaxSize())
    }
}

@Composable
fun FeaturedTile(f: Featured, modifier: Modifier, onClick: () -> Unit) = Column(modifier.card().clickable(onClick = onClick).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
    BuildArt(f.build, Modifier.fillMaxWidth().height(86.dp))
    Box(Modifier.width(34.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Orange))
    Text(f.build.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
    Spacer(Modifier.weight(1f))
    Text(f.source, color = Muted, style = MaterialTheme.typography.labelSmall)
    Text("${f.mode.pve()} • ${f.build.role.label}", color = f.build.role.color(), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

private fun String.pve() = if (this == "PVP") "PvP" else "PvE"

@Composable
private fun BuildRow(b: Build, tags: @Composable RowScope.() -> Unit, sub: String, trailing: @Composable () -> Unit, onClick: () -> Unit) =
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).card().clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(5.dp).fillMaxHeight().background(Orange))
        BuildArt(b, Modifier.padding(10.dp).size(104.dp, 78.dp))
        Column(Modifier.weight(1f).padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), content = tags)
            Text(b.name, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(sub, color = Muted, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing()
    }

@Composable
fun FeaturedRow(f: Featured, onClick: () -> Unit) = BuildRow(f.build, {
    Tag(f.mode.pve(), Orange); Tag(f.build.role.label, f.build.role.color()); if (f.prototype) Tag("PROTÓTIPO", Purple) else if (f.partial) Tag("PARCIAL", Muted)
}, "${f.source} · ${f.dateBr}", { Icon(Icons.Default.ChevronRight, null, Modifier.padding(end = 10.dp), tint = Muted) }, onClick)

@Composable
fun OwnRow(b: Build, trailing: @Composable () -> Unit = { Icon(Icons.Default.ChevronRight, null, Modifier.padding(end = 10.dp), tint = Muted) }, onClick: () -> Unit) = BuildRow(b, {
    Tag(b.role.label, b.role.color()); if (b.prototype) Tag("PROTÓTIPO", Purple); if (b.favorite) Icon(Icons.Default.Star, "Favorita", Modifier.size(18.dp), tint = Orange)
}, b.contents().take(2).joinToString(" · ").ifBlank { "Sem itens" }, trailing, onClick)

@Composable
fun BuildsScreen(profile: Profile, go: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf<Role?>(null) }
    var activity by rememberSaveable { mutableStateOf<String?>(null) }
    var kind by rememberSaveable { mutableStateOf<String?>(null) }
    val all = Catalog.featured
    fun Featured.isKind(k: String) = if (k == "Protótipo") prototype else mode.pve() == k
    val shown = all.filter { f -> (kind == null || f.isKind(kind!!)) && (role == null || f.build.role == role) && (activity == null || activity in f.activities) && f.build.finds(query) }
    Page("Builds", "Prontas para usar, com fonte e data", actions = {
        FilledTonalButton({ go("mine") }) { Text("Minhas (${profile.builds.size})") }
    }) {
        item(key = "busca") { SearchBar("Buscar build, arma ou conjunto…", query) { query = it } }
        if (query.isBlank() && kind == null && role == null && activity == null) item(key = "destaques") {
            val top = all.filter { !it.partial }.take(6)
            val pager = rememberPagerState { top.size }
            Heading("Builds em destaque"); Spacer(Modifier.height(10.dp))
            HorizontalPager(pager, pageSpacing = 12.dp, contentPadding = PaddingValues(end = 28.dp)) { i -> FeaturedCard(top[i]) { go("featured/${top[i].build.id}") } }
        }
        item(key = "filtros") {
            Heading("Todas as builds – ${shown.size}"); Spacer(Modifier.height(8.dp))
            ChipRow {
                Chip("Todas", kind == null && role == null && activity == null) { kind = null; role = null; activity = null }
                listOf("Protótipo", "PvE", "PvP").forEach { k -> Chip(k, kind == k, Purple) { kind = if (kind == k) null else k } }
                Role.entries.filter { r -> all.any { it.build.role == r } }.forEach { r -> Chip(r.label, role == r, r.color()) { role = if (role == r) null else r } }
            }
            Spacer(Modifier.height(8.dp))
            ChipRow { all.flatMap { it.activities }.distinct().filter { it != "Protótipo" }.forEach { a -> Chip(a, activity == a, Purple) { activity = if (activity == a) null else a } } }
        }
        items(shown, key = { it.build.id }) { f -> FeaturedRow(f) { go("featured/${f.build.id}") } }
        if (shown.isEmpty()) item { Empty("Nenhuma build encontrada.") }
    }
}

@Composable
private fun FeaturedCard(f: Featured, onClick: () -> Unit) = Column(
    Modifier.fillMaxWidth().card(if (f.prototype) Purple else Line).clickable(onClick = onClick).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Tag(f.mode.pve(), Orange); f.activities.take(2).forEach { Tag(it, Purple) } }
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        BuildArt(f.build, Modifier.size(128.dp, 92.dp))
        Column(Modifier.weight(1f)) {
            Caps(f.build.role.label, f.build.role.color())
            Text(f.build.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${f.source} · ${f.dateBr}", color = Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        GearSlot.entries.forEach { s ->
            val g = f.build.gear[s]
            ItemImage(g?.let { gearImageKey(it.name, s) }.orEmpty(), Art.of(s), g?.rarity?.color() ?: Line, Modifier.weight(1f).height(44.dp))
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) { Caps("Ver build", Orange); Icon(Icons.Default.ChevronRight, null, Modifier.size(18.dp), tint = Orange) }
}

@Composable
fun MineScreen(vm: AppViewModel, profile: Profile, onBack: () -> Unit, go: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf<Role?>(null) }
    var deleting by remember { mutableStateOf<Build?>(null) }
    deleting?.let { b -> ConfirmDialog("Excluir \"${b.name}\"?", "Não dá para desfazer.", "Excluir", { deleting = null }) { vm.deleteBuild(b.id) } }
    val shown = profile.builds.filter { b -> (role == null || b.role == role) && b.finds(query) }.sortedWith(compareByDescending<Build> { it.favorite }.thenByDescending { it.updatedAt })
    Page("Minhas builds", onBack = onBack, backLabel = profile.name, actions = { Button({ go("new") }) { Icon(Icons.Default.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Nova") } }) {
        if (profile.builds.isNotEmpty()) {
            item(key = "busca") { SearchBar("Buscar build, arma ou conjunto…", query) { query = it } }
            item(key = "filtros") { ChipRow { Role.entries.forEach { r -> Chip(r.label, role == r, r.color()) { role = if (role == r) null else r } } } }
        }
        if (shown.isEmpty()) item { Empty(if (profile.builds.isEmpty()) "Nenhuma build ainda. Toque em \"Nova\" ou copie uma build pronta." else "Nenhuma build encontrada.") }
        items(shown, key = { it.id }) { b ->
            OwnRow(b, {
                var menu by remember { mutableStateOf(false) }
                Box {
                    IconButton({ menu = true }) { Icon(Icons.Default.MoreVert, "Opções de ${b.name}", tint = Muted) }
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem({ Text(if (b.favorite) "Desfavoritar" else "Favoritar") }, { menu = false; vm.updateBuild(b.id) { it.copy(favorite = !it.favorite) } })
                        DropdownMenuItem({ Text("Duplicar") }, { menu = false; vm.duplicateBuild(b.id) })
                        DropdownMenuItem({ Text("Excluir") }, { menu = false; deleting = b })
                    }
                }
            }) { go("build/${b.id}") }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewBuildScreen(onBack: () -> Unit, onCreate: (String, Role) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf(Role.DPS) }
    Screen("Nova build", onBack) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            TextInput("Nome da build", name) { name = it }
            Text("Função", color = Muted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Role.entries.forEach { r -> Chip(r.label, role == r, r.color()) { role = r } } }
            Button({ onCreate(name, role) }, Modifier.fillMaxWidth(), enabled = name.isNotBlank()) { Text("Criar") }
        }
    }
}
