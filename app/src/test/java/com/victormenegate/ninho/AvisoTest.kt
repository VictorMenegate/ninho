package com.victormenegate.ninho

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import androidx.compose.ui.graphics.toArgb
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.aviso.LEMBRETES
import com.victormenegate.ninho.aviso.Recebido
import com.victormenegate.ninho.aviso.criarCanais
import com.victormenegate.ninho.aviso.notificar
import com.victormenegate.ninho.desenho.BRANCO
import com.victormenegate.ninho.desenho.Desenho
import com.victormenegate.ninho.desenho.Traco
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.nuvem.DesenhoGuardado
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.widget.Retrato
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    // ---- o que é novidade ----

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
