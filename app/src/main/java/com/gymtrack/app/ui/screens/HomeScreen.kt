package com.gymtrack.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gymtrack.app.data.AppData
import com.gymtrack.app.data.AppViewModel
import com.gymtrack.app.data.DayStatus
import com.gymtrack.app.data.Fitness
import com.gymtrack.app.ui.components.*
import com.gymtrack.app.ui.theme.Coral
import com.gymtrack.app.ui.theme.Success
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(
    vm: AppViewModel,
    data: AppData,
    onHowTo: (String) -> Unit,
    onOpenSheet: (Int) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenCatalog: () -> Unit,
    store: com.gymtrack.app.data.Store,
    onOpenSettings: () -> Unit = {},
    onOpenTrain: () -> Unit = {},
    onOpenProgram: (String) -> Unit = {},
    onOpenWorkout: (String) -> Unit = {},
) {
    val cloudState = vm.cloud?.state?.collectAsState()?.value
    var bannerHidden by remember { mutableStateOf(vm.cloudBannerDismissed) }
    var switcher by remember { mutableStateOf(false) }
    val today = LocalDate.now()
    val p = data.profile
    val greeting = when (LocalTime.now().hour) { in 5..11 -> "Bom dia"; in 12..17 -> "Boa tarde"; else -> "Boa noite" }
    val weekStart = today.minusDays((today.dayOfWeek.value - 1).toLong())
    val weekDone = (0..6).count { data.logs[weekStart.plusDays(it.toLong()).toString()]?.status == DayStatus.DONE }
    val weekPlanned = (1..7).count { data.planFor(it).items.isNotEmpty() }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding()
            .padding(horizontal = 16.dp).padding(bottom = 24.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(today.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", PtBr)).replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("$greeting${if (p.name.isNotBlank()) ", ${p.name.substringBefore(' ')}" else ""}! 💪",
                    style = MaterialTheme.typography.headlineMedium)
            }
            if (cloudState != null) {
                IconButton(onClick = onOpenSettings) {
                    Icon(cloudState.statusIcon(), "Nuvem: ${cloudState.statusText()}",
                        tint = if (cloudState.user != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Box(Modifier.clip(CircleShape).clickable { switcher = true }) {
                UserAvatar(data, store.users.indexOfFirst { it.id == data.id }, size = 48)
            }
        }
        Spacer(Modifier.height(16.dp))

        if (cloudState != null && cloudState.user == null && !bannerHidden) {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Cloud, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Text("Guarde seus treinos na nuvem e não perca nada ao trocar de celular.",
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = { bannerHidden = true; vm.cloudBannerDismissed = true }) { Icon(Icons.Filled.Close, "Fechar") }
                }
                Spacer(Modifier.height(8.dp))
                val activity = androidx.activity.compose.LocalActivity.current
                GoogleButton({ activity?.let(vm::signIn) }, Modifier.fillMaxWidth(), enabled = cloudState.status != com.gymtrack.app.data.cloud.SyncStatus.SIGNING_IN)
                cloudState.message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 6.dp)) }
            }
            Spacer(Modifier.height(16.dp))
        }

        // Cartão de destaque
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(com.gymtrack.app.ui.theme.HeroGradient))
                .padding(20.dp),
        ) {
            Column {
                Row {
                    HeroStat("${vm.streak(data)}", "dias seguidos", Icons.Filled.LocalFireDepartment, Modifier.weight(1f))
                    HeroStat("$weekDone/$weekPlanned", "treinos na semana", Icons.Filled.EventAvailable, Modifier.weight(1f))
                    HeroStat(p.currentWeight?.let { fmtWeight(it) } ?: "–", "kg atual", Icons.Filled.MonitorWeight, Modifier.weight(1f))
                }
                Spacer(Modifier.height(16.dp))
                // Semana
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    (0..6).forEach { i ->
                        val d = weekStart.plusDays(i.toLong())
                        val st = data.logs[d.toString()]?.status
                        val planned = data.planFor(d.dayOfWeek.value).items.isNotEmpty()
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(dayShort(d.dayOfWeek.value).take(1), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                            Spacer(Modifier.height(4.dp))
                            Box(
                                Modifier.size(32.dp).clip(CircleShape).background(
                                    when {
                                        st == DayStatus.DONE -> Success
                                        st == DayStatus.MISSED -> Coral
                                        d == today -> Color.White
                                        planned -> Color.White.copy(alpha = 0.18f)
                                        else -> Color.White.copy(alpha = 0.06f)
                                    },
                                ),
                                contentAlignment = Alignment.Center,
                            ) {
                                when (st) {
                                    DayStatus.DONE -> Icon(Icons.Filled.Check, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                    DayStatus.MISSED -> Icon(Icons.Filled.Close, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    else -> Text("${d.dayOfMonth}", style = MaterialTheme.typography.labelMedium,
                                        color = if (d == today) Color.Black else Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!p.isComplete) {
            Spacer(Modifier.height(12.dp))
            AppCard(onClick = onOpenProfile) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.PersonAdd, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Complete seu perfil", style = MaterialTheme.typography.titleMedium)
                        Text("Informe seus dados, meta de peso e biotipo.", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Filled.ChevronRight, null)
                }
            }
        }

        // Meta de peso
        val progress = Fitness.goalProgress(p)
        if (p.goalWeight != null && p.currentWeight != null) {
            Spacer(Modifier.height(12.dp))
            AppCard(onClick = onOpenProfile) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Flag, null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(8.dp))
                    Text("Meta de peso", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    val diff = p.currentWeight - p.goalWeight
                    Text(if (kotlin.math.abs(diff) < 0.05f) "Meta atingida! 🎉" else "faltam ${fmtWeight(kotlin.math.abs(diff))} kg",
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress ?: 0f }, modifier = Modifier.fillMaxWidth().height(10.dp),
                    color = MaterialTheme.colorScheme.secondary, strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                    gapSize = 0.dp, drawStopIndicator = {},
                )
                Spacer(Modifier.height(6.dp))
                Row {
                    Text("Início ${p.startWeight?.let { fmtWeight(it) } ?: "–"} kg", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Text("Meta ${fmtWeight(p.goalWeight)} kg", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        if (data.program != null) ActivePlanCard(vm, data, onOpenProgram, onOpenWorkout)
        else AppCard(onClick = onOpenTrain) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.SportsGymnastics, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Treinos guiados — casa ou academia", style = MaterialTheme.typography.titleMedium)
                    Text("Planos por semana, HIIT, pilates, alongamento e mais, com cronômetro",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Filled.ChevronRight, null)
            }
        }

        SectionTitle("Treino de hoje", Modifier.padding(top = 16.dp)) {
            TextButton(onClick = { onOpenSheet(today.dayOfWeek.value) }) { Text("Editar ficha") }
        }
        DayWorkout(vm, data, today, onHowTo) { onOpenSheet(today.dayOfWeek.value) }

        Spacer(Modifier.height(16.dp))
        AppCard(onClick = onOpenCatalog) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.MenuBook, null, tint = MaterialTheme.colorScheme.tertiary)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Catálogo de exercícios", style = MaterialTheme.typography.titleMedium)
                    Text("${vm.exercises.size} exercícios com execução e músculos trabalhados",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Filled.ChevronRight, null)
            }
        }
    }
    if (switcher) ProfileSwitcherSheet(vm, store) { switcher = false }
}

@Composable
private fun HeroStat(value: String, label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    Column(modifier) {
        Icon(icon, null, tint = Color(0xFFB8F34A), modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Black)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
    }
}

