package com.victormenegate.ninho

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.victormenegate.ninho.recados.Recado
import com.victormenegate.ninho.recados.RecadoConteudo
import com.victormenegate.ninho.recados.comSugestao
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecadoTest : Fotos() {
    private var bilhetes by mutableStateOf(emptyList<Recado>())
    private val mandados = mutableListOf<Pair<String, String>>()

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
            tela.mainClock.advanceTimeBy(4_000)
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
}
