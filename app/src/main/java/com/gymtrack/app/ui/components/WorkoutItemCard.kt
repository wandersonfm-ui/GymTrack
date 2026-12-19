package com.gymtrack.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gymtrack.app.data.Exercise
import com.gymtrack.app.data.WorkoutItem

fun seriesText(ex: Exercise?, item: WorkoutItem): String = when {
    ex?.group == "Cardio" -> "${item.reps} min"
    ex?.timed == true -> "${item.sets} × ${item.reps} s"
    else -> "${item.sets} × ${item.reps}"
}

/**
 * Cartão de um exercício da ficha.
 * - Com [checked] != null mostra uma caixa de seleção (modo treino/agenda).
 * - Com [onEdit]/[onDelete] mostra ações de edição (modo ficha).
 */
@Composable
fun WorkoutItemCard(
    ex: Exercise?,
    item: WorkoutItem,
    onHowTo: () -> Unit,
    checked: Boolean? = null,
    onCheck: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
) {
    val group = ex?.group ?: "Outro"
    val bg by animateColorAsState(
        if (checked == true) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer, label = "bg",
    )
    var menu by remember { mutableStateOf(false) }
    Card(
        onClick = { onCheck?.invoke() ?: onEdit?.invoke() ?: onHowTo() },
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (checked != null) {
                    Checkbox(checked = checked, onCheckedChange = { onCheck?.invoke() })
                } else GroupAvatar(group)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        ex?.name ?: item.exerciseCode, style = MaterialTheme.typography.titleMedium,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                        textDecoration = if (checked == true) TextDecoration.LineThrough else null,
                    )
                    Text(ex?.equipment ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (onEdit != null || onDelete != null) {
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "Opções") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            onEdit?.let { DropdownMenuItem(text = { Text("Editar") }, leadingIcon = { Icon(Icons.Filled.Edit, null) }, onClick = { menu = false; it() }) }
                            onMoveUp?.let { DropdownMenuItem(text = { Text("Mover para cima") }, leadingIcon = { Icon(Icons.Filled.ArrowUpward, null) }, onClick = { menu = false; it() }) }
                            onMoveDown?.let { DropdownMenuItem(text = { Text("Mover para baixo") }, leadingIcon = { Icon(Icons.Filled.ArrowDownward, null) }, onClick = { menu = false; it() }) }
                            onDelete?.let { DropdownMenuItem(text = { Text("Remover") }, leadingIcon = { Icon(Icons.Filled.Delete, null) }, onClick = { menu = false; it() }) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    CodeBadge(item.equipmentCode.ifBlank { item.exerciseCode })
                    StatPill(Icons.Filled.Repeat, seriesText(ex, item))
                    if (item.weight > 0f) StatPill(Icons.Filled.FitnessCenter, "${fmtWeight(item.weight)} kg")
                    else if (item.restSec > 0) StatPill(Icons.Filled.Timer, "${item.restSec}s")
                }
                FilledTonalButton(onClick = onHowTo, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                    Icon(Icons.Outlined.PlayCircle, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Como fazer")
                }
            }
            if (item.notes.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text("📝 ${item.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
