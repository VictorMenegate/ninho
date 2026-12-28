package com.victormenegate.ninho

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import androidx.compose.ui.graphics.toArgb
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import com.victormenegate.ninho.aviso.CHAMADO
import com.victormenegate.ninho.aviso.CHAMADO_DO_DIA
import com.victormenegate.ninho.aviso.LEMBRETES
import com.victormenegate.ninho.aviso.Recebido
import com.victormenegate.ninho.aviso.agendarChamado
import com.victormenegate.ninho.aviso.aindaTemHumor
import com.victormenegate.ninho.aviso.chamar
import com.victormenegate.ninho.aviso.criarCanais
import com.victormenegate.ninho.aviso.notificar
import com.victormenegate.ninho.aviso.podeChamar
import com.victormenegate.ninho.aviso.proximaVez
import com.victormenegate.ninho.aviso.recolherAvisos
import com.victormenegate.ninho.desenho.BRANCO
import com.victormenegate.ninho.desenho.Desenho
import com.victormenegate.ninho.desenho.Traco
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.humor.Humor
import com.victormenegate.ninho.nuvem.DesenhoGuardado
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.widget.Retrato
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class)
class AvisoTest {
    private val contexto = ApplicationProvider.getApplicationContext<Application>()
    private val avisos get() = shadowOf(contexto.getSystemService(NotificationManager::class.java)).allNotifications

    @Before fun preparar() = runBlocking {
        criarCanais(contexto)
        shadowOf(contexto).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        Retrato.guardar(contexto, Retrato("Beto", Paleta.AZUL, Paleta.ROXO, "America/Sao_Paulo", Filhote("Golden", 0, 0, emptyMap())))
    }

    @Test fun `aviso do filhote nao apaga o do recado, e um recado troca o outro`() {
        fun chega(tipo: String, titulo: String) = notificar(contexto, "casal", titulo, null, Rota.CASA, tipo = tipo)
        assertTrue(chega("recado", "Beto mandou um recado"))
        assertTrue(chega("filhote", "Golden subiu de nível"))
        assertEquals(2, avisos.size)
        chega("recado", "Beto mandou outro")
        assertEquals(2, avisos.size)
    }

    @Test fun `aviso vem na cor de quem mandou, e o lembrete na de quem le`() {
        notificar(contexto, "casal", "a", null, Rota.CASA, tipo = "recado")
        assertEquals(Paleta.ROXO.forte.face.toArgb(), avisos.single().color)
        contexto.getSystemService(NotificationManager::class.java).cancelAll()
        notificar(contexto, LEMBRETES, "b", null, Rota.NOSSO)
        assertEquals(Paleta.AZUL.forte.face.toArgb(), avisos.single().color)
    }

    @Test fun `diz quando nao apareceu`() {
        shadowOf(contexto).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertFalse(notificar(contexto, LEMBRETES, "é hoje!", null, Rota.NOSSO))
    }

    // ---- quanto tempo um aviso fica ----

    private fun chega(tipo: String, canal: String = "casal") = assertTrue(notificar(contexto, canal, tipo, null, Rota.CASA, tipo = tipo))

    @Test fun `quem abre a tela tira da gaveta so o que ela mostra`() {
        for (tipo in listOf("recado", "filhote", "humor", "pedido", "vale")) chega(tipo)
        chega(LEMBRETES, LEMBRETES)
        chega("desenhos", "desenhos")
        fun ficam(rota: Rota): Set<String?> {
            recolherAvisos(contexto, rota)
            return avisos.map { it.extras.getString("android.title") }.toSet()
        }
        assertEquals(setOf("pedido", "vale", LEMBRETES, "desenhos"), ficam(Rota.CASA))
        assertEquals("a loja não mostra nada disso", setOf("pedido", "vale", LEMBRETES, "desenhos"), ficam(Rota.LOJA))
        assertEquals(setOf(LEMBRETES, "desenhos"), ficam(Rota.PEDIDOS))
        assertEquals(setOf(LEMBRETES), ficam(Rota.DESENHO))
        assertEquals(emptySet<String>(), ficam(Rota.NOSSO))
    }

    @Test fun `o que so vale hoje some a meia noite`() {
        fun some(tipo: String, canal: String): Long {
            contexto.getSystemService(NotificationManager::class.java).cancelAll()
            chega(tipo, canal)
            return avisos.single().timeoutAfter
        }
        for ((tipo, canal) in listOf("humor" to "casal", LEMBRETES to LEMBRETES, "filhote" to CHAMADO)) {
            val fica = some(tipo, canal)
            val agora = ZonedDateTime.now(ZoneId.of("America/Sao_Paulo"))
            val falta = Duration.between(agora, agora.toLocalDate().plusDays(1).atStartOfDay(agora.zone)).toMillis()
            assertTrue("$tipo fica $fica ms, e faltam $falta", fica - falta in 0..60_000)
        }
        assertEquals("o recado espera por quem vai ler", 0, some("recado", "casal"))
    }

    @Test fun `quem sai da conta leva os avisos junto`() = runBlocking {
        chega("recado")
        Recebido.esquecer(contexto)
        assertEquals(0, avisos.size)
    }

    // ---- humor que chega tarde ----

    @Test fun `humor de ontem nao vira aviso, a menos que nao tenha dado para reler`() = runBlocking {
        val agora = ZonedDateTime.parse("2026-12-23T08:00:00-03:00").toInstant().toEpochMilli()
        val retrato = Retrato.ler(contexto)!!
        assertFalse("ninguém contou hoje", aindaTemHumor(contexto, releu = true, agora))
        assertTrue(aindaTemHumor(contexto, releu = false, agora))
        Retrato.guardar(contexto, retrato.copy(humor = Humor.TRISTE, humorDia = LocalDate.parse("2026-12-22")))
        assertFalse(aindaTemHumor(contexto, releu = true, agora))
        Retrato.guardar(contexto, retrato.copy(humor = Humor.FELIZ, humorDia = LocalDate.parse("2026-12-23")))
        assertTrue(aindaTemHumor(contexto, releu = true, agora))
    }

    // ---- ele chama às 19h ----

    private val hoje = LocalDate.parse("2026-12-23")

    @Test fun `ele so chama de noite, e so se ninguem cuidou dele hoje`() {
        assertTrue(podeChamar(contexto, "2026-12-22", hoje, hora = 19))
        assertTrue("casal novo", podeChamar(contexto, null, hoje, hora = 20))
        assertFalse(podeChamar(contexto, "2026-12-23", hoje, hora = 19))
        for (hora in listOf(18, 23, 3)) assertFalse(podeChamar(contexto, "2026-12-22", hoje, hora))
    }

    @Test fun `ele chama uma vez por dia, na cor de quem le`() {
        chamar(contexto, "Paçoca", hoje)
        assertEquals(Paleta.AZUL.forte.face.toArgb(), avisos.single().color)
        assertFalse(podeChamar(contexto, "2026-12-22", hoje, hora = 20))
        assertTrue(podeChamar(contexto, "2026-12-22", hoje.plusDays(1), hora = 19))
        val ontem = avisos.single().extras.getString("android.title")
        chamar(contexto, "Paçoca", hoje.plusDays(1))
        assertEquals("o novo toma o lugar do de ontem", 1, avisos.size)
        assertNotEquals("não repete a frase", ontem, avisos.single().extras.getString("android.title"))
    }

    @Test fun `com os avisos desligados ele nao chama, e o dia continua livre`() {
        shadowOf(contexto).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        chamar(contexto, "Paçoca", hoje)
        assertEquals(0, avisos.size)
        assertTrue(podeChamar(contexto, null, hoje, hora = 19))
    }

    @Test fun `fica marcado para as dezenove`() {
        WorkManager.initialize(contexto, Configuration.Builder().build())
        val agora = ZonedDateTime.now().withHour(19).withMinute(30)
        agendarChamado(contexto, agora)
        val marcado = WorkManager.getInstance(contexto).getWorkInfosForUniqueWork(CHAMADO_DO_DIA).get().single().nextScheduleTimeMillis
        assertEquals(proximaVez(19, agora).toInstant().toEpochMilli(), marcado)
        assertEquals(agora.toLocalDate().plusDays(1), proximaVez(19, agora).toLocalDate())
    }

    // ---- o que é novidade ----

    @Test fun `o mural ja mostra o desenho que chegou`() {
        assertTrue(Rota.DESENHOS.mostra(Rota.DESENHO))
        assertTrue(Rota.CASA.mostra(Rota.CASA))
        assertFalse(Rota.CASA.mostra(Rota.DESENHO))
        assertFalse(Rota.DESENHO.mostra(Rota.PEDIDOS))
    }

    private fun desenho(id: String, em: Long) =
        DesenhoGuardado(id, "beto", em, Desenho(BRANCO, listOf(Traco(BRANCO, 10, listOf(em.toInt(), 1)))))

    /** Devolve se avisou. */
    private fun chega(d: DesenhoGuardado?): Boolean {
        var avisou = false
        Recebido.guardar(contexto, "Beto", d) { avisou = true }
        return avisou
    }

    @Test fun `apagado o ultimo desenho, o anterior volta ao widget sem avisar`() {
        assertTrue(chega(desenho("1", 100)))
        assertTrue(chega(desenho("2", 200)))
        assertFalse(chega(desenho("2", 200)))
        assertFalse(chega(desenho("1", 100)))
        assertTrue(chega(desenho("3", 300)))
    }

    @Test fun `apagado o unico desenho, o widget fica vazio`() {
        chega(desenho("1", 100))
        assertEquals("Beto", Recebido.ler(contexto)?.nome)
        assertFalse(chega(null))
        assertNull(Recebido.ler(contexto))
        assertFalse(chega(desenho("0", 50)))
    }

    @Test fun `celular novo ou conta que voltou nao avisa desenho velho`() {
        @Suppress("DEPRECATION")
        shadowOf(contexto.packageManager).getInternalMutablePackageInfo(contexto.packageName).firstInstallTime = 1_000
        assertFalse(chega(desenho("velho", 900)))
        assertTrue(chega(desenho("novo", 1_100)))
        runBlocking { Recebido.esquecer(contexto) }
        assertFalse(chega(desenho("novo", 1_100)))
        assertTrue(chega(desenho("depois", System.currentTimeMillis() + 1_000)))
    }

    // ---- sair da conta ----

    @Test fun `sair vai ate o fim mesmo que a tela suma`() = runBlocking {
        val saindo = MutableStateFlow(false)
        var saiu = false
        val tela = launch { Nuvem.ateOFim(saindo) { delay(50); saiu = true } }
        yield()
        assertTrue(saindo.value)
        tela.cancel()
        tela.join()
        assertTrue(saiu)
        assertFalse(saindo.value)
    }
}
