package com.victormenegate.ninho

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.brincar.BolinhaConteudo
import com.victormenegate.ninho.filhote.brincar.CaboConteudo
import com.victormenegate.ninho.filhote.brincar.naFrente
import com.victormenegate.ninho.nuvem.FalhaDeRegra
import com.victormenegate.ninho.tela.Paleta
import kotlinx.coroutines.delay
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config

class BrincarFotos : Fotos() {
    private val agora = 1_800_000_000_000
    private var cuidados = 0
    private val premio = Premio(6, 2, subiu = false, aprendeu = false)
    private val filhote = Filhote("Golden", 0, 105, emptyMap(), tem = setOf("sala", "quintal"))

    @Composable
    private fun Bolinha(f: Filhote = filhote, ensinar: Boolean = false) = BolinhaConteudo(
        ana, f, Contrato.de(LocalContext.current), agora, {}, { cuidados++; premio }, ensinar = ensinar,
    )

    private fun lancar(x: Float) = tela.onNodeWithContentDescription("Lançar a bolinha").performTouchInput {
        swipe(Offset(width / 2f, height * .86f), Offset(width / 2f + x, height * .6f), 120)
    }

    private fun androidx.compose.ui.test.TouchInjectionScope.swipe(de: Offset, ate: Offset, ms: Long) {
        down(de)
        for (i in 1..6) moveTo(de + (ate - de) * (i / 6f), ms / 6)
        up()
    }

    private fun passar(ms: Long) = tela.mainClock.advanceTimeBy(ms)

    @Test fun bolinha() {
        foto("bolinha-dica", depoisMs = 800) { Bolinha(ensinar = true) }
        lancar(160f)
        denovo("bolinha-voando", 450)
        denovo("bolinha-pegando", 650)
        passar(2_500)
        lancar(-250f)
        passar(3_500)
        assertEquals(0, cuidados)
        lancar(0f)
        passar(1_400)
        denovo("bolinha-voltando", 100)
        var quadros = 0
        while (cuidados == 0 && quadros++ < 400) passar(16)
        assertEquals(1, cuidados)
        denovo("bolinha-rodada", 450)
    }

    /** Uma busca inteira: vai de costas atrás da bola, morde, dá a meia-volta de lado e vem de frente com ela. */
    @Test fun busca() {
        montar { Bolinha() }
        passar(800)
        lancar(160f)
        denovo("bolinha-indo", 700)
        denovo("bolinha-mordendo", 700)
        denovo("bolinha-virando", 300)
        denovo("bolinha-vindo", 400)
    }

    @Test fun bolinhaEsperando() {
        foto("bolinha-espera-roxo", Paleta.ROXO) {
            BolinhaConteudo(
                beto, filhote.copy(ultimas = mapOf("bolinha" to agora - 120_000), tem = setOf("sala")),
                Contrato.de(LocalContext.current), agora, {}, { cuidados++; throw FalhaDeRegra("muito-cedo") },
            )
        }
        umaRodada()
        assertEquals(1, cuidados)
        denovo("bolinha-espera-3")
        tela.onNodeWithText("Ossinho em 8\u00A0min").assertExists()
        tela.onNodeWithText("Pegar prêmio").assertDoesNotExist()
    }

    @Test fun `na espera, brincar sem internet nao da aviso`() {
        montar {
            BolinhaConteudo(ana, filhote.copy(ultimas = mapOf("bolinha" to agora - 120_000)), Contrato.de(LocalContext.current), agora, {}, { cuidados++; error("sem internet") })
        }
        passar(800)
        umaRodada()
        assertEquals(1, cuidados)
        tela.onNodeWithText("Ossinho em 8\u00A0min").assertExists()
        tela.onNodeWithText("Pegar prêmio").assertDoesNotExist()
    }

    private fun umaRodada() = repeat(3) {
        lancar(0f)
        passar(if (it < 2) 5_000 else 3_900)
    }

    /** Quinze minutos atrasado, o celular acha que falta muito; o servidor já dá. */
    @Test fun `o relogio errado do celular nao esconde o premio`() {
        foto("bolinha-relogio-atrasado") {
            BolinhaConteudo(ana, filhote.copy(ultimas = mapOf("bolinha" to agora + 4 * 60_000)), Contrato.de(LocalContext.current), agora, {}, { cuidados++; premio })
        }
        umaRodada()
        assertEquals(1, cuidados)
        tela.onNodeWithText("Sem ossinho agora").assertDoesNotExist()
    }

    @Test fun `sem internet no fim o premio espera, mesmo jogando de novo`() {
        foto("bolinha-sem-internet") {
            BolinhaConteudo(ana, filhote, Contrato.de(LocalContext.current), agora, {}, { if (++cuidados < 3) error("sem internet") else premio })
        }
        umaRodada()
        passar(4_000)
        denovo("bolinha-pegar-premio")
        lancar(0f)
        passar(5_000)
        tela.onNodeWithText("Pegar prêmio").performClick()
        passar(500)
        assertEquals(2, cuidados)
        tela.onNodeWithText("Pegar prêmio").performClick()
        passar(500)
        assertEquals(3, cuidados)
        tela.onNodeWithText("Pegar prêmio").assertDoesNotExist()
    }

    @Test fun `o leitor de tela sabe quem esta ganhando`() {
        assertEquals(listOf("Ele na frente", "Empatados", "Você na frente"), listOf(-.4f, .1f, .4f).map(::naFrente))
    }

    @Test fun cabo() {
        foto("cabo-dica") {
            CaboConteudo(ana, filhote, Contrato.de(LocalContext.current), agora, {}, { cuidados++; premio }, ensinar = true)
        }
        val corda = tela.onNodeWithContentDescription("Puxar a corda")
        fun puxar() {
            corda.performTouchInput { swipe(Offset(width * .35f, height * .85f), Offset(width * .85f, height * .85f), 200) }
            passar(400)
        }
        repeat(6) { puxar() }
        denovo("cabo-puxando", 50)
        var vezes = 0
        while (cuidados == 0 && vezes++ < 30) puxar()
        assertEquals(1, cuidados)
        denovo("cabo-ganhou", 1_500)
        tela.onNodeWithText("Você ganhou!").assertExists()
    }

    @Test fun caboEle() {
        foto("cabo-roxo", Paleta.ROXO) {
            CaboConteudo(beto, filhote, Contrato.de(LocalContext.current), agora, {}, { cuidados++; premio })
        }
        val corda = tela.onNodeWithContentDescription("Puxar a corda")
        corda.performTouchInput { down(center); up() }
        passar(7_900)
        denovo("cabo-rosnando", 0)
        // Dois puxões, para a disputa chegar aberta aos segundos finais.
        repeat(2) { corda.performTouchInput { swipe(centerLeft, centerRight, 200) }; passar(400) }
        passar(3_600)
        denovo("cabo-acabando", 0)
        var quadros = 0
        while (cuidados == 0 && quadros++ < 700) passar(16)
        assertEquals(1, cuidados)
        denovo("cabo-volta", 700)
        denovo("cabo-ele-ganhou", 2_600)
    }

    /** O banco avisa do nível novo antes de a resposta do servidor chegar. */
    @Test fun `a festa mostra o nivel que ele alcancou, e nao um a mais`() {
        var dele by mutableStateOf(filhote.copy(xp = 75))
        foto("bolinha-nivel") {
            BolinhaConteudo(
                ana, dele, Contrato.de(LocalContext.current), agora, {},
                {
                    dele = dele.copy(xp = 81)
                    delay(100)
                    premio.copy(subiu = true)
                },
            )
        }
        repeat(3) {
            lancar(0f)
            passar(5_000)
        }
        tela.onNodeWithText("Nível 3!").assertExists()
    }

    @Test fun `subir de nivel espera a bola que esta no ar`() {
        foto("bolinha-nivel-espera") {
            BolinhaConteudo(ana, filhote.copy(xp = 75), Contrato.de(LocalContext.current), agora, {}, { premio.copy(subiu = true) })
        }
        repeat(2) {
            lancar(0f)
            passar(5_000)
        }
        lancar(0f)
        // A terceira entrega paga; já lança de novo antes de a festa abrir.
        while (tela.onAllNodesWithContentDescription("3 de 3 estrelas").fetchSemanticsNodes().isEmpty()) passar(16)
        lancar(0f)
        passar(2_000)
        tela.onNodeWithText("Nível 3!").assertDoesNotExist()
        passar(4_000)
        tela.onNodeWithText("Nível 3!").assertExists()
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun baixa() = foto("bolinha-baixa") { Bolinha(ensinar = true) }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun caboBaixo() = foto("cabo-baixo") {
        CaboConteudo(ana, filhote, Contrato.de(LocalContext.current), agora, {}, { premio }, ensinar = true)
    }
}
