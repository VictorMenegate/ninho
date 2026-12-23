package com.victormenegate.ninho

import android.app.Application
import android.appwidget.AppWidgetManager
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.ajustes.Aparelho
import com.victormenegate.ninho.ajustes.WidgetDoApp
import com.victormenegate.ninho.filhote.Jeito
import com.victormenegate.ninho.widget.oQueElePede
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AparelhoTest {
    private val contexto = ApplicationProvider.getApplicationContext<Application>()
    private val widgets = shadowOf(AppWidgetManager.getInstance(contexto))
    private val aparelho = Aparelho(contexto)

    @Test fun `tela inicial que nao aceita o pedido manda fazer a mao`() {
        widgets.setRequestPinAppWidgetSupported(false)
        aparelho.porWidget(WidgetDoApp.FILHOTE)
        assertTrue(aparelho.soAMao)
    }

    @Test fun `cada widget pede o seu`() {
        widgets.setRequestPinAppWidgetSupported(true)
        aparelho.porWidget(WidgetDoApp.NOSSO)
        assertFalse(aparelho.soAMao)
        assertEquals(3, WidgetDoApp.entries.map { it.receptor }.toSet().size)
    }

    @Test fun `o primeiro botao do widget resolve o que ele pede`() {
        assertEquals(Rota.COMER, oQueElePede(Jeito.FAMINTO).first)
        assertEquals(Rota.BANHO, oQueElePede(Jeito.SUJO).first)
        assertEquals("Dormir", oQueElePede(Jeito.COM_SONO).third)
        assertEquals("Carinho", oQueElePede(Jeito.CARENTE).third)
    }
}
