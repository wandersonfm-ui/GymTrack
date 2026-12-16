package com.gymtrack.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gymtrack.app.data.Exercise
import com.gymtrack.app.ui.components.*
import java.text.Normalizer

private fun String.norm() = Normalizer.normalize(lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}"), "")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisePickerScreen(
    title: String,
    exercises: List<Exercise>,
    onBack: () -> Unit,
    onInfo: (Exercise) -> Unit,
    onPick: ((Exercise) -> Unit)?,
) {
    var query by remember { mutableStateOf("") }
    var group by remember { mutableStateOf<String?>(null) }
    val groups = remember(exercises) { exercises.map { it.group }.distinct() }
    val filtered = remember(query, group, exercises) {
        val q = query.norm()
        exercises.filter { e ->
            (group == null || e.group == group) &&
                (q.isBlank() || listOf(e.name, e.equipment, e.code, e.group).plus(e.primaryMuscles).any { it.norm().contains(q) })
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Column { Text(title); Text("${exercises.size} exercícios no catálogo", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) } },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
            )
        },
    ) { pad ->
        Column(Modifier.padding(pad)) {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, "Limpar") } },
                placeholder = { Text("Buscar exercício ou músculo") },
                singleLine = true,
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(selected = group == null, onClick = { group = null }, label = { Text("Todos") }) }
                items(groups) { g ->
                    FilterChip(selected = group == g, onClick = { group = if (group == g) null else g }, label = { Text(g) },
                        leadingIcon = { Icon(groupIcon(g), null, Modifier.size(16.dp), tint = groupColor(g)) })
                }
            }
            LazyColumn(contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered, key = { it.code }) { ex ->
                    AppCard(onClick = { onPick?.invoke(ex) ?: onInfo(ex) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GroupAvatar(ex.group)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(ex.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(ex.equipment, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CodeBadge(ex.code)
                                    Spacer(Modifier.width(6.dp))
                                    Text(ex.primaryMuscles.joinToString(), style = MaterialTheme.typography.labelMedium,
                                        color = groupColor(ex.group), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            IconButton(onClick = { onInfo(ex) }) { Icon(Icons.Outlined.Info, "Como executar") }
                            if (onPick != null) FilledTonalIconButton(onClick = { onPick(ex) }) { Icon(Icons.Filled.Add, "Adicionar") }
                        }
                    }
                }
                if (filtered.isEmpty()) item { EmptyState(Icons.Filled.SearchOff, "Nada encontrado", "Tente outro termo ou grupo muscular.") }
            }
        }
    }
}
