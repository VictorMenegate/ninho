package com.victormenegate.ninho

import com.victormenegate.ninho.filhote.brincar.Bola
import com.victormenegate.ninho.filhote.brincar.forcaDoQuique
import com.victormenegate.ninho.filhote.brincar.lancamento
import com.victormenegate.ninho.filhote.brincar.voar
import com.victormenegate.ninho.tela.pecas.Ritmo
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.TOM_AGUDO
import com.victormenegate.ninho.tela.pecas.TOM_GRAVE
import com.victormenegate.ninho.tela.pecas.outroTom
import com.victormenegate.ninho.tela.pecas.tomSubindo
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RitmoTest {
    private val ritmo = Ritmo(Random(1))

    @Test fun `som repetido espera a vez, e o que nao tocou nao conta`() {
        assertTrue(ritmo.cabe(Som.BOLHA, 1_000, 110))
        assertFalse(ritmo.cabe(Som.BOLHA, 1_060, 110))
        assertFalse(ritmo.cabe(Som.BOLHA, 1_109, 110))
        assertTrue(ritmo.cabe(Som.BOLHA, 1_110, 110))
    }

    @Test fun `um som nao segura o outro, e o primeiro de todos sempre toca`() {
        assertTrue(ritmo.cabe(Som.AU, 0, 7_000))
        assertTrue(ritmo.cabe(Som.MORDIDA, 0, 150))
        // Latiu ao toque: o carinho logo depois não faz ele latir de novo.
        assertFalse(ritmo.cabe(Som.AU, 6_999, 7_000))
        assertTrue(ritmo.cabe(Som.AU, 6_999, 250))
    }

    @Test fun `o que se repete muda de tom a cada vez, sempre dentro da voz dele`() {
        var antes = 1f
        repeat(500) {
            val tom = ritmo.tom(Som.AU)
            assertTrue("$tom", tom in TOM_GRAVE - .0001f..TOM_AGUDO + .0001f)
            assertTrue("$antes $tom", abs(tom - antes) > .035f)
            antes = tom
        }
    }

    @Test fun `os extremos da sorte continuam dentro`() {
        for (antes in listOf(TOM_GRAVE, 1f, TOM_AGUDO)) for (sorte in listOf(0f, .5f, 1f)) {
            assertTrue(outroTom(antes, sorte) in TOM_GRAVE..TOM_AGUDO)
        }
    }

    @Test fun `musica nao desafina`() {
        for (som in listOf(Som.PREMIO, Som.NIVEL, Som.CERTO, Som.ENVIO, Som.ESTRELA)) assertEquals(som.name, 1f, ritmo.tom(som), 0f)
    }

    @Test fun `ossinhos e estrelas sobem de tom ate a ponta`() {
        assertEquals(TOM_GRAVE, tomSubindo(0, 5), .0001f)
        assertEquals(1f, tomSubindo(2, 5), .0001f)
        assertEquals(TOM_AGUDO, tomSubindo(4, 5), .0001f)
        assertEquals(TOM_AGUDO, tomSubindo(9, 5), .0001f)
        assertEquals(1f, tomSubindo(0, 1), 0f)
    }

    @Test fun `cada quique e mais baixo que o anterior, e longe se ouve menos`() {
        var bola = lancamento(0f, -200f, 0f, -4_000f, 1_000f)
        val forcas = mutableListOf<Float>()
        repeat(400) {
            bola = voar(bola, 1f / 60)
            if (bola.quique == 0f) forcas += forcaDoQuique(bola)
        }
        assertTrue("$forcas", forcas.size >= 3)
        assertTrue("$forcas", forcas.zipWithNext().all { (a, b) -> b < a })
        assertTrue("$forcas", forcas.all { it in .02f..1f })
        assertTrue(forcaDoQuique(Bola(batida = 1f, z = 1f)) < forcaDoQuique(Bola(batida = 1f)))
        assertEquals(1f, forcaDoQuique(Bola(batida = 9f)), 0f)
    }
}
