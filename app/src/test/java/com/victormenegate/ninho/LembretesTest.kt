package com.victormenegate.ninho

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import com.victormenegate.ninho.aviso.criarCanais
import com.victormenegate.ninho.datas.Data
import com.victormenegate.ninho.datas.LEMBRETES_DE_HOJE
import com.victormenegate.ninho.datas.agendarLembretes
import com.victormenegate.ninho.datas.lembrar
import com.victormenegate.ninho.datas.lembretesDeHoje
import com.victormenegate.ninho.datas.proximasNove
import java.time.LocalDate
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

class LembretesTest {
    private val hoje = LocalDate.parse("2026-12-23")
    private fun data(id: String, dia: String, todoAno: Boolean = true) =
        Data(id, id, LocalDate.parse(dia), todoAno, "coracao", "ana")

    @Test fun `avisa sete dias antes, um antes e no dia, do mais perto`() {
        val datas = listOf(
            data("semana", "2020-12-30"), data("amanha", "2020-12-24"), data("hoje", "2020-12-23"),
            data("seis", "2020-12-29"), data("dois", "2020-12-25"), data("passou", "2026-12-22", todoAno = false),
        )
        assertEquals(listOf("hoje é hoje!", "Amanhã: amanha", "semana em 7 dias"), lembretesDeHoje(datas, hoje).map { it.frase })
    }

    @Test fun `o mesmo aviso nao sai duas vezes, mas volta no ano que vem`() {
        val datas = listOf(data("a", "2020-12-23"))
        val saiu = lembretesDeHoje(datas, hoje).map { it.chave }.toSet()
        assertEquals(emptyList<Any>(), lembretesDeHoje(datas, hoje, saiu))
        assertEquals(1, lembretesDeHoje(datas, hoje.plusYears(1), saiu).size)
    }

    @Test fun `as nove de hoje ou de amanha`() {
        fun nove(agora: String) = proximasNove(ZonedDateTime.parse(agora)).toString()
        assertEquals("2026-12-23T09:00-03:00", nove("2026-12-23T07:00:00-03:00"))
        assertEquals("2026-12-24T09:00-03:00", nove("2026-12-23T09:00:00-03:00"))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AvisoDeDatasTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val hoje = LocalDate.parse("2026-12-23")
    private val datas = listOf(Data("a", "Nosso namoro", LocalDate.parse("2020-12-23"), true, "coracao", "ana"))
    private fun avisos() = shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications.size

    @Test fun `com o app aberto o aviso do dia espera, em vez de se perder`() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        criarCanais(app)
        assertEquals(false, lembrar(app, datas, hoje, naFrente = true))
        assertEquals(0, avisos())
        assertEquals(true, lembrar(app, datas, hoje, naFrente = false))
        assertEquals(1, avisos())
        app.getSystemService(NotificationManager::class.java).cancelAll()
        assertEquals(true, lembrar(app, datas, hoje, naFrente = false))
        assertEquals("o mesmo aviso nao sai de novo", 0, avisos())
    }

    @Test fun `aberto depois das nove, ainda confere o dia de hoje`() {
        WorkManager.initialize(app, Configuration.Builder().build())
        fun marcados(agora: String): Int {
            agendarLembretes(app, ZonedDateTime.parse(agora))
            return WorkManager.getInstance(app).getWorkInfosForUniqueWork(LEMBRETES_DE_HOJE).get().size
        }
        assertEquals(0, marcados("2026-12-23T07:00:00-03:00"))
        assertEquals(1, marcados("2026-12-23T10:00:00-03:00"))
    }
}
