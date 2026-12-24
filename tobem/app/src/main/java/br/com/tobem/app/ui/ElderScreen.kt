package br.com.tobem.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.tobem.app.data.PersonState
import br.com.tobem.app.data.SendState
import java.time.Instant
import kotlinx.coroutines.delay

@Composable
fun ElderScreen(
    state: PersonState, now: Instant, onCheckIn: () -> Unit, onCall: () -> Unit,
    remindersBlocked: Boolean = false, onAllowReminders: () -> Unit = {},
) = Column(Modifier.fillMaxSize()) {
    // Ligar fica fora da rolagem, para estar sempre à vista.
    BoxWithConstraints(Modifier.weight(1f)) {
        val local = now.atZone(state.person.zone)
        val send = state.on(local.toLocalDate()).send
        // Pouco mais da metade do espaço, mas nunca menos que 240dp.
        val buttonHeight = (maxHeight * 0.55f).coerceAtLeast(240.dp)
        Column(
            Modifier.verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(horizontal = 20.dp, vertical = 12.dp),
            Arrangement.SpaceBetween,
        ) {
            val greeting = when (local.hour) { in 5..11 -> "Bom dia"; in 12..17 -> "Boa tarde"; else -> "Boa noite" }
            // Já é grande: cresce com a fonte do sistema só até 40dp, para o botão caber na tela.
            val size = with(LocalDensity.current) { minOf(34.sp.toDp(), 40.dp).toSp() }
            Text("$greeting, ${state.person.name}!", fontSize = size, lineHeight = size * 1.2f, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp))
            when (send) {
                SendState.NONE -> Surface(onCheckIn, Modifier.fillMaxWidth().height(buttonHeight).testTag("to-bem"),
                    shape = RoundedCornerShape(40.dp), color = Green, contentColor = Color.White, shadowElevation = 6.dp) {
                    Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                        // Já é enorme: em dp, para não estourar com a fonte do sistema aumentada.
                        val size = with(LocalDensity.current) { 68.dp.toSp() }
                        Text("TÔ BEM", fontSize = size, lineHeight = size, fontWeight = FontWeight.Black, maxLines = 1)
                        Text("Toque aqui", fontSize = 26.sp, lineHeight = 34.sp, modifier = Modifier.padding(top = 12.dp))
                    }
                }
                SendState.PENDING -> {
                    var slow by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) { delay(4_000); slow = true }
                    if (slow) Status(Icons.Rounded.CloudOff, "Sem internet. Vamos enviar assim que voltar.", Amber, AmberInk, buttonHeight)
                    else Status(null, "Enviando…", GreenSoft, Green, buttonHeight)
                }
                SendState.SENT -> Status(Icons.Rounded.Check, "Pronto! Sua família sabe que você está bem.", GreenSoft, Green, buttonHeight)
            }
            if (remindersBlocked) BigOutlinedButton("Permitir lembretes", onAllowReminders, Modifier.fillMaxWidth().padding(top = 12.dp))
            else Spacer(Modifier.height(1.dp))
        }
    }
    BigOutlinedButton("Ligar para ${state.person.ownerName}", onCall,
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 20.dp).testTag("ligar"), Icons.Rounded.Call)
}

@Composable
private fun Status(icon: ImageVector?, text: String, background: Color, ink: Color, height: androidx.compose.ui.unit.Dp) =
    Surface(Modifier.fillMaxWidth().heightIn(min = height).testTag("to-bem"), RoundedCornerShape(40.dp), background, ink) {
        Column(Modifier.heightIn(min = height).padding(24.dp), Arrangement.Center, Alignment.CenterHorizontally) {
            if (icon != null) Icon(icon, null, Modifier.size(96.dp))
            Text(text, Modifier.padding(top = 16.dp).semantics { liveRegion = LiveRegionMode.Polite },
                fontSize = 30.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
