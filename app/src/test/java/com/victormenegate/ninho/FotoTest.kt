package com.victormenegate.ninho

import android.app.Application
import android.content.Intent
import android.graphics.Canvas
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.core.content.IntentCompat
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.desenharFilhote
import com.victormenegate.ninho.filhote.arte.encenar
import com.victormenegate.ninho.filhote.ninho.Lar
import com.victormenegate.ninho.foto.Cena
import com.victormenegate.ninho.foto.Enquadre
import com.victormenegate.ninho.foto.FORMATO
import com.victormenegate.ninho.foto.LADO
import com.victormenegate.ninho.foto.Moldura
import com.victormenegate.ninho.foto.PoseDaFoto
import com.victormenegate.ninho.foto.alturaDoChapeu
import com.victormenegate.ninho.foto.cenaDe
import com.victormenegate.ninho.foto.dentro
import com.victormenegate.ninho.foto.emprestar
import com.victormenegate.ninho.foto.folhaDeMandar
import com.victormenegate.ninho.foto.mexer
import com.victormenegate.ninho.foto.paraMandar
import com.victormenegate.ninho.foto.revelar
import com.victormenegate.ninho.tela.Paleta
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class)
class FotoTest {
    private val contexto = ApplicationProvider.getApplicationContext<Application>()
    private val sentado = PoseDaFoto.SENTADO

    @Test fun `a foto descrita chega igual no outro celular`() {
        val roupas = mapOf(Lugar.CABECA to "gorro", Lugar.ROSTO to "oculos")
        for (p in PoseDaFoto.entries) for (m in Moldura.entries) {
            val foto = Cena(Lar("praia"), roupas, p, Enquadre(.4f, .9f, 1.5f), m, "Nosso bebê", LocalDate.of(2026, 12, 23), Paleta.ROXO, Paleta.AZUL)
            assertEquals(foto, cenaDe(foto.paraMandar(), Paleta.ROXO, Paleta.AZUL))
        }
    }

    /** O cenário da loja vai junto: é nele que o app de antes, que não conhece o ninho, revela a mesma foto. */
    @Test fun `a foto tirada no ninho leva o lugar com as pecas que havia la`() {
        val noNinho = Cena(Lar("praia", "jardim", setOf("casinha", "horta")), emptyMap(), sentado, Enquadre(), Moldura.BRANCA, "Oi", LocalDate.of(2026, 12, 23), Paleta.ROXO, Paleta.AZUL)
        val dados = noNinho.paraMandar()
        assertEquals("praia", dados["cenario"])
        assertEquals(noNinho, cenaDe(dados, Paleta.ROXO, Paleta.AZUL))
        val estranho = cenaDe(dados + ("mora" to "vulcao"), Paleta.ROXO, Paleta.AZUL)!!
        assertEquals("praia", estranho.lar.nome)
    }

    @Test fun `de uma versao mais nova, a pose que este app nao conhece nao quebra nada`() {
        val foto = Cena(Lar("sala"), emptyMap(), sentado, Enquadre(), Moldura.BRANCA, "Oi", LocalDate.of(2026, 12, 23), Paleta.AZUL, Paleta.ROXO).paraMandar()
        val estranhos = mapOf("pose" to "VOANDO", "moldura" to "FLORES", "dia" to "ontem", "cenario" to 7, "legenda" to 7, "x" to "a", "zoom" to null)
        for (estranho in estranhos) assertNull(estranho.key, cenaDe(foto + estranho.toPair(), Paleta.AZUL, Paleta.ROXO))
    }

    @Test fun `comeca num lugar valido em toda pose`() {
        for (p in PoseDaFoto.entries) assertEquals(p.nome, Enquadre(), Enquadre().dentro(p))
    }

    @Test fun `arrastar anda junto com o dedo`() {
        val e = mexer(Enquadre(), Offset(.5f, .5f), Offset(.2f, .05f), 1f, sentado)
        assertEquals(.7f, e.x, 1e-4f)
        assertEquals(.92f, e.y, 1e-4f)
    }

    @Test fun `a pinca segura o que esta debaixo dos dedos`() {
        val centro = Offset(.4f, .5f)
        val antes = Enquadre(x = .5f, y = .9f)
        val e = mexer(antes, centro, Offset.Zero, 1.5f, sentado)
        assertEquals(1.5f, e.zoom, 1e-4f)
        assertEquals((antes.x - centro.x) * 1.5f, e.x - centro.x, 1e-4f)
        assertEquals((antes.y - centro.y) * 1.5f, e.y - centro.y, 1e-4f)
    }

    /** Puxando para qualquer lado, com qualquer tamanho, a cabeça fica na foto e as patas, no chão. */
    @Test fun `ele nunca some da foto`() {
        for (pose in PoseDaFoto.entries) for (dx in -1..1) for (dy in -1..1) for (aumento in listOf(.2f, 1f, 9f)) {
            var e = Enquadre()
            repeat(6) { e = mexer(e, Offset(.5f, .5f), Offset(dx * .4f, dy * .4f), aumento, pose) }
            val cabeca = e.y - (CHAO - pose.cabeca) * LADO * FORMATO * e.zoom
            assertTrue("$pose $e", e.x in 0.1f..0.9f && cabeca in 0.2f..0.8f && e.y >= .72f && e.zoom in .5f..2.6f)
        }
    }

    private val chapeus = Contrato.de(contexto).itens.filter { it.lugar == Lugar.CABECA }.map { mapOf(Lugar.CABECA to it.id) }

    /** De perto a cabeça desce até caber o que ele usa: a coroa comprada aparece na foto. */
    @Test fun `de chapeu, o chapeu sai inteiro`() {
        for (pose in PoseDaFoto.entries) for (chapeu in chapeus.map(::alturaDoChapeu)) {
            assertEquals(pose.nome, Enquadre(), Enquadre().dentro(pose, chapeu))
            var e = Enquadre()
            repeat(6) { e = mexer(e, Offset(.5f, .5f), Offset(0f, -.4f), 9f, pose, chapeu) }
            val alto = e.y - (CHAO - pose.cabeca + chapeu) * LADO * FORMATO * e.zoom
            assertTrue("$pose $e", alto >= -1e-4f && e.zoom == 2.6f)
        }
    }

    /** Mede no desenho até onde cada chapéu da loja sobe: menos espaço que isso corta a ponta, muito mais empurra o rosto para baixo. */
    @Test fun `o espaco do chapeu e o do desenho dele`() {
        val lado = 300
        val folga = 200
        val linha = IntArray(lado)
        val fora = chapeus.mapNotNull { chapeu ->
            val sobe = PoseDaFoto.entries.maxOf { pose ->
                val desenho = createBitmap(lado, lado + folga)
                val tela = Canvas(desenho).apply { translate(0f, folga.toFloat()) }
                desenharFilhote(contexto, tela, pose.animacao, chapeu, lado.toFloat(), pose.t)
                val topo = (0 until desenho.height).first { y ->
                    desenho.getPixels(linha, 0, lado, 0, y, lado, 1)
                    linha.any { it ushr 24 > 40 }
                }
                pose.cabeca - (topo - folga) / lado.toFloat()
            }
            "$chapeu sobe $sobe".takeIf { alturaDoChapeu(chapeu) - sobe !in 0f..0.03f }
        }
        assertEquals(emptyList<String>(), fora)
        assertEquals(0f, alturaDoChapeu(mapOf(Lugar.PESCOCO to "gravata")), 0f)
    }

    @Test fun `trocar volta ao comeco`() {
        assertEquals(Moldura.BRANCA, Moldura.entries.fold(Moldura.BRANCA) { m, _ -> m.outra() })
        assertEquals(PoseDaFoto.PATA, PoseDaFoto.entries.fold(PoseDaFoto.PATA) { p, _ -> p.outra() })
    }

    /** Segurando a pose ele não pode trocar de corpo no meio, e a foto sai de dentro do que se via. */
    @Test fun `a pose segurada e uma so`() {
        for (p in PoseDaFoto.entries) {
            val trecho = p.trecho ?: continue
            val corpo = encenar(p.animacao).corpo
            assertTrue(p.nome, p.t in trecho && corpo(trecho.start) == corpo(p.t) && corpo(trecho.endInclusive) == corpo(p.t))
        }
    }

    private val cena = Cena(
        Lar("sala"), emptyMap(), sentado, Enquadre(), Moldura.BRANCA, "Golden", LocalDate.of(2026, 12, 23), Paleta.AZUL, Paleta.ROXO,
    )

    @Test fun `a foto sai do tamanho certo, com moldura, cena e ele`() {
        val foto = revelar(contexto, cena)
        assertEquals(1080 to 1350, foto.width to foto.height)
        assertEquals(0xFFFFFFFF.toInt(), foto.getPixel(20, 700))
        assertEquals(0xFFFFFFFF.toInt(), foto.getPixel(540, 1150))
        // Aproximar muda o miolo e não toca na moldura.
        val perto = revelar(contexto, cena.copy(enquadre = Enquadre(zoom = 2f).dentro(sentado)))
        assertNotEquals(foto.getPixel(540, 600), perto.getPixel(300, 600))
        assertEquals(0xFFFFFFFF.toInt(), perto.getPixel(20, 700))
        val listras = revelar(contexto, cena.copy(moldura = Moldura.LISTRAS))
        val cores = (0 until 1350 step 10).map { listras.getPixel(10, it) }.toSet()
        assertTrue(Paleta.AZUL.forte.face.value.shr(32).toInt() in cores && Paleta.ROXO.forte.face.value.shr(32).toInt() in cores)
    }

    @Test fun `empresta so para leitura e limpa as velhas`() = runBlocking {
        val agora = System.currentTimeMillis()
        val velha = File(contexto.cacheDir, "fotos/ninho-1.jpg").apply { parentFile!!.mkdirs(); writeText("x"); setLastModified(agora - 2 * 86_400_000L) }
        val nova = File(contexto.cacheDir, "fotos/ninho-2.jpg").apply { writeText("x"); setLastModified(agora - 60_000) }
        val uri = emprestar(contexto, createBitmap(20, 25), agora)
        assertEquals(false, velha.exists())
        assertEquals(true, nova.exists())
        assertEquals(contexto.packageName + ".fotos", uri.authority)
        assertTrue(contexto.contentResolver.openInputStream(uri)!!.use { it.readBytes().size } > 100)

        val mandar = IntentCompat.getParcelableExtra(folhaDeMandar(uri), Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals("image/jpeg", mandar.type)
        assertEquals(uri, IntentCompat.getParcelableExtra(mandar, Intent.EXTRA_STREAM, Uri::class.java))
        assertTrue(mandar.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertEquals(0, mandar.flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
    }
}
