package com.victormenegate.ninho

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Necessidade
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.arte.BOCA
import com.victormenegate.ninho.filhote.brincar.BanhoConteudo
import com.victormenegate.ninho.filhote.brincar.ComerConteudo
import com.victormenegate.ninho.nuvem.FalhaDeRegra
import com.victormenegate.ninho.tela.Paleta
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config
import java.time.ZonedDateTime

class CuidadoFotos : Fotos() {
    private val agora = ZonedDateTime.parse("2026-12-23T15:00:00-03:00").toInstant().toEpochMilli()
    private val comidas = mutableListOf<String>()
    private var banhos = 0
    private val lojas = mutableListOf<String>()

    private fun filhote(barriga: Int = 40, banho: Int = 20) = Filhote(
        nome = "Golden", nasceu = 0, xp = 105,
        necessidades = mapOf(Necessidade.BARRIGA to barriga, Necessidade.BANHO to banho)
            .mapValues { Filhote.Medida(it.value.toDouble(), agora) },
        mochila = mapOf("cenoura" to 3, "biscoito" to 1, "osso" to 12),
    )

    @Composable
    private fun Comer(filhote: Filhote) = ComerConteudo(
        filhote, Contrato.de(LocalContext.current), agora, 42,
        cuidar = { comidas += it; Premio(3, 0, subiu = false, aprendeu = false) },
        aoVoltar = {}, abrirLoja = { lojas += it },
    )

    @Composable
    private fun Banho(
        filhote: Filhote, ensinar: Boolean = false,
        cuidar: suspend () -> Premio = { banhos++; Premio(10, 2, subiu = false, aprendeu = false) },
    ) = BanhoConteudo(filhote, Contrato.de(LocalContext.current), agora, 42, cuidar, aoVoltar = {}, ensinar = ensinar)

    private fun no(descricao: String) = tela.onNodeWithContentDescription(descricao)

    private fun centro(descricao: String) = no(descricao).fetchSemanticsNode().boundsInRoot.center

    @Test fun arrastarAteABoca() {
        foto("comer") { Comer(filhote()) }
        // O dedo fica um pouco abaixo da boca, porque a comida anda acima dele.
        val quadro = no("Golden").fetchSemanticsNode().boundsInRoot
        val boca = quadro.topLeft + Offset(quadro.width * BOCA.x, quadro.height * BOCA.y + 92f)
        val de = centro("Cenoura, 3")
        no("Cenoura, 3").performTouchInput { down(center); moveBy((boca - de) * .6f) }
        denovo("comer-arrastando", 500)
        no("Cenoura, 3").performTouchInput { moveBy((boca - de) * .4f + Offset(0f, 100f)); up() }
        denovo("comer-mordendo", 750)
        assertEquals(listOf("cenoura"), comidas)
        tela.mainClock.advanceTimeBy(1_500)
        no("Ração, à vontade").performTouchInput { click() }
        // Sem isto o que mudou no toque não é avisado com o relógio parado.
        tela.waitForIdle()
        denovo("comer-depois", 2_300)
        tela.onNodeWithText("Delícia!").assertExists()
        assertEquals(listOf("cenoura", "racao"), comidas)
        no("Bolo, comprar na loja").performTouchInput { click() }
        assertEquals(listOf("bolo"), lojas)
        assertEquals(2, comidas.size)
    }

    @Test fun `dedo parado na boca da uma comida so`() {
        foto("comer-dedo-parado") { Comer(filhote(barriga = 10)) }
        val quadro = no("Golden").fetchSemanticsNode().boundsInRoot
        val boca = quadro.topLeft + Offset(quadro.width * BOCA.x, quadro.height * BOCA.y + 92f)
        val cenoura = no("Cenoura, 3")
        cenoura.performTouchInput { down(center); moveBy((boca - centro("Cenoura, 3")) * .5f) }
        repeat(60) { i ->
            tela.onNodeWithContentDescription("Cenoura", substring = true)
                .performTouchInput { if (i == 0) moveBy((boca - centro("Cenoura, 3")) * .5f) else moveBy(Offset(if (i % 2 == 0) 4f else -4f, 0f)) }
            tela.mainClock.advanceTimeBy(100)
        }
        assertEquals(listOf("cenoura"), comidas)
        // Soltou, pode dar outra.
        tela.onNodeWithContentDescription("Cenoura", substring = true).performTouchInput { up() }
        no("Ração, à vontade").performTouchInput { click() }
        assertEquals(listOf("cenoura", "racao"), comidas)
    }

    @Test fun cheio() {
        foto("comer-roxo", Paleta.ROXO) { Comer(filhote(barriga = 100).copy(cenario = "quintal")) }
        no("Ração, à vontade").performTouchInput { click() }
        tela.waitForIdle()
        denovo("comer-cheio", 250)
        tela.onNodeWithText("Tô cheio").assertExists()
        assertEquals(emptyList<String>(), comidas)
    }

    @Test fun banho() {
        foto("banho", depoisMs = 1_300) { Banho(filhote(), ensinar = true) }
        no("Esponja").performTouchInput { click() }
        no("Golden").performTouchInput {
            down(Offset(width * .3f, height * .7f))
            moveTo(Offset(width * .7f, height * .72f))
            moveTo(Offset(width * .4f, height * .82f))
        }
        denovo("banho-espuma", 300)
        no("Golden").performTouchInput { up() }
        tocarEnquantoHouver("Esponja")
        denovo("banho-ensaboado", 1_000)
        no("Golden").performTouchInput {
            down(Offset(width * .3f, height * .3f))
            moveTo(Offset(width * .45f, height * .4f))
        }
        denovo("banho-chuveiro", 300)
        no("Golden").performTouchInput { up() }
        tocarEnquantoHouver("Chuveiro")
        denovo("banho-sacudindo", 250)
        denovo("banho-pronto", 3_500)
        assertEquals(1, banhos)
    }

    /** O outro deu banho antes, ou a resposta do nosso se perdeu: repetir daria o mesmo não por uma hora. */
    @Test fun `banho que o servidor ja tem termina limpo`() {
        foto("banho-ja-dado") { Banho(filhote()) { throw FalhaDeRegra("muito-cedo") } }
        tocarEnquantoHouver("Esponja")
        tocarEnquantoHouver("Chuveiro")
        denovo("banho-ja-dado", 3_500)
        tela.onNodeWithText("Cheirosinho!").assertExists()
        tela.onNodeWithText("Voltar").assertExists()
        tela.onNodeWithText("De novo").assertDoesNotExist()
    }

    @Test fun `sem internet da para secar de novo`() {
        foto("banho-sem-internet") { Banho(filhote()) { banhos++; error("sem internet") } }
        tocarEnquantoHouver("Esponja")
        tocarEnquantoHouver("Chuveiro")
        denovo("banho-sem-internet", 3_500)
        tela.onNodeWithText("De novo").performTouchInput { click() }
        tela.mainClock.advanceTimeBy(500)
        assertEquals(2, banhos)
    }

    private fun tocarEnquantoHouver(descricao: String) = repeat(3) {
        if (tela.onAllNodesWithContentDescription(descricao).fetchSemanticsNodes().isNotEmpty()) no(descricao).performTouchInput { click() }
        tela.mainClock.advanceTimeBy(100)
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun cheiroso() = foto("banho-cheiroso-roxo", Paleta.ROXO) {
        Banho(filhote(banho = 95).copy(ultimas = mapOf("banho" to agora - 18 * 60_000), cenario = "praia"))
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun baixa() = foto("comer-baixa") { Comer(filhote(barriga = 12).copy(mochila = emptyMap())) }
}
