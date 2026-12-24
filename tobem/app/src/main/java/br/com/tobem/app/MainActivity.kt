package br.com.tobem.app

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.tobem.app.data.*
import br.com.tobem.app.notify.canNotify
import br.com.tobem.app.ui.*
import java.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as TobemApp).repository
        setContent { TobemTheme { Surface(Modifier.fillMaxSize()) { App(this, repository) } } }
    }

    fun dial(phone: String) = runCatching { startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null))) }

    fun openNotificationSettings() =
        startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
}

@Composable
private fun App(activity: MainActivity, repository: TobemRepository) {
    val session by repository.session.collectAsStateWithLifecycle()
    val people by repository.people.collectAsStateWithLifecycle()
    val pushReady by repository.pushReady.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var enteringCode by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Person?>(null) }
    var code by remember { mutableStateOf<Pair<Person, String>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var now by remember { mutableStateOf(Instant.now()) }
    var notificationsOn by remember { mutableStateOf(canNotify(activity)) }

    // Vira o dia e atualiza a hora com o app aberto, e ao voltar para ele.
    LaunchedEffect(Unit) { while (true) { delay(20_000); now = Instant.now() } }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        now = Instant.now()
        notificationsOn = canNotify(activity)
        scope.launch { repository.refreshPush() }
    }

    fun run(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try { block() } catch (e: UserError) { error = e.message } finally { busy = false }
        }
    }
    val offline = "Sem internet. A mudança vai ser enviada quando a conexão voltar."

    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsOn = canNotify(activity)
        // Depois de duas recusas o Android não pergunta mais: só pelos ajustes.
        if (!granted) activity.openNotificationSettings()
    }
    val allowNotifications = {
        if (Build.VERSION.SDK_INT >= 33) askPermission.launch(Manifest.permission.POST_NOTIFICATIONS) else activity.openNotificationSettings()
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        if (repository.isDemo) DemoBar(session != Session.None) { scope.launch { repository.signOut(); editing = null } }
        when (val s = session) {
            Session.Loading -> Waiting()
            Session.None ->
                if (enteringCode) {
                    BackHandler { enteringCode = false; error = null }
                    CodeScreen(busy, error, { digits -> run { repository.redeem(digits); enteringCode = false } }, { enteringCode = false; error = null })
                } else StartScreen({ enteringCode = true; error = null }, { run { repository.signInOwner(activity) } }, busy, error)
            Session.Elder -> people?.singleOrNull()?.let { p ->
                ElderScreen(p, now, repository::checkIn, { activity.dial(p.person.ownerPhone) }, !notificationsOn, allowNotifications)
            } ?: Waiting()
            is Session.Owner -> {
                val list = people
                val draft = editing
                if (draft != null) {
                    BackHandler { editing = null; error = null }
                    PersonEditScreen(draft, BuildConfig.WHATSAPP_ATIVO, { p ->
                        run { val sent = repository.savePerson(p); editing = null; if (!sent) error = offline }
                    }, { editing = null; error = null }, busy, error)
                } else if (list == null) Waiting()
                else FamilyScreen(list, now, BuildConfig.WHATSAPP_ATIVO, FamilyActions(
                    onAdd = { error = null; editing = Person(ownerName = s.name) },
                    onEdit = { error = null; editing = it },
                    onCode = { p -> run { code = p to repository.createCode(p.id) } },
                    onPause = { p, until -> run { if (!repository.pause(p.id, until)) error = offline } },
                    onSignOut = { run { repository.signOut() } },
                    onAllowNotifications = allowNotifications,
                ), !notificationsOn, error, pushReady)
            }
        }
    }
    code?.let { (p, digits) -> CodeDialog(p.name, digits) { code = null } }
}

@Composable
private fun Waiting() = Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
    CircularProgressIndicator()
    Text("Conectando…", Modifier.padding(top = 16.dp), fontSize = 22.sp)
}

@Composable
private fun DemoBar(canSwitch: Boolean, onSwitch: () -> Unit) = Surface(color = Amber, contentColor = AmberInk) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Demonstração: nada é enviado.", Modifier.weight(1f), fontSize = 16.sp)
        if (canSwitch) TextButton(onSwitch) { Text("Trocar de lado", color = AmberInk) }
    }
}
