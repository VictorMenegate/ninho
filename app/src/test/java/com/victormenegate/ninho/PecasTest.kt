package com.victormenegate.ninho

import android.app.Application
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.victormenegate.ninho.tela.TemaNinho
import com.victormenegate.ninho.tela.pecas.BotaoFigura
import com.victormenegate.ninho.tela.pecas.Campo
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PecasTest {
    @get:Rule val tela = createComposeRule()

    @Test fun `leitor de tela sabe o que esta escolhido e o que falta`() {
        tela.setContent {
            TemaNinho {
                Row {
                    BotaoFigura(R.drawable.obj_sol, "Feliz", {}, escolhido = true)
                    BotaoFigura(R.drawable.obj_moldura, "Pôr widgets", {}, estado = "1 de 3")
                }
            }
        }
        tela.onNodeWithContentDescription("Feliz").assertIsSelected()
        tela.onNodeWithContentDescription("Pôr widgets")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "1 de 3"))
    }

    /** Uma linha só não mostra a quebra, e o servidor recusaria a legenda sem dizer por quê. */
    @Test fun `texto colado perde as quebras e nao parte um emoji`() {
        var texto by mutableStateOf("")
        tela.setContent { TemaNinho { Campo(texto, { texto = it }, "Legenda", maximo = 13) } }
        tela.onNode(hasSetTextAction()).performTextInput("Nosso \n bebê \uD83D\uDC36")
        tela.runOnIdle { assertEquals("Nosso bebê \uD83D\uDC36", texto) }
        tela.onNode(hasSetTextAction()).performTextReplacement("Nosso  bebê \uD83D\uDC36")
        tela.runOnIdle { assertEquals("Nosso  bebê ", texto) }
    }
}
