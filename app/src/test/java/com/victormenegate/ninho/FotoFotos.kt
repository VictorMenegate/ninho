package com.victormenegate.ninho

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.ninho.Lar
import com.victormenegate.ninho.foto.CampoDaLegenda
import com.victormenegate.ninho.foto.Cena
import com.victormenegate.ninho.foto.Enquadre
import com.victormenegate.ninho.foto.FotoConteudo
import com.victormenegate.ninho.foto.Moldura
import com.victormenegate.ninho.foto.PoseDaFoto
import com.victormenegate.ninho.foto.dentro
import com.victormenegate.ninho.foto.revelar
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.pecas.ConteudoDaFolha
import java.io.File
import java.io.IOException
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

class FotoFotos : Fotos() {
    private val contexto = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val dia = LocalDate.of(2026, 12, 23)
    private val filhote = Filhote(
        nome = "Golden", nasceu = 0, xp = 105, necessidades = emptyMap(), vestindo = mapOf(Lugar.PESCOCO to "gravata"),
    )
    private val tiradas = mutableListOf<Cena>()
    private val mandadas = mutableListOf<Pair<String, Cena>>()
    private var semRede = false
    private var compartilhadas = 0
    private var guardadas = 0

    /** Os retratos das poses saem de outra linha. */
    private fun abrir(nome: String, cor: Paleta = Paleta.AZUL, conteudo: @Composable () -> Unit) {
        foto(nome, cor, conteudo = conteudo)
        Thread.sleep(1_500)
        tela.waitForIdle()
        denovo(nome)
    }

    @Composable
    private fun Tela(s: Sessao.Juntos, f: Filhote = filhote, ensinar: Boolean = false) = FotoConteudo(
        s, f, dia, {}, { tiradas += it; revelar(contexto, it) }, { id, c -> mandadas += id to c; if (semRede) throw IOException() },
        { compartilhadas++ }, { guardadas++ }, ensinar = ensinar,
    )

    private fun tocar(descricao: String) = tela.onNodeWithContentDescription(descricao).performClick()

    @Test fun tirar() {
        abrir("foto-visor") { Tela(ana, ensinar = true) }
        tocar("Dá a pata")
        denovo("foto-pata", 600)
        tocar("Tirar foto")
        denovo("foto-clarao", 60)
        denovo("foto-caindo", 260)
        denovo("foto-revelando", 500)
        denovo("foto-pronta", 2_500)
        assertEquals(PoseDaFoto.PATA, tiradas.single().pose)
        tela.onNodeWithText("Guardar").performClick()
        tela.mainClock.advanceTimeBy(300)
        tela.onNodeWithText("Compartilhar").performClick()
        denovo("foto-guardada")
        tela.onNodeWithText("Guardada").assertExists()
        assertEquals(1 to 1, guardadas to compartilhadas)
        tela.onNodeWithText("Outra").performClick()
        tela.mainClock.advanceTimeBy(600)
        tela.onNodeWithText("Compartilhar").assertDoesNotExist()
    }

    /** Ele leva a polaroide na boca. Sem internet a foto continua ali, e tentar de novo não manda em dobro. */
    @Test fun mandar() {
        montar { Tela(ana, filhote.copy(vestindo = mapOf(Lugar.CABECA to "laco"))) }
        tela.mainClock.advanceTimeBy(100)
        tocar("Tirar foto")
        tela.mainClock.advanceTimeBy(3_000)
        semRede = true
        tela.onNodeWithText("Mandar pra Beto").performClick()
        denovo("foto-dobrando", 260)
        denovo("foto-na-boca", 850)
        denovo("foto-voltou-com-ela", 2_300)
        tela.mainClock.advanceTimeBy(2_000)
        tela.onNodeWithText("Sem internet. Tente de novo.").assertExists()
        semRede = false
        tela.onNodeWithText("Mandar pra Beto").performClick()
        tela.mainClock.advanceTimeBy(4_000)
        denovo("foto-entregue", 600)
        tela.onNodeWithText("Entregue").performClick()
        tela.mainClock.advanceTimeBy(4_000)
        assertEquals(2, mandadas.size)
        assertEquals(mandadas[0], mandadas[1])
        assertEquals(tiradas.single(), mandadas[0].second)
    }

    /** Pinça e arrasto mudam o que sai na foto. */
    @Test fun perto() {
        val rei = filhote.copy(cenario = "praia", vestindo = mapOf(Lugar.CABECA to "coroa", Lugar.PESCOCO to "bandana-roxa"))
        abrir("foto-perto-roxo", Paleta.ROXO) { Tela(beto, rei) }
        tela.onNodeWithContentDescription("Ele contente. Arraste para mudar de lugar").performTouchInput {
            down(0, center - Offset(60f, 0f)); down(1, center + Offset(60f, 0f))
            repeat(10) { moveBy(0, Offset(-9f, 0f)); moveBy(1, Offset(9f, 0f)) }
            up(0); up(1)
        }
        tocar("Moldura branca, trocar")
        denovo("foto-perto-roxo", 600)
        tocar("Tirar foto")
        tela.mainClock.advanceTimeBy(300)
        assertTrue(tiradas.single().enquadre.zoom > 1.5f)
        assertEquals(Moldura.CORACOES, tiradas.single().moldura)
    }

    /** O sistema fecha o app enquanto a foto vai para outro: na volta ela está lá, igual, até a pessoa pedir outra. */
    @Test fun `a foto pronta volta com o app`() {
        val estado = SairEVoltar(tela)
        montar { estado.Guardando { Tela(ana) } }
        tela.mainClock.advanceTimeBy(100)
        tela.onNodeWithContentDescription("Ele contente. Arraste para mudar de lugar").performTouchInput {
            down(0, center - Offset(60f, 0f)); down(1, center + Offset(60f, 0f))
            repeat(10) { moveBy(0, Offset(-9f, 0f)); moveBy(1, Offset(9f, 0f)) }
            up(0); up(1)
        }
        tocar("Tirar foto")
        tela.mainClock.advanceTimeBy(300)
        tela.onNodeWithText("Guardar").performClick()
        tela.mainClock.advanceTimeBy(300)
        estado.agora()
        tela.mainClock.advanceTimeBy(600)
        tela.onNodeWithText("Compartilhar").assertExists()
        // Já está na galeria: tocar de novo não põe outra igual lá.
        tela.onNodeWithText("Guardada").performClick()
        tela.mainClock.advanceTimeBy(300)
        assertEquals(1, guardadas)
        assertEquals(2, tiradas.size)
        assertEquals(tiradas[0], tiradas[1])
        assertTrue(tiradas[1].enquadre.zoom > 1.5f)
        // O que ficou por baixo não existe para o leitor de tela.
        tela.onNodeWithContentDescription("Tirar foto").assertDoesNotExist()
        tela.onNodeWithText("Outra").performClick()
        tela.mainClock.advanceTimeBy(600)
        estado.agora()
        tela.mainClock.advanceTimeBy(600)
        assertEquals(2, tiradas.size)
        tocar("Tirar foto")
        tela.mainClock.advanceTimeBy(300)
        tela.onNodeWithText("Guardar").assertExists()
    }

    /** Um aviso tocado no meio da entrega leva para outra tela. Na volta é a mesma foto: mandada de novo, não chega em dobro. */
    @Test fun `quem sai no meio da entrega volta para a mesma foto`() {
        val estado = SairEVoltar(tela)
        montar { estado.Guardando { Tela(ana) } }
        tela.mainClock.advanceTimeBy(100)
        tocar("Tirar foto")
        tela.mainClock.advanceTimeBy(3_000)
        tela.onNodeWithText("Mandar pra Beto").performClick()
        tela.mainClock.advanceTimeBy(600)
        estado.agora()
        tela.mainClock.advanceTimeBy(600)
        tela.onNodeWithText("Mandar pra Beto").performClick()
        tela.mainClock.advanceTimeBy(4_000)
        tela.onNodeWithText("Entregue").assertExists()
        assertEquals(2, mandadas.size)
        assertEquals(mandadas[0], mandadas[1])
    }

    @Test fun `tocar nele troca a pose`() {
        foto("foto-tocou") { Tela(ana) }
        tela.onNodeWithContentDescription("Ele contente. Arraste para mudar de lugar").performTouchInput { click() }
        tela.mainClock.advanceTimeBy(600)
        tela.onNodeWithContentDescription("Ele dá a pata. Arraste para mudar de lugar").assertExists()
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun baixa() {
        abrir("foto-baixa") { Tela(ana, filhote.copy(cenario = "neve", vestindo = mapOf(Lugar.CABECA to "gorro", Lugar.PESCOCO to "cachecol"))) }
        tocar("Tirar foto")
        denovo("foto-baixa-pronta", 3_000)
    }

    @Config(qualifiers = "w360dp-h740dp-xhdpi")
    @Test fun letraGrande() {
        abrir("foto-letra-grande") {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) { Tela(ana) }
        }
        tocar("Tirar foto")
        denovo("foto-letra-grande-pronta", 3_000)
    }

    @Test fun legenda() = foto("foto-legenda") {
        Box(Modifier.background(Color.White)) { ConteudoDaFolha("Legenda") { CampoDaLegenda("Primeiro Natal do nosso bebê", {}) {} } }
    }

    /** Toda moldura e toda pose, já como arquivo. */
    @Test fun arquivos() {
        val base = Cena(
            Lar("sala"), mapOf(Lugar.PESCOCO to "gravata"), PoseDaFoto.CONTENTE, Enquadre(), Moldura.BRANCA, "Golden", dia, Paleta.AZUL, Paleta.ROXO,
        )
        val roupas = mapOf(Lugar.CABECA to "festa", Lugar.ROSTO to "oculos")
        val varias = listOf(
            base,
            base.copy(moldura = Moldura.CORACOES, pose = PoseDaFoto.PULANDO, vestindo = roupas, legenda = "Parabéns!"),
            base.copy(moldura = Moldura.LISTRAS, pose = PoseDaFoto.DEITADO, lar = Lar("praia"), legenda = "Primeira praia do nosso bebê"),
            base.copy(moldura = Moldura.METADES, pose = PoseDaFoto.DORMINDO, lar = Lar("estrelas"), legenda = "Boa noite"),
            base.copy(moldura = Moldura.METADES, pose = PoseDaFoto.PATA, lar = Lar("quintal"), enquadre = Enquadre(.4f, 1.5f, 2f).dentro(PoseDaFoto.PATA), minha = Paleta.ROXO, outra = Paleta.AZUL, legenda = "Primeira praia do nosso bebê"),
            base.copy(moldura = Moldura.BRANCA, pose = PoseDaFoto.SENTADO, lar = Lar("neve"), enquadre = Enquadre(.7f, .8f, .6f), minha = Paleta.ROXO, outra = Paleta.AZUL, legenda = "Primeiro Natal do nosso bebê"),
        )
        val folha = Bitmap.createBitmap(540 * 3, 675 * 2, Bitmap.Config.ARGB_8888)
        val tela = android.graphics.Canvas(folha)
        varias.forEachIndexed { i, c ->
            val foto = Bitmap.createScaledBitmap(revelar(contexto, c), 530, 662, true)
            tela.drawBitmap(foto, (i % 3 * 540 + 5).toFloat(), (i / 3 * 675 + 5).toFloat(), null)
        }
        File("build/fotos/foto-arquivos.png").apply { parentFile?.mkdirs() }.outputStream().use { folha.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
