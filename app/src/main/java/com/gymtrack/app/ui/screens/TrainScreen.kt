package com.gymtrack.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gymtrack.app.data.*
import com.gymtrack.app.ui.components.*
import com.gymtrack.app.ui.theme.HeroGradient

/** Aba "Treinos": plano atual, planos por objetivo, áreas de foco, categorias e treinos rápidos. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrainScreen(
    vm: AppViewModel,
    data: AppData,
    onOpenProgram: (String) -> Unit,
    onOpenWorkout: (String) -> Unit,
    onOpenCategory: (String) -> Unit,
) {
    val place = Place.of(data.trainPlace)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 16.dp).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        Text("Treinos", style = MaterialTheme.typography.headlineMedium)
        Text("Treine em casa ou na academia", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        PillToggle(Place.entries.map { it.label }, place.label, { vm.setPlace(Place.of(it)) }, Modifier.fillMaxWidth())

        ActivePlanCard(vm, data, onOpenProgram, onOpenWorkout)

        SectionTitle("Seu plano para cada objetivo")
        Library.programs.filter { it.place == place }.forEach { p ->
            ProgramCard(vm, p, active = data.program?.programId == p.id) { onOpenProgram(p.id) }
        }

        SectionTitle("Foque nas áreas que você quer")
        Library.areas.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { a -> AreaCard(vm, a, place, Modifier.weight(1f)) { onOpenWorkout(a.forPlace(place).id) } }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        SectionTitle("Categorias")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Library.categories.forEach { c ->
                AssistChip(onClick = { onOpenCategory(c.tag) }, label = { Text(c.name) },
                    leadingIcon = { Icon(categoryIcon(c.tag), null, Modifier.size(18.dp)) })
            }
        }

        SectionTitle("Treinos rápidos ${if (place == Place.CASA) "em casa" else "na academia"}")
        Library.workouts.filter { it.place == place }.take(8).forEach { w -> WorkoutRow(vm, w) { onOpenWorkout(w.id) } }
    }
}

fun categoryIcon(tag: String) = when (tag) {
    "corpo" -> Icons.Filled.Accessibility
    "cardio" -> Icons.Filled.LocalFireDepartment
    "forca" -> Icons.Filled.FitnessCenter
    "alongamento" -> Icons.Filled.SelfImprovement
    "pilates" -> Icons.Filled.Spa
    "sem-eq" -> Icons.Filled.Home
    "halteres" -> Icons.Filled.FitnessCenter
    "kettlebell" -> Icons.Filled.SportsGymnastics
    else -> Icons.Filled.Bolt
}

/** Cartão "Seu plano · Semana X de N" com os dias da semana atual. */
@Composable
fun ActivePlanCard(vm: AppViewModel, data: AppData, onOpenProgram: (String) -> Unit, onOpenWorkout: (String) -> Unit) {
    val pp = data.program
    val prog = pp?.let { Library.program(it.programId) }
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Brush.linearGradient(HeroGradient))
            .clickable(enabled = prog != null) { prog?.let { onOpenProgram(it.id) } }.padding(18.dp),
    ) {
        if (prog == null || pp == null) {
            Column {
                Text("Seu plano", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.75f))
                Text("Escolha um plano abaixo", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Text("Treinos guiados com cronômetro, que evoluem a cada semana.", style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.75f))
            }
            return@Box
        }
        val next = vm.nextProgramDay(data)
        val current = next ?: (prog.totalDays - 1)
        val week = current / prog.daysPerWeek
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text("Seu plano · ${prog.name}", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.75f),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Semana ${week + 1} de ${prog.weeks}", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                }
                TagPill(prog.place.label)
            }
            LinearProgressIndicator(
                progress = { pp.done.size / prog.totalDays.toFloat() },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = Color.White, trackColor = Color.White.copy(alpha = 0.2f), drawStopIndicator = {},
            )
            Text(if (next == null) "Plano concluído! 🎉" else "Dia ${next + 1} de ${prog.totalDays}",
                style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                val start = week * prog.daysPerWeek
                (start until minOf(start + prog.daysPerWeek, prog.totalDays)).forEach { i ->
                    DayDot(i + 1, i in pp.done, i == next, size = 36) { onOpenWorkout(prog.days[i].id) }
                }
                repeat(maxOf(0, 7 - prog.daysPerWeek)) { Spacer(Modifier.size(36.dp)) }
            }
            if (next != null) {
                Button(onClick = { onOpenWorkout(prog.days[next].id) }, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF13214D))) {
                    Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(6.dp))
                    Text("Dia ${next + 1}: ${prog.days[next].title}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun ProgramCard(vm: AppViewModel, p: Program, active: Boolean, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer,
        border = if (active) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null) {
        Row(Modifier.fillMaxWidth().height(150.dp)) {
            Column(Modifier.weight(1f).padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Column {
                    if (active) Text("EM ANDAMENTO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Text(p.name, style = MaterialTheme.typography.titleLarge)
                    Text(p.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    p.badges.forEach { TagPill(it, container = MaterialTheme.colorScheme.surfaceContainerHighest, content = MaterialTheme.colorScheme.onSurface) }
                }
            }
            ExerciseThumb(vm.exercise(p.heroCode), Modifier.width(130.dp).fillMaxHeight())
        }
    }
}

@Composable
fun AreaCard(vm: AppViewModel, a: FocusArea, place: Place, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val w = a.forPlace(place)
    Surface(onClick = onClick, shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = modifier) {
        Box(Modifier.fillMaxWidth().height(170.dp)) {
            ExerciseThumb(vm.exercise(if (place == Place.CASA) a.heroCode else w.heroCode), Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC0A1024)))))
            Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(bottomEnd = 14.dp)) {
                Text(a.name.uppercase(), style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
            }
            Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                Text(w.title, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${w.minutes} min · ${w.exerciseCount} exercícios", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
            }
        }
    }
}

@Composable
fun WorkoutRow(vm: AppViewModel, w: Workout, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            ExerciseThumb(vm.exercise(w.heroCode), Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(w.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(w.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Schedule, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("${w.minutes} min", style = MaterialTheme.typography.labelMedium)
                    Icon(Icons.Filled.FormatListBulleted, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("${w.exerciseCount} exercícios", style = MaterialTheme.typography.labelMedium)
                }
            }
            Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Lista de treinos de uma categoria (com filtro Casa / Academia / Todos). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryScreen(vm: AppViewModel, data: AppData, tag: String, onBack: () -> Unit, onOpenWorkout: (String) -> Unit) {
    val cat = Library.categories.firstOrNull { it.tag == tag } ?: return
    val all = Library.inCategory(cat)
    var filter by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf("Todos") }
    Scaffold(topBar = {
        TopAppBar(title = { Text(cat.name) }, navigationIcon = {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") }
        })
    }) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Todos", "Casa", "Academia").forEach { f ->
                    FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f) })
                }
            }
            val list = all.filter { filter == "Todos" || it.place.label == filter }
            if (list.isEmpty()) EmptyState(categoryIcon(tag), "Nenhum treino aqui", "Tente outro filtro.")
            list.forEach { w -> WorkoutRow(vm, w) { onOpenWorkout(w.id) } }
        }
    }
}
