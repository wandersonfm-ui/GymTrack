package com.shdbuilds.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import com.shdbuilds.app.data.*
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

private val ptBr = Locale("pt", "BR")
fun Double.fmt(): String = DecimalFormat("#,##0.##", DecimalFormatSymbols(ptBr)).format(this)
fun buildCount(n: Int) = if (n == 1) "1 build" else "$n builds"
fun StatLine.fmt(): String = "+" + value.fmt() + stat.unit

/** Aceita "170.000", "170000", "12,5" e "12.5". */
fun parseNumber(s: String): Double? {
    val t = s.trim()
    if (t.isEmpty()) return 0.0
    val n = when {
        ',' in t -> t.replace(".", "").replace(',', '.')
        Regex("""\d{1,3}(\.\d{3})+""").matches(t) -> t.replace(".", "")
        else -> t
    }
    return n.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }
}

@Composable
fun NumberField(label: String, value: Double, modifier: Modifier = Modifier, suffix: String = "", max: Double? = null, onChange: (Double) -> Unit) {
    var text by remember { mutableStateOf(if (value == 0.0) "" else value.fmt()) }
    // Só reescreve o texto quando o valor muda por fora (ex.: botão "máx").
    LaunchedEffect(value) { if (parseNumber(text) != value) text = if (value == 0.0) "" else value.fmt() }
    val parsed = parseNumber(text)
    val bad = parsed == null || (max != null && parsed > max)
    OutlinedTextField(
        text, { t ->
            text = t
            parseNumber(t)?.let { if (max == null || it <= max) onChange(it) }
        },
        modifier, label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }, singleLine = true, isError = bad,
        supportingText = if (bad) ({ Text(if (parsed == null) "Número inválido" else "Máximo: ${max!!.fmt()}") }) else null,
        suffix = if (suffix.isEmpty()) null else ({ Text(suffix) }),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
}

@Composable
fun TextInput(label: String, value: String, modifier: Modifier = Modifier.fillMaxWidth(), lines: Int = 1, onChange: (String) -> Unit) {
    var text by remember { mutableStateOf(value) }
    LaunchedEffect(value) { if (value != text) text = value }
    OutlinedTextField(text, { text = it; onChange(it) }, modifier, label = { Text(label) }, singleLine = lines == 1, minLines = lines)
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
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Panel).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            action?.invoke()
        }
        content()
    }
}

/** Linha atributo + valor, com atalho para a rolagem máxima. */
@Composable
fun StatLineEditor(line: StatLine, options: List<Stat>, max: (Stat) -> Double, onRemove: (() -> Unit)?, onChange: (StatLine) -> Unit) {
    val m = max(line.stat)
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.width(5.dp).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(line.stat.group.color()))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Picker("Atributo", line.stat.label, options, { it.label }, Modifier.weight(1f)) { onChange(StatLine(it, max(it))) }
                if (onRemove != null) IconButton(onRemove, Modifier.size(40.dp)) { Icon(Icons.Default.Close, "Remover atributo", tint = Muted) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                NumberField("Valor", line.value, Modifier.weight(1f), line.stat.unit) { onChange(line.copy(value = it)) }
                Box(Modifier.weight(1f)) {
                    if (m > 0 && line.value != m) TextButton({ onChange(line.copy(value = m)) }) { Text("Máx.: ${m.fmt()}${line.stat.unit}") }
                }
            }
        }
    }
}

@Composable
fun StatLines(lines: List<StatLine>, options: List<Stat>, max: (Stat) -> Double, limit: Int, addLabel: String, onChange: (List<StatLine>) -> Unit) {
    lines.forEachIndexed { i, l ->
        key(i, lines.size) {
            StatLineEditor(l, options, max, { onChange(lines.filterIndexed { j, _ -> j != i }) }) { n -> onChange(lines.mapIndexed { j, o -> if (j == i) n else o }) }
        }
    }
    if (lines.size < limit) AddButton(addLabel) {
        val s = options.firstOrNull { o -> lines.none { it.stat == o } } ?: options.first()
        onChange(lines + StatLine(s, max(s)))
    }
}

@Composable
fun Mods(mods: List<ModEntry>, options: List<Stat>, max: (Stat) -> Double, limit: Int, onChange: (List<ModEntry>) -> Unit, names: List<String> = emptyList(), addLabel: String = "Adicionar mod") {
    mods.forEachIndexed { i, m ->
        key(i, mods.size) {
            fun set(n: ModEntry) = onChange(mods.mapIndexed { j, o -> if (j == i) n else o })
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (names.isEmpty()) TextInput("Nome (opcional)", m.name) { set(m.copy(name = it)) }
                else Picker("Tipo / nome do mod", m.name, names, { it }, free = { set(m.copy(name = it)) }) { set(m.copy(name = it)) }
                StatLineEditor(m.line, options, max, { onChange(mods.filterIndexed { j, _ -> j != i }) }) { set(m.copy(line = it)) }
            }
        }
    }
    if (mods.size < limit) AddButton(addLabel) { onChange(mods + ModEntry(line = StatLine(options.first(), max(options.first())))) }
}

@Composable
fun AddButton(label: String, onClick: () -> Unit) = OutlinedButton(onClick, Modifier.fillMaxWidth()) {
    Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text(label)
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
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Panel).clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        image()
        Column(Modifier.weight(1f)) {
            Text(name, color = color, fontWeight = FontWeight.Bold)
            if (sub.isNotBlank()) Text(sub, color = Muted, style = MaterialTheme.typography.bodySmall)
        }
        if (onRemove != null) IconButton(onRemove) { Icon(Icons.Default.Delete, "Remover $name", tint = Muted) }
    }
