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
        for (id in TRUQUES) assertEquals(id, reconhecer(demonstracao(id)))
    }

    @Test fun rodaNosDoisSentidosEForaDoCentro() {
        for (sentido in listOf(1, -1)) {
            val roda = (0..30).map { Ponto(.3f + .15f * cos(sentido * it / 30f * 6f), .7f + .2f * sin(sentido * it / 30f * 6f), it * 30L) }
            assertEquals("rolar", reconhecer(roda))
        }
    }

    @Test fun descerTortoAindaSenta() = assertEquals("sentar", reconhecer(traco(.4f to .2f, .44f to .35f, .46f to .5f, .52f to .65f)))

    @Test fun `subir pula, riscar de lado gira, e cada volta do dedo muda o truque`() {
        assertEquals("pular", reconhecer(traco(.5f to .7f, .5f to .3f)))
        assertEquals("girar", reconhecer(traco(.2f to .5f, .8f to .55f)))
        assertEquals("girar", reconhecer(traco(.8f to .5f, .2f to .45f)))
        assertEquals("desfilar", reconhecer(traco(.2f to .5f, .7f to .52f, .25f to .56f)))
        assertEquals("reverencia", reconhecer(traco(.5f to .3f, .52f to .7f, .5f to .4f)))
        assertEquals("dancar", reconhecer(traco(.3f to .2f, .7f to .3f, .3f to .4f, .7f to .5f, .3f to .6f)))
    }

    /** Quem vai e volta de lado deixa a mão cair um pouco: não é uma roda. */
    @Test fun `ir e voltar com a mao caindo nao vira roda`() {
        val pontos = (0..40).map { i -> Ponto(if (i <= 20) .15f + .035f * i else .85f - .035f * (i - 20), .45f + .005f * i, i * 20L) }
        assertEquals("desfilar", reconhecer(pontos))
    }

    @Test fun `o tremor do dedo nao e outra perna`() {
        val tremido = (0..30).map { Ponto(.5f + if (it % 2 == 0) .02f else -.02f, .25f + .015f * it + if (it % 3 == 0) .02f else 0f, it * 15L) }
        assertEquals("sentar", reconhecer(tremido))
    }

    @Test fun `tocar e uma coisa, segurar e outra`() {
        fun parado(x: Float, y: Float, ms: Long) = listOf(Ponto(x, y, 0), Ponto(x + .01f, y, ms))
        assertEquals("latir", reconhecer(parado(.53f, .34f, 200)))
        assertEquals("beijo", reconhecer(parado(.53f, .34f, 700)))
        assertEquals("pata", reconhecer(parado(.4f, .84f, 200)))
        assertEquals("toca", reconhecer(parado(.4f, .84f, 700)))
    }

    @Test fun oQueNaoEGesto() {
        // Na diagonal, um risquinho, a barriga, tocada ou segurada, e subir e descer várias vezes.
        assertEquals(null, reconhecer(traco(.2f to .2f, .7f to .7f)))
        assertEquals(null, reconhecer(traco(.5f to .5f, .5f to .62f)))
        assertEquals(null, reconhecer(traco(.5f to .58f)))
        assertEquals(null, reconhecer(listOf(Ponto(.5f, .58f, 0), Ponto(.5f, .58f, 2_000))))
        assertEquals(null, reconhecer(traco(.5f to .3f, .5f to .7f, .5f to .3f, .5f to .7f)))
        assertEquals(null, reconhecer(emptyList()))
    }

    private companion object {
        val TRUQUES = listOf("sentar", "pata", "latir", "deitar", "rolar", "pular", "girar", "beijo", "reverencia", "toca", "dancar", "desfilar")
    }
}
