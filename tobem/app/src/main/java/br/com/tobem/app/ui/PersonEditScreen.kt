package br.com.tobem.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.tobem.app.data.*

private const val STEP = 30
private const val BAD_PHONE = "com DDD, por exemplo 11 99999-0000."

/** Confere o cadastro. Devolve a versão pronta para gravar ou o texto do problema. */
fun validate(p: Person): Pair<Person?, String?> {
    if (p.name.isBlank()) return null to "Escreva o nome da pessoa."
    if (p.ownerName.isBlank()) return null to "Escreva o seu nome."
    val ownerPhone = normalizePhone(p.ownerPhone) ?: return null to "Escreva o seu telefone $BAD_PHONE"
    val contacts = p.contacts.map { c ->
        if (c.name.isBlank()) return null to "Escreva o nome do contato."
        val phone = normalizePhone(c.phone) ?: return null to "Escreva o telefone de ${c.name} $BAD_PHONE"
        if (!c.consent) return null to "Confirme que ${c.name} aceitou receber os avisos."
        c.copy(name = c.name.trim(), phone = phone)
    }
    return p.copy(name = p.name.trim(), ownerName = p.ownerName.trim(), ownerPhone = ownerPhone, contacts = contacts) to null
}

@Composable
fun PersonEditScreen(initial: Person, whatsappActive: Boolean, onSave: (Person) -> Unit, onBack: () -> Unit, busy: Boolean = false, error: String? = null) {
    var p by remember { mutableStateOf(initial) }
    var problem by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(20.dp), Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar") }
            Text(if (initial.id.isEmpty()) "Cadastrar pessoa" else "Editar cadastro", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Field("Nome da pessoa (como você chama)", p.name) { p = p.copy(name = it) }
        Field("Seu nome", p.ownerName) { p = p.copy(ownerName = it) }
        Field("Seu telefone, com DDD", p.ownerPhone, phone = true) { p = p.copy(ownerPhone = it) }

        Section("Tocar todo dia até que horas?")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            FilledTonalIconButton({ p = p.copy(deadlineMin = (p.deadlineMin - STEP).coerceAtLeast(MIN_DEADLINE)) }, Modifier.size(56.dp)) {
                Icon(Icons.Rounded.Remove, "Mais cedo")
            }
            Text(hourText(p.deadlineMin), fontSize = 32.sp, fontWeight = FontWeight.Bold)
            FilledTonalIconButton({ p = p.copy(deadlineMin = (p.deadlineMin + STEP).coerceAtMost(MAX_DEADLINE)) }, Modifier.size(56.dp)) {
                Icon(Icons.Rounded.Add, "Mais tarde")
            }
        }
        Text("Lembretes às ${hourText(p.deadlineMin - 60)} e às ${hourText(p.deadlineMin)}. Se não tocar, avisamos às ${hourText(p.deadlineMin + 60)}.",
            fontSize = 16.sp, lineHeight = 22.sp)
        TimezonePicker(p.timezone) { p = p.copy(timezone = it) }

        Section("Quem mais avisar por WhatsApp (até $MAX_CONTACTS)")
        if (!whatsappActive) Text(WHATSAPP_OFF, fontSize = 15.sp, lineHeight = 21.sp)
        p.contacts.forEachIndexed { i, c ->
            fun edit(new: Contact?) { p = p.copy(contacts = p.contacts.toMutableList().apply { if (new == null) removeAt(i) else set(i, new) }) }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp)) {
                    Field("Nome do contato", c.name) { edit(c.copy(name = it)) }
                    Field("WhatsApp, com DDD", c.phone, phone = true) { edit(c.copy(phone = it)) }
                    Row(Modifier.fillMaxWidth().testTag("aceitou-$i").toggleable(c.consent, role = Role.Checkbox) { edit(c.copy(consent = it)) }
                        .padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(c.consent, null)
                        Text("Esta pessoa aceitou receber os avisos", Modifier.padding(start = 12.dp), fontSize = 16.sp)
                    }
                    TextButton({ edit(null) }) { Icon(Icons.Rounded.Delete, null); Text("Remover contato") }
                }
            }
        }
        if (p.contacts.size < MAX_CONTACTS) OutlinedButton({ p = p.copy(contacts = p.contacts + Contact("", "", false)) }) { Text("Adicionar contato") }

        (problem ?: error)?.let { Text(it, fontSize = 17.sp, lineHeight = 24.sp, color = MaterialTheme.colorScheme.error) }
        BigButton(if (busy) "Salvando…" else "Salvar", {
            val (ready, why) = validate(p)
            problem = why
            if (ready != null) onSave(ready)
        }, Modifier.fillMaxWidth().testTag("salvar"), enabled = !busy)
    }
}

@Composable
private fun Section(text: String) = Text(text, Modifier.padding(top = 8.dp), fontSize = 19.sp, fontWeight = FontWeight.SemiBold)

@Composable
private fun Field(label: String, value: String, phone: Boolean = false, onChange: (String) -> Unit) = OutlinedTextField(
    value, { onChange(it.take(40)) }, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true,
    keyboardOptions = if (phone) KeyboardOptions(keyboardType = KeyboardType.Phone) else KeyboardOptions(KeyboardCapitalization.Words),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimezonePicker(value: String, onChange: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(open, { open = it }) {
        OutlinedTextField(TIMEZONES[value].orEmpty(), {}, Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
            readOnly = true, label = { Text("Horário de") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open) })
        ExposedDropdownMenu(open, { open = false }) {
            TIMEZONES.forEach { (id, name) -> DropdownMenuItem({ Text(name) }, { onChange(id); open = false }) }
        }
    }
}
