package com.victormenegate.ninho

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.brincar.BolinhaConteudo
import com.victormenegate.ninho.filhote.brincar.LANCAMENTOS
import com.victormenegate.ninho.filhote.brincar.Recorde
import com.victormenegate.ninho.filhote.brincar.fujao
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Paleta
import kotlinx.coroutines.delay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

class BolinhaFotos : Fotos() {
    private val agora = 1_800_000_000_000
    private var cuidados = 0
    private val premio = Premio(6, 2, subiu = false, aprendeu = false)
    private val filhote = Filhote("Golden", 0, 105, emptyMap(), tem = setOf("sala", "quintal"))
    private val vestido = filhote.copy(vestindo = mapOf(Lugar.CABECA to "festa", Lugar.PESCOCO to "bandana-roxa"))

    /** Nesta partida ele foge com a segunda bola. */
    private val comFuga = (0..500 step 2).first { fujao(it) == 1 }
    private val semFuga = (0..500 step 2).first { fujao(it) == null }

    @Composable
    private fun Bolinha(
        f: Filhote = filhote, s: Sessao.Juntos = ana, semente: Int = semFuga, recorde: Recorde = Recorde(0) {}, ensinar: Boolean = false,
        cuidar: suspend () -> Premio = { cuidados++; premio },
    ) = BolinhaConteudo(s, f, Contrato.de(LocalContext.current), agora, {}, cuidar, semente = semente, recorde = recorde, ensinar = ensinar)

    private fun passar(ms: Long) = tela.mainClock.advanceTimeBy(ms)
    private val gramado get() = tela.onNodeWithContentDescription("Lançar a bolinha")
    private fun aVista(descricao: String) = tela.onAllNodesWithContentDescription(descricao, substring = true).fetchSemanticsNodes().isNotEmpty()

    /** O dedo sai da bola e anda tantas larguras de tela. */
    private fun lancar(x: Float, y: Float, soltar: Boolean = true) = gramado.performTouchInput {
        val de = Offset(width / 2f, height * .84f)
        down(de)
        for (i in 1..8) moveTo(de + Offset(x, y) * width.toFloat() * (i / 8f), 20)
        if (soltar) up()
    }

    /** O botão do leitor de tela mira no balde. */
    private fun noBalde() = gramado.performSemanticsAction(SemanticsActions.OnClick)

    private fun esperar(maximo: Int = 900, ate: () -> Boolean) {
        var quadros = 0
        while (!ate() && quadros++ < maximo) passar(16)
        assertTrue("não chegou", ate())
    }

    /** Até ele entregar a bola e dar para lançar de novo, ou a partida acabar. */
    private fun entrega(quantas: Int) {
        esperar { aVista("$quantas de $LANCAMENTOS bolinhas") }
        if (quantas < LANCAMENTOS) esperar { tela.onAllNodesWithContentDescription("Lançar a bolinha").fetchSemanticsNodes().isNotEmpty() }
        passar(if (quantas == LANCAMENTOS) 3_500 else 3_600)
    }

    private fun partida() = repeat(LANCAMENTOS) {
        noBalde()
        entrega(it + 1)
    }

    @Test fun partidaInteira() {
        foto("bolinha-dica", depoisMs = 1_000) { Bolinha(ensinar = true) }
        lancar(.1f, -.24f, soltar = false)
        denovo("bolinha-mira", 100)
        gramado.performTouchInput { up() }
        denovo("bolinha-voando", 450)
        esperar { aVista("1 de $LANCAMENTOS bolinhas") }
        denovo("bolinha-marcou", 130)
        denovo("bolinha-indo", 250)
        denovo("bolinha-vindo", 700)
        passar(3_000)
        noBalde()
        esperar { aVista("2 de $LANCAMENTOS bolinhas") }
        denovo("bolinha-mosca", 200)
        denovo("bolinha-no-ar", 900)
        denovo("bolinha-volta", 900)
        passar(3_000)
        noBalde()
        entrega(3)
        noBalde()
        entrega(4)
        assertEquals(0, cuidados)
        denovo("bolinha-dobro", 100)
        noBalde()
        esperar { cuidados == 1 }
        denovo("bolinha-fim", 2_300)
        tela.onNodeWithText("De novo").performClick()
        denovo("bolinha-de-novo", 250)
        passar(1_500)
        assertTrue(aVista("0 pontos, 0 de 5 bolinhas"))
    }

    @Test fun fuga() {
        montar(Paleta.ROXO) { Bolinha(vestido, beto, comFuga) }
        passar(500)
        noBalde()
        entrega(1)
        noBalde()
        esperar { aVista("Pegar ele") }
        denovo("bolinha-fuga", 700)
        val antes = tela.onAllNodesWithContentDescription("bolinhas", substring = true).fetchSemanticsNodes().size
        assertEquals(1, antes)
        // Longe dele não vale.
        tela.onNodeWithContentDescription("Pegar ele").performTouchInput { click(Offset(width * .5f, height * .2f)) }
        assertTrue(aVista("Pegar ele"))
        tela.onNodeWithContentDescription("Pegar ele").performSemanticsAction(SemanticsActions.OnClick)
        denovo("bolinha-pego", 450)
        passar(4_000)
        assertTrue(aVista("Lançar a bolinha"))
    }

    @Test fun `encostar na bola sem arrastar nao gasta um lancamento`() {
        montar { Bolinha() }
        passar(500)
        gramado.performTouchInput { click(Offset(width / 2f, height * .84f)) }
        passar(1_500)
        assertTrue(aVista("0 pontos, 0 de 5 bolinhas"))
    }

    @Test fun `quem ja ganhou hoje brinca igual, e o ossinho fica para amanha`() {
        foto("bolinha-amanha-roxo", Paleta.ROXO) {
            Bolinha(filhote.copy(tem = setOf("sala")).jaGanhou(beto, agora, "bolinha"), beto) { cuidados++; Premio(0, 0, false, false) }
        }
        partida()
        assertEquals(1, cuidados)
        tela.onNodeWithText("Ossinho amanhã").assertExists()
        tela.onNodeWithText("Pegar prêmio").assertDoesNotExist()
    }

    @Test fun `o que o outro ganhou hoje nao tira o meu`() {
        montar { Bolinha(filhote.jaGanhou(beto, agora, "bolinha")) }
        passar(800)
        tela.onNodeWithText("Ossinho amanhã").assertDoesNotExist()
    }

    @Test fun `depois do premio, brincar sem internet nao da aviso`() {
        montar { Bolinha(filhote.jaGanhou(ana, agora, "bolinha")) { cuidados++; error("sem internet") } }
        passar(800)
        partida()
        assertEquals(1, cuidados)
        tela.onNodeWithText("Ossinho amanhã").assertExists()
        tela.onNodeWithText("Pegar prêmio").assertDoesNotExist()
    }

    @Test fun `o que rendeu ontem nao conta hoje`() {
        montar { Bolinha(filhote.jaGanhou(ana, agora - 86_400_000, "bolinha")) }
        passar(800)
        tela.onNodeWithText("Ossinho amanhã").assertDoesNotExist()
    }

    @Test fun `sem internet no fim o premio espera, mesmo jogando de novo`() {
        montar { Bolinha { if (++cuidados < 3) error("sem internet") else premio } }
        passar(800)
        partida()
        denovo("bolinha-pegar-premio")
        tela.onNodeWithText("De novo").performClick()
        passar(2_000)
        noBalde()
        passar(5_000)
        tela.onNodeWithText("Pegar prêmio").performClick()
        passar(500)
        assertEquals(2, cuidados)
        tela.onNodeWithText("Pegar prêmio").performClick()
        passar(500)
        assertEquals(3, cuidados)
        tela.onNodeWithText("Pegar prêmio").assertDoesNotExist()
    }

    /** O banco avisa do nível novo antes de a resposta do servidor chegar. */
    @Test fun `a festa mostra o nivel que ele alcancou, e nao um a mais`() {
        var dele by mutableStateOf(filhote.copy(xp = 75))
        montar {
            Bolinha(dele) {
                dele = dele.copy(xp = 81)
                delay(100)
                premio.copy(subiu = true)
            }
        }
        passar(800)
        partida()
        tela.onNodeWithText("Nível 3!").assertExists()
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi", fontScale = 1.3f)
    @Test fun baixa() {
        foto("bolinha-baixa", depoisMs = 700) { Bolinha(vestido, ensinar = true) }
        partida()
        denovo("bolinha-baixa-fim", 0)
    }

    @Config(qualifiers = "w900dp-h700dp-xhdpi")
    @Test fun larga() = foto("bolinha-larga") { Bolinha(vestido) }
}
