package com.victormenegate.ninho

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.filhote.Jeito
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.Boneco
import com.victormenegate.ninho.filhote.arte.Corpo
import com.victormenegate.ninho.filhote.arte.Manias
import com.victormenegate.ninho.filhote.arte.encenar
import com.victormenegate.ninho.filhote.arte.lembrarMania
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ManiasTest : Fotos() {
    private val todas = Jeito.entries.map(Manias::de) + listOf(Manias.SENTADO, Manias.BOCA_CHEIA, Manias.ESPERANDO_COMIDA)

    @Test fun `nao repete as ultimas, e todas acabam saindo`() {
        for (quais in todas) {
            val saiu = mutableListOf<Animacao>()
            repeat(600) { saiu += Manias.sortear(quais, saiu, Random(it)) }
            assertEquals(quais.keys, saiu.toSet())
            val folga = minOf(3, quais.size - 1)
            for (i in folga until saiu.size) assertTrue("${saiu[i]} de novo", saiu[i] !in saiu.subList(i - folga, i))
        }
    }

    @Test fun `com uma so, ela mesma se repete`() {
        assertEquals(Animacao.LAMBER, Manias.sortear(mapOf(Animacao.LAMBER to 1), listOf(Animacao.LAMBER)))
    }

    @Test fun `sai mais vezes a que tem mais chance`() {
        val acaso = Random(3)
        val vezes = List(4_000) { Manias.sortear(mapOf(Animacao.COCAR to 5, Animacao.LAMBER to 1), emptyList(), acaso) }.count { it == Animacao.COCAR }
        assertTrue("$vezes", vezes in 3_200..3_460)
    }

    @Test fun `onde ele so faz companhia, nao se levanta`() {
        for (m in Manias.SENTADO.keys + Manias.BOCA_CHEIA.keys + Manias.ESPERANDO_COMIDA.keys) {
            val cena = encenar(m)
            assertTrue("$m", (0..100).all { cena.corpo(it / 100f) == Corpo.FRENTE })
        }
    }

    private var livre by mutableStateOf(true)
    private var atento = false
    private lateinit var mania: State<Animacao?>
    private fun passar(ms: Long) = tela.mainClock.advanceTimeBy(ms)

    @Composable
    private fun Cena(aoChegar: Animacao?) {
        mania = lembrarMania(Manias.SENTADO, livre, aoChegar) { atento }
    }

    @Test fun `chega com uma, descansa e parte para outra`() {
        montar { Cena(Animacao.SAPATEAR) }
        passar(900)
        assertEquals(Animacao.SAPATEAR, mania.value)
        passar(1_900)
        assertNull(mania.value)
        // O descanso é sorteado, de 1,6 a 4 segundos.
        repeat(42) { if (mania.value == null) passar(100) }
        val outra = mania.value
        assertTrue("$outra", outra in Manias.SENTADO)
    }

    @Test fun `com o dedo na tela nao comeca, e interrompido ele larga na hora`() {
        atento = true
        montar { Cena(null) }
        passar(9_000)
        assertNull(mania.value)
        atento = false
        passar(700)
        assertNotEquals(null, mania.value)
        livre = false
        tela.waitForIdle()
        passar(50)
        assertNull(mania.value)
        passar(9_000)
        assertNull(mania.value)
    }

    @Test fun `a pose nova sai da antiga, sem pular`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val boneco = Boneco.de(app, Corpo.FRENTE)
        val antes = boneco.novaPose().also { encenar(Animacao.TRISTE).posar(it, .3f) }
        fun em(quanto: Float) = boneco.novaPose().also { encenar(Animacao.INCLINAR).posar(it, .2f); it.vir(antes, quanto) }
        val depois = em(1f)
        assertEquals(antes["cabeca"].graus, em(0f)["cabeca"].graus, .001f)
        assertEquals((antes["cabeca"].graus + depois["cabeca"].graus) / 2, em(.5f)["cabeca"].graus, .001f)
        // Boca triste e boca aberta não aparecem juntas no caminho.
        for (q in listOf(0f, .3f, .49f, .5f, .8f, 1f)) assertEquals(1f, em(q)["boca_triste"].alfa + em(q)["queixo"].alfa, .001f)
    }
}
