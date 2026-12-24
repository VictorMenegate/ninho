package com.victormenegate.ninho

import android.app.Application
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Ultimos
import com.victormenegate.ninho.tela.aoVivo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.emptyFlow
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AoVivoTest {
    @get:Rule val tela = createComposeRule()

    private var aberta by mutableStateOf(true)
    private var sessao by mutableStateOf(Fotos.ana)
    private var banco: Flow<String> = flowOf("Pipoca")

    @After fun limpar() = Ultimos.esquecer()

    private fun abrir() = tela.setContent {
        if (aberta) {
            val nome by aoVivo(sessao, "nome", "vazio") { banco }
            Text(nome)
        }
    }

    private fun sairEVoltar(comOBanco: Flow<String>) {
        aberta = false
        tela.waitForIdle()
        banco = comOBanco
        aberta = true
    }

    @Test fun `quem volta ve o que ja tinha visto antes de o banco responder`() {
        abrir()
        tela.onNodeWithText("Pipoca").assertIsDisplayed()
        sairEVoltar(emptyFlow())
        tela.onNodeWithText("Pipoca").assertIsDisplayed()
    }

    @Test fun `o que chega depois toma o lugar do guardado`() {
        abrir()
        sairEVoltar(flowOf("Paçoca"))
        tela.onNodeWithText("Paçoca").assertIsDisplayed()
    }

    @Test fun `o de uma pessoa nao aparece para a outra`() {
        abrir()
        tela.waitForIdle()
        banco = emptyFlow()
        sessao = outra()
        tela.onNodeWithText("vazio").assertIsDisplayed()
    }

    @Test fun `quem sai da conta nao deixa nada`() {
        abrir()
        tela.waitForIdle()
        Ultimos.esquecer()
        sairEVoltar(emptyFlow())
        tela.onNodeWithText("vazio").assertIsDisplayed()
    }

    private fun outra(): Sessao.Juntos = Fotos.ana.copy(uid = "outra")
}
