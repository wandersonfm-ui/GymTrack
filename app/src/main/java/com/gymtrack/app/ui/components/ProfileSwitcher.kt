package com.gymtrack.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.gymtrack.app.data.AppData
import com.gymtrack.app.data.AppViewModel
import com.gymtrack.app.data.Store

private val avatarColors = listOf(Color(0xFFB8F34A), Color(0xFF8B7BFF), Color(0xFF5AD1FF), Color(0xFFFF8FA3), Color(0xFFFFC145), Color(0xFF3FC1A5))

fun AppData.displayName() = profile.name.trim().ifBlank { "Sem nome" }

@Composable
fun UserAvatar(user: AppData, index: Int, size: Int = 44) {
    val c = avatarColors[index.mod(avatarColors.size)]
    Box(Modifier.size(size.dp).clip(CircleShape).background(c), contentAlignment = Alignment.Center) {
        Text(user.profile.name.trim().take(1).uppercase().ifBlank { "?" }, color = Color(0xFF14210A),
            style = if (size >= 44) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall)
    }
}

/** Lista de perfis salvos: trocar, criar e excluir. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSwitcherSheet(vm: AppViewModel, store: Store, onDismiss: () -> Unit) {
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<AppData?>(null) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
            Text("Perfis", style = MaterialTheme.typography.titleLarge)
            Text("Cada perfil tem seus próprios dados, fichas, agenda e evolução de peso.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            store.users.forEachIndexed { i, u ->
                val active = u.id == store.activeId
                Surface(
                    onClick = { vm.switchUser(u.id); onDismiss() },
                    shape = RoundedCornerShape(18.dp),
                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        UserAvatar(u, i)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(u.displayName(), style = MaterialTheme.typography.titleMedium)
                            val n = u.plans.values.count { it.items.isNotEmpty() }
                            Text(listOfNotNull(
                                u.profile.currentWeight?.let { "${fmtWeight(it)} kg" },
                                u.profile.goal.ifBlank { null },
                                "$n dias com ficha",
                            ).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (active) Icon(Icons.Filled.CheckCircle, "Ativo", tint = MaterialTheme.colorScheme.primary)
                        if (store.users.size > 1) IconButton(onClick = { deleting = u }) { Icon(Icons.Filled.DeleteOutline, "Excluir perfil") }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { creating = true }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                Icon(Icons.Filled.PersonAdd, null); Spacer(Modifier.width(8.dp)); Text("Adicionar perfil")
            }
        }
    }
    if (creating) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { creating = false },
            title = { Text("Novo perfil") },
            text = { OutlinedTextField(name, { name = it }, label = { Text("Nome") }, singleLine = true) },
            confirmButton = { Button(onClick = { vm.addUser(name); creating = false; onDismiss() }, enabled = name.isNotBlank()) { Text("Criar") } },
            dismissButton = { TextButton(onClick = { creating = false }) { Text("Cancelar") } },
        )
    }
    deleting?.let { u ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Excluir ${u.displayName()}?") },
            text = { Text("Todos os dados deste perfil (fichas, agenda e pesos) serão apagados deste aparelho.") },
            confirmButton = { TextButton(onClick = { vm.deleteUser(u.id); deleting = null }) { Text("Excluir", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancelar") } },
        )
    }
}
