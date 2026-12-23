package com.victormenegate.ninho

import com.victormenegate.ninho.filhote.brincar.Achado
import com.victormenegate.ninho.filhote.brincar.Caminhada
import com.victormenegate.ninho.filhote.brincar.PASSO
import com.victormenegate.ninho.filhote.brincar.Trilha
import com.victormenegate.ninho.filhote.brincar.andar
import com.victormenegate.ninho.filhote.brincar.gerarTrilha
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CaminhadaTest {
    /** Passeia inteiro dando um toquinho quando a poça fica a [antes] da beirada dela. */
    private fun passear(trilha: Trilha, antes: Float?): Caminhada {
        var c = Caminhada()
        var passos = 0
        while (!c.chegou && passos++ < 10_000) {
            val pular = antes != null && c.noChao && trilha.coisas.any {
                it.tipo == Achado.POCA && it.x - it.largura / 2 - c.x in antes - 3f..antes
            }
            c = andar(c, trilha, apertou = pular)
        }
        return c
    }

    @Test fun todaPocaEPulavelComUmToquinho() {
        // Vale saltar cedo ou em cima da hora: a janela é larga.
        for (semente in 0 until 300) for (antes in listOf(16f, 26f, 34f)) {
            val trilha = gerarTrilha(semente)
            val c = passear(trilha, antes)
            assertTrue(c.chegou)
            assertEquals("semente $semente, antes $antes", 0, c.quantos(trilha, Achado.POCA))
        }
    }

    @Test fun semTocarChegaSujoMasChega() {
        val trilha = gerarTrilha(7)
        val c = passear(trilha, null)
        assertTrue(c.chegou)
        assertTrue(c.quantos(trilha, Achado.POCA) > 0)
        assertTrue(c.quantos(trilha, Achado.BOLINHA) > 0)
        assertEquals(1, c.quantos(trilha, Achado.ESQUILO) + c.quantos(trilha, Achado.FLOR))
    }

    @Test fun duraUnsQuarentaSegundos() {
        val c = passear(gerarTrilha(1), 26f)
        assertTrue("${c.tempo}", c.tempo in 39f..42f)
    }

    @Test fun segurarPulaMaisAlto() {
        fun topo(segura: Int): Float {
            var c = andar(Caminhada(), Trilha(emptyList()), apertou = true, segurando = segura > 0)
            var alto = c.h
            var i = 1
            while (!c.noChao) {
                c = andar(c, Trilha(emptyList()), segurando = i++ < segura)
                alto = maxOf(alto, c.h)
            }
            return alto
        }
        val toquinho = topo(0)
        val seguro = topo((1f / PASSO).toInt())
        assertTrue("$toquinho $seguro", seguro > toquinho + 40f && seguro < 220f)
    }

    @Test fun aMesmaSementeDaOMesmoCaminho() {
        assertEquals(gerarTrilha(42), gerarTrilha(42))
    }
}
