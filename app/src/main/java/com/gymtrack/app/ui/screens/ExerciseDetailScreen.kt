package com.gymtrack.app.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.gymtrack.app.data.Exercise
import com.gymtrack.app.ui.components.*
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExerciseDetailScreen(ex: Exercise, onBack: () -> Unit, onAdd: (() -> Unit)? = null) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Como executar") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
            )
        },
        floatingActionButton = {
            if (onAdd != null) ExtendedFloatingActionButton(onClick = onAdd, icon = { Icon(Icons.Filled.Add, null) }, text = { Text("Adicionar à ficha") })
        },
    ) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 96.dp)) {
            ExerciseAnimation(ex)
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                GroupAvatar(ex.group)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(ex.name, style = MaterialTheme.typography.headlineSmall)
                    Text(ex.group, color = groupColor(ex.group), style = MaterialTheme.typography.labelLarge)
                }
            }
            Spacer(Modifier.height(12.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CodeBadge(ex.code)
                StatPill(Icons.Filled.FitnessCenter, ex.equipment)
                StatPill(Icons.Filled.Speed, ex.level)
                StatPill(Icons.Filled.Hub, ex.mechanic)
            }

            SectionTitle("Músculos desenvolvidos", Modifier.padding(top = 16.dp))
            AppCard {
                MuscleMap(ex.primaryMuscles, ex.secondaryMuscles)
                Spacer(Modifier.height(12.dp))
                MuscleList("Principais", ex.primaryMuscles, MaterialTheme.colorScheme.primary)
                if (ex.secondaryMuscles.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    MuscleList("Secundários", ex.secondaryMuscles, MaterialTheme.colorScheme.secondary)
                }
            }

            SectionTitle("Passo a passo", Modifier.padding(top = 16.dp))
            AppCard {
                ex.steps.forEachIndexed { i, s ->
                    Row(Modifier.padding(vertical = 6.dp)) {
                        Box(
                            Modifier.size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) { Text("${i + 1}", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold) }
                        Spacer(Modifier.width(12.dp))
                        Text(s, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(top = 3.dp))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                Row(Modifier.padding(16.dp)) {
                    Icon(Icons.Filled.Lightbulb, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Spacer(Modifier.width(12.dp))
                    Text(ex.tip, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Imagens e dados musculares: Free Exercise DB (domínio público).",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MuscleList(title: String, items: List<String>, color: Color) {
    Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(4.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach {
            Text(
                it, style = MaterialTheme.typography.labelLarge, color = color,
                modifier = Modifier.clip(CircleShape).background(color.copy(alpha = 0.15f)).padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

/** Alterna entre as fotos de posição inicial e final para simular o movimento. */
@Composable
fun ExerciseAnimation(ex: Exercise) {
    val urls = ex.imageUrls
    var frame by remember { mutableIntStateOf(0) }
    LaunchedEffect(ex.code) {
        while (urls.size > 1) { delay(1100); frame = (frame + 1) % urls.size }
    }
    Box(
        Modifier.fillMaxWidth().aspectRatio(1.45f).clip(RoundedCornerShape(24.dp)).background(Color.White),
        contentAlignment = Alignment.Center,
    ) {
        if (urls.isEmpty()) {
            Column(Modifier.fillMaxSize().background(groupColor(ex.group).copy(alpha = 0.18f)),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(if (ex.code == "CAR-05") Icons.Filled.Pool else groupIcon(ex.group), null,
                    tint = groupColor(ex.group), modifier = Modifier.size(72.dp))
                Spacer(Modifier.height(8.dp))
                Text(ex.name, style = MaterialTheme.typography.titleMedium, color = Color.Black.copy(alpha = 0.75f))
            }
            return@Box
        }
        Crossfade(targetState = frame, animationSpec = tween(350), label = "frame") { f ->
            SubcomposeAsyncImage(
                model = urls.getOrNull(f),
                contentDescription = ex.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
                loading = { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() } },
                error = {
                    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(Icons.Filled.WifiOff, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        Text("Conecte-se à internet para ver a demonstração", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
            )
        }
        if (urls.size > 1) {
            Row(Modifier.align(Alignment.BottomCenter).padding(10.dp)) {
                urls.indices.forEach { i ->
                    Box(Modifier.padding(3.dp).size(if (i == frame) 18.dp else 7.dp, 7.dp).clip(CircleShape)
                        .background(if (i == frame) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.25f)))
                }
            }
            Text(
                if (frame == 0) "Posição inicial" else "Posição final",
                style = MaterialTheme.typography.labelMedium, color = Color.White,
                modifier = Modifier.align(Alignment.TopStart).padding(10.dp).clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}
