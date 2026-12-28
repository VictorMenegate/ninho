package com.victormenegate.ninho

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.semantics.SemanticsActions
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.brincar.BolhasConteudo
import com.victormenegate.ninho.filhote.brincar.CopinhosConteudo
import com.victormenegate.ninho.filhote.brincar.DancaConteudo
import com.victormenegate.ninho.filhote.brincar.NOTAS
import com.victormenegate.ninho.filhote.brincar.PetiscosConteudo
import com.victormenegate.ninho.filhote.brincar.Recorde
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Paleta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

/** As quatro brincadeiras novas jogadas do começo ao fim. */
class JogosFotos : Fotos() {
    private val agora = 1_800_000_000_000
    private var cuidados = 0
    private var aprendeu = 0
    private val premio = Premio(6, 2, subiu = false, aprendeu = false)
    private val filhote = Filhote("Golden", 0, 105, emptyMap(), tem = setOf("sala", "quintal"))
    private val vestido = filhote.copy(vestindo = mapOf(Lugar.CABECA to "festa", Lugar.PESCOCO to "bandana-roxa"))
    private val cuidar: suspend () -> Premio = { cuidados++; premio }

    private fun passar(ms: Long) = tela.mainClock.advanceTimeBy(ms)

    // ---- petiscos ----

    @Composable
    private fun Petiscos(s: Sessao.Juntos = ana, f: Filhote = filhote, recorde: Recorde = Recorde(0) {}, ensinar: Boolean = false) =
        PetiscosConteudo(s, f, Contrato.de(LocalContext.current), agora, {}, cuidar, semente = 7, recorde = recorde, ensinar = ensinar, aoAprender = { aprendeu++ })

    private fun levar(x: Float) = tela.onNodeWithContentDescription("Levar ele até o petisco").performTouchInput { click(Offset(width * x, height * .85f)) }

    @Test fun petiscos() {
        foto("petiscos-dica", depoisMs = 1_000) { Petiscos(ensinar = true) }
        levar(.2f)
        assertEquals(1, aprendeu)
        denovo("petiscos-correndo", 150)
        passar(1_200)
        val proximo = tela.onNodeWithContentDescription("Levar ele até o petisco")
        // O leitor de tela joga por este botão: vai sempre ao próximo.
        repeat(46) { i ->
            proximo.performSemanticsAction(SemanticsActions.OnClick)
            if (i == 3) denovo("petiscos-meio", 200)
            if (i == 22) denovo("petiscos-meio-2", 200)
            passar(400)
        }
        repeat(60) { if (cuidados == 0) { proximo.performSemanticsAction(SemanticsActions.OnClick); passar(300) } }
        assertEquals(1, cuidados)
        denovo("petiscos-fim", 1_500)
        tela.onNodeWithText("De novo").performClick()
        denovo("petiscos-de-novo", 700)
        tela.onNodeWithText("Pegue tudo!").assertExists()
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun petiscosBaixa() {
        foto("petiscos-baixa", Paleta.ROXO) { Petiscos(beto, vestido, Recorde(99) {}) }
        repeat(30) { i -> levar(if (i % 2 == 0) .2f else .8f); passar(500) }
        denovo("petiscos-baixa-meio", 30)
        repeat(60) { if (cuidados == 0) { levar(.5f); passar(500) } }
        denovo("petiscos-baixa-fim", 1_500)
        tela.onNodeWithText("Recorde: 99").assertExists()
    }

    // ---- copinhos ----

    @Composable
    private fun Copinhos(s: Sessao.Juntos = ana, f: Filhote = filhote, ensinar: Boolean = false) =
        CopinhosConteudo(s, f, Contrato.de(LocalContext.current), agora, {}, cuidar, semente = 3, ensinar = ensinar, aoAprender = { aprendeu++ })

    @Test fun copinhos() {
        foto("copinhos-mostra", depoisMs = 900) { Copinhos(ensinar = true) }
        denovo("copinhos-mistura", 1_150)
        passar(2_200)
        denovo("copinhos-cade", 300)
        tela.onNodeWithText("Cadê?").assertExists()
        val nomes = listOf("Copo da esquerda", "Copo do meio", "Copo da direita")
        tela.onNodeWithContentDescription(nomes[0]).performTouchInput { click() }
        assertEquals(1, aprendeu)
        denovo("copinhos-abriu", 620)
        denovo("copinhos-abriu-2", 900)
        repeat(4) { rodada ->
            var espera = 0
            while (tela.onAllNodesComTexto("Cadê?") == 0 && espera++ < 200) passar(100)
            tela.onNodeWithContentDescription(nomes[(rodada + 1) % 3]).performTouchInput { click() }
            passar(300)
            denovo("copinhos-rodada-${rodada + 2}", 900)
        }
        var espera = 0
        while (cuidados == 0 && espera++ < 100) passar(100)
        assertEquals(1, cuidados)
        denovo("copinhos-fim", 1_600)
        tela.onNodeWithText("De novo").performClick()
        passar(500)
        tela.onNodeWithText("De novo").assertDoesNotExist()
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesComTexto(texto: String) =
        onAllNodes(androidx.compose.ui.test.hasText(texto)).fetchSemanticsNodes().size

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun copinhosBaixa() = foto("copinhos-baixa", Paleta.ROXO, 1_000) { Copinhos(beto, vestido) }

    // ---- bolhas ----

    @Composable
    private fun Bolhas(s: Sessao.Juntos = ana, f: Filhote = filhote, recorde: Recorde = Recorde(0) {}, ensinar: Boolean = false) =
        BolhasConteudo(s, f, Contrato.de(LocalContext.current), agora, {}, cuidar, semente = 5, recorde = recorde, ensinar = ensinar, aoAprender = { aprendeu++ })

    @Test fun bolhas() {
        foto("bolhas-dica", depoisMs = 1_200) { Bolhas(ensinar = true) }
        val campo = tela.onNodeWithContentDescription("Estourar bolhas")
        campo.performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(1, aprendeu)
        denovo("bolhas-pulando", 90)
        denovo("bolhas-estourou", 160)
        denovo("bolhas-caindo", 450)
        repeat(90) { i ->
            if (cuidados > 0) return@repeat
            if (i < 88) campo.performSemanticsAction(SemanticsActions.OnClick)
            passar(380)
            if (i == 20) denovo("bolhas-meio", 60)
        }
        var espera = 0
        while (cuidados == 0 && espera++ < 60) passar(100)
        assertEquals(1, cuidados)
        denovo("bolhas-fim", 1_500)
        tela.onNodeWithText("De novo").performClick()
        passar(600)
        tela.onNodeWithText("Estoure!").assertExists()
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun bolhasBaixa() = foto("bolhas-baixa", Paleta.ROXO, 2_500) { Bolhas(beto, vestido) }

    // ---- dança ----

    @Composable
    private fun Danca(s: Sessao.Juntos = ana, f: Filhote = filhote, recorde: Recorde = Recorde(0) {}, ensinar: Boolean = false) =
        DancaConteudo(s, f, Contrato.de(LocalContext.current), agora, {}, cuidar, recorde = recorde, onde = { null }, ensinar = ensinar, aoAprender = { aprendeu++ })

    /** Toca cada nota na hora certa: a música começa meio segundo depois do botão. */
    @Test fun danca() {
        foto("danca-comeco") { Danca(ensinar = true) }
        tela.onNodeWithText("Dançar").performClick()
        val inicio = tela.mainClock.currentTime + 500
        fun ateONota(segundos: Float) { passar((inicio + (segundos * 1000).toLong() - tela.mainClock.currentTime).coerceAtLeast(0)) }
        ateONota(2.2f)
        denovo("danca-conta", 16)
        ateONota(3.6f)
        denovo("danca-ja", 16)
        for (n in NOTAS) {
            ateONota(n.em + .02f)
            // Deixa duas passarem, para ver a conta recomeçar.
            if (n.numero !in 30..31) tela.onNodeWithContentDescription(n.lado.nome).performTouchInput { click() }
            when (n.numero) {
                0 -> denovo("danca-esquerda", 180)
                1 -> denovo("danca-direita", 180)
                7 -> denovo("danca-pulo", 180)
                9 -> denovo("danca-gingado", 420)
                44 -> denovo("danca-cheia", 60)
            }
        }
        assertTrue(aprendeu > 0)
        var espera = 0
        while (cuidados == 0 && espera++ < 60) passar(100)
        assertEquals(1, cuidados)
        denovo("danca-fim", 1_500)
        tela.onNodeWithText("De novo").performClick()
        passar(400)
        tela.onNodeWithContentDescription("Esquerda").assertExists()
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun dancaBaixa() {
        foto("danca-baixa-comeco", Paleta.ROXO) { Danca(beto, vestido, Recorde(120) {}) }
        tela.onNodeWithText("Dançar").performClick()
        denovo("danca-baixa", 6_400)
        passar(34_000)
        denovo("danca-baixa-fim", 1_200)
        assertEquals(1, cuidados)
        tela.onNodeWithText("Recorde: 120").assertExists()
    }
}
