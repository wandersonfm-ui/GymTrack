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
    private fun tap(t: String) { rule.onAllNodes(hasText(t) and hasClickAction() and !hasSetTextAction()).onFirst().performClick(); rule.waitForIdle() }
    private fun list(m: SemanticsMatcher) { rule.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(m); rule.waitForIdle() }
    private fun tapList(t: String) { val m = hasText(t) and hasClickAction(); list(m); rule.onNode(m).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick); rule.waitForIdle() }
    private fun tapScroll(t: String) { rule.onAllNodes(hasText(t) and hasClickAction()).onFirst().performScrollTo().performClick(); rule.waitForIdle() }
    private fun desc(t: String) { rule.onAllNodesWithContentDescription(t).onFirst().performClick(); rule.waitForIdle() }
    private fun type(label: String, v: String) { rule.onAllNodes(hasText(label) and hasSetTextAction())[0].performScrollTo().performTextReplacement(v); rule.waitForIdle() }
    private fun back() { rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }; rule.waitForIdle() }
    private fun find(hint: String, v: String) { rule.onNode(hasText(hint) and hasSetTextAction()).performTextInput(v); rule.waitForIdle() }

    @Test fun fluxoCompleto() {
        shot("01_perfil")
        type("Nome do agente", "Wander"); type("Nível de SHD", "1250"); tap("Criar perfil")
        assertEquals(1250, vm.store.value.active!!.shd.level)
        shot("02_inicio")
        val builds = { vm.store.value.active!!.builds }

        // Build pronta: abre, mostra a fonte e vira uma build do perfil
        tap("Builds"); shot("03_builds")
        tap("PvP"); shot("03b_pvp"); assertTrue(rule.onAllNodesWithText("Todas as builds – 2", ignoreCase = true).fetchSemanticsNodes().isNotEmpty()); tap("PvP")
        val f = Catalog.featured.first { !it.partial }
        tap(f.build.name); shot("04_pronta")
        tap("Usar esta build")
        assertEquals(f.build.gear, builds().single().gear); assertEquals(f.url, builds().single().sourceUrl)
        assertNotEquals(f.build.id, builds().single().id)
        tapList(f.build.gear[GearSlot.MASK]!!.name); shot("05_item")
        back(); back()

        // Build do zero, sem nenhum valor digitado
        tap("Minhas (1)"); tap("Nova"); type("Nome da build", "Striker AR"); tap("Criar")
        val build = { builds().first { it.name == "Striker AR" } }
        tapList("Escolher primária"); shot("06_escolher_arma")
        find("Buscar ou digitar outro nome", "St. Elmo"); tap("St. Elmo's Engine"); shot("07_arma")
        assertEquals(WeaponClass.AR, build().weapons[WeaponSlot.PRIMARY]!!.cls)
        back()
        tapList("Escolher máscara")
        find("Buscar ou digitar outro nome", "Striker"); rule.onAllNodes(hasText("Striker's Battlegear", substring = true) and hasClickAction() and !hasSetTextAction()).onFirst().performClick(); rule.waitForIdle()
        tapScroll("+ ${Stat.WEAPON_DAMAGE.label}"); tapScroll("Adicionar atributo"); tapScroll("Adicionar mod"); shot("08_peca"); back()
        build().gear[GearSlot.MASK]!!.let { assertEquals("Striker's Battlegear", it.set); assertEquals(1, it.cores.size); assertEquals(1, it.attributes.size); assertEquals(1, it.mods.size) }
        tapList("Escolher skill 1"); find("Buscar ou digitar outro nome", "Assault"); tap("Assault Turret"); back()
        assertEquals("Assault", build().skills[1]!!.variant)
        tapList("Especialização"); tap("Artilheiro (Gunner)")
        assertEquals("Minigun M134", build().weapons[WeaponSlot.SIGNATURE]!!.name)
        list(hasText("Relógio SHD")); shot("09_dados")
        rule.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToIndex(0); shot("10_minha")
        back()
        desc("Opções de Striker AR"); tap("Duplicar"); assertEquals(3, builds().size); shot("11_minhas")

        // Banco de dados, Intel e Mais
        // Itens repetidos derrubariam as listas, que usam o nome como chave.
        val ids = com.shdbuilds.app.ui.DbItem.all().map { it.id }
        assertEquals(emptySet<String>(), ids.groupingBy { it }.eachCount().filter { it.value > 1 }.keys)
        tap("Banco"); shot("12_banco")
        find("Buscar por nome, marca ou talento…", "Memento"); tap("Equipamento"); tap("Memento"); shot("13_item"); back()
        tap("Marcas e conjuntos"); rule.onNode(hasText("Memento") and hasSetTextAction()).performTextReplacement("Striker"); rule.waitForIdle(); tap("Striker's Battlegear"); shot("14_conjunto"); back()
        tap("Intel"); shot("15_intel"); tap("Mais"); shot("16_mais")

        // Segundo perfil tem as próprias builds
        tap("Perfis"); tap("Novo perfil"); type("Nome do agente", "Bia"); tap("Criar perfil"); shot("17_perfis")
        assertEquals("Bia", vm.store.value.active!!.name); assertTrue(builds().isEmpty())
        tap("Usar este perfil"); assertEquals(3, builds().size)

        // Foto do usuário e persistência
        val png = File(rule.activity.cacheDir, "t.png").apply { outputStream().use { Bitmap.createBitmap(20, 10, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) } }
        assertTrue(runBlocking { vm.setImage("P416", Uri.fromFile(png)) })
        val junk = File(rule.activity.cacheDir, "x.png").apply { writeText("nada") }
        assertFalse(runBlocking { vm.setImage("M4", Uri.fromFile(junk)) })
        vm.flush()
        val again = AppViewModel(rule.activity.application)
        assertEquals(vm.store.value, again.store.value)
        assertEquals(1, again.imageDir.listFiles()!!.size)
    }
}
