package com.victormenegate.ninho

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import com.victormenegate.ninho.afazeres.Afazer
import com.victormenegate.ninho.afazeres.SorteioConteudo
import com.victormenegate.ninho.afazeres.Tipo
import com.victormenegate.ninho.afazeres.sortear
import com.victormenegate.ninho.afazeres.sorteaveis
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.TemaNinho
import java.time.LocalDate
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

class SorteioTest : Fotos() {
    private val hoje = LocalDate.parse("2026-12-28")
    private val filme = Afazer("f", "Maratona de Natal", tipo = Tipo.FILME)
    private val pizza = Afazer("p", "Pizza no forno da vó", tipo = Tipo.COMER, dia = hoje.minusDays(3))
    private val massa = Afazer("m", "Cozinhar aquela receita de lasanha que a gente viu e nunca teve coragem de tentar", tipo = Tipo.COMER)
    private val parque = Afazer("q", "Ver o pôr do sol no parque", tipo = Tipo.PASSEIO, dia = hoje)
    private val antigo = Afazer("a", "Montar o quebra-cabeça")
    private val planos = listOf(filme, pizza, massa, parque, antigo)

    private fun passar(ms: Long) {
        tela.mainClock.advanceTimeByFrame()
        tela.waitForIdle()
        tela.mainClock.advanceTimeBy(ms)
    }

    /** O botão de baixo; o do filtro, de mesmo nome, tem descrição. */
    private fun outro() = tela.onNode(hasText("Outro") and !hasContentDescription("Outro"))

    private fun naTela() = planos.single { um -> tela.onAllNodesWithText(um.texto).fetchSemanticsNodes().isNotEmpty() }

    @Test fun `entra o que esta aberto e nao ficou para depois`() {
        val fora = listOf(Afazer("d", "Show", dia = hoje.plusDays(1)), Afazer("x", "Já foi", feito = true))
        assertEquals(planos, (planos + fora).sorteaveis(hoje))
        assertEquals(listOf(pizza, massa), planos.sorteaveis(hoje, Tipo.COMER))
        assertEquals("sem tipo conta como outro", listOf(antigo), planos.sorteaveis(hoje, Tipo.OUTRO))
    }

    @Test fun `nao repete ate acabar, e depois nao traz o mesmo em seguida`() {
        for (semente in 0..30) {
            val acaso = Random(semente)
            var sairam = emptyList<String>()
            repeat(planos.size) { sairam = sortear(planos, sairam, acaso) }
            assertEquals(planos.map { it.id }.toSet(), sairam.toSet())
            val ultimo = sairam.last()
            sairam = sortear(planos, sairam, acaso)
            assertEquals(1, sairam.size)
            assertNotEquals(ultimo, sairam.last())
        }
        assertEquals("um só", listOf("f"), sortear(listOf(filme), listOf("f")))
        assertEquals(emptyList<String>(), sortear(emptyList(), emptyList()))
    }

    @Test fun `ele fareja, traz um, e outro nao repete`() {
        val topados = mutableListOf<Afazer>()
        var acabou = 0
        foto("sorteio-farejando", depoisMs = 700) {
            SorteioConteudo(planos, hoje, mapOf(Lugar.PESCOCO to "bandana-azul"), aoTopar = { topados += it }, aoAcabar = { acabou++ }, acaso = Random(3))
        }
        tela.onNodeWithText("Bora!").assertIsNotEnabled()
        denovo("sorteio-farejando-2", 700)
        passar(1_800)
        denovo("sorteio-trouxe", 300)
        val vistos = mutableListOf(naTela())
        repeat(planos.size - 1) {
            outro().performClick()
            passar(2_600)
            vistos += naTela()
        }
        assertEquals(planos.toSet(), vistos.toSet())
        denovo("sorteio-outro")
        tela.onNodeWithText("Bora!").assertIsEnabled().performClick()
        passar(500)
        denovo("sorteio-bora", 200)
        assertEquals(listOf(vistos.last()), topados)
        assertEquals(0, acabou)
        passar(1_500)
        assertEquals(1, acabou)
    }

    @Test fun `o filtro so traz daquele tipo, e um so nao tem outro`() {
        foto("sorteio-roxo", Paleta.ROXO, 2_900) { SorteioConteudo(listOf(filme, pizza, massa), hoje, acaso = Random(1)) }
        tela.onNodeWithContentDescription("Passeio").assertIsNotEnabled()
        tela.onNodeWithContentDescription("Comer").performClick()
        passar(2_600)
        assertTrue(naTela() in listOf(pizza, massa))
        tela.onNodeWithContentDescription("Filme").performClick()
        passar(2_600)
        assertEquals(filme, naTela())
        denovo("sorteio-um-so")
        outro().assertIsNotEnabled()
        tela.onNodeWithText("Bora!").assertIsEnabled()
    }

    @Test fun `girar a tela guarda o que ele trouxe`() {
        tela.mainClock.autoAdvance = false
        val giro = StateRestorationTester(tela)
        giro.setContent { TemaNinho { SorteioConteudo(planos, hoje, acaso = Random(5)) } }
        passar(2_600)
        val antes = naTela()
        giro.emulateSavedInstanceStateRestore()
        passar(300)
        assertEquals(antes, naTela())
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun pequena() = foto("sorteio-pequeno", Paleta.ROXO, 3_000) {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) { SorteioConteudo(listOf(massa), hoje) }
    }
}
