package com.victormenegate.ninho

import com.victormenegate.ninho.filhote.brincar.ACHOU_S
import com.victormenegate.ninho.filhote.brincar.ATRASO_S
import com.victormenegate.ninho.filhote.brincar.Esconde
import com.victormenegate.ninho.filhote.brincar.Esconderijo
import com.victormenegate.ninho.filhote.brincar.METAS
import com.victormenegate.ninho.filhote.brincar.PALPEBRA_S
import com.victormenegate.ninho.filhote.brincar.RODADAS_DO_ESCONDE
import com.victormenegate.ninho.filhote.brincar.TipoDePista
import com.victormenegate.ninho.filhote.brincar.Vez
import com.victormenegate.ninho.filhote.brincar.arrumar
import com.victormenegate.ninho.filhote.brincar.atraso
import com.victormenegate.ninho.filhote.brincar.avancar
import com.victormenegate.ninho.filhote.brincar.engodo
import com.victormenegate.ninho.filhote.brincar.pista
import com.victormenegate.ninho.filhote.brincar.procurar
import kotlin.random.Random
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
            // A de noite tem os mesmos seis: o que cresce ali é o escuro.
            assertEquals((4 + rodada).coerceAtMost(6), postos.size)
            assertEquals(postos.size, postos.map { it.qual }.toSet().size)
        }
    }

    @Test fun `errar nao passa a vez, acertar leva a proxima rodada, e na ultima acaba`() {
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

    @Test fun `sem erro vale mais, e depressa mais ainda`() {
        val abriu = passar(ate(Esconde(7), Vez.PROCURANDO), PALPEBRA_S + .5f)
        fun achar(j: Esconde) = procurar(j, j.dele).pontos
        assertTrue(achar(abriu) > achar(passar(abriu, 4f)))
        assertTrue(achar(passar(abriu, 4f)) > achar(passar(abriu, 4f).copy(erros = 1)))
        assertTrue("achar sempre vale", achar(passar(abriu, 60f).copy(erros = 9)) > 0)
    }

    @Test fun `as vezes ele se atrasa na segunda ou na terceira rodada, e pego no caminho vale mais`() {
        val atrasos = (0 until 2_000).map(::atraso)
        assertEquals(setOf(null, 1, 2), atrasos.toSet())
        assertTrue(atrasos.count { it != null } in 700..1_100)

        val semente = (0..99).first { atraso(it) == 1 }
        val rodada = Esconde(semente, rodada = 1, postos = arrumar(semente, 1), dele = arrumar(semente, 1).first().qual, vez = Vez.PROCURANDO)
        val correndo = passar(rodada, ATRASO_S * .6f)
        assertTrue(correndo.caminho > 0 && correndo.caminho < 1)
        assertNull("correndo ele não dá pista: já está à vista", pista(correndo))
        val escondido = passar(rodada, ATRASO_S + .1f)
        assertEquals(1f, escondido.caminho)
        val pego = procurar(correndo, correndo.dele)
        assertTrue(pego.feito < 1)
        assertTrue(pego.pontos > procurar(escondido, escondido.dele).pontos + 3)
    }

    @Test fun `o bicho nunca mexe o lugar dele, e nao vem na primeira rodada`() {
        for (semente in 0..40) for (rodada in 0 until RODADAS_DO_ESCONDE) {
            val postos = arrumar(semente, rodada)
            var j = Esconde(semente, rodada = rodada, postos = postos, dele = postos[semente % postos.size].qual, vez = Vez.PROCURANDO)
            val vistos = mutableSetOf<Int>()
            repeat(60 * 9) {
                j = avancar(j, 1 / 60f)
                engodo(j)?.let {
                    assertNotEquals(j.dele, it.onde)
                    vistos += it.vez
                }
            }
            assertEquals(if (rodada == 0) 0 else 2, vistos.size)
        }
    }

    @Test fun `de noite ele so se mostra na luz ou late`() {
        val postos = arrumar(4, RODADAS_DO_ESCONDE - 1)
        val noite = Esconde(4, rodada = RODADAS_DO_ESCONDE - 1, postos = postos, dele = postos[2].qual, vez = Vez.PROCURANDO)
        val vistas = generateSequence(noite) { avancar(it, 1 / 60f) }.take(60 * 9).mapNotNull(::pista).map { it.tipo }.toSet()
        assertEquals(setOf(TipoDePista.RABO, TipoDePista.CARA, TipoDePista.AU), vistas)
    }

    /** Uma partida de quem [nota] tantas das pistas, leva [reflexo] segundos para tocar, [cai] no bicho e [chuta] tantas vezes por segundo. */
    private fun partida(semente: Int, sorte: Random, nota: Float, reflexo: Float, cai: Float, chuta: Float): Int {
        var j = Esconde(semente)
        var alvo: Esconderijo? = null
        var reage = 0f
        val bichos = mutableSetOf<Int>()
        val perdidas = mutableSetOf<Int>()
        fun vai(onde: Esconderijo) {
            alvo = onde
            reage = reflexo * (.8f + .5f * sorte.nextFloat())
        }
        while (j.vez != Vez.FIM) {
            j = avancar(j, 1 / 30f)
            if (j.vez != Vez.PROCURANDO) {
                alvo = null
                continue
            }
            val indo = alvo
            if (indo != null) {
                reage -= 1 / 30f
                if (reage <= 0) {
                    j = procurar(j, indo)
                    alvo = null
                }
                continue
            }
            // De noite só se vê o que a lanterna mostra, um lugar por vez.
            val naLuz = if (j.ultima) j.postos[(j.tempo / (reflexo * 1.4f)).toInt() % j.postos.size].qual else null
            fun ve(onde: Esconderijo) = naLuz == null || naLuz == onde
            val dica = pista(j)?.takeIf { ve(j.dele) && j.rodada * 100 + it.vez !in perdidas }
            if (dica != null && sorte.nextFloat() > nota) perdidas += j.rodada * 100 + dica.vez
            val bicho = engodo(j)?.takeIf { ve(it.onde) && bichos.add(j.rodada * 10 + it.vez) }
            when {
                j.caminho < 1 || (dica != null && j.rodada * 100 + dica.vez !in perdidas) -> vai(j.dele)
                bicho != null && sorte.nextFloat() < cai -> vai(bicho.onde)
                sorte.nextFloat() < chuta / 30 -> vai(j.postos.random(sorte).qual)
            }
        }
        return j.pontos
    }

    @Test fun `quem joga ate o fim leva uma estrela, e a terceira pede treino`() {
        val metas = METAS.getValue("esconde")
        fun jogar(nota: Float, reflexo: Float, cai: Float, chuta: Float): List<Int> {
            val sorte = Random(11)
            return List(1_500) { partida(it, sorte, nota, reflexo, cai, chuta) }.sorted()
        }
        fun parte(jogos: List<Int>, estrelas: Int) = jogos.count { metas.estrelas(it) >= estrelas } * 100 / jogos.size
        val comeca = jogar(.5f, 1.1f, .8f, .4f)
        val casual = jogar(.75f, .8f, .45f, .1f)
        val treinou = jogar(.95f, .45f, .08f, 0f)
        for ((quem, jogos) in listOf("comeca" to comeca, "casual" to casual, "treinou" to treinou)) {
            println("esconde $quem p10 ${jogos[150]} meio ${jogos[750]} p90 ${jogos[1350]} estrelas ${(1..3).map { parte(jogos, it) }}")
        }
        assertEquals(100, parte(comeca, 1))
        assertTrue(parte(comeca, 3) < 10)
        assertTrue(parte(casual, 2) > 70)
        assertTrue(parte(casual, 3) in 5..40)
        assertTrue(parte(treinou, 3) > 70)
    }
}
