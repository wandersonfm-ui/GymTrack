package br.com.tobem.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import br.com.tobem.app.data.*
import br.com.tobem.app.ui.*
import com.github.takahirom.roborazzi.captureRoboImage
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi", application = android.app.Application::class)
class ScreensTest {
    @get:Rule val rule = createComposeRule()

    private val today = LocalDate.of(2026, 3, 10)
    private val now = Instant.parse("2026-03-10T11:12:00Z") // 8h12 em São Paulo
    private val maria = Person("p1", "Maria", "Ana", "+5511999990000", "America/Sao_Paulo", 600, paired = true)
    private fun state(send: SendState = SendState.NONE, p: Person = maria, alerted: Boolean = false) = PersonState(p,
        if (send == SendState.NONE && !alerted) emptyMap()
        else mapOf(today to DayState(now.takeIf { send != SendState.NONE }, send, alerted)))

    private fun show(fontScale: Float = 1f, content: @Composable () -> Unit) = rule.setContent {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
            TobemTheme { content() }
        }
    }
    private fun shot(name: String) = rule.onRoot().captureRoboImage("build/telas/$name.png")
    private fun has(text: String) = rule.onNodeWithText(text, substring = true)

    // Idoso

    @Test fun `idoso ve a saudacao e o toque chama a acao`() {
        var taps = 0
        show { ElderScreen(state(), now, onCheckIn = { taps++ }, onCall = {}) }
        has("Bom dia, Maria!").assertIsDisplayed()
        rule.onNodeWithTag("to-bem").assertHeightIsAtLeast(240.dp).performClick()
        assertEquals(1, taps)
        shot("idoso_1_inicio")
    }

    @Test fun `toque enviado confirma e nao pede outro toque`() {
        var taps = 0
        show { ElderScreen(state(SendState.SENT), now, onCheckIn = { taps++ }, onCall = {}) }
        has("Pronto! Sua família sabe que você está bem.").assertIsDisplayed()
        rule.onNodeWithTag("to-bem").assertHasNoClickAction()
        shot("idoso_2_enviado")
    }

    @Test fun `sem internet nunca diz Pronto`() {
        rule.mainClock.autoAdvance = false
        show { ElderScreen(state(SendState.PENDING), now, onCheckIn = {}, onCall = {}) }
        rule.mainClock.advanceTimeBy(500)
        has("Enviando").assertIsDisplayed()
        rule.mainClock.advanceTimeBy(5_000)
        has("Sem internet. Vamos enviar assim que voltar.").assertIsDisplayed()
        rule.onAllNodesWithText("Pronto", substring = true).assertCountEquals(0)
        shot("idoso_3_sem_internet")
    }

    @Test fun `botao de ligar usa o nome do filho`() {
        var calls = 0
        show { ElderScreen(state(), now, onCheckIn = {}, onCall = { calls++ }) }
        has("Ligar para Ana").performClick()
        assertEquals(1, calls)
    }

    @Test fun `com fonte em 200 por cento os dois botoes aparecem inteiros`() {
        show(fontScale = 2f) { ElderScreen(state(), now, onCheckIn = {}, onCall = {}) }
        for (n in listOf(rule.onNodeWithTag("to-bem"), rule.onNodeWithTag("ligar"))) {
            n.assertIsDisplayed()
            assertTrue(n.getUnclippedBoundsInRoot().bottom <= 891.dp)
        }
        shot("idoso_4_fonte_200")
    }

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun `em celular pequeno com fonte em 200 por cento, os dois botoes aparecem inteiros`() {
        val p = maria.copy(name = "Maria Aparecida", ownerName = "Ana Beatriz")
        show(fontScale = 2f) { ElderScreen(state(p = p), now, onCheckIn = {}, onCall = {}, remindersBlocked = true) }
        rule.onNodeWithTag("to-bem").assertHeightIsAtLeast(240.dp)
        for (tag in listOf("to-bem", "ligar"))
            assertTrue(tag, rule.onNodeWithTag(tag).getUnclippedBoundsInRoot().bottom <= 640.dp)
        shot("idoso_5_pequeno_fonte_200")
    }

    @Test fun `filho sabe quando este celular nao recebe avisos`() {
        show { FamilyScreen(listOf(state()), now, false, FamilyActions(), pushReady = false) }
        has("Este celular ainda não está pronto para receber avisos").assertIsDisplayed()
    }

    @Test fun `cores do idoso tem contraste de pelo menos 7 para 1`() {
        for ((fg, bg) in elderColorPairs) assertTrue("$fg sobre $bg: ${contrast(fg, bg)}", contrast(fg, bg) >= 7.0)
    }

    // Filho

    private fun family(vararg people: PersonState, onPause: (Person, LocalDate?) -> Unit = { _, _ -> }) =
        show { FamilyScreen(people.toList(), now, whatsappActive = false, actions = FamilyActions(onPause = onPause)) }

    @Test fun `filho ve a hora do toque, o limite e os ultimos 7 dias`() {
        val days = (0L..6L).associate { today.minusDays(it) to DayState(now, SendState.SENT) } - today.minusDays(2)
        family(PersonState(maria, days))
        has("Tocou às 8h12").assertIsDisplayed()
        has("até 10h").assertIsDisplayed()
        rule.onAllNodes(hasTestTag("dia")).assertCountEquals(7)
        rule.onAllNodes(hasContentDescription("tocou", substring = true) and !hasContentDescription("não tocou", substring = true))
            .assertCountEquals(6)
        has("não substitui o SAMU").assertExists()
        shot("filho_1_tocou")
    }

    @Test fun `filho ve que ainda nao tocou`() {
        family(state(alerted = true))
        has("Ainda não tocou hoje").assertIsDisplayed()
        has("Ligue para Maria").assertIsDisplayed()
        shot("filho_2_nao_tocou")
    }

    @Test fun `pausa mostra a data de volta e pode ser encerrada`() {
        var resumed = false
        family(state(p = maria.copy(pausedUntil = LocalDate.of(2026, 3, 20)))) { _, until -> resumed = until == null }
        has("volta em 21/03").assertIsDisplayed()
        has("Encerrar pausa").performClick()
        assertTrue(resumed)
    }

    @Test fun `pausa vencida nao aparece`() {
        family(state(p = maria.copy(pausedUntil = LocalDate.of(2026, 3, 9))))
        rule.onAllNodesWithText("volta em", substring = true).assertCountEquals(0)
    }

    @Test fun `sem celular conectado, oferece o codigo`() {
        family(state(p = maria.copy(paired = false)))
        has("Conectar o celular de Maria").assertIsDisplayed()
        rule.onAllNodesWithText("Ainda não tocou", substring = true).assertCountEquals(0)
        shot("filho_3_conectar")
    }

    // Cadastro

    private val full = maria.copy(contacts = listOf(Contact("Beto", "+5511999990001", false)))

    @Test fun `contato exige confirmar que a pessoa aceitou`() {
        var saved: Person? = null
        show { PersonEditScreen(full, whatsappActive = false, onSave = { saved = it }, onBack = {}) }
        rule.onNodeWithTag("salvar").performScrollTo().performClick()
        assertNull(saved)
        has("Confirme que Beto aceitou").assertExists()
        rule.onNodeWithTag("aceitou-0").performScrollTo().performClick()
        rule.onNodeWithTag("salvar").performScrollTo().performClick()
        assertEquals(true, saved?.contacts?.single()?.consent)
        shot("cadastro")
    }

    @Test fun `quarto contato e impossivel`() {
        show { PersonEditScreen(maria, whatsappActive = false, onSave = {}, onBack = {}) }
        repeat(3) { rule.onNodeWithText("Adicionar contato").performScrollTo().performClick() }
        rule.onAllNodesWithText("Adicionar contato").assertCountEquals(0)
    }

    @Test fun `telefone sem DDD nao salva`() {
        var saved: Person? = null
        show { PersonEditScreen(Person(name = "Maria", ownerName = "Ana", ownerPhone = "99999-0000"), false, { saved = it }, {}) }
        rule.onNodeWithTag("salvar").performScrollTo().performClick()
        assertNull(saved)
        has("Escreva o seu telefone com DDD").assertExists()
    }

    @Test fun `horario limite para em 22h`() {
        var saved: Person? = null
        show { PersonEditScreen(maria.copy(deadlineMin = 1290), false, { saved = it }, {}) }
        repeat(3) { rule.onNodeWithContentDescription("Mais tarde").performScrollTo().performClick() }
        rule.onNodeWithTag("salvar").performScrollTo().performClick()
        assertEquals(1320, saved?.deadlineMin)
    }

    // Início

    @Test fun `inicio oferece os dois caminhos`() {
        show { StartScreen(onElder = {}, onOwner = {}) }
        has("Quero avisar que estou bem").assertIsDisplayed()
        has("Quero cuidar de alguém").assertIsDisplayed()
        has("não substitui o SAMU").assertExists()
        shot("inicio")
    }

    @Test fun `codigo so e enviado com 6 numeros`() {
        var sent: String? = null
        show { CodeScreen(busy = false, error = null, onSubmit = { sent = it }, onBack = {}) }
        rule.onNodeWithTag("codigo").performTextInput("12a34")
        rule.onNodeWithText("Conectar").assertIsNotEnabled()
        rule.onNodeWithTag("codigo").performTextInput("567")
        rule.onNodeWithText("Conectar").performClick()
        assertEquals("123456", sent)
        shot("codigo")
    }
}
