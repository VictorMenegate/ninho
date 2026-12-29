package com.victormenegate.ninho

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.victormenegate.ninho.pedidos.Acoes
import com.victormenegate.ninho.pedidos.Estado
import com.victormenegate.ninho.pedidos.Guardado
import com.victormenegate.ninho.pedidos.Pedido
import com.victormenegate.ninho.pedidos.PedidosConteudo
import com.victormenegate.ninho.pedidos.Repete
import com.victormenegate.ninho.pedidos.Tamanho
import com.victormenegate.ninho.pedidos.Uso
import com.victormenegate.ninho.pedidos.emLinhas
import com.victormenegate.ninho.pedidos.ganhosDesde
import com.victormenegate.ninho.pedidos.juntar
import com.victormenegate.ninho.pedidos.paraVoce
import com.victormenegate.ninho.pedidos.soOssinhos
import com.victormenegate.ninho.tela.TemaNinho
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Test
import org.json.JSONObject

private val HOJE = LocalDate.of(2026, 12, 23)

class PedidosTest : Fotos() {
    private val naFolha = hasAnyAncestor(isDialog())
    private fun passar(ms: Long = 900) = tela.mainClock.advanceTimeBy(ms)
    /** O toque numa pastilha só chega à tela depois de um quadro. */
    private fun tocar(no: SemanticsNodeInteraction) {
        no.performClick()
        tela.mainClock.advanceTimeByFrame()
        tela.waitForIdle()
        passar()
    }
    private fun abrirOPedido(texto: String) {
        tela.onNodeWithText("Pedir").performClick()
        passar()
        tela.onNode(hasSetTextAction()).performTextInput(texto)
        passar()
    }

    @Test fun `sem internet o pedido escrito continua na folha e o id nao muda`() {
        val ids = mutableListOf<String>()
        var temRede = false
        val acoes = Acoes(pedir = { id, _, _, _ -> ids += id; if (!temRede) throw IOException() })
        foto("pedidos-base") { PedidosConteudo(Fotos.ana, emptyList(), emptyList(), emptyList(), acoes) }
        abrirOPedido("Trazer flores")
        tela.onNode(naFolha and hasText("Pedir")).performClick()
        passar()
        tela.onNode(naFolha and hasText("Trazer flores")).assertExists()
        tela.onNode(naFolha and hasText("Sem internet. Tente de novo.")).assertExists()
        tela.onNode(isDialog()).captureRoboImage("build/fotos/pedidos-sem-internet.png")

        temRede = true
        tela.onNode(naFolha and hasText("Pedir")).performClick()
        passar()
        tela.onNode(naFolha).assertDoesNotExist()
        assertEquals(2, ids.size)
        assertEquals("tentar de novo com outro id pediria em dobro", ids[0], ids[1])
    }

    @Test fun `com outra chamada em andamento a folha nao fecha nem perde o pedido`() {
        val resposta = CompletableDeferred<Unit>()
        val acoes = Acoes(fazer = { resposta.await() })
        foto("pedidos-base") {
            PedidosConteudo(Fotos.ana, listOf(Pedido("1", "beto", "ana", "Buscar o bolo", 10)), emptyList(), emptyList(), acoes)
        }
        tela.onNodeWithText("Fiz!").performClick()
        denovo("pedidos-um-instante")
        abrirOPedido("Trazer flores")
        tela.onNode(naFolha and hasText("Um instante…")).assertIsNotEnabled()
        resposta.complete(Unit)
        passar()
        tela.onNode(naFolha and hasText("Trazer flores")).assertExists()
        tela.onNode(naFolha and hasText("Pedir")).assertExists()
    }

    @Test fun `girar a tela nao fecha a folha nem apaga o texto`() {
        tela.mainClock.autoAdvance = false
        val giro = StateRestorationTester(tela)
        giro.setContent { TemaNinho { PedidosConteudo(Fotos.ana, emptyList(), emptyList(), emptyList(), Acoes()) } }
        passar()
        abrirOPedido("Trazer flores")
        giro.emulateSavedInstanceStateRestore()
        passar()
        tela.onNode(naFolha and hasText("Trazer flores")).assertExists()
    }

    @Test fun `ideia da tela abre a folha pronta, com o tamanho dela`() {
        val pedidos = mutableListOf<String>()
        val acoes = Acoes(pedir = { _, titulo, tamanho, _ -> pedidos += "$titulo ${tamanho.ossinhos}" })
        foto("pedidos-base") { PedidosConteudo(Fotos.ana, emptyList(), emptyList(), emptyList(), acoes) }
        tela.onNodeWithText("Comprar pão").performClick()
        repeat(4) { passar(); tela.waitForIdle() }
        tela.onNodeWithContentDescription("Pequeno, 5 ossinhos").assertIsSelected()
        tela.onNode(isDialog()).captureRoboImage("build/fotos/pedidos-ideia.png")
        tela.onNode(naFolha and hasText("Pedir")).performClick()
        passar()
        assertEquals(listOf("Comprar pão 5"), pedidos)
    }

    @Test fun `o que a folha promete e o que o servidor paga`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val pago = JSONObject(app.assets.open("filhote.json").bufferedReader().readText()).getJSONObject("pedidos")
        assertEquals(pago.keys().asSequence().associateWith(pago::getInt), Tamanho.entries.associate { it.id to it.ossinhos })
    }

    @Test fun `o ganho da ideia e de quem faz`() {
        foto("pedidos-base") { PedidosConteudo(Fotos.ana, emptyList(), emptyList(), emptyList(), Acoes()) }
        tela.onNodeWithContentDescription("Beto ganha 10").assertExists()
    }

    @Test fun `vale cobrado conta para quem deve cumprir, e so para ele`() {
        val guardados = Uso.entries.map { Guardado(it.name, "v", "ana", "beto", "Massagem", 30, it) }
        val pedidos = listOf(
            Pedido("1", "beto", "ana", "Bolo", 10), Pedido("2", "ana", "beto", "Louça", 10, Estado.FEITO),
            Pedido("3", "ana", "beto", "Pão", 5), Pedido("4", "beto", "ana", "Café", 5, Estado.CONFIRMADO),
        )
        val daAna = paraVoce("ana", pedidos, guardados, HOJE)
        assertEquals(listOf("COBRADO"), daAna.cumprir.map { it.id })
        assertEquals(3, daAna.quantos)
        assertEquals(1, paraVoce("beto", pedidos, guardados, HOJE).quantos)
    }

    @Test fun `o proximo de um que se repete nao chama ninguem antes do dia dele`() {
        fun regar(valeDe: LocalDate) = listOf(Pedido("1", "beto", "ana", "Regar", 5, repete = Repete.DIA, valeDe = valeDe))
        fun paraAna(valeDe: LocalDate) = paraVoce("ana", regar(valeDe), emptyList(), HOJE).emLinhas().map { it.titulo }
        assertEquals(emptyList<String>(), paraAna(HOJE.plusDays(1)))
        assertEquals(listOf("Regar"), paraAna(HOJE))
        assertEquals("quem se atrasou continua com ele", listOf("Regar"), paraAna(HOJE.minusDays(3)))
    }

    @Test fun `antes do dia ele fica em Depois, sem Fiz, e no dia volta para a lista`() {
        val louca = Pedido("1", "beto", "ana", "Lavar a louça", 5, repete = Repete.DIA, valeDe = HOJE.plusDays(1))
        val carro = Pedido("2", "ana", "beto", "Lavar o carro", 20, repete = Repete.SEMANA, valeDe = HOJE.plusDays(7))
        var hoje by mutableStateOf(HOJE)
        foto("pedidos-base") { PedidosConteudo(Fotos.ana, listOf(carro, louca), emptyList(), emptyList(), Acoes(), hoje = hoje) }
        tela.onNodeWithText("Tudo em dia!").assertExists()
        tela.onNodeWithText("Depois").assertExists()
        tela.onNodeWithText("Volta amanhã").assertExists()
        tela.onNodeWithText("Volta quarta").assertExists()
        tela.onNodeWithText("Fiz!").assertDoesNotExist()
        tela.onNodeWithContentDescription("Desistir de Lavar o carro").assertDoesNotExist()

        tela.runOnIdle { hoje = HOJE.plusDays(1) }
        tela.waitForIdle()
        passar()
        tela.onNodeWithText("Fiz!").assertExists()
        tela.onNodeWithText("Depois").assertExists()
        tela.onNodeWithText("Volta amanhã").assertDoesNotExist()
    }

    @Test fun `quem pede escolhe se volta, e sem escolher e uma vez so`() {
        val pedidos = mutableListOf<Pair<String, Repete?>>()
        foto("pedidos-base") {
            PedidosConteudo(Fotos.ana, emptyList(), emptyList(), emptyList(), Acoes(pedir = { _, titulo, _, repete -> pedidos += titulo to repete }))
        }
        abrirOPedido("Trazer flores")
        tela.onNode(naFolha and hasText("Uma vez")).assertIsSelected()
        tela.onNode(naFolha and hasText("Pedir")).performClick()
        passar()
        abrirOPedido("Regar")
        tela.onNode(naFolha and hasText("Toda semana")).performClick()
        passar()
        tela.onNode(naFolha and hasText("Pedir")).performClick()
        passar()
        assertEquals(listOf("Trazer flores" to null, "Regar" to Repete.SEMANA), pedidos)
    }

    @Test fun `quem faz tambem para, e a tela pergunta antes`() {
        val parou = mutableListOf<String>()
        val regar = Pedido("p", "beto", "ana", "Regar", 5, repete = Repete.DIA, valeDe = HOJE)
        foto("pedidos-base") { PedidosConteudo(Fotos.ana, listOf(regar), emptyList(), emptyList(), Acoes(parar = { parou += it }), hoje = HOJE) }
        tocar(tela.onNodeWithContentDescription("Todo dia. Parar de repetir Regar"))
        tocar(tela.onNode(naFolha and hasText("Agora não")))
        assertEquals(emptyList<String>(), parou)

        tocar(tela.onNodeWithContentDescription("Todo dia. Parar de repetir Regar"))
        repeat(4) { passar(); tela.waitForIdle() }
        tela.onNode(isDialog()).captureRoboImage("build/fotos/pedidos-parar.png")
        tocar(tela.onNode(naFolha and hasText("Parar")))
        assertEquals(listOf("p"), parou)
        tela.onNodeWithText("Não volta mais").assertExists()
    }

    @Test fun `desistir de um que se repete diz que e de vez`() {
        val meus = listOf(
            Pedido("p", "ana", "beto", "Regar", 5, repete = Repete.DIA, valeDe = HOJE), Pedido("q", "ana", "beto", "Bolo", 5),
        )
        foto("pedidos-base") { PedidosConteudo(Fotos.ana, meus, emptyList(), emptyList(), Acoes(), hoje = HOJE) }
        tela.onNodeWithContentDescription("Desistir de Regar").performClick()
        passar()
        tela.onNode(naFolha and hasText("Desistir de vez?")).assertExists()
        tela.onNode(naFolha and hasText("Agora não")).performClick()
        passar()
        tela.onNodeWithContentDescription("Desistir de Bolo").performClick()
        passar()
        tela.onNode(naFolha and hasText("Desistir desse pedido?")).assertExists()
    }

    @Test fun `so faz festa o que eu fiz e ainda nao vi`() {
        fun feito(id: String, para: String, em: Long) = Pedido(id, "x", para, id, 10, Estado.CONFIRMADO, confirmadoEm = em)
        val lista = listOf(feito("visto", "ana", 100), feito("novo", "ana", 101), feito("dele", "beto", 200), Pedido("aberto", "beto", "ana", "a", 5))
        assertEquals(listOf("novo"), ganhosDesde(100, "ana", lista).map { it.id })
    }

    @Test fun `o pequeno paga no Fiz, e o medio espera quem pediu`() {
        fun lista(estado: Map<String, Estado>) = listOf(
            Pedido("p", "beto", "ana", "Comprar pão", 5, estado["p"] ?: Estado.ABERTO, confirmadoEm = if (estado["p"] == Estado.CONFIRMADO) 101 else 0),
            Pedido("m", "beto", "ana", "Buscar o bolo", 10, estado["m"] ?: Estado.ABERTO),
        )
        val estado = mutableStateMapOf<String, Estado>()
        val acoes = Acoes(fazer = { estado[it] = if (it == "p") Estado.CONFIRMADO else Estado.FEITO })
        foto("pedidos-base") { PedidosConteudo(Fotos.ana, lista(estado), emptyList(), emptyList(), acoes, vistoAte = 100) }
        tela.onAllNodesWithText("Fiz!")[0].performClick()
        denovo("pedidos-pagou-na-hora", 1_200)
        tela.onNodeWithText("+5 ossinhos!").assertIsDisplayed()
        tela.onNodeWithText("Na hora!").assertExists()
        tela.onNodeWithText("Beto já sabe").assertExists()

        tela.onNodeWithText("Fiz!").performClick()
        passar()
        tela.onNodeWithText("Agora é com Beto").assertExists()
    }

    @Test fun `ganho que chega com a lista aberta aparece no alto, com ossinhos e nao estrelas`() {
        val esperando = List(8) { Pedido("p$it", "beto", "ana", "Coisa $it", 5) }
        var pedidos by mutableStateOf(esperando)
        foto("pedidos-base") { PedidosConteudo(Fotos.ana, pedidos, emptyList(), emptyList(), Acoes(), vistoAte = 100) }
        tela.runOnIdle { pedidos = esperando + Pedido("feito", "beto", "ana", "Pão", 10, Estado.CONFIRMADO, confirmadoEm = 101) }
        tela.waitForIdle()
        denovo("pedidos-ganhei-na-hora", 1_200)
        tela.onNodeWithText("+10 ossinhos!").assertIsDisplayed()
        assertEquals(0, soOssinhos(10).xp)
    }

    @Test fun `ganho ja gasto na loja nao deixa o contador negativo`() {
        val feito = Pedido("feito", "beto", "ana", "Pão", 20, Estado.CONFIRMADO, confirmadoEm = 101)
        foto("pedidos-base") { PedidosConteudo(Fotos.ana.copy(ossinhos = 5), listOf(feito), emptyList(), emptyList(), Acoes(), vistoAte = 100) }
        tela.onNodeWithText("0", useUnmergedTree = true).assertExists()
    }

    @Test fun `pendente antigo nao some atras de cem mais novos`() {
        val recentes = List(100) { "n$it" to 1_000L - it }
        val juntos = juntar(listOf("n0" to 1_000L, "velho" to 1L), recentes, { it.first }, { it.second })
        assertEquals(101, juntos.size)
        assertEquals("n0", juntos.first().first)
        assertEquals("velho", juntos.last().first)
    }
}
