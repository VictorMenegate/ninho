package com.victormenegate.ninho

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.brincar.TruquesConteudo
import com.victormenegate.ninho.tela.Paleta
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

class TruquesFotos : Fotos() {
    private val treinos = mutableListOf<String>()
    private var filhote by mutableStateOf(Filhote(nome = "Golden", nasceu = 0, xp = 45, necessidades = emptyMap(), truques = mapOf("sentar" to 2)))

    private fun abrir(nome: String, cor: Paleta = Paleta.AZUL, aprende: Boolean = false) = foto(nome, cor) {
        TruquesConteudo(
            filhote, Contrato.de(LocalContext.current),
            cuidar = {
                treinos += it
                filhote = filhote.copy(truques = filhote.truques + (it to (filhote.truques[it] ?: 0) + 1))
                if (aprende) filhote = filhote.copy(xp = filhote.xp + 4)
                Premio(4, 0, subiu = aprende, aprendeu = aprende)
            },
            voltar = {},
        )
    }

    /** O quadro do filhote fica no meio da largura: daí saem o focinho e o chão. */
    private fun TouchInjectionScope.descer() {
        down(center.copy(y = height * .38f))
        repeat(8) { moveBy(androidx.compose.ui.geometry.Offset(0f, height * .03f)) }
    }

    @Test fun treinar() {
        abrir("truques-senta")
        val dele = tela.onNodeWithContentDescription("Fazer um gesto em Golden")
        // Gesto errado não conta.
        dele.performTouchInput {
            down(center.copy(x = width * .2f))
            moveBy(androidx.compose.ui.geometry.Offset(width * .5f, 0f))
            up()
        }
        denovo("truques-quase", 500)
        assertEquals(emptyList<String>(), treinos)
        dele.performTouchInput { descer(); up() }
        denovo("truques-sentando", 500)
        denovo("truques-sentado", 500)
        assertEquals(listOf("sentar"), treinos)
        denovo("truques-petisco", 550)
        // Truque novo se treina em seguida, sem pausa.
        tela.mainClock.advanceTimeBy(3_000)
        dele.performTouchInput { descer(); up() }
        tela.mainClock.advanceTimeBy(500)
        assertEquals(listOf("sentar", "sentar"), treinos)
        tela.onNodeWithContentDescription("Dá a pata").performClick()
        denovo("truques-pata", 900)
    }

    /** Quem usa leitor de tela não faz gesto: ativar treina o truque da vez. */
    @Test fun `treina sem gesto pelo leitor de tela`() {
        abrir("truques-senta")
        tela.onNodeWithContentDescription("Fazer um gesto em Golden").performSemanticsAction(SemanticsActions.OnClick)
        tela.mainClock.advanceTimeBy(500)
        assertEquals(listOf("sentar"), treinos)
    }

    @Test fun sabido() {
        filhote = filhote.copy(xp = 158, truques = mapOf("sentar" to 5, "pata" to 5, "latir" to 5, "deitar" to 4))
        abrir("truques-deita-roxo", Paleta.ROXO, aprende = true)
        denovo("truques-deita-anel", 1_500)
        val dele = tela.onNodeWithContentDescription("Fazer um gesto em Golden")
        // Segurando, ele deita sem precisar soltar.
        dele.performTouchInput { descer() }
        tela.mainClock.advanceTimeBy(900)
        assertEquals(listOf("deitar"), treinos)
        dele.performTouchInput { up() }
        denovo("truques-aprendeu", 4_600)
        tela.onNodeWithText("Ele aprendeu!").assertExists()
        // O prêmio espera a cena sair da frente, e a tela já passa para o próximo.
        tela.onNodeWithText("Nível 5!").assertDoesNotExist()
        tela.onNodeWithText("Oba!").performClick()
        tela.mainClock.advanceTimeBy(1_600)
        tela.onNodeWithText("Nível 5!").assertExists()
        tela.onNodeWithText("Oba!").performClick()
        denovo("truques-proximo", 600)
        tela.onNodeWithText("Faça um círculo").assertExists()
        tela.onNodeWithContentDescription("Senta").performClick()
        tela.mainClock.advanceTimeBy(1_500)
        denovo("truques-mostrar", 600)
        tela.onNodeWithText("Mostrar").performClick()
        denovo("truques-mostrando", 700)
    }

    @Test fun `o que ele ja sabe descansa entre um e outro`() {
        filhote = filhote.copy(
            xp = 170, truques = listOf("sentar", "pata", "latir", "deitar", "rolar").associateWith { 5 },
            ultimas = mapOf("truque" to System.currentTimeMillis()),
        )
        abrir("truques-livre")
        tela.onNodeWithContentDescription("Fazer um gesto em Golden").performTouchInput { descer(); up() }
        denovo("truques-livre-sentando", 500)
        assertEquals(emptyList<String>(), treinos)
        // E a tela diz por que não veio petisco, também no truque escolhido.
        tela.mainClock.advanceTimeBy(3_000)
        tela.onNodeWithContentDescription("Senta").performClick()
        denovo("truques-descansando", 600)
        tela.onNodeWithText("Mostrar").assertExists()
        tela.onNode(hasText("em \\d+ s".toRegex())).assertExists()
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun baixa() {
        filhote = filhote.copy(xp = 0, truques = emptyMap())
        abrir("truques-baixa")
        tela.onNodeWithContentDescription("Rola, travado").performClick()
        denovo("truques-travado", 500)
        // Sem saber nada, no show ele só teria recusas para dar.
        tela.mainClock.advanceTimeBy(2_500)
        tela.onNodeWithContentDescription("Show, travado").performClick()
        tela.mainClock.advanceTimeBy(300)
        tela.onNodeWithText("Aprenda um truque").assertExists()
        tela.mainClock.advanceTimeBy(2_500)
        tela.onNodeWithText("Arraste para baixo").assertExists()
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun `em tela baixa o botao da festa cabe inteiro`() {
        filhote = filhote.copy(truques = mapOf("sentar" to 4))
        abrir("truques-aprendeu-baixa", aprende = true)
        tela.onNodeWithContentDescription("Fazer um gesto em Golden").performTouchInput { descer(); up() }
        denovo("truques-aprendeu-baixa", 3_500)
        tela.onNodeWithText("Oba!").assertHeightIsAtLeast(58.dp)
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun `letra grande`() {
        RuntimeEnvironment.setFontScale(1.3f)
        abrir("truques-letra-grande", Paleta.ROXO)
    }

    private fun hasText(padrao: Regex) = SemanticsMatcher("texto $padrao") { no ->
        no.config.getOrNull(SemanticsProperties.Text).orEmpty().any { padrao.matches(it.text) }
    }
}
