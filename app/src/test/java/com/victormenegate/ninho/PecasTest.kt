package com.victormenegate.ninho

import android.app.Application
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.victormenegate.ninho.tela.TemaNinho
import com.victormenegate.ninho.tela.pecas.BotaoFigura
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
}
