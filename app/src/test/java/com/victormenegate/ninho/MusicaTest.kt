package com.victormenegate.ninho

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.tela.musicaDe
import com.victormenegate.ninho.tela.pecas.Faixa
import com.victormenegate.ninho.tela.pecas.Musica
import com.victormenegate.ninho.tela.pecas.MusicaDaqui
import com.victormenegate.ninho.tela.pecas.Vitrola
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MusicaTest : Fotos() {
    private val contexto = ApplicationProvider.getApplicationContext<Application>()
    private var tocando: Faixa? = null
    private var escutou = 0

    @Before fun ligar() {
        Musica.vitrola = object : Vitrola {
            override fun tocar(faixa: Faixa?) { tocando = faixa }
            override fun escutar() { escutou++ }
            override fun onde() = null
        }
        Musica.veioParaFrente()
    }

    @After fun desligar() {
        Musica.ligar(contexto, true)
        Musica.foiParaTras()
        Musica.vitrola = null
    }

    @Test fun `vale o ultimo que pediu, e quem sai devolve a de antes`() {
        val casa = Musica.pedir(Faixa.CASA)
        assertEquals(Faixa.CASA, tocando)
        val sono = Musica.pedir(Faixa.DORMIR)
        assertEquals(Faixa.DORMIR, tocando)
        Musica.largar(sono)
        assertEquals(Faixa.CASA, tocando)
        val silencio = Musica.pedir(null)
        assertNull(tocando)
        // Quem saiu por baixo não muda o que se ouve.
        Musica.largar(casa)
        assertNull(tocando)
        Musica.largar(silencio)
        assertNull(tocando)
    }

    @Test fun `cala atras de outro app e volta com ele`() {
        val casa = Musica.pedir(Faixa.CASA)
        Musica.foiParaTras()
        assertNull(tocando)
        Musica.veioParaFrente()
        assertEquals(Faixa.CASA, tocando)
        // Repara em música alheia antes de tocar a sua.
        assertEquals(2, escutou)
        Musica.largar(casa)
    }

    @Test fun `a chave vale na hora e fica guardada`() {
        val casa = Musica.pedir(Faixa.CASA)
        Musica.ligar(contexto, false)
        assertNull(tocando)
        assertFalse(contexto.getSharedPreferences("sons", 0).getBoolean("musica", true))
        Musica.ligar(contexto, true)
        assertEquals(Faixa.CASA, tocando)
        assertTrue(contexto.getSharedPreferences("sons", 0).getBoolean("musica", false))
        Musica.largar(casa)
    }

    @Test fun `a tela troca a musica, e o sono dentro dela vence`() {
        var faixa by mutableStateOf<Faixa?>(Faixa.CASA)
        var dorme by mutableStateOf(false)
        montar {
            MusicaDaqui(faixa)
            if (dorme) MusicaDaqui(Faixa.DORMIR)
        }
        fun mudar(oque: () -> Unit) { oque(); tela.waitForIdle(); tela.mainClock.advanceTimeBy(50) }
        assertEquals(Faixa.CASA, tocando)
        mudar { dorme = true }
        assertEquals(Faixa.DORMIR, tocando)
        mudar { dorme = false }
        assertEquals(Faixa.CASA, tocando)
        mudar { faixa = null }
        assertNull(tocando)
    }

    @Test fun `silencio onde se escreve, e a mesma musica entre a casa e a loja`() {
        assertNull(musicaDe(Rota.RECADO))
        assertNull(musicaDe(Rota.DESENHAR))
        assertEquals(musicaDe(Rota.CASA), musicaDe(Rota.LOJA))
        assertEquals(Faixa.PASSEIO, musicaDe(Rota.PASSEIO))
    }
}
