package com.gymtrack.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gymtrack.app.data.AppData
import com.gymtrack.app.data.AppViewModel
import com.gymtrack.app.data.DayStatus
import com.gymtrack.app.ui.components.*
import com.gymtrack.app.ui.theme.Coral
import com.gymtrack.app.ui.theme.Success
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgendaScreen(vm: AppViewModel, data: AppData, onHowTo: (String) -> Unit, onOpenSheet: (Int) -> Unit) {
    val today = LocalDate.now()
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selected by remember { mutableStateOf(today) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Agenda") },
                actions = { IconButton(onClick = { month = YearMonth.now(); selected = today }) { Icon(Icons.Filled.Today, "Hoje") } },
            )
        },
    ) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { month = month.minusMonths(1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Mês anterior") }
                    Text(
                        month.month.getDisplayName(TextStyle.FULL, PtBr).replaceFirstChar { it.uppercase() } + " ${month.year}",
                        style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    IconButton(onClick = { month = month.plusMonths(1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Próximo mês") }
                }
                Row(Modifier.fillMaxWidth()) {
                    (1..7).forEach { d ->
                        Text(dayShort(d).take(3), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
                Spacer(Modifier.height(6.dp))
                val first = month.atDay(1)
                val offset = first.dayOfWeek.value - 1
                val total = offset + month.lengthOfMonth()
                val rows = (total + 6) / 7
                for (r in 0 until rows) {
                    Row(Modifier.fillMaxWidth()) {
                        for (c in 0 until 7) {
                            val idx = r * 7 + c - offset + 1
                            Box(Modifier.weight(1f).aspectRatio(0.9f).padding(2.dp), contentAlignment = Alignment.Center) {
                                if (idx in 1..month.lengthOfMonth()) {
                                    val date = month.atDay(idx)
                                    CalendarCell(date, date == selected, date == today, data) { selected = date }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    LegendDot(Success, "Feito"); LegendDot(Coral, "Não feito"); LegendDot(MaterialTheme.colorScheme.outline, "Programado")
                }
            }

            Spacer(Modifier.height(12.dp))
            MonthStats(month, data, today)

            SectionTitle(
                selected.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", PtBr)).replaceFirstChar { it.uppercase() },
                Modifier.padding(top = 12.dp),
            )
            DayWorkout(vm, data, selected, onHowTo) { onOpenSheet(selected.dayOfWeek.value) }
        }
    }
}

@Composable
private fun CalendarCell(date: LocalDate, selected: Boolean, today: Boolean, data: AppData, onClick: () -> Unit) {
    val planned = data.plans[date.dayOfWeek.value]?.items?.isNotEmpty() == true
    val status = data.logs[date.toString()]?.status ?: DayStatus.PENDING
    val dot: Color? = when {
        status == DayStatus.DONE -> Success
        status == DayStatus.MISSED -> Coral
        planned -> MaterialTheme.colorScheme.outline
        else -> null
    }
    val bg = when {
        selected -> MaterialTheme.colorScheme.primary
        status == DayStatus.DONE -> Success.copy(alpha = 0.16f)
        status == DayStatus.MISSED -> Coral.copy(alpha = 0.14f)
        else -> Color.Transparent
    }
    Column(
        Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).background(bg)
            .then(if (today && !selected) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)) else Modifier)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Text("${date.dayOfMonth}", fontWeight = if (today || selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(3.dp))
        Box(Modifier.size(6.dp).clip(CircleShape).background(
            if (dot == null) Color.Transparent else if (selected) MaterialTheme.colorScheme.onPrimary else dot))
    }
}

@Composable
private fun LegendDot(c: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(c))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MonthStats(month: YearMonth, data: AppData, today: LocalDate) {
    var planned = 0; var done = 0; var missed = 0
    for (d in 1..month.lengthOfMonth()) {
        val date = month.atDay(d)
        val st = data.logs[date.toString()]?.status
        val isPlanned = data.plans[date.dayOfWeek.value]?.items?.isNotEmpty() == true
        if (st == DayStatus.DONE) done++
        if (isPlanned && !date.isAfter(today)) {
            planned++
            if (st == DayStatus.MISSED) missed++
        }
    }
    val adherence = if (planned == 0) 0 else (done * 100 / planned).coerceAtMost(100)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatBox("Feitos", "$done", Success, Modifier.weight(1f))
        StatBox("Não feitos", "$missed", Coral, Modifier.weight(1f))
        StatBox("Aderência", "$adherence%", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
    }
}

@Composable
fun StatBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(modifier, shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = color, fontWeight = FontWeight.Black)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
