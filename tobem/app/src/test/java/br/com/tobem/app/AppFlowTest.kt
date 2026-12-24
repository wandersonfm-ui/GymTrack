package br.com.tobem.app

import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** O app inteiro em modo demonstração: do cadastro ao toque visto pelo filho. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class AppFlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private fun has(text: String) = rule.onNodeWithText(text, substring = true)

    @Test fun `do cadastro ao toque`() {
        has("Demonstração: nada é enviado.").assertIsDisplayed()
        has("Quero cuidar de alguém").performClick()
        has("Cadastrar pessoa").performClick()
        has("Nome da pessoa").performTextInput("Maria")
        has("Seu telefone").performTextInput("11 99999-0000")
        rule.onNodeWithTag("salvar").performScrollTo().performClick()

        has("Conectar o celular de Maria").performClick()
        val code = rule.onNode(SemanticsMatcher("código") { n ->
            n.config.getOrNull(SemanticsProperties.Text)?.any { it.text.matches(Regex("\\d{3} \\d{3}")) } == true
        }).fetchSemanticsNode().config[SemanticsProperties.Text].first().text.replace(" ", "")
        has("Fechar").performClick()
        has("Trocar de lado").performClick()

        has("Quero avisar que estou bem").performClick()
        rule.onNodeWithTag("codigo").performTextInput(code)
        rule.onNodeWithText("Conectar").performClick()
        has("Ligar para Ana").assertIsDisplayed()
        rule.onNodeWithTag("to-bem").performClick()
        has("Pronto! Sua família sabe que você está bem.").assertIsDisplayed()

        has("Trocar de lado").performClick()
        has("Quero cuidar de alguém").performClick()
        has("Tocou às").assertIsDisplayed()
    }
}
