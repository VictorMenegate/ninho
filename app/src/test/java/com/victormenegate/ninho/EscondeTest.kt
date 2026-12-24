package com.victormenegate.ninho

import com.victormenegate.ninho.filhote.brincar.ACHOU_S
import com.victormenegate.ninho.filhote.brincar.Esconde
import com.victormenegate.ninho.filhote.brincar.PALPEBRA_S
import com.victormenegate.ninho.filhote.brincar.RODADAS_DO_ESCONDE
import com.victormenegate.ninho.filhote.brincar.TipoDePista
import com.victormenegate.ninho.filhote.brincar.Vez
import com.victormenegate.ninho.filhote.brincar.arrumar
import com.victormenegate.ninho.filhote.brincar.avancar
import com.victormenegate.ninho.filhote.brincar.pista
import com.victormenegate.ninho.filhote.brincar.procurar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EscondeTest {
    private fun ate(j: Esconde, vez: Vez): Esconde {
        var agora = j
        repeat(2_000) {
            if (agora.vez == vez) return agora
            agora = avancar(agora, 1 / 60f)
        }
        error("não chegou em $vez")
    }

    private fun passar(j: Esconde, segundos: Float): Esconde {
        var agora = j
        repeat((segundos * 60).toInt()) { agora = avancar(agora, 1 / 60f) }
        return agora
    }

    /** Quanto tempo, em segundos, ele aparece numa procura de [segundos]. */
    private fun aVista(j: Esconde, segundos: Float): Float {
        var agora = j
        var vistos = 0
        repeat((segundos * 60).toInt()) {
            agora = avancar(agora, 1 / 60f)
            if (pista(agora) != null) vistos++
        }
        return vistos / 60f
    }

    @Test fun `cada rodada tem mais um esconderijo, e nenhum repetido`() {
        for (semente in 0..60) for (rodada in 0 until RODADAS_DO_ESCONDE) {
            val postos = arrumar(semente, rodada)
            assertEquals(4 + rodada, postos.size)
            assertEquals(postos.size, postos.map { it.qual }.toSet().size)
        }
    }

    @Test fun `errar nao passa a vez, acertar leva a proxima rodada, e na terceira acaba`() {
        var j = Esconde(7)
        repeat(RODADAS_DO_ESCONDE) { rodada ->
            j = passar(ate(j, Vez.PROCURANDO), PALPEBRA_S + .1f)
            assertEquals(rodada, j.rodada)
            assertTrue(j.postos.any { it.qual == j.dele })
            val errado = j.postos.first { it.qual != j.dele }.qual
            j = procurar(j, errado)
            assertEquals(Vez.PROCURANDO, j.vez)
            assertEquals(1, j.erros)
            j = procurar(j, j.dele)
            assertEquals(Vez.ACHOU, j.vez)
        }
        j = passar(j, ACHOU_S + .1f)
        assertEquals(Vez.FIM, j.vez)
    }

    @Test fun `ele nunca se esconde duas vezes seguidas no mesmo lugar`() {
        for (semente in 0..60) {
            var j = Esconde(semente)
            repeat(RODADAS_DO_ESCONDE - 1) {
                val antes = j.dele
                j = passar(ate(j, Vez.PROCURANDO), PALPEBRA_S + .1f)
                j = ate(procurar(j, j.dele), Vez.CONTANDO)
                assertNotEquals(antes, j.dele)
            }
        }
    }

    @Test fun `de olhos fechados nao ha pista, e o toque nao vale`() {
        val contando = ate(Esconde(3), Vez.CONTANDO)
        assertNull(pista(contando))
        assertEquals(contando, procurar(contando, contando.dele))
        assertEquals(1f, contando.palpebra)
    }

    @Test fun `a primeira rodada mostra as quatro pistas`() {
        var j = ate(Esconde(5), Vez.PROCURANDO)
        val vistas = mutableSetOf<TipoDePista>()
        repeat(60 * 9) {
            j = avancar(j, 1 / 60f)
            pista(j)?.let { vistas += it.tipo }
        }
        assertEquals(TipoDePista.entries.toSet(), vistas)
    }

    @Test fun `a pista encurta a cada rodada e clareia para quem demora ou erra`() {
        val primeira = ate(Esconde(5), Vez.PROCURANDO)
        val terceira = primeira.copy(rodada = 2, postos = arrumar(5, 2))
        assertTrue(aVista(terceira, 6f) < aVista(primeira, 6f) * .7f)
        assertTrue(aVista(passar(terceira, 20f), 6f) > aVista(terceira, 6f) * 1.5f)
        assertTrue(aVista(terceira.copy(erros = 3), 6f) > aVista(terceira, 6f) * 1.5f)
        val tarde = passar(terceira, 21f)
        assertTrue(generateSequence(tarde) { avancar(it, 1 / 60f) }.take(300).mapNotNull(::pista).all { it.tipo == TipoDePista.CARA || it.tipo == TipoDePista.RABO })
    }
}
