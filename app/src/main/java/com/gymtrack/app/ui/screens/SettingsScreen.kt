package com.gymtrack.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.gymtrack.app.data.AppViewModel
import com.gymtrack.app.data.Store
import com.gymtrack.app.data.ThemeMode
import com.gymtrack.app.ui.components.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: AppViewModel, store: Store, onBack: () -> Unit) {
    val data = store.active
    var switcher by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ajustes") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
            )
        },
    ) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle("Aparência")
            AppCard {
                Text("Tema", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    val icons = mapOf(ThemeMode.SYSTEM to Icons.Filled.BrightnessAuto, ThemeMode.LIGHT to Icons.Filled.LightMode, ThemeMode.DARK to Icons.Filled.DarkMode)
                    ThemeMode.entries.forEachIndexed { i, t ->
                        SegmentedButton(
                            selected = store.theme == t, onClick = { vm.setTheme(t) },
                            shape = SegmentedButtonDefaults.itemShape(i, ThemeMode.entries.size),
                            icon = { Icon(icons.getValue(t), null, Modifier.size(18.dp)) },
                        ) { Text(t.label) }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("\"Sistema\" acompanha o modo claro/escuro do celular.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            SectionTitle("Semana de treino · ${data.displayName()}")
            AppCard {
                SwitchRow(Icons.Filled.Event, "Treinar aos sábados",
                    if (data.trainSaturday) "Sábado entra na semana de treino" else "Sábado é dia de folga", data.trainSaturday) { vm.setTrainSaturday(it) }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                SwitchRow(Icons.Filled.EventAvailable, "Treinar aos domingos",
                    if (data.trainSunday) "Domingo entra na semana de treino" else "Domingo é dia de folga", data.trainSunday) { vm.setTrainSunday(it) }
                Spacer(Modifier.height(6.dp))
                Text("Ao desativar um dia, a ficha dele fica guardada e volta se você ativar de novo. " +
                    "Os modelos prontos só usam os dias ativos.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            SectionTitle("Perfis")
            AppCard(onClick = { switcher = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(data, store.users.indexOfFirst { it.id == data.id })
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(data.displayName(), style = MaterialTheme.typography.titleMedium)
                        Text("${store.users.size} ${if (store.users.size == 1) "perfil salvo" else "perfis salvos"} · toque para trocar ou adicionar",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Filled.ChevronRight, null)
                }
            }

            SectionTitle("Sobre")
            AppCard {
                Text("GymTrack 2.0", style = MaterialTheme.typography.titleSmall)
                Text("${vm.exercises.size} exercícios · ${vm.templates.size} modelos prontos. Imagens e dados musculares: Free Exercise DB (domínio público). " +
                    "Os dados ficam salvos apenas neste aparelho.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (switcher) ProfileSwitcherSheet(vm, store) { switcher = false }
}

@Composable
private fun SwitchRow(icon: ImageVector, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
