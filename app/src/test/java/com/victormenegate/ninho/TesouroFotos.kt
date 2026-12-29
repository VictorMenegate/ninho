package com.victormenegate.ninho

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import com.victormenegate.ninho.filhote.BauAberto
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.Tesouro
import com.victormenegate.ninho.filhote.brincar.TesouroConteudo
import com.victormenegate.ninho.filhote.brincar.enterrar
import com.victormenegate.ninho.filhote.brincar.espalhar
import com.victormenegate.ninho.nuvem.FalhaDeRegra
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Paleta
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.delay
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config

class TesouroFotos : Fotos() {
    private val hoje = LocalDate.of(2026, 12, 23)
    private val agora = hoje.atTime(15, 0).atZone(ZoneId.of("America/Sao_Paulo")).toInstant().toEpochMilli()
    private var filhote by mutableStateOf(Filhote("Golden", 0, 105, emptyMap(), tem = setOf("sala", "quintal")))
    private var pedidos = 0
    private var vestiu: String? = null

    @Composable
    private fun Cacar(s: Sessao.Juntos = ana, ensinar: Boolean = false, abrir: suspend () -> BauAberto) = TesouroConteudo(
        s, filhote, Contrato.de(LocalContext.current), agora, {}, { pedidos++; abrir() }, { vestiu = it.id }, {}, ensinar = ensinar,
    )

    private fun bau(ossinhos: Int, item: String?) = BauAberto(Premio(10, ossinhos, subiu = false, aprendeu = false), item)
    private fun passar(ms: Long) = tela.mainClock.advanceTimeBy(ms)

    /** Passa o tempo até aparecer algo com este [nome]: no caminho ele ainda pode parar num montinho. */
    private fun ate(nome: String) {
        repeat(150) {
            if (tela.onAllNodesWithContentDescription(nome).fetchSemanticsNodes().isNotEmpty()) return
            passar(100)
        }
        error("não chegou a: $nome")
    }

    private val semente = ana.casalId.hashCode() * 31 + hoje.hashCode()

    /** [quanto] é a parte do caminho até o tesouro de hoje. */
    private fun farejar(quanto: Float) = farejar(Offset(.5f, .8f) + (enterrar(semente) - Offset(.5f, .8f)) * quanto)

    private fun farejar(onde: Offset) = tela.onNodeWithContentDescription("Guiar o faro").performTouchInput {
        down(center)
        moveTo(Offset(width * onde.x, height * (.56f + .33f * onde.y)))
        up()
    }

    private fun bater() {
        tela.onNodeWithContentDescription("Cavar").performTouchInput { down(Offset(width * .55f, height * .7f)); up() }
        passar(60)
    }

    /** Uma esfregada de dois palmos e pouco. Devolve se ainda há o que cavar. */
    private fun cavar(solta: Boolean = true): Boolean {
        val terra = tela.onAllNodesWithContentDescription("Cavar")
        if (terra.fetchSemanticsNodes().isEmpty()) return false
        terra.onFirst().performTouchInput {
            down(Offset(width * .3f, height * .72f))
            for (i in 1..6) moveTo(Offset(width * (if (i % 2 == 1) .7f else .3f), height * .74f), 40)
            if (solta) up()
        }
        passar(60)
        return true
    }

    private fun soltar() = tela.onNodeWithContentDescription("Cavar").performTouchInput { up() }

    private fun ateOBau() {
        farejar(1f)
        ate("Cavar")
        passar(700)
        while (cavar()) { }
        passar(900)
    }

    private fun abrir() = tela.onNodeWithContentDescription("Baú").performTouchInput { down(center); up() }

    @Test fun inteiro() {
        foto("tesouro-dica", depoisMs = 900) { Cacar(ensinar = true) { bau(8, null) } }
        farejar(.45f)
        denovo("tesouro-farejando", 260)
        passar(1_500)
        farejar(.9f)
        denovo("tesouro-quente", 250)
        denovo("tesouro-achei", 1_300)
        denovo("tesouro-cavar", 1_500)
        cavar(solta = false)
        denovo("tesouro-cavando", 80)
        soltar()
        cavar()
        denovo("tesouro-pedra", 1_500)
        repeat(2) { bater() }
        denovo("tesouro-pedra-racha", 40)
        bater()
        denovo("tesouro-pedra-quebra", 80)
        cavar(solta = false)
        denovo("tesouro-quase", 80)
        soltar()
        while (cavar()) { }
        denovo("tesouro-bau", 1_400)
        abrir()
        denovo("tesouro-abrindo", 500)
        // O banco conta antes de a resposta chegar: quem achou continua vendo o seu.
        filhote = filhote.copy(tesouro = Tesouro(hoje.toString(), "ana", 8, null))
        denovo("tesouro-abriu", 700)
        denovo("tesouro-ossinhos", 1_600)
        tela.onNodeWithText("+8 ossinhos").assertExists()
        assertEquals(1, pedidos)
    }

    @Test fun montinhos() {
        val montinhos = espalhar(semente)
        foto("tesouro-montinhos", Paleta.ROXO, depoisMs = 300) { Cacar(beto) { bau(5, null) } }
        farejar(montinhos[0].onde)
        ate("Achou ${montinhos[0].coisa.nome}")
        denovo("tesouro-montinho-cava", 450)
        denovo("tesouro-montinho-salta", 520)
        denovo("tesouro-montinho-olha", 700)
        denovo("tesouro-cheiro", 1_100)
        farejar(montinhos[1].onde)
        ate("Achou ${montinhos[1].coisa.nome}")
        denovo("tesouro-montinho-dois", 1_700)
        denovo("tesouro-cheiro-certo", 1_100)
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun roupa() {
        foto("tesouro-baixa", Paleta.ROXO) { Cacar(beto) { bau(0, "bandana-azul") } }
        ateOBau()
        denovo("tesouro-baixa-bau", 100)
        abrir()
        denovo("tesouro-roupa", 2_600)
        tela.onNodeWithText("Vestir").performTouchInput { down(center); up() }
        passar(300)
        assertEquals("bandana-azul", vestiu)
    }

    @Test fun comida() {
        foto("tesouro-roxo", Paleta.ROXO) { Cacar(beto) { delay(1_500); bau(0, "racao") } }
        ateOBau()
        abrir()
        denovo("tesouro-comida", 3_600)
    }

    @Test fun `sem resposta o bau continua ali`() {
        foto("tesouro-sem-rede") { Cacar { if (pedidos == 1) error("sem rede") else bau(5, null) } }
        ateOBau()
        abrir()
        denovo("tesouro-sem-rede", 1_200)
        abrir()
        passar(2_000)
        tela.onNodeWithText("+5 ossinhos").assertExists()
        assertEquals(2, pedidos)
    }

    @Test fun `os dois ao mesmo tempo, um chega depois`() {
        foto("tesouro-corrida") {
            Cacar {
                filhote = filhote.copy(tesouro = Tesouro(hoje.toString(), "beto", 7, null))
                throw FalhaDeRegra("ja-achou")
            }
        }
        ateOBau()
        abrir()
        denovo("tesouro-corrida", 1_600)
        tela.onNodeWithText("Beto já achou o de hoje").assertExists()
    }

    @Test fun jaAchou() {
        filhote = filhote.copy(tesouro = Tesouro(hoje.toString(), "beto", 0, "racao"))
        foto("tesouro-ja-achou") { Cacar { error("não pede") } }
        filhote = filhote.copy(tesouro = Tesouro(hoje.toString(), "ana", 12, null))
        denovo("tesouro-ja-achei")
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun jaAchouComprido() {
        filhote = filhote.copy(tesouro = Tesouro(hoje.toString(), "ana", 0, "festa"))
        foto("tesouro-ja-achou-baixa", Paleta.ROXO) { Cacar(beto.copy(outroNome = "Maria Antonieta de Souza")) { error("não pede") } }
    }
}
