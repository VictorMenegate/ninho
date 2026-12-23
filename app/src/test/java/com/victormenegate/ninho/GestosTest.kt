package com.victormenegate.ninho

import com.victormenegate.ninho.filhote.brincar.Ponto
import com.victormenegate.ninho.filhote.brincar.demonstracao
import com.victormenegate.ninho.filhote.brincar.reconhecer
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class GestosTest {
    private fun traco(vararg xy: Pair<Float, Float>, dura: Long = 300) =
        xy.mapIndexed { i, (x, y) -> Ponto(x, y, dura * i / (xy.size - 1).coerceAtLeast(1)) }

    @Test fun aMaoEnsinaOQueOReconhecedorEntende() {
        for (id in listOf("sentar", "pata", "latir", "deitar", "rolar")) assertEquals(id, reconhecer(demonstracao(id)))
    }

    @Test fun rodaNosDoisSentidosEForaDoCentro() {
        for (sentido in listOf(1, -1)) {
            val roda = (0..30).map { Ponto(.3f + .15f * cos(sentido * it / 30f * 6f), .7f + .2f * sin(sentido * it / 30f * 6f), it * 30L) }
            assertEquals("rolar", reconhecer(roda))
        }
    }

    @Test fun descerTortoAindaSenta() = assertEquals("sentar", reconhecer(traco(.4f to .2f, .44f to .35f, .46f to .5f, .52f to .65f)))

    @Test fun oQueNaoEGesto() {
        // Subir, riscar de lado, tocar na barriga, ficar apertando e rabiscar.
        assertEquals(null, reconhecer(traco(.5f to .7f, .5f to .3f)))
        assertEquals(null, reconhecer(traco(.2f to .5f, .8f to .55f)))
        assertEquals(null, reconhecer(traco(.5f to .58f)))
        assertEquals(null, reconhecer(listOf(Ponto(.4f, .84f, 0), Ponto(.4f, .84f, 2_000))))
        assertEquals(null, reconhecer(traco(.3f to .2f, .7f to .3f, .3f to .4f, .7f to .5f, .3f to .6f)))
        assertEquals(null, reconhecer(emptyList()))
    }
}
