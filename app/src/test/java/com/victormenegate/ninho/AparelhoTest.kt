package com.victormenegate.ninho

import android.app.Activity
import android.app.Application
import android.app.NotificationManager
import android.appwidget.AppWidgetManager
import android.media.AudioManager
import android.os.PowerManager
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.ajustes.Aparelho
import com.victormenegate.ninho.ajustes.Avisos
import com.victormenegate.ninho.ajustes.WidgetDoApp
import com.victormenegate.ninho.filhote.Jeito
import com.victormenegate.ninho.widget.oQueElePede
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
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

    @Test fun `quem ja aceitou os avisos ve que estao ligados, e a janela da bateria so vem depois da explicacao`() {
        val tela = Robolectric.buildActivity(Activity::class.java).setup().get()
        val aparelho = Aparelho(tela)
        val bateria = shadowOf(contexto.getSystemService(PowerManager::class.java))
        val avisos = shadowOf(contexto.getSystemService(NotificationManager::class.java))
        avisos.setNotificationsEnabled(false)
        aparelho.conferir()
        assertEquals(Avisos.DESLIGADOS, aparelho.avisos)
        aparelho.ligarAvisos()
        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, shadowOf(tela).nextStartedActivity.action)

        avisos.setNotificationsEnabled(true)
        aparelho.conferir()
        assertEquals(Avisos.DEMORAM, aparelho.avisos)
        aparelho.ligarAvisos()
        assertNull(shadowOf(tela).nextStartedActivity)
        assertTrue(aparelho.explicando)
        aparelho.soltarBateria()
        assertEquals(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, shadowOf(tela).nextStartedActivity.action)
        assertFalse(aparelho.explicando)

        bateria.setIgnoringBatteryOptimizations(contexto.packageName, true)
        aparelho.conferir()
        assertEquals(Avisos.NA_HORA, aparelho.avisos)
    }

    @Test fun `na loja, a bateria se muda na pagina do app, sem pedir direto`() {
        val tela = Robolectric.buildActivity(Activity::class.java).setup().get()
        Aparelho(tela, naLoja = true).soltarBateria()
        val aberta = shadowOf(tela).nextStartedActivity
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, aberta.action)
        assertEquals("package:${contexto.packageName}", aberta.dataString)
    }

    @Test fun `os ajustes sabem quando o celular esta no mudo ou so vibrando`() {
        val audio = contexto.getSystemService(AudioManager::class.java)
        for ((modo, mudo) in listOf(
            AudioManager.RINGER_MODE_NORMAL to false, AudioManager.RINGER_MODE_VIBRATE to true, AudioManager.RINGER_MODE_SILENT to true,
        )) {
            audio.ringerMode = modo
            aparelho.conferir()
            assertEquals(mudo, aparelho.mudo)
        }
    }

    @Test fun `o primeiro botao do widget resolve o que ele pede`() {
        assertEquals(Rota.COMER, oQueElePede(Jeito.FAMINTO).first)
        assertEquals(Rota.BANHO, oQueElePede(Jeito.SUJO).first)
        assertEquals("Dormir", oQueElePede(Jeito.COM_SONO).third)
        assertEquals("Carinho", oQueElePede(Jeito.CARENTE).third)
    }
}
