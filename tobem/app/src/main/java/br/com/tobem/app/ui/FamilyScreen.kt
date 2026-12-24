package br.com.tobem.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.tobem.app.data.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.util.Locale

class FamilyActions(
    val onAdd: () -> Unit = {},
    val onEdit: (Person) -> Unit = {},
    val onCode: (Person) -> Unit = {},
    val onPause: (Person, LocalDate?) -> Unit = { _, _ -> },
    val onSignOut: () -> Unit = {},
    val onAllowNotifications: () -> Unit = {},
)

private val ptBr: Locale = Locale.forLanguageTag("pt-BR")

@Composable
fun FamilyScreen(
    people: List<PersonState>, now: Instant, whatsappActive: Boolean, actions: FamilyActions,
    notificationsBlocked: Boolean = false, message: String? = null, pushReady: Boolean = true,
) {
    var pausing by remember { mutableStateOf<Person?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Minha família", Modifier.weight(1f), fontSize = 28.sp, fontWeight = FontWeight.Bold)
            TextButton(actions.onSignOut) { Text("Sair", fontSize = 16.sp) }
        }
        if (message != null) Notice(message)
        if (!pushReady) Notice("Este celular ainda não está pronto para receber avisos. Confira a internet e abra o app de novo.")
        if (notificationsBlocked) {
            Notice("As notificações estão desligadas. Você não vai receber os avisos.")
            Button(actions.onAllowNotifications) { Text("Ligar notificações") }
        }
        if (people.isEmpty()) Text("Cadastre a pessoa de quem você quer cuidar. Depois, conecte o celular dela com um código.",
            fontSize = 18.sp, lineHeight = 26.sp)
        people.forEach { PersonCard(it, now, actions, onPause = { pausing = it.person }) }
        OutlinedButton(actions.onAdd, Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Icon(Icons.Rounded.Add, null)
            Text("Cadastrar pessoa", Modifier.padding(start = 8.dp), fontSize = 18.sp)
        }
        if (!whatsappActive) Text(WHATSAPP_OFF, fontSize = 15.sp, lineHeight = 21.sp)
        Text(SAMU, fontSize = 15.sp, lineHeight = 21.sp)
    }
    pausing?.let { p ->
        PauseDialog(now.atZone(p.zone).toLocalDate(), { pausing = null }) { until -> pausing = null; actions.onPause(p, until) }
    }
}

const val WHATSAPP_OFF = "O WhatsApp ainda não está ativo neste teste. Por enquanto, só você recebe o aviso, por notificação."

@Composable
private fun Notice(text: String) = Text(text,
    Modifier.fillMaxWidth().background(Amber, RoundedCornerShape(16.dp)).padding(16.dp), AmberInk, 17.sp, lineHeight = 24.sp)

@Composable
private fun PersonCard(state: PersonState, now: Instant, actions: FamilyActions, onPause: () -> Unit) {
    val p = state.person
    val local = now.atZone(p.zone)
    val today = local.toLocalDate()
    val day = state.on(today)
    val pausedUntil = p.pausedUntil?.takeIf { it >= today }
    Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), Arrangement.spacedBy(12.dp)) {
            Text(p.name, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            if (!p.paired) {
                Text("Este celular ainda não foi conectado, então não há avisos.", fontSize = 17.sp, lineHeight = 24.sp)
                Button({ actions.onCode(p) }, Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text("Conectar o celular de ${p.name}", fontSize = 17.sp)
                }
            } else {
                val at = day.checkedInAt?.atZone(p.zone)
                when {
                    at != null -> Text("Tocou às ${hourText(at.hour * 60 + at.minute)}", fontSize = 22.sp, color = Green, fontWeight = FontWeight.SemiBold)
                    day.alerted -> Notice("Ainda não tocou hoje. Ligue para ${p.name}.")
                    else -> Text("Ainda não tocou hoje", fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    for (i in 6L downTo 0L) DayMark(today.minusDays(i), state.on(today.minusDays(i)))
                }
                if (pausedUntil != null) Text("Avisos em pausa: volta em ${dayMonth(pausedUntil.plusDays(1))}", fontSize = 17.sp)
                else Text("Horário: até ${hourText(p.deadlineMin)}. Se não tocar, avisamos às ${hourText(p.deadlineMin + 60)}.", fontSize = 17.sp, lineHeight = 24.sp)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton({ actions.onEdit(p) }) { Text("Editar", fontSize = 16.sp) }
                if (p.paired) {
                    if (pausedUntil != null) TextButton({ actions.onPause(p, null) }) { Text("Encerrar pausa", fontSize = 16.sp) }
                    else TextButton(onPause) { Text("Pausar", fontSize = 16.sp) }
                    TextButton({ actions.onCode(p) }) { Text("Trocar celular", fontSize = 16.sp) }
                }
            }
        }
    }
}

@Composable
private fun DayMark(date: LocalDate, day: DayState) {
    val name = date.dayOfWeek.getDisplayName(TextStyle.FULL, ptBr)
    val tapped = day.checkedInAt != null
    Column(
        Modifier.clearAndSetSemantics { contentDescription = "$name: " + if (tapped) "tocou" else "não tocou"; testTag = "dia" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(name.first().uppercase(), fontSize = 15.sp)
        val (icon, background, ink) = when {
            tapped -> Triple(Icons.Rounded.Check, Green, Color.White)
            day.alerted -> Triple(Icons.Rounded.PriorityHigh, Amber, AmberInk)
            else -> Triple(Icons.Rounded.Remove, Color(0xFFECE8DD), Ink)
        }
        Box(Modifier.padding(top = 4.dp).size(34.dp).background(background, CircleShape), Alignment.Center) {
            Icon(icon, null, Modifier.size(20.dp), ink)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PauseDialog(today: LocalDate, onDismiss: () -> Unit, onConfirm: (LocalDate) -> Unit) {
    val picker = rememberDatePickerState(selectableDates = object : SelectableDates {
        override fun isSelectableDate(utcTimeMillis: Long) = dateOf(utcTimeMillis) >= today
        override fun isSelectableYear(year: Int) = year in today.year..today.year + 1
    })
    DatePickerDialog(onDismiss,
        confirmButton = { TextButton({ onConfirm(dateOf(picker.selectedDateMillis!!)) }, enabled = picker.selectedDateMillis != null) { Text("Pausar") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancelar") } }) {
        DatePicker(picker, title = { Text("Último dia sem avisos", Modifier.padding(start = 24.dp, top = 16.dp)) }, showModeToggle = false)
    }
}

private fun dateOf(utcMillis: Long): LocalDate = Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()

@Composable
fun CodeDialog(name: String, code: String, onDismiss: () -> Unit) = AlertDialog(onDismiss,
    confirmButton = { TextButton(onDismiss) { Text("Fechar") } },
    title = { Text("Código de $name") },
    text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(code.chunked(3).joinToString(" "), fontSize = 44.sp, fontWeight = FontWeight.Bold, color = Green)
            Text("No celular de $name, abra o Tô bem, toque em “Quero avisar que estou bem” e digite este código. Ele vale por 24 horas e só funciona uma vez.",
                fontSize = 17.sp, lineHeight = 24.sp)
        }
    })
