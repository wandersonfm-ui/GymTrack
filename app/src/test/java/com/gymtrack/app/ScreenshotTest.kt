package com.gymtrack.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onAllNodesWithText
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.RobolectricTestRunner
import androidx.test.core.app.ApplicationProvider
import com.gymtrack.app.data.*
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [32], qualifiers = "w411dp-h891dp-night-xxhdpi")
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun shot(name: String) {
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("../shots/$name.png")
    }

    @Test fun flow() {
        val vm = androidx.lifecycle.ViewModelProvider(rule.activity)[AppViewModel::class.java]
        rule.runOnUiThread {
            vm.saveProfile(Profile(name = "Ana Souza", birthDate = "12/03/1994", sex = "Feminino", heightCm = 165f,
                currentWeight = 68f, startWeight = 72f, goalWeight = 62f, biotype = "Mesomorfo", goal = "Emagrecimento"))
            vm.applyTemplate(vm.templates[0])
            val t = LocalDate.now()
            for (i in 1..9) { val d = t.minusDays(i.toLong()); if (vm.hasWorkout(d)) vm.setStatus(d, if (i == 4) DayStatus.MISSED else DayStatus.DONE) }
            vm.plan(t.dayOfWeek.value).items.take(2).forEach { vm.toggleItem(t, it.id) }
            listOf(72f, 71.2f, 70.5f, 69.8f, 68.9f, 68f).forEachIndexed { i, w -> vm.logWeight(w, t.minusWeeks((5 - i).toLong())) }
        }
        shot("1_home")
        rule.onAllNodesWithText("Fichas")[0].performClick(); shot("2_fichas")
        rule.onAllNodesWithText("Agenda")[0].performClick(); shot("3_agenda")
        rule.onAllNodesWithText("Perfil")[0].performClick(); shot("4_perfil")
        rule.onAllNodesWithText("Fichas")[0].performClick()
        rule.onNodeWithText("Exercício", useUnmergedTree = true).performClick(); shot("5_picker")
        rule.mainClock.autoAdvance = false
        rule.onAllNodesWithText("Supino reto com barra")[0].performClick()
        rule.mainClock.advanceTimeBy(1000)
        com.github.takahirom.roborazzi.captureScreenRoboImage("../shots/6_editor.png")
    }

    @Test fun detail() {
        rule.onNodeWithText("Catálogo de exercícios").performClick()
        rule.onNode(androidx.compose.ui.test.hasSetTextAction()).performTextInput("puxada")
        rule.onAllNodesWithText("Puxada frontal aberta")[0].performClick()
        rule.mainClock.advanceTimeBy(2000)
        shot("7_detalhe")
    }
}
