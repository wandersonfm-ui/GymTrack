package com.shdbuilds.app

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.shdbuilds.app.data.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [32], qualifiers = "w411dp-h891dp-night-xxhdpi")
class FlowTest {
    init {
        // Sem rede: a imagem remota sempre falha e o app deve mostrar a silhueta.
        coil3.SingletonImageLoader.setUnsafe { c ->
            coil3.ImageLoader.Builder(c).components {
                add(coil3.intercept.Interceptor { chain -> coil3.request.ErrorResult(null, chain.request, java.io.IOException("offline")) })
            }.build()
        }
    }
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private val vm get() = ViewModelProvider(rule.activity)[AppViewModel::class.java]
    private fun shot(n: String) { rule.waitForIdle(); captureScreenRoboImage("../shots/$n.png") }
    private fun tap(t: String) { rule.onAllNodesWithText(t).onFirst().performClick(); rule.waitForIdle() }
    private fun tapScroll(t: String) { rule.onAllNodesWithText(t).onFirst().performScrollTo().performClick(); rule.waitForIdle() }
    private fun desc(t: String) { rule.onAllNodesWithContentDescription(t).onFirst().performClick(); rule.waitForIdle() }
    private fun type(label: String, v: String, i: Int = 0) { rule.onAllNodes(hasText(label) and hasSetTextAction())[i].performScrollTo().performTextReplacement(v); rule.waitForIdle() }

    @Test fun fluxoCompleto() {
        shot("01_perfil")
        type("Nome do agente", "Wander"); type("Nível de SHD", "1250"); rule.onNode(hasText("Criar perfil") and hasClickAction()).performClick()
        tap("Nova build"); type("Nome da build", "Striker AR"); tap("Criar")
        val build = { vm.store.value.active!!.builds[0] }
        assertEquals("Striker AR", build().name)

        // Arma pelo catálogo, com dano digitado
        tap("Armas"); tapScroll("Escolher primária")
        shot("02_escolher_arma")
        rule.onNode(hasText("Buscar ou digitar outro nome")).performTextInput("P416"); rule.waitForIdle()
        rule.onNode(hasText("P416") and hasClickAction() and !hasSetTextAction()).performClick(); rule.waitForIdle()
        tapScroll("Usar referência da wiki: 47.356"); assertEquals(47356.0, build().weapons[WeaponSlot.PRIMARY]!!.damage, 0.0)
        type("Dano base da arma", "62.000"); type("RPM", "750")
        assertEquals(62000.0, build().weapons[WeaponSlot.PRIMARY]!!.damage, 0.0)
        shot("03_arma")
        desc("Voltar")

        // Especialização define a signature weapon
        rule.onNode(hasText("Especialização")).performClick(); rule.waitForIdle(); tap("Artilheiro (Gunner)")
        assertEquals("Minigun M134", build().weapons[WeaponSlot.SIGNATURE]!!.name)
        shot("04_armas")

        // Equipamento
        tap("Equipamento")
        GearSlot.entries.take(4).forEach { s ->
            tapScroll(s.label)
            rule.onNode(hasText("Buscar ou digitar outro nome")).performTextInput("Striker"); rule.waitForIdle()
            rule.onAllNodes(hasText("Striker's Battlegear") and hasClickAction()).onFirst().performClick(); rule.waitForIdle()
            type("Armadura base", "150.000")
            tapScroll("Adicionar atributo"); tapScroll("Adicionar mod")
            if (s == GearSlot.MASK) shot("05_peca")
            desc("Voltar")
        }
        val mask = build().gear[GearSlot.MASK]!!
        assertEquals(150000.0, mask.armor, 0.0); assertEquals(1, mask.mods.size); assertEquals(1, mask.attributes.size)
        shot("06_equipamento")

        tap("Skills"); tapScroll("Skill 1"); tap("Assault Turret"); type("Dano ou cura", "98000"); shot("07_skill"); desc("Voltar")
        assertEquals("Assault", build().skills[1]!!.variant)
        tap("SHD"); shot("08_shd")
        tap("Resumo"); rule.onAllNodesWithText("DPS estimado").onFirst().assertExists(); shot("09_resumo")
        desc("Voltar")

        // Duplicar não altera a original
        desc("Opções de Striker AR"); tap("Duplicar")
        assertEquals(2, vm.store.value.active!!.builds.size)
        shot("10_lista")
        desc("Marcas e conjuntos"); shot("11_conjuntos"); desc("Voltar")

        // Segundo perfil tem as próprias builds
        desc("Perfis"); tap("Novo perfil"); type("Nome do agente", "Bia"); rule.onNode(hasText("Criar perfil") and hasClickAction()).performClick(); rule.waitForIdle()
        shot("12_perfis")
        assertEquals("Bia", vm.store.value.active!!.name); assertTrue(vm.store.value.active!!.builds.isEmpty())
        tap("Usar este perfil"); assertEquals(2, vm.store.value.active!!.builds.size)

        // Foto do usuário e persistência
        val f = File(rule.activity.cacheDir, "t.png").apply { outputStream().use { Bitmap.createBitmap(20, 10, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) } }
        assertTrue(runBlocking { vm.setImage("P416", Uri.fromFile(f)) })
        val junk = File(rule.activity.cacheDir, "x.png").apply { writeText("nada") }
        assertFalse(runBlocking { vm.setImage("M4", Uri.fromFile(junk)) })
        vm.flush()
        val again = AppViewModel(rule.activity.application)
        assertEquals(vm.store.value, again.store.value)
        assertEquals(1, again.imageDir.listFiles()!!.size)
    }
}
