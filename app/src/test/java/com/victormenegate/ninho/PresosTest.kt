package com.victormenegate.ninho

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Looper
import androidx.compose.ui.graphics.toArgb
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.aviso.CASAL
import com.victormenegate.ninho.aviso.DevolvePresos
import com.victormenegate.ninho.aviso.PRESOS
import com.victormenegate.ninho.aviso.Recebido
import com.victormenegate.ninho.aviso.criarCanais
import com.victormenegate.ninho.aviso.ligarPresos
import com.victormenegate.ninho.aviso.linhasDosPresos
import com.victormenegate.ninho.aviso.notificar
import com.victormenegate.ninho.aviso.prenderPedidos
import com.victormenegate.ninho.aviso.recolherAvisos
import com.victormenegate.ninho.aviso.tituloDosPresos
import com.victormenegate.ninho.aviso.tocarPresos
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.pedidos.Espera
import com.victormenegate.ninho.pedidos.Espera.Tipo
import com.victormenegate.ninho.pedidos.Estado
import com.victormenegate.ninho.pedidos.Guardado
import com.victormenegate.ninho.pedidos.Pedido
import com.victormenegate.ninho.pedidos.Uso
import com.victormenegate.ninho.pedidos.emLinhas
import com.victormenegate.ninho.pedidos.paraVoce
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.widget.Retrato
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
class PresosTest {
    private val contexto = ApplicationProvider.getApplicationContext<Application>()
    private val gaveta = contexto.getSystemService(NotificationManager::class.java)
    private val presa: Notification? get() = shadowOf(gaveta).getNotification(PRESOS, 0)
    private val Notification.titulo get() = extras.getString("android.title")
    private val Notification.texto get() = extras.getString("android.text")

    private val louca = Espera("1", Tipo.FAZER, "Lavar a louça")
    private val bolo = Espera("2", Tipo.FAZER, "Buscar o bolo")
    private val massagem = Espera("3", Tipo.CUMPRIR, "Massagem")

    private fun espera(vararg o: Espera) = runBlocking { prenderPedidos(contexto, o.toList()) }

    @Before fun preparar() = runBlocking {
        criarCanais(contexto)
        shadowOf(contexto).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        Retrato.guardar(contexto, Retrato("Beto", Paleta.AZUL, Paleta.ROXO, "America/Sao_Paulo", Filhote("Golden", 0, 0, emptyMap())))
    }

    @Test fun `fica presa e calada enquanto houver pedido, na cor de quem pediu`() {
        espera(louca, bolo)
        val n = presa!!
        assertEquals("Beto pediu 2 coisas", n.titulo)
        assertEquals("Lavar a louça · Buscar o bolo", n.texto)
        assertTrue("não sai com o Limpar tudo", n.flags and Notification.FLAG_ONGOING_EVENT != 0)
        assertEquals("tocar nela não a tira", 0, n.flags and Notification.FLAG_AUTO_CANCEL)
        assertEquals(PRESOS, n.channelId)
        assertNull("não faz barulho", gaveta.getNotificationChannel(PRESOS).sound)
        assertEquals(Paleta.ROXO.forte.face.toArgb(), n.color)

        espera(bolo)
        assertEquals("Beto pediu uma coisa", presa!!.titulo)
        espera()
        assertNull("nada esperando, nada preso", presa)
    }

    @Test fun `tocar nela abre os pedidos`() {
        espera(louca)
        presa!!.contentIntent.send()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("ninho.PEDIDOS", shadowOf(contexto).nextStartedActivity.action)
    }

    @Test fun `ver a tela de pedidos tira o aviso do pedido e deixa a presa`() {
        espera(louca)
        notificar(contexto, CASAL, "Você ganhou 10 ossinhos", null, Rota.PEDIDOS, tipo = "pedido")
        recolherAvisos(contexto, Rota.PEDIDOS)
        assertEquals(1, shadowOf(gaveta).size())
        assertNotNull(presa)
    }

    @Test fun `volta quando a arrastam para fora e quando o celular reinicia`() {
        espera(louca)
        val devolver = presa!!.deleteIntent
        gaveta.cancelAll()
        devolver.send()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("Beto pediu uma coisa", presa!!.titulo)

        gaveta.cancelAll()
        DevolvePresos().onReceive(contexto, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertNotNull("reiniciar limpa a gaveta", presa)
    }

    @Test fun `o manifesto acorda para reiniciar e para atualizar o app`() {
        for (acao in listOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED)) {
            val quem = contexto.packageManager.queryBroadcastReceivers(Intent(acao).setPackage(contexto.packageName), 0)
            assertTrue(acao, quem.any { it.activityInfo.name == DevolvePresos::class.java.name })
        }
    }

    @Test fun `desligada nos ajustes ela some, e ligada de novo volta`() {
        espera(louca)
        ligarPresos(contexto, false)
        assertNull(presa)
        espera(louca, bolo)
        assertNull(presa)
        ligarPresos(contexto, true)
        assertEquals("Beto pediu 2 coisas", presa!!.titulo)
    }

    @Test fun `sem permissao ou depois de sair da conta nao ha nada preso`() = runBlocking {
        espera(louca)
        Recebido.esquecer(contexto)
        DevolvePresos().onReceive(contexto, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertNull(presa)
        shadowOf(contexto).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertFalse(prenderPedidos(contexto))
    }

    // ---- o pedido que acabou de chegar ----

    private fun reler(vararg o: Espera) = runBlocking { Retrato.guardar(contexto, Retrato.ler(contexto)!!.copy(esperando = o.toList())) }

    @Test fun `o que acabou de chegar toca na propria presa, e vem primeiro`() {
        espera(massagem, louca)
        reler(massagem, louca, bolo)
        assertTrue(tocarPresos(contexto, bolo.id))
        assertEquals("um aviso só", 1, shadowOf(gaveta).size())
        assertEquals("quem toca é o canal que faz barulho", CASAL, presa!!.channelId)
        assertEquals("3 coisas esperando você", presa!!.titulo)
        assertEquals("Fazer: Buscar o bolo · Vale: Massagem · Fazer: Lavar a louça", presa!!.texto)

        prenderPedidos(contexto)
        assertEquals("na próxima releitura ela volta a ficar calada", PRESOS, presa!!.channelId)
    }

    @Test fun `o que nao espera por mim deixa o aviso comum falar`() {
        espera(louca, bolo)
        reler(bolo)
        assertFalse("um saiu da lista, e ninguém pediu nada", tocarPresos(contexto, louca.id))
        assertEquals("e o que já se sabia não toca de novo", PRESOS, presa!!.channelId)
        reler(bolo, massagem)
        assertFalse("o prêmio de um não se cala porque outro chegou", tocarPresos(contexto, louca.id))
        assertEquals(CASAL, presa!!.channelId)
        ligarPresos(contexto, false)
        assertFalse("desligada, o aviso comum continua valendo", tocarPresos(contexto, massagem.id))
    }

    @Test fun `dois avisos juntos tocam uma vez so`() {
        reler(louca, bolo)
        assertTrue(tocarPresos(contexto, louca.id))
        assertEquals(CASAL, presa!!.channelId)
        assertTrue("o segundo já está nela", tocarPresos(contexto, bolo.id))
        assertEquals("e não toca outra vez", PRESOS, presa!!.channelId)
        assertEquals(1, shadowOf(gaveta).size())
    }

    @Test fun `o que a releitura calada mostrou ainda toca quando o aviso dele chega`() {
        reler(louca)
        prenderPedidos(contexto)
        assertEquals(PRESOS, presa!!.channelId)
        assertTrue(tocarPresos(contexto, louca.id))
        assertEquals(CASAL, presa!!.channelId)
    }

    @Test fun `com o canal desligado no celular ela nao volta por outro`() {
        gaveta.createNotificationChannel(NotificationChannel(PRESOS, "Pedidos esperando", NotificationManager.IMPORTANCE_NONE))
        reler(louca)
        assertFalse(tocarPresos(contexto, louca.id))
        assertNull(presa)
    }

    @Test fun `pedido que voltou toca de novo`() {
        val voltou = louca.copy(tipo = Tipo.REFAZER)
        for (vez in 1..2) {
            espera(louca)
            // Feito, ele some da lista até o outro conferir.
            espera()
            reler(voltou)
            assertTrue(tocarPresos(contexto, louca.id))
            assertEquals("Beto disse: ainda não", presa!!.titulo)
            assertEquals("na $vez vez", CASAL, presa!!.channelId)
        }
    }

    // ---- o que ela diz ----

    @Test fun `o titulo diz o que falta fazer`() {
        fun titulo(vararg tipos: Tipo) = tituloDosPresos("Beto", tipos.mapIndexed { i, t -> Espera("$i", t, "x") })
        assertEquals("Beto pediu uma coisa", titulo(Tipo.FAZER))
        assertEquals("Beto pediu 3 coisas", titulo(Tipo.FAZER, Tipo.REFAZER, Tipo.FAZER))
        assertEquals("Beto fez! Confira", titulo(Tipo.CONFERIR))
        assertEquals("Beto fez 2 coisas! Confira", titulo(Tipo.CONFERIR, Tipo.CONFERIR))
        assertEquals("Beto quer usar um vale", titulo(Tipo.CUMPRIR))
        assertEquals("Beto quer usar 2 vales", titulo(Tipo.CUMPRIR, Tipo.CUMPRIR))
        assertEquals("2 coisas esperando você", titulo(Tipo.CONFERIR, Tipo.FAZER))
    }

    @Test fun `aberta, ela mostra uma linha por pedido e conta as que nao cabem`() {
        fun linhas(n: Int): List<String> {
            espera(*Array(n) { Espera("$it", Tipo.FAZER, "Coisa ${it + 1}") })
            return presa!!.extras.getCharSequenceArray("android.textLines")!!.map { it.toString() }
        }
        assertEquals(List(6) { "Coisa ${it + 1}" }, linhas(6))
        assertEquals(List(5) { "Coisa ${it + 1}" } + "e mais 4", linhas(9))
    }

    @Test fun `as linhas seguem a ordem da tela e contam o pedido que voltou`() {
        val linhas = paraVoce(
            "ana",
            listOf(
                Pedido("p", "beto", "ana", "Pão", 5), Pedido("v", "beto", "ana", "Bolo", 5, devolvido = true),
                Pedido("c", "ana", "beto", "Louça", 5, Estado.FEITO), Pedido("d", "ana", "beto", "Café", 5),
            ),
            listOf(Guardado("g", "v", "ana", "beto", "Massagem", 30, Uso.COBRADO)), LocalDate.of(2026, 12, 23),
        ).emLinhas()
        assertEquals(listOf("Vale: Massagem", "Conferir: Louça", "Fazer: Pão", "De novo: Bolo"), linhasDosPresos(linhas))
    }

    // ---- a cópia no aparelho ----

    @Test fun `a copia guarda o que espera, e a de antes desta versao ainda abre`() = runBlocking {
        val com = Retrato.ler(contexto)!!.copy(esperando = listOf(massagem, louca.copy(tipo = Tipo.REFAZER)))
        Retrato.guardar(contexto, com)
        assertEquals(com, Retrato.ler(contexto))

        val notas = contexto.getSharedPreferences("retrato", Context.MODE_PRIVATE)
        val velha = org.json.JSONObject(notas.getString("retrato", null)!!).apply { remove("esperando") }
        notas.edit().putString("retrato", velha.toString()).commit()
        assertEquals(emptyList<Espera>(), Retrato.ler(contexto)!!.esperando)
    }
}
