package com.gymtrack.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.gymtrack.app.data.*
import com.gymtrack.app.data.cloud.*
import com.gymtrack.app.ui.components.*
import com.gymtrack.app.ui.theme.GymTrackTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [32], qualifiers = "w411dp-h891dp-night-xxhdpi")
class CloudUiTest {
    @get:Rule val rule = createComposeRule()

    @Test fun cartoes() {
        val user = CloudUser("u", "Ana Souza", "ana.souza@gmail.com", null)
        rule.setContent {
            GymTrackTheme(dark = true) {
                Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle("Antes de entrar")
                    CloudCard(true, SyncState(), {}, {}, {})
                    SectionTitle("Conectado")
                    CloudCard(true, SyncState(user = user, status = SyncStatus.SYNCED, lastSync = System.currentTimeMillis()), {}, {}, {})
                    CloudCard(true, SyncState(user = user, status = SyncStatus.PENDING,
                        message = "Sem conexão: as alterações serão enviadas quando a internet voltar."), {}, {}, {})
                }
            }
        }
        rule.onRoot().captureRoboImage("../shots/v3_1_nuvem.png")
    }

    @Test fun conflito() {
        val local = Store(users = listOf(AppData(profile = Profile(name = "Ana Souza"))))
        val cloud = Store(users = listOf(AppData(profile = Profile(name = "Ana Souza"), progress = listOf(ProgressEntry("1", "2026-12-01"))),
            AppData(id = "2", profile = Profile(name = "Carlos Lima"))))
        rule.setContent {
            GymTrackTheme(dark = true) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                CloudConflictDialog(local, RemoteDoc("", System.currentTimeMillis() - 86_400_000), cloud, {}, {})
            }
        }
        rule.waitForIdle()
        captureScreenRoboImage("../shots/v3_2_conflito.png")
    }
}
