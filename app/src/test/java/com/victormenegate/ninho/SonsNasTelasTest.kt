package com.victormenegate.ninho

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.datas.Data
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Necessidade
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.brincar.BanhoConteudo
import com.victormenegate.ninho.filhote.brincar.BolinhaConteudo
import com.victormenegate.ninho.filhote.brincar.CaboConteudo
import com.victormenegate.ninho.filhote.brincar.Camadas
import com.victormenegate.ninho.filhote.brincar.ComerConteudo
import com.victormenegate.ninho.filhote.brincar.PasseioConteudo
import com.victormenegate.ninho.filhote.brincar.Show
import com.victormenegate.ninho.filhote.brincar.ShowConteudo
import com.victormenegate.ninho.filhote.brincar.TruquesConteudo
import com.victormenegate.ninho.filhote.casa.CasaConteudo
import com.victormenegate.ninho.nosso.NossoConteudo
import com.victormenegate.ninho.pedidos.Acoes
import com.victormenegate.ninho.pedidos.Estado
import com.victormenegate.ninho.pedidos.Pedido
import com.victormenegate.ninho.pedidos.PedidosConteudo
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.Caixa
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import java.time.LocalDate
import kotlin.math.sin
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Mexe nas telas e escuta o que tocaria. */
class SonsNasTelasTest : Fotos() {
    private data class Toque(val ms: Long, val som: Som, val tom: Float, val volume: Float, val voltas: Int)

    private val tocou = mutableListOf<Toque>()
    /** Os que repetem sem fim e ninguém parou. */
    private val emLaco = mutableSetOf<Int>()
    private val sons get() = tocou.map { it.som }

    private val agora = 1_800_000_000_000
    private val nada = Premio(2, 0, subiu = false, aprendeu = false)
    private val filhote = Filhote(
        "Golden", 0, 45, listOf(Necessidade.BARRIGA, Necessidade.BANHO, Necessidade.ENERGIA, Necessidade.CARINHO)
            .associateWith { Filhote.Medida(50.0, agora) },
    )

    @Before fun ligar() {
        // O tempo dos sons não volta atrás de um teste para o outro.
        val base = ++vez * 1_000_000L
        Sons.relogio = { base + tela.mainClock.currentTime }
        Sons.caixa = object : Caixa {
            override fun tocar(som: Som, tom: Float, volume: Float, voltas: Int): Int {
                tocou += Toque(tela.mainClock.currentTime, som, tom, volume, voltas)
                if (voltas < 0) emLaco += tocou.size
                return tocou.size
            }
            override fun parar(toque: Int) { emLaco -= toque }
            override fun calar() {}
        }
        Sons.veioParaFrente()
    }

    @After fun desligar() {
        Sons.caixa = null
        Sons.foiParaTras()
        // Nada passa do volume do arquivo, e o que varia fica na voz dele.
        assertTrue(tocou.all { it.volume in 0f..1f && it.tom in .919f..1.081f })
    }

    private fun passar(ms: Long) = tela.mainClock.advanceTimeBy(ms)
    private fun no(descricao: String) = tela.onNodeWithContentDescription(descricao)

    /** O dedo vai e volta em cima dele. */
    private fun esfregar(descricao: String, ms: Long, y: Float) {
        val dele = no(descricao)
        dele.performTouchInput { down(Offset(width * .5f, height * y)) }
        for (i in 1..ms / 32) {
            dele.performTouchInput { moveTo(Offset(width * (.5f + .28f * sin(i * .35f)), height * (y + .12f * sin(i * .11f)))) }
            passar(32)
        }
    }

    @Test fun `botao faz toque, a nao ser que a acao dele ja tenha som`() {
        montar {
            Column {
                BotaoGordo("Mudo", {})
                BotaoGordo("Com som", { Sons.tocar(Som.CERTO) })
            }
        }
        tela.onNodeWithText("Mudo").performClick()
        tela.onNodeWithText("Com som").performClick()
        assertEquals(listOf(Som.TOQUE, Som.CERTO), sons)
    }

    @Test fun `o interruptor vale na hora, e ligar responde com um latido`() {
        val contexto = ApplicationProvider.getApplicationContext<Application>()
        montar {
            Column {
                BotaoGordo("Oi", {})
                BotaoGordo("Sons", { Sons.ligar(contexto, !Sons.ligados) })
            }
        }
        tela.onNodeWithText("Sons").performClick()
        tela.onNodeWithText("Oi").performClick()
        assertEquals(emptyList<Som>(), sons)
        tela.onNodeWithText("Sons").performClick()
        assertEquals(listOf(Som.AU), sons)
    }

    @Test fun `nada toca com o app atras`() {
        montar { BotaoGordo("Oi", {}) }
        Sons.foiParaTras()
        tela.onNodeWithText("Oi").performClick()
        assertEquals(emptyList<Som>(), sons)
        Sons.veioParaFrente()
        tela.onNodeWithText("Oi").performClick()
        assertEquals(listOf(Som.TOQUE), sons)
    }

    @Test fun `carinho quase nao faz som, e o toque faz ele latir`() {
        montar { Casa(nada) }
        passar(500)
        no("Golden").performTouchInput { click() }
        assertEquals(listOf(Som.LATIDO), sons)
        passar(3_000)
        tocou.clear()
        esfregar("Golden", 12_000, .4f)
        assertTrue("$sons", sons.isNotEmpty() && sons.all { it == Som.AU })
        assertTrue(tocou.all { it.volume <= .4f } && tocou.zipWithNext().all { (a, b) -> b.ms - a.ms >= 9_000 })
        no("Golden").performTouchInput { up() }
        passar(1_500)
        assertEquals(Som.ESTRELA, sons.last())
    }

    @Test fun `dormindo ele ronca espacado, e o nivel novo toca a musica`() {
        montar { Casa(Premio(8, 0, subiu = true, aprendeu = false)) }
        passar(500)
        tela.onNodeWithContentDescription("nível", substring = true).performTouchInput { click() }
        passar(800)
        tela.onNodeWithText("Dormir").performTouchInput { click() }
        passar(4_700)
        val roncos = tocou.filter { it.som == Som.RONCO }
        assertEquals(2, roncos.size)
        assertTrue(roncos[1].ms - roncos[0].ms > 2_000)
        passar(3_000)
        assertEquals(1, sons.count { it == Som.NIVEL })
        assertEquals(Som.NIVEL, sons.last())
        assertEquals(2, sons.count { it == Som.RONCO })
    }

    @Composable
    private fun Casa(premio: Premio) = CasaConteudo(ana, filhote, Contrato.de(LocalContext.current), agora, {}, { premio })

    @Test fun `mordidas de tom diferente`() {
        montar { ComerConteudo(filhote, Contrato.de(LocalContext.current), agora, 42, { Premio(3, 0, false, false) }, {}, {}) }
        passar(300)
        no("Ração, à vontade").performTouchInput { click() }
        passar(4_000)
        assertEquals(listOf(Som.MORDIDA, Som.MORDIDA, Som.MORDIDA, Som.ESTRELA), sons)
        assertEquals(3, tocou.take(3).map { it.tom }.toSet().size)
    }

    @Test fun `barriga cheia diz nao`() {
        val cheio = filhote.copy(necessidades = mapOf(Necessidade.BARRIGA to Filhote.Medida(100.0, agora)))
        montar { ComerConteudo(cheio, Contrato.de(LocalContext.current), agora, 42, { nada }, {}, {}) }
        passar(300)
        repeat(4) { no("Ração, à vontade").performTouchInput { click() } }
        assertEquals(listOf(Som.NAO), sons)
    }

    @Test fun `bolhas espacadas, agua so com o dedo na tela`() {
        montar { BanhoConteudo(filhote, Contrato.de(LocalContext.current), agora, 42, { Premio(10, 2, false, false) }, {}) }
        passar(300)
        esfregar("Golden", 2_500, .55f)
        no("Golden").performTouchInput { up() }
        val bolhas = tocou.filter { it.som == Som.BOLHA }
        assertTrue("$sons", bolhas.size > 4)
        assertTrue(bolhas.zipWithNext().all { (a, b) -> b.ms - a.ms >= 110 && a.tom != b.tom })
        repeat(3) {
            if (tela.onAllNodesWithContentDescription("Esponja").fetchSemanticsNodes().isNotEmpty()) no("Esponja").performTouchInput { click() }
            passar(200)
        }
        assertEquals(1, sons.count { it == Som.CERTO })
        assertEquals(emptySet<Int>(), emLaco)

        no("Golden").performTouchInput { down(Offset(width * .4f, height * .3f)); moveBy(Offset(20f, 0f)) }
        passar(100)
        assertEquals(1, emLaco.size)
        passar(1_000)
        no("Golden").performTouchInput { up() }
        passar(100)
        assertEquals(emptySet<Int>(), emLaco)
        tocou.clear()
        repeat(3) {
            if (tela.onAllNodesWithContentDescription("Chuveiro").fetchSemanticsNodes().isNotEmpty()) no("Chuveiro").performTouchInput { click() }
            passar(200)
        }
        passar(4_000)
        assertEquals(emptySet<Int>(), emLaco)
        assertEquals(1, sons.count { it == Som.SACODE })
        assertEquals(1, sons.count { it == Som.PREMIO })
        // Dois ossinhos quase juntos são um tilintar só.
        assertEquals(1, sons.count { it == Som.OSSINHO })
    }

    @Test fun `a bolinha quica cada vez mais baixo, e a quinta traz o premio`() {
        montar { BolinhaConteudo(ana, filhote, Contrato.de(LocalContext.current), agora, {}, { Premio(6, 2, false, false) }, semente = 2) }
        passar(300)
        fun lancar() = no("Lançar a bolinha").performTouchInput {
            val de = Offset(width / 2f, height * .86f)
            down(de)
            for (i in 1..6) moveTo(de + Offset(20f, -height * .26f) * (i / 6f), 20)
            up()
        }
        lancar()
        passar(5_000)
        // Correndo, ele às vezes esbarra no balde.
        val semEsbarrar = sons.filter { it != Som.TOQUE }
        assertEquals(listOf(Som.PULO, Som.QUIQUE), semEsbarrar.take(2))
        assertEquals(listOf(Som.MORDIDA, Som.AU), semEsbarrar.takeLast(2))
        val quiques = tocou.filter { it.som == Som.QUIQUE }
        assertTrue(quiques.isNotEmpty() && quiques.zipWithNext().all { (a, b) -> b.volume < a.volume })
        repeat(3) {
            lancar()
            passar(9_500)
        }
        assertEquals(0, sons.count { it == Som.PREMIO })
        tocou.clear()
        lancar()
        passar(9_500)
        // A primeira partida é sempre recorde, e cada estrela do resultado soa.
        assertEquals(listOf(Som.NIVEL, Som.PREMIO), sons.filter { it == Som.NIVEL || it == Som.PREMIO })
        assertTrue(Som.OSSINHO in sons)
    }

    @Test fun `no cabo ele rosna uma vez por aviso, e so o fim das tres quedas traz o premio`() {
        montar { CaboConteudo(ana, filhote, Contrato.de(LocalContext.current), agora, {}, { Premio(6, 2, false, false) }, semente = 4) }
        passar(300)
        repeat(110) {
            if (tela.onAllNodesWithContentDescription("Puxar a corda").fetchSemanticsNodes().isEmpty()) return@repeat
            no("Puxar a corda").performTouchInput {
                down(Offset(width * .3f, height * .8f))
                for (i in 1..8) moveBy(Offset(width * .07f, 0f), 20)
                up()
            }
            passar(500)
        }
        val rosnados = tocou.filter { it.som == Som.ROSNADO }
        assertTrue("$sons", rosnados.size in 3..14 && rosnados.zipWithNext().all { (a, b) -> b.ms - a.ms > 2_000 })
        val puxoes = tocou.filter { it.som == Som.PUXAO }
        assertTrue(puxoes.size > 20 && puxoes.zipWithNext().all { (a, b) -> b.ms - a.ms >= 130 })
        // Quem puxa com ele rosnando ouve que não.
        assertTrue(Som.NAO in sons)
        assertEquals(1, sons.count { it == Som.PREMIO })
    }

    @Test fun `passeio inteiro`() {
        montar { PasseioConteudo(filhote, Contrato.de(LocalContext.current), 3, LocalContext.current.let { remember { Camadas(it) } }, { Premio(15, 5, false, false) }, {}, {}) }
        passar(300)
        tela.onNodeWithText("Vamos!").performClick()
        repeat(43) {
            passar(1_000)
            if (it % 3 == 2) no("Pular").performTouchInput { down(center); up() }
        }
        assertEquals(Som.TOQUE, sons.first())
        assertTrue(sons.count { it == Som.PULO } in 8..14)
        assertEquals(1, sons.count { it == Som.CERTO })
        assertEquals(1, sons.count { it == Som.PREMIO })
        // Em quarenta segundos, bem menos de dois sons por segundo.
        assertTrue("${sons.size}", sons.size < 70)
    }

    @Test fun `cada estrela do truque sobe um tom, e aprender e premio`() {
        var dele by mutableStateOf(filhote.copy(truques = mapOf("sentar" to 3)))
        montar {
            TruquesConteudo(ana, dele, Contrato.de(LocalContext.current), agora, { id ->
                dele = dele.copy(truques = mapOf(id to dele.truques.getValue(id) + 1))
                Premio(4, 0, subiu = false, aprendeu = dele.truques[id] == 5)
            }, {})
        }
        passar(800)
        fun TouchInjectionScope.descer() {
            down(center.copy(y = height * .38f))
            repeat(8) { moveBy(Offset(0f, height * .03f)) }
            up()
        }
        repeat(2) {
            no("Fazer um gesto em Golden").performTouchInput { descer() }
            passar(6_000)
        }
        val estrelas = tocou.filter { it.som == Som.ESTRELA && it.volume > .5f }
        assertEquals(2, estrelas.size)
        assertTrue(estrelas[1].tom > estrelas[0].tom)
        assertEquals(1, sons.count { it == Som.MORDIDA })
        assertEquals(1, sons.count { it == Som.PREMIO })
    }

    @Test fun `no show cada acerto soa, o latido e o dele, e o erro soa uma vez`() {
        val sabe = filhote.copy(truques = mapOf("sentar" to 5, "latir" to 5))
        val pedido = Show(1, listOf("sentar", "latir"), rodada = 1, pedido = listOf("latir", "sentar"), resta = 30f)
        montar { ShowConteudo(ana, sabe, Contrato.de(LocalContext.current), agora, {}, { nada }, inicio = pedido) }
        passar(600)
        fun fazer(truque: String) {
            val acoes = no("Fazer um gesto em Golden").fetchSemanticsNode().config[SemanticsActions.CustomActions]
            tela.runOnUiThread { acoes.first { it.label == truque }.action() }
            passar(400)
        }
        fazer("Fala")
        assertEquals(listOf(Som.LATIDO), sons)
        fazer("Fala")
        assertEquals("trocado não late", listOf(Som.LATIDO, Som.NAO), sons)
        fazer("Senta")
        assertEquals("a inteira soma a estrela", listOf(Som.CERTO, Som.ESTRELA), sons.drop(2))
        passar(800)
        assertEquals("e o próximo pedido chega", Som.PULO, sons.last())
    }

    @Test fun `confirmar e premio, e o que o outro fez chega calado`() {
        var pedidos by mutableStateOf(listOf(Pedido("2", "ana", "beto", "Lavar a louça", 5, Estado.FEITO)))
        montar { PedidosConteudo(ana, pedidos, emptyList(), emptyList(), Acoes(), vistoAte = 100) }
        passar(500)
        pedidos = pedidos + Pedido("5", "beto", "ana", "Fazer um café", 5, Estado.CONFIRMADO, confirmadoEm = 200)
        Snapshot.sendApplyNotifications()
        passar(4_000)
        tela.onNodeWithText("+5 ossinhos!").assertExists()
        assertEquals(emptyList<Som>(), sons)
        tela.onNodeWithText("Confirmar").performClick()
        passar(3_000)
        // Sem servidor a resposta é no ato, e o prêmio toma o lugar do toque do botão.
        assertEquals(Som.PREMIO, sons.first())
        val tilintar = tocou.drop(1)
        assertTrue(tilintar.all { it.som == Som.OSSINHO } && tilintar.size in 2..3 && tilintar.zipWithNext().all { (a, b) -> b.tom > a.tom })
    }

    private val hoje = LocalDate.parse("2026-12-23")
    private val namoro = listOf(Data("a", "Nosso namoro", hoje.minusYears(3), true, "coracao", "ana"))

    @Test fun `a data de hoje festeja quem chegou com o dedo`() {
        Sons.dedoNaTela()
        montar { NossoConteudo(ana, hoje, emptyList(), namoro, emptyList()) }
        passar(2_000)
        assertEquals(listOf(Som.PREMIO), sons)
    }

    @Test fun `aberta pelo aviso, a data de hoje espera calada`() {
        montar { NossoConteudo(ana, hoje, emptyList(), namoro, emptyList()) }
        passar(2_000)
        assertEquals(emptyList<Som>(), sons)
    }

    private companion object {
        var vez = 0
    }
}
