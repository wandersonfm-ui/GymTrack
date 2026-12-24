package br.com.tobem.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun StartScreen(onElder: () -> Unit, onOwner: () -> Unit, busy: Boolean = false, error: String? = null) = Column(
    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
    verticalArrangement = Arrangement.spacedBy(20.dp, androidx.compose.ui.Alignment.CenterVertically),
) {
    Text("Tô bem", fontSize = 48.sp, lineHeight = 56.sp, fontWeight = FontWeight.Bold, color = Green)
    Text("Um toque por dia avisa a família que está tudo bem.", fontSize = 24.sp, lineHeight = 32.sp)
    BigButton("Quero avisar que estou bem", onElder, Modifier.fillMaxWidth().padding(top = 16.dp), enabled = !busy)
    BigOutlinedButton("Quero cuidar de alguém", onOwner, Modifier.fillMaxWidth())
    if (error != null) Text(error, fontSize = 22.sp, lineHeight = 28.sp, color = MaterialTheme.colorScheme.error)
    Text(SAMU, fontSize = 22.sp, lineHeight = 28.sp)
}

@Composable
fun CodeScreen(busy: Boolean, error: String?, onSubmit: (String) -> Unit, onBack: () -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), Arrangement.spacedBy(20.dp)) {
        IconButton(onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar") }
        Text("Digite o código que a sua família passou", fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            code, { code = it.filter(Char::isDigit).take(6) }, Modifier.fillMaxWidth().testTag("codigo"),
            textStyle = TextStyle(fontSize = 44.sp, letterSpacing = 6.sp, textAlign = TextAlign.Center, color = Ink),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), singleLine = true,
        )
        if (error != null) Text(error, fontSize = 22.sp, lineHeight = 28.sp, color = MaterialTheme.colorScheme.error)
        BigButton(if (busy) "Conectando…" else "Conectar", { onSubmit(code) }, Modifier.fillMaxWidth(), enabled = code.length == 6 && !busy)
    }
}
