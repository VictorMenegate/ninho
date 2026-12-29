package com.victormenegate.ninho.filhote.brincar

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val TODOS = listOf("sentar", "pata", "latir", "deitar", "rolar")

class ShowRegrasTest {
    private fun Show.depois(segundos: Float): Show {
        var j = this
        repeat((segundos * 60).toInt()) { j = avancar(j, 1f / 60) }
        return j
    }

    private fun Show.errado() = sabidos.first { it != esperado }

    /** A sequência inteira sem um tropeço, já no pedido seguinte. */
    private fun Show.inteira(): Show {
        var j = this
        repeat(pedido.size) { j = mostrar(j, j.esperado!!) }
        return j.depois(TROCA_S + .1f)
    }

    private fun naRodada(qual: Int, semente: Int = 7): Show {
        var j = Show(semente, TODOS)
        repeat(qual) { j = j.inteira() }
        return j
    }

    @Test fun `a plateia so pede o que ele sabe`() {
        for (quantos in 2..5) for (semente in 0..60) {
            val sabidos = TODOS.shuffled(Random(semente)).take(quantos)
            var antes = emptyList<String>()
            val tudo = mutableListOf<String>()
            for (rodada in 0..14) {
                val pedido = pedidoDa(semente, rodada, sabidos, antes)
                assertTrue("$pedido com $sabidos", pedido.all { it in sabidos })
                assertNotEquals("o mesmo pedido duas vezes", antes, pedido)
                antes = pedido
                tudo += pedido
            }
            assertTrue("tres seguidos em $tudo", tudo.windowed(3).none { it.toSet().size == 1 })
        }
    }

    @Test fun `a mesma semente pede o mesmo, e outra pede diferente`() {
        assertEquals(pedidoDa(3, 8, TODOS), pedidoDa(3, 8, TODOS))
        assertTrue((0..20).map { pedidoDa(it, 8, TODOS) }.toSet().size > 15)
    }

    @Test fun `a sequencia cresce ate seis`() {
        assertEquals(listOf(1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 6), (0..11).map(::tamanhoDoPedido))
        assertEquals(6, naRodada(30).pedido.size)
    }

    @Test fun `nas duas primeiras os cartoes ficam abertos`() {
        for (rodada in 0..1) {
            val j = naRodada(rodada).depois(5f)
            assertTrue(j.pedido.indices.all(j::aberto))
        }
    }

    @Test fun `da terceira em diante viram depois de um instante, e cada acerto desvira o seu`() {
        val j = naRodada(2)
        assertTrue(j.depois(olharS(2) - .1f).let { it.aberto(0) && it.aberto(1) })
        val virado = j.depois(olharS(2) + .1f)
        assertFalse(virado.aberto(0) || virado.aberto(1))
        val um = mostrar(virado, virado.pedido[0])
        assertTrue(um.aberto(0))
        assertFalse(um.aberto(1))
    }

    @Test fun `quem comeca antes de virarem nao joga com eles abertos`() {
        val j = naRodada(3).depois(.3f)
        assertFalse(mostrar(j, j.esperado!!).aberto(1))
    }

    @Test fun `errar tira tempo e mostra o certo por um instante`() {
        val j = naRodada(4).depois(olharS(3) + .2f)
        val errou = mostrar(j, j.errado())
        assertEquals(j.resta - ERRO_CUSTA_S, errou.resta, .001f)
        assertEquals("o pedido espera o mesmo truque", j.esperado, errou.esperado)
        assertEquals(j.pontos, errou.pontos)
        assertTrue(errou.aberto(0))
        assertFalse("so o da vez", errou.aberto(1))
        assertFalse("e vira de novo", errou.depois(MOSTRA_O_CERTO_S + .1f).aberto(0))
    }

    @Test fun `errar nunca encerra a partida`() {
        var j = Show(1, TODOS)
        repeat(100) { j = mostrar(j, j.errado()) }
        assertEquals(VezDoShow.PEDINDO, j.vez)
        assertEquals(FIO_S, j.resta, .001f)
        val fio = j.depois(.3f)
        assertEquals("no fio, errar nao devolve tempo", fio.resta, mostrar(fio, fio.errado()).resta, .001f)
        assertEquals("quem encerra e o relogio", VezDoShow.FIM, j.depois(.7f).vez)
    }

    @Test fun `a sequencia inteira devolve tempo sem passar do teto`() {
        val cheio = Show(1, TODOS)
        assertEquals(SHOW_S, mostrar(cheio, cheio.esperado!!).resta, .001f)
        val gasto = cheio.depois(20f)
        assertEquals(gasto.resta + devolveS(0), mostrar(gasto, gasto.esperado!!).resta, .001f)
        assertTrue((0..40).all { devolveS(it) >= 1f && devolveS(it + 1) <= devolveS(it) })
    }

    @Test fun `entre um pedido e outro o relogio para`() {
        val gasto = Show(1, TODOS).depois(20f)
        val feito = mostrar(gasto, gasto.esperado!!)
        assertEquals(VezDoShow.TROCANDO, feito.vez)
        assertNull(feito.esperado)
        assertEquals(feito.resta, feito.depois(TROCA_S - .1f).resta, .001f)
        assertEquals("gesto no intervalo nao e erro", feito, mostrar(feito, "pata"))
        assertEquals(1, feito.depois(TROCA_S + .1f).rodada)
    }

    @Test fun `o bonus das seguidas cresce ate o teto e zera no erro`() {
        val aMais = generateSequence(Show(1, TODOS)) { it.inteira() }.drop(1).take(9).map { it.ganhou - tamanhoDoPedido(it.rodada - 1) }.toList()
        assertEquals(listOf(0, 1, 2, 3, 4, 5, 5, 5, 5), aMais)
        val j = naRodada(4)
        assertEquals(4, j.limpas)
        val errou = mostrar(j, j.errado())
        assertEquals(0, errou.limpas)
        val fim = errou.inteira()
        assertEquals("a de quem errou nao conta como limpa", 0, fim.limpas)
        assertEquals("mas inteira ela vale", 3, fim.ganhou)
        assertEquals(1, fim.inteira().limpas)
    }

    @Test fun `quem para ve o gesto, e quem se perde ve o cartao`() {
        val aberto = Show(1, TODOS)
        assertNull(aberto.depois(AJUDA_S - .1f).ajuda)
        assertEquals(aberto.esperado, aberto.depois(AJUDA_S + .1f).ajuda)
        val virado = naRodada(2).depois(olharS(2) + .1f)
        assertNull("de memoria a mao nao entrega", virado.depois(AJUDA_S - olharS(2)).ajuda)
        var seis = naRodada(10)
        while (!seis.virou) seis = avancar(seis, 1f / 60).also { assertNull("nem pisca antes de os seis virarem", it.ajuda) }
        val perdido = virado.depois(PERDIDO_S)
        assertTrue(perdido.aberto(0))
        assertEquals(perdido.esperado, perdido.ajuda)
        var teimoso = virado
        repeat(2) { teimoso = mostrar(teimoso, teimoso.errado()) }
        assertEquals("errou duas vezes o mesmo", teimoso.esperado, teimoso.depois(MOSTRA_O_CERTO_S + .1f).ajuda)
    }

    /** [reacao] entre um gesto e outro, e a chance de errar com o cartão à vista e de memória. */
    private class Quem(val reacao: Float, val erra: Float, val esquece: Float, val olha: Float)

    private val dedo = mapOf("sentar" to .45f, "pata" to .15f, "latir" to .15f, "deitar" to 1.15f, "rolar" to .8f)

    private fun Show.jogada(quem: Quem, acaso: Random): Show {
        if (vez == VezDoShow.TROCANDO) return depois(TROCA_S + .02f)
        val deMemoria = rodada >= DE_MEMORIA && tropecos == 0
        val olhou = if (feitos == 0 && deMemoria) depois(minOf(olharS(pedido.size), quem.olha * (.6f + .35f * pedido.size))) else this
        val pronto = olhou.depois(quem.reacao + dedo.getValue(pedido[feitos]))
        val certo = pronto.esperado ?: return pronto
        val erra = if (deMemoria) quem.esquece * (1 + .12f * feitos) else quem.erra
        return if (acaso.nextFloat() < erra) mostrar(pronto, pronto.errado()).depois(.5f) else mostrar(pronto, certo)
    }

    private fun partidas(quem: Quem): List<Int> = (0 until 60).flatMap { semente ->
        listOf(2, 3, 5).map { quantos ->
            val acaso = Random(semente)
            var j = Show(semente, TODOS.take(quantos))
            while (j.vez != VezDoShow.FIM) j = j.jogada(quem, acaso)
            j.pontos
        }
    }.sorted()

    @Test fun `as metas cabem em quem joga mal, em quem joga e em quem treinou`() {
        val metas = METAS.getValue("show")
        fun estrelas(quem: Quem) = partidas(quem).let { p -> listOf(p.size / 10, p.size / 2, p.size * 9 / 10).map { metas.estrelas(p[it]) } }
        assertEquals("quem nao faz nada", 0, metas.estrelas(Show(1, TODOS).depois(61f).pontos))
        assertEquals("sem capricho", listOf(1, 1, 1), estrelas(Quem(1.6f, .25f, .45f, 1f)))
        assertEquals("joga bem", listOf(2, 2, 2), estrelas(Quem(.9f, .06f, .15f, 1f)))
        assertEquals("treinou", listOf(3, 3, 3), estrelas(Quem(.45f, .01f, .04f, .7f)))
    }

    @Test fun `ate quem nunca erra chega ao fim`() {
        val quem = Quem(.3f, 0f, 0f, .4f)
        var j = Show(5, TODOS)
        var segundos = 0
        while (j.vez != VezDoShow.FIM) {
            j = j.jogada(quem, Random(1))
            assertTrue("partida sem fim", segundos++ < 400)
        }
    }
}
