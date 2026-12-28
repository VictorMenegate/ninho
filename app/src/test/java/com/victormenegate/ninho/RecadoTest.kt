package com.victormenegate.ninho

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.recados.Abertos
import com.victormenegate.ninho.recados.Recado
import com.victormenegate.ninho.recados.RecadoConteudo
import com.victormenegate.ninho.recados.comSugestao
import com.victormenegate.ninho.recados.fechados
import com.victormenegate.ninho.recados.lembrarAbertos
import com.victormenegate.ninho.recados.lembrarRascunho
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecadoTest : Fotos() {
    private var bilhetes by mutableStateOf(emptyList<Recado>())
    private var naTela by mutableStateOf(true)
    private val mandados = mutableListOf<Pair<String, String>>()

    private fun esperar(ms: Long = 500) = tela.mainClock.advanceTimeBy(ms)
    private fun doBeto(id: String, visto: Boolean = false) = Recado(id, "beto", "Texto do $id", 0, visto)

    private fun abrir() = foto("recado-base") {
        RecadoConteudo(Fotos.ana, bilhetes, emptyMap(), { id, texto -> mandados += id to texto; throw IOException() }, {})
    }

    @Test fun `sugestao entra no fim do que ja foi escrito`() {
        assertEquals("Te amo", comSugestao("", "Te amo"))
        assertEquals("Chego já Te amo", comSugestao("Chego já ", "Te amo"))
        assertNull(comSugestao("a".repeat(134), "Te amo"))
        abrir()
        tela.onNodeWithContentDescription("Seu recado").performTextInput("Comprei pão.")
        tela.mainClock.advanceTimeBy(300)
        tela.onNodeWithText("Saudade").performClick()
        tela.mainClock.advanceTimeBy(300)
        tela.onNodeWithText("Comprei pão. Saudade").assertExists()
    }

    @Test fun `mandar de novo usa o mesmo id, e o que chegou limpa o papel`() {
        abrir()
        tela.onNodeWithText("Te amo").performClick()
        repeat(2) {
            tela.mainClock.advanceTimeBy(300)
            tela.onNodeWithText("Mandar").performClick()
            tela.mainClock.advanceTimeBy(5_000)
        }
        assertEquals(2, mandados.size)
        assertEquals(mandados[0], mandados[1])
        tela.onNodeWithText("Sem internet. Tente de novo.").assertExists()

        bilhetes = listOf(Recado(mandados[0].first, "ana", "Te amo", 0, false))
        tela.mainClock.advanceTimeBy(500)
        tela.onNodeWithText("Escreva aqui").assertExists()
        tela.onNodeWithText("Mandar").assertIsNotEnabled()
        tela.onNodeWithText("Sem internet. Tente de novo.").assertDoesNotExist()
    }

    @Test fun `sair no meio nao apaga o que foi escrito, e o id vai junto`() {
        montar {
            if (naTela) RecadoConteudo(
                Fotos.ana, bilhetes, emptyMap(), { id, texto -> mandados += id to texto; throw IOException() }, {},
                rascunho = lembrarRascunho(Fotos.ana),
            )
        }
        esperar()
        tela.onNodeWithContentDescription("Seu recado").performTextInput("Já estou chegando")
        esperar()
        fun sairEVoltar() = listOf(false, true).forEach {
            tela.runOnIdle { naTela = it }
            tela.waitForIdle()
            denovo("recado-voltei")
        }
        fun mandar() {
            tela.onNodeWithText("Mandar").performClick()
            esperar(5_000)
        }
        mandar()
        sairEVoltar()
        tela.onNodeWithText("Já estou chegando").assertExists()
        mandar()
        assertEquals("outro id mandaria em dobro", mandados[0], mandados[1])

        // Tinha ido: a resposta é que se perdeu. O papel volta em branco e continua assim na próxima vez.
        bilhetes = listOf(Recado(mandados[0].first, "ana", "Já estou chegando", 0, false))
        esperar()
        sairEVoltar()
        tela.onNodeWithText("Escreva aqui").assertExists()
    }

    @Test fun `recado que chegou fica no envelope ate abrir, e abrir conta para o servidor`() {
        val marcados = mutableListOf<String>()
        bilhetes = listOf(doBeto("novo"), doBeto("velho", visto = true)) + (1..10).map { doBeto("antigo $it", visto = true) }
        montar {
            val abertos = lembrarAbertos(Fotos.ana, bilhetes) { marcados += it }
            RecadoConteudo(
                Fotos.ana, bilhetes, emptyMap(), { _, _ -> }, {},
                fechados = bilhetes.fechados(Fotos.ana, abertos.ids), aoAbrir = abertos::abrir,
            )
        }
        denovo("recado-envelope")
        tela.onNodeWithText("Texto do novo").assertDoesNotExist()
        tela.onNodeWithText("Texto do velho").assertExists()
        assertEquals(emptyList<String>(), marcados)

        // Com a lista rolada, responder ainda tem que achar o papel lá em cima.
        tela.onNode(hasScrollToIndexAction()).performScrollToIndex(4)
        esperar()
        tela.onNodeWithText("Recado novo").performClick()
        denovo("recado-aberto", 900)
        assertEquals(listOf("novo"), marcados)
        tela.onNodeWithText("Responder").performClick()
        esperar()
        tela.onNodeWithText("Recado novo").assertDoesNotExist()
        tela.onNodeWithText("Texto do novo").assertExists()
        tela.onNodeWithContentDescription("Seu recado").assertIsFocused()
    }

    @Test fun `lido sem internet nao volta como novo, e o servidor fica sabendo depois`() = runBlocking {
        val notas = ApplicationProvider.getApplicationContext<Application>().getSharedPreferences("x", 0)
        var temRede = false
        val marcados = mutableListOf<String>()
        fun abrirApp() = Abertos(notas, "c") { if (!temRede) throw IOException() else marcados += it }
        val lista = listOf(doBeto("a"), doBeto("b"))

        abrirApp().apply { abrir(lista[0]); acertar(lista) }
        val depois = abrirApp()
        assertEquals(listOf("b"), lista.fechados(Fotos.ana, depois.ids).map { it.id })
        // Lista que ainda não carregou não é confirmação.
        depois.acertar(emptyList())
        temRede = true
        depois.acertar(lista)
        assertEquals(listOf("a"), marcados)
        depois.acertar(listOf(doBeto("a", visto = true), lista[1]))
        assertEquals(emptySet<String>(), abrirApp().ids)
    }
}
