package com.shdbuilds.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.Role as SemanticsRole
import com.shdbuilds.app.data.*
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

private val ptBr = Locale("pt", "BR")
fun Double.fmt(): String = DecimalFormat("#,##0.##", DecimalFormatSymbols(ptBr)).format(this)
fun buildCount(n: Int) = if (n == 1) "1 build" else "$n builds"
fun BonusDef.fmt(): String = "+" + value.fmt() + stat.unit

/** Único número digitado no app: o nível de SHD. */
@Composable
fun LevelField(level: Int, onChange: (Int) -> Unit) {
    var text by remember { mutableStateOf(if (level == 0) "" else level.toString()) }
    OutlinedTextField(
        text, { t -> if (t.length <= 5 && t.all { it in '0'..'9' }) { text = t; onChange(t.toIntOrNull() ?: 0) } },
        Modifier.fillMaxWidth(), label = { Text("Nível de SHD") }, singleLine = true, shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

@Composable
fun TextInput(label: String, value: String, modifier: Modifier = Modifier.fillMaxWidth(), lines: Int = 1, onChange: (String) -> Unit) {
    var text by remember { mutableStateOf(value) }
    LaunchedEffect(value) { if (value != text) text = value }
    OutlinedTextField(text, { text = it; onChange(it) }, modifier, label = { Text(label) }, singleLine = lines == 1, minLines = lines, shape = RoundedCornerShape(16.dp))
}

/** Campo de escolha com lista; [free] permite digitar um valor fora dela. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> Picker(
    label: String, value: String, options: List<T>, text: (T) -> String, modifier: Modifier = Modifier.fillMaxWidth(),
    free: ((String) -> Unit)? = null, onPick: (T) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf(value) }
    LaunchedEffect(value) { if (value != typed) typed = value }
    ExposedDropdownMenuBox(open, { open = it }, modifier) {
        OutlinedTextField(
            typed, { typed = it; open = true; free?.invoke(it) }, readOnly = free == null, singleLine = true,
            shape = RoundedCornerShape(16.dp),
            label = { Text(label, maxLines = 1) }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open) },
            modifier = Modifier.fillMaxWidth().menuAnchor(if (free == null) MenuAnchorType.PrimaryNotEditable else MenuAnchorType.PrimaryEditable),
        )
        val shown = if (free == null || typed == value && options.any { text(it) == typed }) options else options.filter { text(it).contains(typed, true) }
        if (shown.isNotEmpty()) ExposedDropdownMenu(open, { open = false }) {
            shown.forEach { o -> DropdownMenuItem({ Text(text(o)) }, { typed = text(o); onPick(o); open = false }) }
        }
    }
}

@Composable
fun Section(title: String, action: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().card().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            action?.invoke()
        }
        content()
    }
}

/** Escolha de um atributo; o valor é sempre a rolagem máxima e não aparece aqui. */
@Composable
fun StatPicker(label: String, stat: Stat, options: List<Stat>, onRemove: () -> Unit, onPick: (Stat) -> Unit) =
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatDot(stat)
        Picker(label, stat.label, options, { it.label }, Modifier.weight(1f)) { onPick(it) }
        IconButton(onRemove, Modifier.size(40.dp)) { Icon(Icons.Default.Close, "Remover ${stat.label}", tint = Muted) }
    }

@Composable
fun StatLines(lines: List<StatLine>, options: List<Stat>, limit: Int, addLabel: String, onChange: (List<StatLine>) -> Unit) {
    lines.forEachIndexed { i, l ->
        key(i, lines.size) {
            StatPicker("Atributo", l.stat, options, { onChange(lines.filterIndexed { j, _ -> j != i }) }) { s -> onChange(lines.mapIndexed { j, o -> if (j == i) StatLine(s) else o }) }
        }
    }
    if (lines.size < limit) AddButton(addLabel) { onChange(lines + StatLine(options.firstOrNull { o -> lines.none { it.stat == o } } ?: options.first())) }
}

@Composable
fun Mods(mods: List<ModEntry>, options: List<Stat>, limit: Int, onChange: (List<ModEntry>) -> Unit, names: List<String> = emptyList()) {
    mods.forEachIndexed { i, m ->
        key(i, mods.size) {
            fun set(n: ModEntry) = onChange(mods.mapIndexed { j, o -> if (j == i) n else o })
            if (names.isNotEmpty()) Picker("Tipo de mod", m.name, names, { it }) { set(m.copy(name = it)) }
            StatPicker("Atributo do mod", m.line.stat, options, { onChange(mods.filterIndexed { j, _ -> j != i }) }) { set(m.copy(line = StatLine(it))) }
        }
    }
    if (mods.size < limit) AddButton("Adicionar mod") { onChange(mods + ModEntry(names.getOrNull(mods.size).orEmpty(), StatLine(options.first()))) }
}

@Composable
fun AddButton(label: String, onClick: () -> Unit) = OutlinedButton(onClick, Modifier.fillMaxWidth()) {
    Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text(label)
}

val CardShape = RoundedCornerShape(22.dp)
fun Modifier.card(border: Color = Line, fill: Color = Panel) = clip(CardShape).background(fill).border(1.dp, border, CardShape)

/** Página com título grande e lista rolável; o espaço final deixa a barra de navegação livre. */
@Composable
fun Page(
    title: String, subtitle: String = "", onBack: (() -> Unit)? = null, backLabel: String = "Voltar", state: LazyListState = rememberLazyListState(),
    actions: @Composable RowScope.() -> Unit = {}, content: LazyListScope.() -> Unit,
) = LazyColumn(
    Modifier.fillMaxSize().background(Bg).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)).imePadding(),
    state, contentPadding = PaddingValues(18.dp, 14.dp, 18.dp, 130.dp), verticalArrangement = Arrangement.spacedBy(14.dp),
) {
    item(key = "titulo") {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(Panel).border(1.dp, Line, CircleShape).clickable(onClick = onBack), Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Orange)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Caps(backLabel, Orange)
                    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            } else Column(Modifier.weight(1f)) {
                Text(title.uppercase(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                if (subtitle.isNotBlank()) Text(subtitle, color = Orange, style = MaterialTheme.typography.bodyMedium)
            }
            actions()
        }
    }
    content()
}

@Composable
fun Caps(text: String, color: Color = Muted, modifier: Modifier = Modifier) =
    Text(text.uppercase(), modifier, color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)

/** Título de seção com atalho à direita. */
@Composable
fun Heading(title: String, action: String = "", onAction: () -> Unit = {}) = Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
    Caps(title, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
    if (action.isNotEmpty()) Row(Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onAction).padding(8.dp, 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Caps(action, Orange); Icon(Icons.Default.ChevronRight, null, Modifier.size(18.dp), tint = Orange)
    }
}

/** Título entre duas linhas, como nos cartões de build. */
@Composable
fun RuledTitle(title: String) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    HorizontalDivider(Modifier.weight(1f), color = Line); Caps(title, Orange); HorizontalDivider(Modifier.weight(1f), color = Line)
}

@Composable
fun SearchBar(hint: String, value: String, onChange: (String) -> Unit) = OutlinedTextField(
    value, onChange, Modifier.fillMaxWidth(), placeholder = { Text(hint, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis) }, singleLine = true, shape = RoundedCornerShape(28.dp),
    leadingIcon = {
        Row(Modifier.padding(start = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Search, null, tint = Orange); Spacer(Modifier.width(10.dp)); VerticalDivider(Modifier.height(22.dp), color = Line)
        }
    },
    trailingIcon = if (value.isEmpty()) null else ({ IconButton({ onChange("") }) { Icon(Icons.Default.Close, "Limpar busca", tint = Muted) } }),
    colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Panel, focusedContainerColor = Panel, unfocusedBorderColor = Line, focusedBorderColor = Orange),
)

/** Filtro em forma de pílula. */
@Composable
fun Chip(text: String, selected: Boolean, color: Color = Orange, onClick: () -> Unit) = Box(
    Modifier.clip(RoundedCornerShape(20.dp)).background(if (selected) color.copy(alpha = .22f) else Panel)
        .border(1.dp, if (selected) color else Line, RoundedCornerShape(20.dp)).selectable(selected, role = SemanticsRole.Tab, onClick = onClick).padding(16.dp, 10.dp),
) { Text(text, color = if (selected) color else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge, maxLines = 1) }

@Composable
fun ChipRow(content: @Composable RowScope.() -> Unit) = Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)

/** Marca colorida do tipo de atributo (vermelho, azul, amarelo). */
@Composable
fun StatDot(stat: Stat) = Box(Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)).background(stat.group.color().copy(alpha = .2f)).border(1.dp, stat.group.color(), RoundedCornerShape(6.dp)), Alignment.Center) {
    Box(Modifier.size(8.dp).clip(CircleShape).background(stat.group.color()))
}

@Composable
fun StatName(stat: Stat, suffix: String = "") = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
    StatDot(stat); Text(stat.label + suffix, style = MaterialTheme.typography.bodyMedium)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Screen(title: String, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}, fab: @Composable () -> Unit = {}, content: @Composable (PaddingValues) -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar({ Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold) },
                navigationIcon = { if (onBack != null) IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
                actions = actions, colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg))
        }, floatingActionButton = fab, containerColor = Bg, contentWindowInsets = WindowInsets.safeDrawing, content = content)
}

@Composable
fun ConfirmDialog(title: String, text: String, action: String, onDismiss: () -> Unit, onConfirm: () -> Unit) = AlertDialog(
    onDismiss, title = { Text(title) }, text = { Text(text) },
    confirmButton = { TextButton({ onConfirm(); onDismiss() }) { Text(action, color = Red) } },
    dismissButton = { TextButton(onDismiss) { Text("Cancelar") } })

@Composable
fun Tag(text: String, color: Color) = Text(text, Modifier.clip(RoundedCornerShape(4.dp)).background(color.copy(alpha = .16f)).padding(6.dp, 2.dp),
    color = color, style = MaterialTheme.typography.labelMedium, maxLines = 1)

@Composable
fun StatRow(label: String, value: String, color: Color = Muted) = Row(Modifier.fillMaxWidth()) {
    Text(label, Modifier.weight(1f), color = Muted, style = MaterialTheme.typography.bodyMedium)
    Text(value, color = if (color == Muted) MaterialTheme.colorScheme.onSurface else color, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
}

@Composable
fun ItemRow(name: String, sub: String, image: @Composable () -> Unit, color: Color, onRemove: (() -> Unit)? = null, onClick: () -> Unit) =
    Row(Modifier.fillMaxWidth().card().clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        image()
        Column(Modifier.weight(1f)) {
            Text(name, color = color, fontWeight = FontWeight.Bold)
            if (sub.isNotBlank()) Text(sub, color = Muted, style = MaterialTheme.typography.bodySmall)
        }
        if (onRemove != null) IconButton(onRemove) { Icon(Icons.Default.Delete, "Remover $name", tint = Muted) }
    }
