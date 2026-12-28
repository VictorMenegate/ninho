package com.victormenegate.ninho

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.desenho.BRANCO
import com.victormenegate.ninho.desenho.Carimbo
import com.victormenegate.ninho.desenho.Desenho
import com.victormenegate.ninho.desenho.DesenhoSeco
import com.victormenegate.ninho.desenho.Rascunho
import com.victormenegate.ninho.desenho.Traco
import com.victormenegate.ninho.desenho.borracha
import com.victormenegate.ninho.desenho.paraBitmap
import com.victormenegate.ninho.desenho.rascunhoDe
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class)
class RascunhoTest {
    @get:Rule val tela = createComposeRule()

    private val vermelho = Traco(0xFFFF0000.toInt(), 60, listOf(100, 100, 900, 900))
    private val azul = Traco(0xFF0000FF.toInt(), 60, listOf(100, 900, 900, 100))
    private val verde = Traco(0xFF00FF00.toInt(), 60, listOf(500, 100, 500, 900))

    @Test fun `lixeira se desfaz, e o passo de antes tambem`() {
        val r = Rascunho()
        r.colar(listOf(vermelho))
        r.colar(listOf(azul))
        r.limpar()
        assertTrue(r.tracos.isEmpty() && r.podeDesfazer)
        r.desfazer()
        assertEquals(listOf(vermelho, azul), r.tracos.toList())
        r.desfazer()
        assertEquals(listOf(vermelho), r.tracos.toList())
    }

    @Test fun `o que volta da lixeira apaga na cor do papel de agora`() {
        val r = Rascunho()
        r.colar(listOf(vermelho, azul.copy(cor = borracha(BRANCO))))
        r.limpar()
        r.trocarPapel(0xFF1B2A41.toInt())
        r.desfazer()
        assertEquals(borracha(0xFF1B2A41.toInt()), r.tracos[1].cor)
    }

    @Test fun `depois de mandar nao ha o que desfazer`() {
        val r = Rascunho()
        r.colar(listOf(vermelho))
        r.recomecar()
        assertFalse(r.podeDesfazer)
    }

    @Test fun `so uma ferramenta por vez`() {
        val r = Rascunho()
        r.pegarCarimbo(Carimbo.FLOR)
        r.pegarBorracha()
        assertTrue(r.apagando && r.carimbo == null)
        r.pegarCarimbo(Carimbo.FLOR)
        assertFalse(r.apagando)
        r.pegarPonta(48)
        assertTrue(!r.apagando && r.carimbo == null)
    }

    @Test fun `rascunho sobrevive ao app encerrado`() {
        val arquivo = File.createTempFile("rascunho", null)
        val r = Rascunho()
        r.trocarPapel(0xFF1B2A41.toInt())
        r.colar(listOf(vermelho, azul))
        r.guardar(arquivo)

        val outro = Rascunho().apply { abrir(arquivo) }
        assertEquals(0xFF1B2A41.toInt(), outro.papel)
        assertEquals(listOf(vermelho, azul), outro.tracos.toList())
        // Ler de novo, ao voltar para a tela, não pode dobrar o desenho.
        outro.abrir(arquivo)
        assertEquals(2, outro.tracos.size)

        outro.recomecar()
        outro.guardar(arquivo)
        assertFalse(arquivo.exists())
    }

    @Test fun `a folha de uma conta nao aparece para a outra`() {
        var quem by mutableStateOf("ana")
        lateinit var folha: Rascunho
        tela.setContent { folha = rascunhoDe(quem).first }
        tela.runOnIdle {
            folha.colar(listOf(vermelho))
            quem = "beto"
        }
        tela.runOnIdle {
            assertTrue(folha.tracos.isEmpty())
            quem = "ana"
        }
        tela.runOnIdle { assertEquals(listOf(vermelho), folha.tracos.toList()) }
        val app = ApplicationProvider.getApplicationContext<Application>()
        assertTrue(Rascunho.arquivo(app, "ana").exists())
        assertFalse(Rascunho.arquivo(app, "beto").exists())
    }

    @Test fun `a imagem pronta acompanha desfazer, papel e tamanho`() {
        val seco = DesenhoSeco()
        fun confere(papel: Int, lado: Int, vararg tracos: Traco) = assertTrue(
            Desenho(papel, tracos.toList()).paraBitmap(lado).sameAs(seco.imagem(papel, tracos.toList(), lado)),
        )
        confere(BRANCO, 100, vermelho)
        confere(BRANCO, 100, vermelho, azul)
        // Desfeito e refeito entre dois quadros: a quantidade é a mesma, o desenho não.
        confere(BRANCO, 100, vermelho, verde)
        confere(BRANCO, 100, vermelho)
        confere(BRANCO, 140, vermelho)
        confere(0xFF1B2A41.toInt(), 140, vermelho)
        confere(0xFF1B2A41.toInt(), 140)
    }
}
