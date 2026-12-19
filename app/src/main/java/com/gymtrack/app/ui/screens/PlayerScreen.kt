package com.gymtrack.app.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gymtrack.app.data.*
import com.gymtrack.app.ui.components.*
import com.gymtrack.app.ui.theme.NavyGradient
import com.gymtrack.app.ui.theme.NumberStyle
import kotlinx.coroutines.delay
import java.util.Locale

private val Ink = Color(0xFF101528)
private val InkSoft = Color(0xFF5A6380)
private val Accent = Color(0xFF2F63F0)

/** Treino guiado com cronômetro, descanso, voz e resumo final. */
@Composable
fun PlayerScreen(vm: AppViewModel, data: AppData, id: String, onClose: () -> Unit, prepareSec: Int = 10) {
    val workout = remember(id) { vm.workout(id) }
    if (workout == null) {
        LaunchedEffect(Unit) { onClose() }
        return
    }
    val engine = remember(id) { PlayerEngine(workout, prepareSec) }
    var version by remember { mutableIntStateOf(0) }
    var sound by rememberSaveableBool(true)
    var exitDialog by remember { mutableStateOf(false) }
    var listDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val weight = data.profile.currentWeight ?: 70f

    // Tela sempre acesa durante o treino
    val view = LocalView.current
    DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }

    // Som e voz
    val tone = remember { runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 70) }.getOrNull() }
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        var t: TextToSpeech? = null
        t = runCatching { TextToSpeech(context) { st -> if (st == TextToSpeech.SUCCESS) { t?.language = Locale("pt", "BR"); ttsReady = true } } }.getOrNull()
        t
    }
    DisposableEffect(Unit) { onDispose { tone?.release(); tts?.shutdown() } }
    fun say(text: String) { if (sound && ttsReady) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "gt") }
    fun announce() {
        when (val p = engine.phase) {
            is Phase.Prepare -> say("Prepare-se. ${vm.exercise(p.next.code)?.name ?: ""}")
            is Phase.Work -> say((vm.exercise(p.step.code)?.name ?: "") + (p.step.seconds?.let { if (it < 120) ", $it segundos" else "" } ?: ""))
            is Phase.Rest -> say("Descanso. Próximo: ${vm.exercise(p.next.code)?.name ?: ""}")
        }
    }
    val savedOnce = remember(id) { java.util.concurrent.atomic.AtomicBoolean(false) }
    /** Salva o treino uma única vez, assim que ele termina. */
    fun saveIfFinished() {
        if (engine.finished && savedOnce.compareAndSet(false, true))
            vm.completeWorkout(workout, engine.elapsed, engine.kcal(weight), engine.exercisesDone)
    }
    fun act(block: () -> Unit) { block(); saveIfFinished(); version++; if (!engine.finished) announce() }

    LaunchedEffect(engine) { announce() }
    LaunchedEffect(engine, engine.paused, version) {
        while (!engine.finished && !engine.paused) {
            delay(1000)
            val changed = engine.tick()
            saveIfFinished()
            if (sound && engine.phase.seconds != null && engine.remaining in 1..3 && !changed) tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
            if (changed) { if (sound) tone?.startTone(ToneGenerator.TONE_PROP_ACK, 200); if (!engine.finished) announce() }
            version++
        }
    }

    BackHandler(enabled = !engine.finished) { exitDialog = true }

    key(version) {
        if (engine.finished) {
            Summary(vm, workout, engine, weight, true) { onClose() }
        } else {
        when (val p = engine.phase) {
            is Phase.Work -> WorkView(vm, engine, p, sound, onSound = { sound = !sound }, onClose = { exitDialog = true }, onList = { listDialog = true },
                onPrev = { act { engine.previous() } }, onNext = { act { engine.next() } },
                onPause = { engine.paused = !engine.paused; version++ })
            is Phase.Rest -> RestView(vm, engine, "DESCANSO", p.next, p.nextSet, p.nextSets, onClose = { exitDialog = true },
                onAdd = { engine.addRest(20); version++ }, onSkip = { act { engine.skipRest() } })
            is Phase.Prepare -> RestView(vm, engine, "PREPARE-SE", p.next, 1, p.next.sets, onClose = { exitDialog = true },
                onAdd = { engine.addRest(10); version++ }, onSkip = { act { engine.skipRest() } })
        }
        }
    }

    if (exitDialog) AlertDialog(
        onDismissRequest = { exitDialog = false },
        title = { Text("Sair do treino?") },
        text = { Text("Você fez ${fmtClock(engine.elapsed)} de treino. Quer salvar o que já fez?") },
        confirmButton = {
            Button(onClick = { exitDialog = false; engine.finishNow(); saveIfFinished(); version++ }) { Text("Finalizar e salvar") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { exitDialog = false; onClose() }) { Text("Sair sem salvar") }
                TextButton(onClick = { exitDialog = false }) { Text("Continuar") }
            }
        },
    )
    if (listDialog) AlertDialog(
        onDismissRequest = { listDialog = false },
        title = { Text(workout.title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val cur = (engine.phase as? Phase.Work)?.step
                if (workout.rounds > 1) Text("${workout.rounds} rodadas", style = MaterialTheme.typography.labelLarge)
                workout.steps.forEach { s ->
                    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (s == cur) Icons.Filled.PlayArrow else Icons.Filled.Circle, null, Modifier.size(if (s == cur) 18.dp else 8.dp),
                            tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("${vm.exercise(s.code)?.name ?: s.code} · ${stepLabel(s)}",
                            fontWeight = if (s == cur) FontWeight.Bold else null)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { listDialog = false }) { Text("Fechar") } },
    )
}

@Composable
private fun rememberSaveableBool(initial: Boolean) = androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(initial) }

@Composable
private fun TopBar(engine: PlayerEngine, dark: Boolean, sound: Boolean? = null, onClose: () -> Unit, onSound: () -> Unit = {}, onList: (() -> Unit)? = null) {
    val fg = if (dark) Color.White else Ink
    Column(Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
        // Barra segmentada: um segmento por exercício
        Row(Modifier.fillMaxWidth().height(4.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            val done = engine.doneSegments
            val curWork = engine.phase as? Phase.Work
            repeat(engine.segments) { i ->
                val c = when {
                    i < done -> Accent
                    curWork != null && i == curWork.segment -> Accent.copy(alpha = 0.55f)
                    else -> fg.copy(alpha = 0.15f)
                }
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(c))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose, colors = IconButtonDefaults.iconButtonColors(containerColor = fg.copy(alpha = 0.08f))) {
                Icon(Icons.Filled.Close, "Sair", tint = fg)
            }
            Text(fmtClock(engine.elapsed), style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), color = fg.copy(alpha = 0.6f),
                textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            if (sound != null) IconButton(onClick = onSound, colors = IconButtonDefaults.iconButtonColors(containerColor = fg.copy(alpha = 0.08f))) {
                Icon(if (sound) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff, if (sound) "Desligar som" else "Ligar som", tint = fg)
            }
            if (onList != null) {
                Spacer(Modifier.width(6.dp))
                IconButton(onClick = onList, colors = IconButtonDefaults.iconButtonColors(containerColor = fg.copy(alpha = 0.08f))) {
                    Icon(Icons.Filled.FormatListBulleted, "Lista de exercícios", tint = fg)
                }
            }
        }
    }
}

@Composable
private fun WorkView(
    vm: AppViewModel, engine: PlayerEngine, p: Phase.Work, sound: Boolean,
    onSound: () -> Unit, onClose: () -> Unit, onList: () -> Unit, onPrev: () -> Unit, onNext: () -> Unit, onPause: () -> Unit,
) {
    val ex = vm.exercise(p.step.code)
    var frame by remember(p) { mutableIntStateOf(0) }
    LaunchedEffect(p, engine.paused) {
        val n = ex?.images?.size ?: 0
        while (n > 1 && !engine.paused) { delay(1000); frame = (frame + 1) % n }
    }
    Column(Modifier.fillMaxSize().background(Color.White)) {
        TopBar(engine, dark = false, sound = sound, onClose = onClose, onSound = onSound, onList = onList)
        // Kcal e rodada
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFFF1F4FB)) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LocalFireDepartment, null, tint = Color(0xFFFF6B3D), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${engine.kcal(vm.data.value.profile.currentWeight ?: 70f)} kcal", color = Ink, style = MaterialTheme.typography.labelLarge)
                }
            }
            Spacer(Modifier.weight(1f))
            if (p.rounds > 1) Text("Rodada ${p.round} de ${p.rounds}", color = InkSoft, style = MaterialTheme.typography.labelLarge)
        }
        // Animação do exercício
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
            Crossfade(frame, animationSpec = tween(300), label = "frame") { f ->
                ExerciseThumb(ex, Modifier.fillMaxSize(), frame = f, contentScale = ContentScale.Fit)
            }
            if (engine.paused) Surface(shape = CircleShape, color = Ink.copy(alpha = 0.75f)) {
                Text("PAUSADO", color = Color.White, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))
            }
        }
        // Informações e controles
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
            if (p.step.seconds != null) {
                Row(verticalAlignment = Alignment.Bottom) {
                    val r = engine.remaining
                    Text(if (r >= 60) fmtClock(r) else "$r", style = NumberStyle.copy(fontSize = 64.sp), color = Ink)
                    if (r < 60) Text(" s", style = MaterialTheme.typography.headlineSmall, color = Ink, modifier = Modifier.padding(bottom = 12.dp))
                }
            } else {
                Text("${p.step.reps} repetições" + if (p.step.weight > 0) " · ${fmtWeight(p.step.weight)} kg" else "",
                    style = MaterialTheme.typography.headlineSmall, color = Accent)
                Text("Série ${p.set} de ${p.sets}", style = MaterialTheme.typography.titleMedium, color = InkSoft)
            }
            Text(ex?.name ?: p.step.code, style = MaterialTheme.typography.headlineSmall, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (p.step.note.isNotBlank()) Text(p.step.note, style = MaterialTheme.typography.bodySmall, color = InkSoft, maxLines = 3, overflow = TextOverflow.Ellipsis)
            else ex?.tip?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = InkSoft, maxLines = 2) }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                FilledIconButton(onClick = onPrev, modifier = Modifier.size(52.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFFF1F4FB), contentColor = Ink)) {
                    Icon(Icons.Filled.SkipPrevious, "Anterior")
                }
                if (p.step.seconds != null) {
                    FilledIconButton(onClick = onPause, modifier = Modifier.size(72.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = Accent, contentColor = Color.White)) {
                        Icon(if (engine.paused) Icons.Filled.PlayArrow else Icons.Filled.Pause, if (engine.paused) "Continuar" else "Pausar", Modifier.size(36.dp))
                    }
                } else {
                    Button(onClick = onNext, modifier = Modifier.height(60.dp).weight(1f).padding(horizontal = 14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color.White)) {
                        Icon(Icons.Filled.Check, null); Spacer(Modifier.width(6.dp)); Text("Série concluída", style = MaterialTheme.typography.titleMedium)
                    }
                }
                FilledIconButton(onClick = onNext, modifier = Modifier.size(52.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFFF1F4FB), contentColor = Ink)) {
                    Icon(Icons.Filled.SkipNext, "Próximo")
                }
            }
        }
    }
}

@Composable
private fun RestView(vm: AppViewModel, engine: PlayerEngine, label: String, next: Step, nextSet: Int, nextSets: Int,
                     onClose: () -> Unit, onAdd: () -> Unit, onSkip: () -> Unit) {
    val ex = vm.exercise(next.code)
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(NavyGradient))) {
        TopBar(engine, dark = true, onClose = onClose)
        Column(Modifier.weight(1f).fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(label, style = MaterialTheme.typography.titleLarge, color = Color.White.copy(alpha = 0.75f), letterSpacing = 3.sp)
            Spacer(Modifier.height(8.dp))
            Box(contentAlignment = Alignment.Center) {
                val total = (engine.phase.seconds ?: 1).coerceAtLeast(engine.remaining)
                ProgressRing(engine.remaining / total.toFloat(), size = 200, stroke = 16f, color = Color(0xFF4A82FF))
                Text("${engine.remaining}", style = NumberStyle.copy(fontSize = 72.sp), color = Color.White)
            }
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onAdd, colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)) { Text("+${if (label == "DESCANSO") 20 else 10} s") }
                Button(onClick = onSkip, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Ink)) {
                    Text("Pular"); Spacer(Modifier.width(4.dp)); Icon(Icons.Filled.SkipNext, null, Modifier.size(18.dp))
                }
            }
        }
        // Próximo exercício
        Surface(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp), shape = RoundedCornerShape(22.dp), color = Color.White.copy(alpha = 0.08f)) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                ExerciseThumb(ex, Modifier.size(76.dp).clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.Fit)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("PRÓXIMO" + if (nextSets > 1) " · SÉRIE $nextSet DE $nextSets" else "", style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF8FB0FF), fontWeight = FontWeight.Bold)
                    Text(ex?.name ?: next.code, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(stepLabel(next), style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                }
            }
        }
    }
}

@Composable
private fun Summary(vm: AppViewModel, w: Workout, engine: PlayerEngine, weight: Float, saved: Boolean, onDone: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(NavyGradient)).statusBarsPadding().navigationBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(0.6f))
        Box(Modifier.size(120.dp).clip(CircleShape).background(Color(0xFF4A82FF).copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.EmojiEvents, null, tint = Color(0xFFFFC94A), modifier = Modifier.size(72.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text("Treino concluído!", style = MaterialTheme.typography.headlineMedium, color = Color.White)
        Text(w.title, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.75f), textAlign = TextAlign.Center)
        Spacer(Modifier.height(28.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            SummaryStat(Icons.Filled.Timer, fmtClock(engine.elapsed), "tempo")
            SummaryStat(Icons.Filled.LocalFireDepartment, "${engine.kcal(weight)}", "kcal")
            SummaryStat(Icons.Filled.FitnessCenter, "${engine.exercisesDone}", "exercícios")
        }
        Spacer(Modifier.weight(1f))
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Ink)) {
            Text(if (saved) "Concluir" else "Concluir e salvar", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun SummaryStat(icon: androidx.compose.ui.graphics.vector.ImageVector, value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = Color(0xFF8FB0FF))
        Text(value, style = NumberStyle, color = Color.White)
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
    }
}
