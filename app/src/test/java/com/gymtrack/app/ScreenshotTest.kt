package com.gymtrack.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.gymtrack.app.data.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [32], qualifiers = "w411dp-h891dp-night-xxhdpi")
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun shot(name: String) {
        rule.mainClock.advanceTimeBy(1500)
        captureScreenRoboImage("../shots/$name.png")
    }

    private fun seed(vm: AppViewModel) = rule.runOnUiThread {
        vm.saveProfile(Profile(name = "Ana Souza", birthDate = "12/03/1994", sex = "Feminino", heightCm = 165f,
            currentWeight = 68f, startWeight = 72f, goalWeight = 62f, biotype = "Mesomorfo", goal = "Emagrecimento"))
        vm.setTrainSaturday(false)
        vm.applyTemplate(vm.templates[0], listOf(1, 2, 3, 4, 5))
        val t = LocalDate.now()
        for (i in 1..9) { val d = t.minusDays(i.toLong()); if (vm.hasWorkout(d)) vm.setStatus(d, if (i == 4) DayStatus.MISSED else DayStatus.DONE) }
        vm.plan(t.dayOfWeek.value).items.take(2).forEach { vm.toggleItem(t, it.id) }
        listOf(72f, 71.2f, 70.5f, 69.8f, 68.9f, 68f).forEachIndexed { i, w -> vm.logWeight(w, t.minusWeeks((5 - i).toLong())) }
        vm.addUser("Carlos Lima")
        vm.saveProfile(Profile(name = "Carlos Lima", currentWeight = 84f, goal = "Hipertrofia"))
        vm.switchUser(vm.store.value.users.first().id)
    }

    @Test fun features() {
        rule.mainClock.autoAdvance = false
        val vm = androidx.lifecycle.ViewModelProvider(rule.activity)[AppViewModel::class.java]
        seed(vm)
        shot("v2_1_home")
        rule.onAllNodesWithText("Fichas")[0].performClick(); shot("v2_2_fichas")
        rule.onNodeWithContentDescription("Modelos prontos").performClick()
        rule.mainClock.advanceTimeBy(1500)
        println("SHEET-TEXTS: " + rule.onAllNodes(hasText("ABC", substring = true), useUnmergedTree = true).fetchSemanticsNodes().map { it.config.toString().take(80) })
        shot("v2_3_modelos")
        rule.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(hasText("Push / Pull / Legs"))
        rule.onNodeWithText("Push / Pull / Legs").performClick(); shot("v2_4_aplicar")
        rule.onNodeWithText("Aplicar").performClick(); rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("Ter", useUnmergedTree = true).performClick(); rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("Mover para outro dia").performClick(); shot("v2_5_mover")
        rule.onNodeWithText("Quarta-feira").performClick(); shot("v2_6_movido")
        rule.onNodeWithContentDescription("Organizar semana").performClick(); shot("v2_7_organizar")
        androidx.test.espresso.Espresso.pressBack(); rule.mainClock.advanceTimeBy(800)
        rule.onNodeWithText("Sáb", useUnmergedTree = true).performClick(); shot("v2_8_sabado_folga")
        rule.onAllNodesWithText("Perfil")[0].performClick(); rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithContentDescription("Trocar perfil").performClick(); shot("v2_9_perfis")
        androidx.test.espresso.Espresso.pressBack(); rule.mainClock.advanceTimeBy(800)
        rule.onNodeWithContentDescription("Ajustes").performClick(); shot("v2_10_ajustes")
        rule.onNodeWithText("Claro").performClick(); shot("v2_11_ajustes_claro")
        androidx.test.espresso.Espresso.pressBack(); rule.mainClock.advanceTimeBy(500)
        rule.onAllNodesWithText("Início")[0].performClick(); shot("v2_12_home_claro")
        rule.onAllNodesWithText("Agenda")[0].performClick(); shot("v2_13_agenda_claro")
        // verificações de lógica
        val d = vm.data.value
        check(!d.isTrainingDay(6)) { "sábado deveria estar desativado" }
        check(d.planFor(3).title.startsWith("Pull")) { "Pull deveria estar na quarta: ${d.planFor(3).title}" }
        check(d.planFor(2).title.startsWith("Legs")) { "Legs deveria estar na terça: ${d.planFor(2).title}" }
        check(vm.store.value.users.size == 2)
        check(vm.store.value.theme == ThemeMode.LIGHT)
    }
}
