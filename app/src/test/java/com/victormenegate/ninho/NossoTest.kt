package com.victormenegate.ninho

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.victormenegate.ninho.afazeres.Afazer
import com.victormenegate.ninho.datas.Data
import com.victormenegate.ninho.humor.lembrarHoje
import com.victormenegate.ninho.nosso.NossoConteudo
import com.victormenegate.ninho.tela.TemaNinho
import java.time.LocalDate
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

class NossoTest : Fotos() {
    private val hoje = LocalDate.parse("2026-12-23")
    private fun passar(ms: Long = 900) = tela.mainClock.advanceTimeBy(ms)

    @Test fun `namoro novo nao salva sem escolher o dia`() {
        val salvas = mutableListOf<Data>()
        foto("nosso-base") { NossoConteudo(Fotos.ana, hoje, emptyList(), emptyList(), emptyList(), aoSalvarData = { salvas += it }) }
        tela.onNodeWithText("Nosso namoro").performClick()
        passar()
        // O calendário já abriu por cima; fechar sem escolher não inventa um dia.
        tela.onNodeWithText("Pronto").performClick()
        passar()
        tela.onNodeWithText("Escolher o dia").assertExists()
        tela.onNodeWithText("Salvar").assertIsNotEnabled().performClick()
        passar()
        assertEquals(emptyList<Data>(), salvas)
    }

    @Test fun `plano de um toque`() {
        val planos = mutableListOf<Afazer>()
        foto("nosso-base") { NossoConteudo(Fotos.ana, hoje, emptyList(), emptyList(), emptyList(), aoSalvarAfazer = { planos += it }) }
        tela.onNodeWithText("Cozinhar").performClick()
        assertEquals(listOf("Cozinhar"), planos.map { it.texto })
    }

    @Test fun `girar a tela nao fecha o plano novo nem apaga o texto`() {
        tela.mainClock.autoAdvance = false
        val giro = StateRestorationTester(tela)
        giro.setContent { TemaNinho { NossoConteudo(Fotos.ana, hoje, emptyList(), emptyList(), emptyList()) } }
        passar()
        tela.onNodeWithContentDescription("Novo plano").performClick()
        passar()
        tela.onNode(hasSetTextAction()).performTextInput("Ver as luzes")
        passar()
        giro.emulateSavedInstanceStateRestore()
        passar()
        tela.onNode(hasSetTextAction() and hasText("Ver as luzes")).assertExists()
    }

    @Test fun `o dia vira a meia noite com a tela aberta`() {
        val comeco = ZonedDateTime.parse("2026-12-23T23:59:50-03:00")
        var visto: LocalDate? = null
        tela.mainClock.autoAdvance = false
        val zero = tela.mainClock.currentTime
        tela.setContent { visto = lembrarHoje(Fotos.ana) { comeco.plusNanos((tela.mainClock.currentTime - zero) * 1_000_000) } }
        passar(9_000)
        assertEquals(hoje, visto)
        passar(2_000)
        assertEquals(hoje.plusDays(1), visto)
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w411dp-h1400dp-xhdpi", application = Application::class)
class DesfazerTest {
    @get:Rule val tela = createAndroidComposeRule<ComponentActivity>()

    private fun apagarAData(aoApagar: (String) -> Unit) {
        val data = Data("a", "Nosso namoro", LocalDate.parse("2023-05-14"), true, "coracao", "ana")
        tela.mainClock.autoAdvance = false
        tela.setContent {
            TemaNinho { NossoConteudo(Fotos.ana, LocalDate.parse("2026-12-23"), emptyList(), listOf(data), emptyList(), aoApagarData = aoApagar) }
        }
        tela.mainClock.advanceTimeBy(500)
        tela.onNodeWithText("Nosso namoro").performClick()
        tela.mainClock.advanceTimeBy(900)
        tela.onNodeWithText("Apagar").performClick()
        tela.mainClock.advanceTimeBy(500)
        tela.onNodeWithText("Desfazer").assertExists()
    }

    @Test fun `girar a tela nao gasta o desfazer`() {
        val apagadas = mutableListOf<String>()
        apagarAData { apagadas += it }
        tela.activityRule.scenario.recreate()
        assertEquals(emptyList<String>(), apagadas)
    }

    @Test fun `depois do prazo apaga`() {
        val apagadas = mutableListOf<String>()
        apagarAData { apagadas += it }
        tela.mainClock.advanceTimeBy(5_500)
        assertEquals(listOf("a"), apagadas)
    }
}
