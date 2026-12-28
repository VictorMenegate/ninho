package com.victormenegate.ninho

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.desenho.DesenharConteudo
import com.victormenegate.ninho.desenho.rascunhoDe
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.foto.FotoConteudo
import com.victormenegate.ninho.foto.revelar
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.recados.Recado
import com.victormenegate.ninho.recados.RecadoConteudo
import com.victormenegate.ninho.recados.lembrarRascunho
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.Trocas
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config

/** A aba Mandar: desenho, recado e foto trocando de lugar, com as rotas de sempre. */
class MandarTest : Fotos() {
    private val contexto = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val filhote = Filhote(nome = "Golden", nasceu = 0, xp = 105, necessidades = emptyMap())
    private val lidos = listOf(
        Recado("a", "beto", "Deixei chocolate na gaveta", 1_766_500_000_000, true),
        Recado("b", "ana", "Te amo", 1_766_400_000_000, true),
    )
    private lateinit var nav: Navegador

    @Composable
    private fun App(s: Sessao.Juntos, inicio: List<Rota>) {
        nav = remember { Navegador(inicio) }
        Trocas(nav) { rota ->
            when (rota) {
                Rota.DESENHAR -> DesenharConteudo(rascunhoDe(s.uid).first, s, null, emptyMap(), false, nav::voltar, {}, {}, nav::trocar)
                Rota.RECADO -> RecadoConteudo(
                    s, lidos, emptyMap(), { _, _ -> }, nav::voltar, rascunho = lembrarRascunho(s), trocar = nav::trocar,
                )
                Rota.FOTO -> FotoConteudo(
                    s, filhote, LocalDate.of(2026, 12, 23), nav::voltar, { revelar(contexto, it) }, { _, _ -> }, {}, {}, trocar = nav::trocar,
                )
                else -> Text(rota.name)
            }
        }
    }

    private fun opcao(nome: String) = tela.onNode(hasText(nome) and hasClickAction())
    private fun passar(ms: Long = 400) {
        tela.waitForIdle()
        tela.mainClock.advanceTimeBy(ms)
        tela.waitForIdle()
    }
    private fun trocarPara(nome: String) {
        opcao(nome).performClick()
        passar()
        opcao(nome).assertIsSelected()
    }

    @Test fun `trocar de opcao nao perde o que estava no meio`() {
        foto("mandar-desenho") { App(ana, listOf(Rota.CASA, Rota.DESENHAR)) }
        tela.onNodeWithContentDescription("Folha de desenho").performTouchInput {
            down(center - Offset(200f, 0f)); repeat(10) { moveBy(Offset(40f, 12f)) }; up()
        }
        passar()
        trocarPara("Recado")
        tela.onNode(hasSetTextAction()).performTextInput("Saudade de")
        denovo("mandar-recado")
        trocarPara("Foto")
        tela.onNodeWithContentDescription("Dá a pata").performClick()
        denovo("mandar-foto")

        trocarPara("Desenho")
        tela.onNodeWithText("Desenhe aqui").assertDoesNotExist()
        denovo("mandar-desenho-de-volta")
        trocarPara("Recado")
        tela.onNode(hasSetTextAction() and hasText("Saudade de")).assertExists()
        trocarPara("Foto")
        tela.onNodeWithContentDescription("Dá a pata").assertIsSelected()

        assertEquals("uma toma o lugar da outra", listOf(Rota.CASA, Rota.FOTO), nav.pilha)
        tela.onNodeWithContentDescription("Voltar").performClick()
        passar()
        assertEquals(Rota.CASA, nav.atual)
    }

    /** Avisos, widgets e atalhos de quem já tem o app pedem a tela por estes nomes. */
    @Test fun `as rotas de antes abrem na opcao certa`() {
        foto("mandar-rotas") { App(ana, listOf(Rota.CASA)) }
        for ((id, nome) in listOf("desenhar" to "Desenho", "recado" to "Recado", "foto" to "Foto")) {
            tela.runOnIdle { nav.abrir(Rota.de(id)!!) }
            passar()
            opcao(nome).assertIsSelected()
        }
        for (id in listOf("desenhos", "desenho")) {
            tela.runOnIdle { nav.abrir(Rota.de(id)!!) }
            passar()
            tela.onNodeWithText(id.uppercase()).assertExists()
        }
    }

    @Test fun `quem veio de outra tela volta para ela`() {
        foto("mandar-rotas") { App(ana, listOf(Rota.CASA, Rota.HUMOR, Rota.RECADO)) }
        trocarPara("Foto")
        tela.onNodeWithContentDescription("Voltar").performClick()
        passar()
        assertEquals(listOf(Rota.CASA, Rota.HUMOR), nav.pilha)
    }

    @Test fun `o alto nao sai do lugar ao trocar`() {
        foto("mandar-rotas") { App(ana, listOf(Rota.CASA, Rota.DESENHAR)) }
        val lugares = listOf("Desenho", "Recado", "Foto").map {
            trocarPara(it)
            opcao("Foto").getUnclippedBoundsInRoot()
        }
        assertEquals(1, lugares.distinct().size)
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun baixa() {
        foto("mandar-desenho-baixa", Paleta.ROXO) {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) { App(beto, listOf(Rota.CASA, Rota.DESENHAR)) }
        }
        trocarPara("Recado")
        denovo("mandar-recado-baixa")
        trocarPara("Foto")
        denovo("mandar-foto-baixa")
    }

    /** O celular mais comum: a folha encolhe um pouco e as cores continuam todas à vista. */
    @Config(qualifiers = "w360dp-h744dp-xhdpi")
    @Test fun comum() = foto("mandar-desenho-comum") { App(ana, listOf(Rota.CASA, Rota.DESENHAR)) }
}
