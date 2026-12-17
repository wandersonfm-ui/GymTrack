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
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(500)
        captureScreenRoboImage("build/tmp_shot.png")
        rule.mainClock.advanceTimeBy(500)
        captureScreenRoboImage("../shots/$name.png")
    }

    private fun scrollTo(text: String, top: Boolean = true) {
        rule.mainClock.autoAdvance = true
        rule.onAllNodesWithText(text)[0].performScrollTo()
        if (top) rule.onAllNodes(hasScrollAction()).onFirst().performTouchInput { swipeUp(startY = centerY, endY = centerY - height * 0.32f) }
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
    }

    private fun tap(node: SemanticsNodeInteraction) {
        rule.mainClock.autoAdvance = true
        node.performClick()
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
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
        rule.runOnUiThread { vm.applyTemplate(vm.templates.first { it.name.startsWith("Push") }, listOf(1, 2, 3, 4, 5)) }
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("Ter", useUnmergedTree = true).performClick(); rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("Mover para outro dia").performClick(); shot("v2_5_mover")
        rule.onNodeWithText("Quarta-feira").performClick(); shot("v2_6_movido")
        rule.onNodeWithContentDescription("Organizar semana").performClick(); shot("v2_7_organizar")
        // verificações de lógica
        val d = vm.data.value
        check(!d.isTrainingDay(6)) { "sábado deveria estar desativado" }
        check(d.planFor(3).title.startsWith("Pull")) { "Pull deveria estar na quarta: ${d.planFor(3).title}" }
        check(d.planFor(2).title.startsWith("Legs")) { "Legs deveria estar na terça: ${d.planFor(2).title}" }
        check(vm.store.value.users.any { it.profile.name == "Carlos Lima" }) { "users: " + vm.store.value.users.map { it.profile.name } }
    }

    /** Foto de exemplo: silhueta desenhada (largura da cintura muda para simular evolução). */
    private fun samplePhoto(vm: AppViewModel, waist: Float, pose: Int): String {
        val w = 600; val h = 800
        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        val bg = android.graphics.Paint().apply {
            shader = android.graphics.LinearGradient(0f, 0f, 0f, h.toFloat(), 0xFF3A4152.toInt(), 0xFF1B1F27.toInt(), android.graphics.Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)
        val body = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD9A57E.toInt() }
        val cloth = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF2B2B2B.toInt() }
        val cx = w / 2f
        val side = pose == 1
        val sw = if (side) 0.55f else 1f
        c.drawCircle(cx, 130f, 55f, body)
        c.drawRect(cx - 22f, 180f, cx + 22f, 215f, body)
        val path = android.graphics.Path().apply {
            moveTo(cx - 130f * sw, 230f); lineTo(cx + 130f * sw, 230f)
            lineTo(cx + waist * sw, 440f); lineTo(cx + (waist + 20f) * sw, 520f)
            lineTo(cx - (waist + 20f) * sw, 520f); lineTo(cx - waist * sw, 440f); close()
        }
        c.drawPath(path, body)
        c.drawRect(cx - (waist + 22f) * sw, 470f, cx + (waist + 22f) * sw, 560f, cloth)
        c.drawRect(cx - (waist + 10f) * sw, 560f, cx - 8f, 780f, body)
        c.drawRect(cx + 8f, 560f, cx + (waist + 10f) * sw, 780f, body)
        if (!side) {
            c.drawRect(cx - 175f, 240f, cx - 135f, 500f, body)
            c.drawRect(cx + 135f, 240f, cx + 175f, 500f, body)
        }
        return vm.photos.save(bmp)
    }

    @Test fun progress() {
        rule.mainClock.autoAdvance = false
        val vm = androidx.lifecycle.ViewModelProvider(rule.activity)[AppViewModel::class.java]
        seed(vm)
        rule.mainClock.advanceTimeBy(1000)
        val t = LocalDate.now()
        val rows = listOf(
            Triple(t.minusWeeks(12), 72f, 112f), Triple(t.minusWeeks(8), 70.6f, 105f),
            Triple(t.minusWeeks(4), 69.1f, 99f), Triple(t, 67.8f, 92f),
        )
        rule.runOnUiThread {
            rows.forEachIndexed { i, (d, w, px) ->
                val photos = POSES.mapIndexedNotNull { k, p -> if (i == 1 && k == 2) null else p to samplePhoto(vm, px, k) }.toMap()
                vm.saveProgress(ProgressEntry(id = "e$i", date = d.toString(), photos = photos,
                    weight = w, waist = 84f - i * 2.5f, hip = 104f - i * 1.5f, arm = 29f + i * 0.4f, bodyFat = 30f - i * 1.6f,
                    notes = if (i == 3) "Ótima evolução na cintura!" else ""))
            }
        }
        rule.onAllNodesWithText("Perfil")[0].performClick(); rule.mainClock.advanceTimeBy(2000)
        scrollTo("Fotos e medidas do corpo")
        shot("v21_1_perfil_fotos")
        rule.onNodeWithText("Histórico").performClick(); rule.mainClock.advanceTimeBy(1500); shot("v21_2_historico")
        scrollTo("Antes e depois")
        shot("v21_3_antes_depois")
        scrollTo("Histórico (4)", top = false)
        shot("v21_4_linha_do_tempo")
        scrollTo("Gráfico de evolução", top = false)
        rule.onAllNodes(hasText("Cintura") and hasClickAction())[0].performClick(); shot("v21_5_grafico_cintura")
        rule.onNodeWithText("Novo registro", useUnmergedTree = true).performClick(); rule.mainClock.advanceTimeBy(1500); shot("v21_6_novo_registro")
        androidx.test.espresso.Espresso.pressBack(); rule.mainClock.advanceTimeBy(800)
        check(vm.data.value.progress.size == 4)
        check(vm.photos.dir.listFiles()!!.size == 11) { "arquivos: ${vm.photos.dir.listFiles()!!.size}" }
        rule.runOnUiThread { vm.deleteProgress(vm.data.value.progress.first()) }
        check(vm.photos.dir.listFiles()!!.size == 8)
        check(vm.data.value.weights.any { it.weight == 67.8f })

        // novos modelos baseados nas fichas
        val t1 = vm.templates.first { it.name.startsWith("Ficha 3x") }
        val t2 = vm.templates.first { it.name.startsWith("Leve + Natação") }
        rule.runOnUiThread { vm.applyTemplate(t2, t2.defaultDays) }
        check(vm.data.value.planFor(2).items.single().exerciseCode == "CAR-05")
        rule.runOnUiThread { vm.applyTemplate(t1, t1.defaultDays) }
        val d = vm.data.value
        check(d.planFor(1).items.size == 8 && d.planFor(1).items[1].weight == 21f)
        check(d.planFor(3).items.last().exerciseCode == "OMB-10")
        check(d.planFor(4).items.isEmpty())
        val all = (vm.templates.flatMap { it.blocks }.flatMap { it.items }).map { it.code }.filter { vm.exercise(it) == null }
        check(all.isEmpty()) { "códigos inexistentes: $all" }
        androidx.test.espresso.Espresso.pressBack(); rule.mainClock.advanceTimeBy(1500)
        rule.onAllNodesWithText("Fichas")[0].performClick(); rule.mainClock.advanceTimeBy(1500)
        tap(rule.onNodeWithText("Ter", useUnmergedTree = true)); shot("v21_7_ficha_cargas")
    }

    @Test fun swimming() {
        rule.mainClock.autoAdvance = false
        val vm = androidx.lifecycle.ViewModelProvider(rule.activity)[AppViewModel::class.java]
        rule.runOnUiThread { vm.applyTemplate(vm.templates.first { it.name.startsWith("Leve") }, listOf(1, 2, 3, 4, 5)) }
        rule.mainClock.advanceTimeBy(1000)
        rule.onAllNodesWithText("Fichas")[0].performClick(); rule.mainClock.advanceTimeBy(1000)
        tap(rule.onNodeWithText("Ter", useUnmergedTree = true)); shot("v21_8_natacao")
        tap(rule.onAllNodesWithText("Como fazer")[0]); shot("v21_9_natacao_detalhe")
        check(rule.onAllNodesWithText("Natação (nado livre)").fetchSemanticsNodes().isNotEmpty())
    }
}
