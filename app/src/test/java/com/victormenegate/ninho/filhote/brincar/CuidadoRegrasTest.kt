package com.victormenegate.ninho.filhote.brincar

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CuidadoRegrasTest {
    @Test fun `a comida chega perto e depois na boca`() {
        val boca = Offset(500f, 500f)
        assertEquals(Alcance.LONGE, alcance(Offset(500f, 900f), boca, 800f))
        assertEquals(Alcance.PERTO, alcance(Offset(500f, 700f), boca, 800f))
        assertEquals(Alcance.NA_BOCA, alcance(Offset(560f, 540f), boca, 800f))
    }

    @Test fun `a barriga nao passa de cem`() {
        assertEquals(100, barrigaDepois(80, 45))
        assertEquals(65, barrigaDepois(20, 45))
        assertTrue(estaCheio(96))
        assertFalse(estaCheio(80))
    }

    @Test fun `esfregando o corpo todo ensaboa, e um canto so nao`() {
        assertFalse(ensaboado(esfregar(emptySet(), Offset(.5f, .5f))))
        assertTrue(ensaboado(passarPorTudo(emptySet(), ::esfregar)))
        assertEquals(emptySet<Int>(), esfregar(emptySet(), Offset(.02f, .02f)))
    }

    @Test fun `o chuveiro leva a espuma de baixo dele, nao a de cima`() {
        val toda = CORPO.indices.toSet()
        val depois = enxaguar(toda, Offset(.5f, .6f))
        assertTrue(depois.size < toda.size)
        assertTrue(CORPO.indices.filter { CORPO[it].y < .4f }.all { it in depois })
        assertTrue(enxaguado(passarPorTudo(toda, ::enxaguar)))
    }

    @Test fun `tres toques fazem cada passo`() {
        var espuma = emptySet<Int>()
        repeat(3) { espuma = umBocado(espuma, ensaboando = true) }
        assertEquals(CORPO.size, espuma.size)
        repeat(3) { espuma = umBocado(espuma, ensaboando = false) }
        assertTrue(enxaguado(espuma))
    }

    @Test fun `o dedo rapido nao deixa buraco`() {
        val pontos = trilha(Offset(.2f, .5f), Offset(.8f, .5f))
        assertEquals(Offset(.8f, .5f).x, pontos.last().x, .001f)
        assertTrue(pontos.zipWithNext().all { (a, b) -> (b - a).getDistance() <= .051f })
    }

    private fun passarPorTudo(de: Set<Int>, passar: (Set<Int>, Offset) -> Set<Int>): Set<Int> {
        var espuma = de
        for (y in 2..9) for (x in 2..8) espuma = passar(espuma, Offset(x / 10f, y / 10f))
        return espuma
    }
}
