package com.gymtrack.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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
class TrainScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun shot(name: String) {
        rule.mainClock.advanceTimeBy(1500)
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(500)
        captureScreenRoboImage("build/tmp_shot.png")
        rule.mainClock.advanceTimeBy(300)
        captureScreenRoboImage("../shots/$name.png")
    }

    private fun scrollTo(text: String, frac: Float = 0.32f) {
        rule.mainClock.autoAdvance = true
        rule.onAllNodesWithText(text)[0].performScrollTo()
        if (frac > 0) rule.onAllNodes(hasScrollAction()).onFirst().performTouchInput { swipeUp(startY = centerY, endY = centerY - height * frac) }
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
    }

    private fun tap(node: SemanticsNodeInteraction) {
        rule.mainClock.autoAdvance = true
        node.performClick()
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(1200)
    }

    private fun seed(vm: AppViewModel) = rule.runOnUiThread {
        vm.saveProfile(Profile(name = "Ana Souza", birthDate = "12/03/1994", sex = "Feminino", heightCm = 165f,
            currentWeight = 68f, startWeight = 72f, goalWeight = 62f, biotype = "Mesomorfo", goal = "Emagrecimento"))
        vm.applyTemplate(vm.templates[0], listOf(1, 2, 3, 4, 5))
        vm.setPlace(Place.CASA)
        vm.startProgram("perda_casa")
        val p = Library.program("perda_casa")!!
        repeat(4) { i -> vm.completeWorkout(p.days[i], 17 * 60 + i * 40, 160 + i * 12, p.days[i].exerciseCount) }
        vm.completeWorkout(Library.workout("casa_alongamento")!!, 9 * 60, 35, 8)
    }

    @Test fun training() {
        rule.mainClock.autoAdvance = false
        val vm = androidx.lifecycle.ViewModelProvider(rule.activity)[AppViewModel::class.java]
        seed(vm)
        shot("v4_0_home")
        tap(rule.onAllNodesWithText("Treinos")[0]); shot("v4_1_treinos")
        scrollTo("Foque nas áreas que você quer", 0.05f); shot("v4_2_areas")
        scrollTo("Categorias", 0.05f); shot("v4_3_categorias")
        // Plano
        scrollTo("Cardio queima-gordura em casa", 0f)
        tap(rule.onNodeWithText("Cardio queima-gordura em casa")); shot("v4_5_plano")
        check(vm.data.value.trainPlace == "Casa")
        check(vm.data.value.program?.done?.containsAll(listOf(0, 1, 2, 3)) == true) { "dias feitos: ${vm.data.value.program}" }
        tap(rule.onNodeWithText("Começar Dia 5")); shot("v4_6_treino")
        val before = vm.data.value.sessions.size
        tap(rule.onNodeWithText("Começar"))
        rule.mainClock.advanceTimeBy(3000); shot("v4_7_preparo")
        rule.mainClock.advanceTimeBy(9000); shot("v4_8_exercicio")
        // avança até um descanso
        var guard = 0
        while (rule.onAllNodesWithText("DESCANSO").fetchSemanticsNodes().isEmpty() && guard++ < 120) rule.mainClock.advanceTimeBy(1000)
        rule.mainClock.advanceTimeBy(2000); shot("v4_9_descanso")
        // finaliza e salva
        rule.activity.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.mainClock.advanceTimeBy(500)
        tap(rule.onNodeWithText("Finalizar e salvar")); shot("v4_10_resumo")
        check(vm.data.value.sessions.size == before + 1) { "sessões: " + vm.data.value.sessions.joinToString { it.title + "/" + it.durationSec } }
        check(vm.data.value.program?.done?.contains(4) == true) { "dia 5 deveria estar feito" }
        tap(rule.onNodeWithText("Concluir")); shot("v4_10b_plano_depois")
        rule.activity.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.mainClock.advanceTimeBy(1500)
        // Perfil / estatísticas
        tap(rule.onAllNodesWithText("Perfil")[0]); shot("v4_11_perfil")
        tap(rule.onNodeWithText("Estatísticas")); shot("v4_12_stats")
        rule.mainClock.autoAdvance = true
        rule.onAllNodes(hasScrollAction()).onFirst().performTouchInput { swipeUp(startY = bottom * 0.9f, endY = bottom * 0.25f) }
        rule.waitForIdle(); rule.mainClock.autoAdvance = false; shot("v4_13_conquistas")
    }

    @Test fun sheetPlayer() {
        rule.mainClock.autoAdvance = false
        val vm = androidx.lifecycle.ViewModelProvider(rule.activity)[AppViewModel::class.java]
        seed(vm)
        rule.mainClock.advanceTimeBy(1500)
        val day = LocalDate.now().dayOfWeek.value.coerceAtMost(5)
        rule.runOnUiThread { vm.applyTemplate(vm.templates[0], listOf(1, 2, 3, 4, 5, 6, 7)); vm.setPlace(Place.ACADEMIA) }
        tap(rule.onAllNodesWithText("Treinos")[0])
        scrollTo("Seu plano para cada objetivo", 0.05f); shot("v4_4_academia")
        tap(rule.onAllNodesWithText("Fichas")[0])
        tap(rule.onNodeWithText("Seg", useUnmergedTree = true)); shot("v4_14_ficha")
        tap(rule.onNodeWithText("Iniciar treino")); shot("v4_15_ficha_treino")
        tap(rule.onNodeWithText("Começar"))
        rule.mainClock.advanceTimeBy(11000); shot("v4_16_ficha_serie")
        check(day > 0)

    }
}
