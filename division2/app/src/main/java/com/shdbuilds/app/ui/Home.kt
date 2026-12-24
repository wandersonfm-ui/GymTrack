package com.shdbuilds.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shdbuilds.app.data.*
import java.time.LocalDate

enum class HomeTab(val route: String, val label: String, val icon: ImageVector) {
    HOME("home", "Início", Icons.Default.Home), DATABASE("database", "Banco", Icons.Default.GridView),
    BUILDS("builds", "Builds", Icons.Default.Layers), INTEL("intel", "Intel", Icons.Default.Radar), MORE("more", "Mais", Icons.Default.Menu)
}

/** Barra de navegação flutuante, em forma de pílula. */
@Composable
fun NavPill(route: String?, modifier: Modifier = Modifier, onGo: (HomeTab) -> Unit) = Row(
    // O degradê apaga a lista atrás da barra, para nada disputar com os ícones.
    modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Bg))).pointerInput(Unit) { detectTapGestures { } }.windowInsetsPadding(WindowInsets.navigationBars).padding(18.dp, 10.dp).clip(RoundedCornerShape(36.dp))
        .background(Color(0xFF1B2224)).border(1.dp, Line, RoundedCornerShape(36.dp)).padding(6.dp),
) {
    HomeTab.entries.forEach { t ->
        val on = t.route == route
        Column(
            Modifier.weight(1f).clip(RoundedCornerShape(30.dp)).background(if (on) Color(0xFF4A3322) else Color.Transparent)
                .border(1.dp, if (on) Orange else Color.Transparent, RoundedCornerShape(30.dp)).clickable { onGo(t) }.padding(vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(t.icon, null, Modifier.size(24.dp), tint = if (on) Orange else Muted)
            Text(t.label, color = if (on) Orange else Muted, style = MaterialTheme.typography.labelSmall, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
        }
    }
}

@Composable
fun HomeScreen(profile: Profile, go: (String) -> Unit, tab: (HomeTab) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val found = remember(query, profile.builds) { if (query.isBlank()) emptyList() else DbItem.all().filter { it.matches(query) }.sortedBy { !it.name.startsWith(query.trim(), true) }.take(40) }
    val today = remember { LocalDate.now() }
    Page("SHD Builds", "THE DIVISION 2", actions = {
        Column(Modifier.clip(RoundedCornerShape(16.dp)).background(Panel).border(1.dp, Line, RoundedCornerShape(16.dp)).clickable { go("profiles") }.padding(14.dp, 8.dp), horizontalAlignment = Alignment.End) {
            Text(profile.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 110.dp))
            Text("SHD ${profile.shd.level}", color = Orange, style = MaterialTheme.typography.labelMedium)
        }
    }) {
        item(key = "busca") { SearchBar("Buscar armas, equipamento, builds…", query) { query = it } }
        if (query.isNotBlank()) {
            val fb = Catalog.featured.filter { it.build.name.contains(query.trim(), true) }
            items(fb, key = { "f" + it.build.id }) { f -> FeaturedRow(f) { go("featured/${f.build.id}") } }
            items(found, key = { it.id }) { DbRow(it) { go(it.route) } }
            if (fb.isEmpty() && found.isEmpty()) item { Empty("Nada encontrado para \"${query.trim()}\".") }
            return@Page
        }
        item(key = "carrossel") {
            val cards = IntelFeed.news.filter { !it.over(today) }
            val pager = rememberPagerState { cards.size }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                HorizontalPager(pager, pageSpacing = 12.dp) { i -> IntelCard(cards[i], today, Modifier.height(228.dp)) { tab(HomeTab.INTEL) } }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    repeat(cards.size) { i -> Box(Modifier.size(if (i == pager.currentPage) 18.dp else 7.dp, 7.dp).clip(CircleShape).background(if (i == pager.currentPage) Orange else Line)) }
                }
            }
        }
        item(key = "prontas") {
            Heading("Builds prontas", "Ver todas") { tab(HomeTab.BUILDS) }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Catalog.featured.filter { !it.partial }.distinctBy { it.source to it.build.role }.take(3).forEach { f -> FeaturedTile(f, Modifier.weight(1f).fillMaxHeight()) { go("featured/${f.build.id}") } }
            }
        }
        item(key = "minhas") { Heading("Minhas builds recentes", if (profile.builds.isEmpty()) "" else "Ver todas") { go("mine") } }
        if (profile.builds.isEmpty()) item(key = "vazio") {
            Column(Modifier.fillMaxWidth().card().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Você ainda não tem builds. Copie uma pronta ou monte a sua.", color = Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button({ tab(HomeTab.BUILDS) }) { Text("Ver prontas") }
                    OutlinedButton({ go("new") }) { Text("Nova build") }
                }
            }
        }
        items(profile.builds.sortedByDescending { it.updatedAt }.take(3), key = { "m" + it.id }) { b -> OwnRow(b) { go("build/${b.id}") } }
    }
}

@Composable
fun Empty(text: String) = Text(text, Modifier.fillMaxWidth().padding(28.dp), color = Muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center)

@Composable
fun IntelCard(n: Intel, today: LocalDate, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = if (n.start != null && n.end != null) Purple else Orange
    Column(modifier.fillMaxWidth().card(c.copy(alpha = .7f), Color(0xFF1C1B22)).clickable(onClick = onClick).padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Tag(n.tag.uppercase(), c); Spacer(Modifier.weight(1f)); Text(n.status(today), color = Muted, style = MaterialTheme.typography.labelMedium)
        }
        Text(n.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 2)
        n.lines.forEach { l ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.width(3.dp).fillMaxHeight().background(c)); Text(l, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.weight(1f, fill = false))
        Row(verticalAlignment = Alignment.CenterVertically) { Caps("Fonte: ${n.source}", c); Icon(Icons.Default.ChevronRight, null, Modifier.size(18.dp), tint = c) }
    }
}

@Composable
fun IntelScreen() {
    val uri = LocalUriHandler.current
    val today = remember { LocalDate.now() }
    Page("Intel", "Temporada, eventos e vídeos") {
        item { Text("Reunido em 24/12/2026. Toque para abrir a fonte.", color = Muted, style = MaterialTheme.typography.bodySmall) }
        items(IntelFeed.news.sortedBy { it.over(today) }, key = { it.title }) { n -> IntelCard(n, today) { uri.openUri(n.url) } }
        item { Heading("Vídeos de builds no YouTube") }
        items(IntelFeed.videos, key = { it.url }) { v ->
            Row(Modifier.fillMaxWidth().card().clickable { uri.openUri(v.url) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Default.PlayCircle, null, Modifier.size(34.dp), tint = Orange)
                Column(Modifier.weight(1f)) { Text(v.title, fontWeight = FontWeight.SemiBold); Text(v.channel, color = Muted, style = MaterialTheme.typography.bodySmall) }
                Icon(Icons.AutoMirrored.Filled.OpenInNew, "Abrir", Modifier.size(18.dp), tint = Muted)
            }
        }
    }
}

@Composable
fun MoreScreen(profile: Profile, go: (String) -> Unit) {
    val uri = LocalUriHandler.current
    @Composable fun row(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) =
        Row(Modifier.fillMaxWidth().card().clickable(onClick = onClick).padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Icon(icon, null, tint = Orange)
            Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.Bold); Text(sub, color = Muted, style = MaterialTheme.typography.bodySmall) }
            Icon(Icons.Default.ChevronRight, null, tint = Muted)
        }
    Page("Mais", profile.name) {
        item { row(Icons.Default.ManageAccounts, "Perfis", "Trocar, criar ou editar agentes") { go("profiles") } }
        item { row(Icons.Default.Watch, "Relógio SHD", "Nível ${profile.shd.level} · pontos por atributo") { go("watch") } }
        item { row(Icons.Default.Layers, "Minhas builds", buildCount(profile.builds.size)) { go("mine") } }
        item { Heading("Fontes das builds prontas") }
        items(Catalog.featured.distinctBy { it.url }, key = { it.url }) { f -> row(Icons.Default.Link, "${f.source} · ${f.author}", "${f.dateKind} ${f.dateBr}") { uri.openUri(f.url) } }
        item { Heading("Sobre") }
        item {
            Column(Modifier.fillMaxWidth().card().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${Catalog.weapons.size} armas, ${Catalog.gear.size + Catalog.exoticGear.size} peças de equipamento, ${Catalog.brands.size} marcas, ${Catalog.gearSets.size} conjuntos, ${Catalog.skills.size} skills e ${Catalog.talents.size} talentos.")
                Text("Dados e imagens: The Division Wiki (Fandom, CC BY-SA), completados com as fontes acima. Imagens © Ubisoft. As descrições de talentos da wiki estão em inglês. Peça sem foto própria mostra o emblema da marca.", color = Muted, style = MaterialTheme.typography.bodySmall)
                Text("App de fã, sem vínculo com a Ubisoft.", color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
