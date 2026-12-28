package com.victormenegate.ninho

import android.app.Application
import android.os.SystemClock
import com.victormenegate.ninho.nuvem.Nuvem.Convite
import com.victormenegate.ninho.tela.convite
import com.victormenegate.ninho.tela.quantoVale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ConviteTest {
    private val hora = 3_600_000L

    @Test fun `o prazo conta da chegada, com a hora do celular certa ou nao`() {
        val c = Convite.de(mapOf("codigo" to "482913", "valeMs" to 24 * hora))
        assertEquals("482913", c.codigo)
        assertEquals(24 * hora, c.venceEm - SystemClock.elapsedRealtime())
    }

    @Test fun `diz quanto falta sem parecer hora marcada`() {
        assertEquals("Vale por 24 horas", quantoVale(24 * hora))
        assertEquals("Vale por 24 horas", quantoVale(24 * hora - 30_000))
        assertEquals("Vale por 2 horas", quantoVale(hora + 60_000))
        assertEquals("Vale por 60 min", quantoVale(hora))
        assertEquals("Vale por 1 min", quantoVale(1))
    }

    @Test fun `a mensagem diz o que e o app e onde por o codigo`() {
        val texto = convite("482913")
        for (parte in listOf("filhote", "Instale o Ninho", "“Tenho um código”", "482 913")) assertTrue(parte, parte in texto)
        // Quem copiar a mensagem inteira e colar no campo acerta do mesmo jeito.
        assertEquals("482913", texto.filter(Char::isDigit))
    }
}
