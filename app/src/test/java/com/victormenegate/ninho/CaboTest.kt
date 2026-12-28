package com.victormenegate.ninho

import com.victormenegate.ninho.filhote.brincar.CABO_MAXIMO_S
import com.victormenegate.ninho.filhote.brincar.Cabo
import com.victormenegate.ninho.filhote.brincar.ENTRE_QUEDAS_S
import com.victormenegate.ninho.filhote.brincar.METAS
import com.victormenegate.ninho.filhote.brincar.MomentoDoCabo
import com.victormenegate.ninho.filhote.brincar.QUEDAS
import com.victormenegate.ninho.filhote.brincar.Trecho
import com.victormenegate.ninho.filhote.brincar.Vencedor
import com.victormenegate.ninho.filhote.brincar.avancar
import com.victormenegate.ninho.filhote.brincar.espirro
import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CaboTest {
    private val quadro = 1f / 60

    private fun no(momento: MomentoDoCabo, dura: Float = 9f) = Cabo(comecou = true, trecho = Trecho(momento, 0f, dura))
    private fun Cabo.passar(s: Float, aCada: (Cabo) -> Cabo = { it }): Cabo {
        var c = this
        repeat((s * 60).toInt()) { c = avancar(aCada(c), quadro) }
        return c
    }

    @Test fun `antes do primeiro puxao nada anda`() = assertEquals(Cabo(), avancar(Cabo(), quadro))

    @Test fun `com ele rosnando, segurar para a corda, soltar cede e puxar escorrega mais ainda`() {
        val firme = no(MomentoDoCabo.ROSNANDO).copy(segurando = true).passar(1f)
        val solto = no(MomentoDoCabo.ROSNANDO).passar(1f)
        val puxando = no(MomentoDoCabo.ROSNANDO).copy(segurando = true).passar(1f) { it.puxar(.02f) }
        assertEquals(0f, firme.posicao, 0f)
        assertTrue("$solto", solto.posicao < -.2f)
        assertTrue("$puxando", puxando.posicao < solto.posicao)
    }

    @Test fun `dedo que treme parado nao e puxao`() =
        assertEquals(0f, no(MomentoDoCabo.ROSNANDO).copy(segurando = true).passar(1.5f) { it.puxar(.0005f) }.posicao, 0f)

    @Test fun `o aviso perdoa o puxao que ja vinha`() {
        val c = no(MomentoDoCabo.AVISANDO).puxar(.4f)
        assertEquals(0f, c.passar(.3f).posicao, 0f)
        // E o que sobrou de antes dele não entra no rosnado.
        val antes = no(MomentoDoCabo.PUXANDO, .1f).puxar(.6f).passar(.2f)
        assertEquals(MomentoDoCabo.AVISANDO, antes.momento)
        assertEquals(0f, antes.reserva, 0f)
    }

    @Test fun `aguentar firme ate o fim da um tranco nele`() {
        val c = no(MomentoDoCabo.ROSNANDO, 1f).copy(segurando = true).passar(1.8f)
        assertEquals(1, c.aguentou)
        assertTrue("$c", c.posicao > .02f)
        assertEquals(0, no(MomentoDoCabo.ROSNANDO, 1f).passar(1.8f).aguentou)
    }

    @Test fun `distraido vale o dobro, e espirrando mais ainda`() {
        fun anda(m: MomentoDoCabo) = no(m).puxar(.3f).passar(.6f).posicao
        assertTrue(anda(MomentoDoCabo.DISTRAIDO) > 2 * anda(MomentoDoCabo.PUXANDO))
        assertTrue(anda(MomentoDoCabo.ESPIRRANDO) > anda(MomentoDoCabo.DISTRAIDO))
    }

    @Test fun `na primeira queda vem primeiro o rosnado e depois o passarinho`() {
        for (semente in 0..50) {
            var c = Cabo(semente).puxar(.1f)
            val vistos = mutableListOf(c.trecho.momento)
            while (c.vencedor == null && vistos.size < 6) {
                c = avancar(c.copy(posicao = 0f), quadro)
                if (c.trecho.momento != vistos.last()) vistos += c.trecho.momento
            }
            assertEquals(listOf(MomentoDoCabo.PUXANDO, MomentoDoCabo.AVISANDO, MomentoDoCabo.ROSNANDO, MomentoDoCabo.PUXANDO, MomentoDoCabo.DISTRAIDO, MomentoDoCabo.PUXANDO), vistos)
        }
    }

    @Test fun `ele espirra em uma de cada tres partidas, nunca na primeira queda`() {
        val quando = (0..3_000).map(::espirro)
        assertTrue(quando.count { it != null } in 800..1_250 && quando.filterNotNull().toSet() == setOf(1, 2))
    }

    @Test fun `quem vence leva a barra ate a ponta, mesmo vencendo por pouco`() {
        for ((onde, ponta) in listOf(.1f to 1f, -.1f to -1f)) {
            val c = Cabo(posicao = onde, tempo = CABO_MAXIMO_S, comecou = true, trecho = Trecho(MomentoDoCabo.PUXANDO, 0f, 99f)).passar(1f)
            assertEquals(ponta, c.posicao, .01f)
        }
    }

    @Test fun `os tres segundos finais avisam`() {
        assertFalse(Cabo(tempo = 10.9f, comecou = true).acabando)
        assertTrue(Cabo(tempo = 11.1f, comecou = true).acabando)
        assertFalse(Cabo(tempo = 14f, comecou = true, vencedor = Vencedor.ELE).acabando)
    }

    @Test fun `entre uma queda e outra a corda volta ao meio e espera o primeiro puxao`() {
        val fim = Cabo(posicao = .999f, comecou = true, reserva = .2f, trecho = Trecho(MomentoDoCabo.PUXANDO, 0f, 99f)).passar(.5f)
        assertEquals(Vencedor.PESSOA, fim.vencedor)
        val proxima = fim.passar(ENTRE_QUEDAS_S)
        assertTrue(proxima.vencedor == null && !proxima.comecou && proxima.posicao == 0f)
        assertEquals(1, proxima.qual)
        assertEquals(fim.pontos, proxima.pontos)
    }

    /** Puxa [vezes] por segundo. Demora [reage] para perceber, e em [cuida] dos rosnados segura. */
    private fun partida(semente: Int, vezes: Float, reage: Float, cuida: Float): Cabo {
        val sorte = Random(semente.toLong())
        var c = Cabo(semente)
        var desde = 9f
        var trecho = c.trecho
        var percebeu = 0f
        var segura = true
        var quadros = 0
        while (!c.acabou) {
            check(quadros++ < 60 * 90)
            if (c.trecho != trecho) {
                if (c.trecho.momento == MomentoDoCabo.AVISANDO) segura = sorte.nextFloat() < cuida
                if (c.trecho.momento != MomentoDoCabo.ROSNANDO) percebeu = 0f
                trecho = c.trecho
            }
            percebeu += quadro
            val parado = segura && (c.trecho.momento == MomentoDoCabo.AVISANDO || c.trecho.momento == MomentoDoCabo.ROSNANDO) && percebeu > reage
            // Quem puxa levanta o dedo entre um puxão e outro.
            c = c.copy(segurando = parado || desde < .5f / vezes)
            desde += quadro
            if (!parado && desde > 1 / vezes) {
                desde = 0f
                c = c.puxar(.4f)
            }
            c = avancar(c, quadro)
        }
        return c
    }

    @Test fun `as estrelas separam quem so puxa de quem espera a hora`() {
        fun jogar(vezes: Float, reage: Float, cuida: Float) = (0..<1_500).map { partida(it, vezes, reage, cuida) }
        val metas = METAS.getValue("cabo")
        fun List<Cabo>.com(estrelas: Int) = count { metas.estrelas(it.pontos) >= estrelas } * 100 / size
        val quem = mapOf("só puxa" to jogar(1.6f, .5f, 0f), "casual" to jogar(1.6f, .5f, .7f), "treinou" to jogar(2.6f, .3f, 1f))
        val texto = quem.map { (nome, p) ->
            val pontos = p.map { it.pontos }.sorted()
            "$nome: pior ${pontos.first()} p10 ${pontos[150]} meio ${pontos[750]} p90 ${pontos[1_350]} melhor ${pontos.last()}, " +
                "vence ${(0..<QUEDAS).map { q -> p.count { it.quedas[q].vencedor == Vencedor.PESSOA } * 100 / p.size }}, estrelas ${(1..3).map { p.com(it) }}"
        }.joinToString("\n")
        println(texto)
        assertEquals(texto, 100, quem.getValue("só puxa").com(1))
        assertTrue(texto, quem.getValue("só puxa").com(3) == 0 && quem.getValue("só puxa").com(2) < 25 && quem.getValue("casual").com(2) > 60 && quem.getValue("casual").com(3) < 25 && quem.getValue("treinou").com(3) > 60)
    }
}
