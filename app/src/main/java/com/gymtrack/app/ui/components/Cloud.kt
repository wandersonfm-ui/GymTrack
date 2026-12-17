package com.gymtrack.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.gymtrack.app.data.Store
import com.gymtrack.app.data.cloud.RemoteDoc
import com.gymtrack.app.data.cloud.SyncState
import com.gymtrack.app.data.cloud.SyncStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private fun fmtTime(ms: Long): String =
    Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd/MM 'às' HH:mm"))

fun SyncState.statusText(): String = when (status) {
    SyncStatus.SIGNED_OUT -> "Dados salvos apenas neste aparelho"
    SyncStatus.SIGNING_IN -> "Entrando…"
    SyncStatus.SYNCING -> "Sincronizando…"
    SyncStatus.SYNCED -> "Sincronizado" + (lastSync?.let { " em ${fmtTime(it)}" } ?: "")
    SyncStatus.PENDING -> if (conflict != null) "Aguardando sua escolha" else "Alterações pendentes de envio"
    SyncStatus.ERROR -> "Erro na sincronização"
}

fun SyncState.statusIcon(): ImageVector = when (status) {
    SyncStatus.SIGNED_OUT -> Icons.Filled.CloudOff
    SyncStatus.SIGNING_IN, SyncStatus.SYNCING -> Icons.Filled.CloudSync
    SyncStatus.SYNCED -> Icons.Filled.CloudDone
    SyncStatus.PENDING -> Icons.Filled.CloudUpload
    SyncStatus.ERROR -> Icons.Filled.ErrorOutline
}

/** Botão no estilo "Entrar com o Google". */
@Composable
fun GoogleButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick, enabled = enabled, modifier = modifier.height(52.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF1F1F1F)),
    ) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(Color(0xFF4285F4)), contentAlignment = Alignment.Center) {
            Text("G", color = Color.White, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Text("Entrar com o Google", fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun AccountAvatar(name: String, photoUrl: String?, size: Int = 48) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
        Text(name.trim().take(1).uppercase().ifBlank { "?" }, style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer)
        if (photoUrl != null) AsyncImage(photoUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

/** Cartão "Conta Google e nuvem" (Ajustes). [configured] = app compilado com o projeto Firebase. */
@Composable
fun CloudCard(configured: Boolean, state: SyncState, onSignIn: () -> Unit, onSignOut: () -> Unit, onSyncNow: () -> Unit) {
    AppCard {
        if (!configured) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CloudOff, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(12.dp))
                Text("A nuvem ainda não foi configurada nesta versão do app. Os dados ficam salvos apenas neste aparelho.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@AppCard
        }
        val user = state.user
        if (user == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Cloud, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Salve seus dados online", style = MaterialTheme.typography.titleMedium)
                    Text("Entre com sua conta Google para guardar perfis, fichas, agenda, medidas e fotos na nuvem e usar em outro celular.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(12.dp))
            GoogleButton(onSignIn, Modifier.fillMaxWidth(), enabled = state.status != SyncStatus.SIGNING_IN)
            if (state.status == SyncStatus.SIGNING_IN) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp))
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AccountAvatar(user.name, user.photoUrl)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(user.name.ifBlank { "Conta Google" }, style = MaterialTheme.typography.titleMedium)
                    Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(12.dp))
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    val tint = when (state.status) {
                        SyncStatus.SYNCED -> MaterialTheme.colorScheme.primary
                        SyncStatus.ERROR -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.secondary
                    }
                    Icon(state.statusIcon(), null, tint = tint)
                    Spacer(Modifier.width(10.dp))
                    Text(state.statusText(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    if (state.status == SyncStatus.SYNCING) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onSyncNow, modifier = Modifier.weight(1f), enabled = state.status != SyncStatus.SYNCING) {
                    Icon(Icons.Filled.Sync, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Sincronizar")
                }
                OutlinedButton(onClick = onSignOut, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Logout, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Sair")
                }
            }
        }
        state.message?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

/** Primeiro login com dados nos dois lados: o usuário escolhe quais manter. */
@Composable
fun CloudConflictDialog(local: Store, remote: RemoteDoc, remoteStore: Store?, onUseCloud: () -> Unit, onUseDevice: () -> Unit) {
    fun Store.summary() = "${users.size} ${if (users.size == 1) "perfil" else "perfis"} (${users.joinToString { it.profile.name.ifBlank { "sem nome" } }}) · " +
        "${users.sumOf { u -> u.plans.values.sumOf { it.items.size } }} exercícios nas fichas · ${users.sumOf { it.progress.size }.let { n -> "$n ${if (n == 1) "registro" else "registros"} de corpo" }}"
    AlertDialog(
        onDismissRequest = {},
        icon = { Icon(Icons.Filled.CloudSync, null) },
        title = { Text("Qual versão dos dados manter?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Sua conta já tem dados salvos na nuvem, e este aparelho também tem dados.")
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                    Column(Modifier.padding(10.dp)) {
                        Text("Na nuvem · salvo em ${fmtTime(remote.updatedAt)}", style = MaterialTheme.typography.labelLarge)
                        Text(remoteStore?.summary() ?: "—", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                    Column(Modifier.padding(10.dp)) {
                        Text("Neste aparelho", style = MaterialTheme.typography.labelLarge)
                        Text(local.summary(), style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text("A versão que você não escolher será substituída.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { Button(onClick = onUseCloud) { Text("Usar os da nuvem") } },
        dismissButton = { TextButton(onClick = onUseDevice) { Text("Manter os deste aparelho") } },
    )
}
