package com.victormenegate.ninho

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.datas.Data
import com.victormenegate.ninho.desenho.Desenho
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Cuidado
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Necessidade
import com.victormenegate.ninho.filhote.Necessidade.BANHO
import com.victormenegate.ninho.filhote.Necessidade.BARRIGA
import com.victormenegate.ninho.filhote.Necessidade.CARINHO
import com.victormenegate.ninho.filhote.Necessidade.ENERGIA
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.Tesouro
import com.victormenegate.ninho.filhote.casa.CasaConteudo
import com.victormenegate.ninho.filhote.casa.Novidade
import com.victormenegate.ninho.filhote.casa.Vistas
import com.victormenegate.ninho.filhote.casa.novidade
import com.victormenegate.ninho.filhote.casa.pede
import com.victormenegate.ninho.humor.Humor
import com.victormenegate.ninho.recados.Recado
import java.time.LocalDate
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

/** O que aparece na casa, em que ordem, e o que não se mexe. */
class CasaTest : Fotos() {
    private val agora = ZonedDateTime.parse("2026-12-23T15:00:00-03:00").toInstant().toEpochMilli()
    private val hoje = LocalDate.of(2026, 12, 23)
    private val contrato by lazy { Contrato.de(ApplicationProvider.getApplicationContext()) }
    private val abertas = mutableListOf<Rota>()
    private val cuidados = mutableListOf<Acao>()

    private fun filhote(barriga: Int = 82, banho: Int = 64, energia: Int = 91, carinho: Int = 70) = Filhote(
        "Golden", 0, 105,
        mapOf(BARRIGA to barriga, BANHO to banho, ENERGIA to energia, CARINHO to carinho).mapValues { Filhote.Medida(it.value.toDouble(), agora) },
        tesouro = Tesouro("2026-12-23", "ana", 8, null),
    )

    private val recado = Recado("r", "beto", "Oi", agora, false)
    private val banho = Cuidado("beto", "banho", agora - 600_000)

    // ---- qual balão ----

    private fun balao(recado: Recado? = null, ultimo: Cuidado? = null, humor: Humor? = null, contei: Boolean = true, vistas: Set<String> = emptySet()) =
        novidade("beto", recado, ultimo, humor, contei, vistas, agora, hoje)

    @Test fun `um balao por vez, do mais importante`() {
        val fila = listOf(Novidade.Chegou(recado), Novidade.Cuidou(banho), Novidade.Sente(Humor.FELIZ, hoje), Novidade.Convida)
        assertEquals(fila[0], balao(recado, banho, Humor.FELIZ, contei = false))
        assertEquals(fila[1], balao(null, banho, Humor.FELIZ, contei = false))
        assertEquals(fila[2], balao(null, banho, Humor.FELIZ, contei = false, setOf(fila[1].marca!!)))
        assertEquals(fila[3], balao(null, banho, Humor.FELIZ, contei = false, setOf(fila[1].marca!!, fila[2].marca!!)))
        assertEquals(null, balao(null, banho, Humor.FELIZ, contei = true, setOf(fila[1].marca!!, fila[2].marca!!)))
    }

    @Test fun `o que eu fiz e o que ja faz tempo nao sao novidade`() {
        assertEquals(null, balao(ultimo = banho.copy(uid = "ana")))
        assertEquals(null, balao(ultimo = banho.copy(em = agora - 3 * 3_600_000)))
        assertEquals(null, balao(ultimo = banho.copy(acao = "acao-de-um-app-mais-novo")))
    }

    @Test fun `visto fica visto, e outro cuidado ou outro humor volta a aparecer`() {
        val notas = ApplicationProvider.getApplicationContext<android.app.Application>().getSharedPreferences("x", 0)
        Vistas(notas).apply {
            ver(Novidade.Cuidou(banho))
            ver(Novidade.Sente(Humor.FELIZ, hoje))
            ver(Novidade.Convida)
        }
        val marcas = Vistas(notas).marcas
        assertEquals(null, balao(ultimo = banho, humor = Humor.FELIZ, vistas = marcas))
        assertEquals(Novidade.Sente(Humor.TRISTE, hoje), balao(ultimo = banho, humor = Humor.TRISTE, vistas = marcas))
        val outro = banho.copy(em = agora)
        assertEquals(Novidade.Cuidou(outro), balao(ultimo = outro, vistas = marcas))
        assertEquals(2, Vistas(notas).apply { ver(Novidade.Cuidou(outro)) }.marcas.size)
    }

    // ---- quais medidores ----

    @Test fun `so o que ele pede, dois no maximo, o mais urgente primeiro`() {
        assertEquals(emptyList<Necessidade>(), filhote().pede(contrato, agora))
        assertEquals(emptyList<Necessidade>(), filhote(barriga = 30).pede(contrato, agora))
        assertEquals(listOf(BARRIGA), filhote(barriga = 29).pede(contrato, agora))
        assertEquals(listOf(ENERGIA, BARRIGA), filhote(barriga = 20, energia = 10).pede(contrato, agora))
        assertEquals(listOf(BANHO, CARINHO), filhote(barriga = 20, banho = 5, energia = 15, carinho = 9).pede(contrato, agora))
    }

    @Test fun `sem poder dormir de novo o sono nao aparece, e quem comeca comeca pela comida`() {
        val dormiu = filhote(barriga = 20, energia = 5).copy(ultimas = mapOf("dormir" to agora - 60_000))
        assertEquals(listOf(BARRIGA), dormiu.pede(contrato, agora))
        assertEquals(listOf(BARRIGA), filhote().copy(xp = 0).pede(contrato, agora))
    }

    // ---- na tela ----

    private var ele by mutableStateOf(filhote())
    private var chegou by mutableStateOf<Recado?>(null)
    private var humor by mutableStateOf<Humor?>(null)
    private var contei by mutableStateOf(true)
    private var figurinha by mutableStateOf(false)
    private var esperando by mutableStateOf(false)

    @Composable
    private fun Casa() = CasaConteudo(
        ana, ele, Contrato.de(LocalContext.current), agora, { abertas += it }, { cuidados += it; Premio(2, 0, subiu = false, aprendeu = false) },
        desenho = Desenho(0xFFFFF6E3.toInt(), emptyList()), data = Data("d", "Natal", LocalDate.of(2020, 12, 25), true, "presente", "ana"),
        humorDoOutro = humor, conteiMeuHumor = contei, recado = chegou, aoLerRecado = { chegou = null }, figurinhaNova = figurinha, esperando = esperando,
    )

    private fun passar(ms: Long) = tela.mainClock.advanceTimeBy(ms)
    private fun tocar(descricao: String) = tela.onNodeWithContentDescription(descricao).performTouchInput { click() }

    private val tocaveis = SemanticsMatcher("se toca") { it.config.getOrNull(SemanticsActions.OnClick) != null }
    private val SemanticsNode.nome get() = config.getOrNull(SemanticsProperties.ContentDescription)?.first().orEmpty()
    private fun aVista() = tela.onAllNodes(tocaveis).fetchSemanticsNodes().associateBy { it.nome }

    private val fixos = setOf(
        "Golden", "Golden, nível 3", "42 ossinhos, abrir a loja", "Desenho de Beto", "Natal, faltam 2 dias", "Álbum", "Loja", "Ninho", "",
    )

    /** O vazio é o Brincar, que se lê pelo texto. */
    @Test fun `num dia tranquilo ha oito coisas alem dele`() {
        montar { Casa() }
        passar(600)
        assertEquals(fixos, aVista().keys)
        tela.onNodeWithText("Brincar").assertExists()
    }

    @Test fun `nada muda de lugar quando algo aparece ou some`() {
        montar { Casa() }
        passar(600)
        val lugares = { aVista().filterKeys { it in fixos && it != "Golden" }.mapValues { (_, no) -> no.boundsInRoot }.minus("Álbum") }
        val livro = { tela.onNodeWithContentDescription("Álbum", substring = true).fetchSemanticsNode().boundsInRoot }
        val antes = lugares()
        val livroAntes = livro()
        ele = filhote(barriga = 9, energia = 12, banho = 5).copy(tesouro = null, ultimo = banho)
        chegou = recado
        humor = Humor.FELIZ
        contei = false
        figurinha = true
        passar(900)
        assertEquals(setOf("Trouxe um recado", "Tesouro do dia", "Limpeza, 5 de 100", "Barriga, 9 de 100"), aVista().keys - fixos - setOf("Álbum, figurinha nova", "Golden. Quer banho. Com fome"))
        // O desenho e o calendário balançam no barbante; o resto não sai do ponto.
        for ((nome, onde) in lugares()) {
            val folga = if (nome.startsWith("Desenho") || nome.startsWith("Natal")) 12f else 0f
            assertEquals(nome, antes.getValue(nome).left, onde.left, folga)
            assertEquals(nome, antes.getValue(nome).top, onde.top, folga)
        }
        assertEquals(livroAntes, livro())
        // O segundo medidor não muda de lugar quando o primeiro é atendido e outro o toma.
        val segundo = aVista().getValue("Barriga, 9 de 100").boundsInRoot
        ele = ele.copy(necessidades = filhote(barriga = 9, energia = 5).necessidades)
        passar(900)
        assertEquals(segundo, aVista().getValue("Barriga, 9 de 100").boundsInRoot)
    }

    @Test fun `visto ou resolvido, o balao da lugar ao proximo`() {
        ele = filhote().copy(ultimo = banho)
        chegou = recado
        humor = Humor.FELIZ
        contei = false
        montar { Casa() }
        passar(9_000)
        // O recado espera ser aberto, e o que veio depois espera por ele.
        tela.onNodeWithContentDescription("Beto deu banho").assertDoesNotExist()
        tocar("Trouxe um recado")
        passar(600)
        tela.onNodeWithText("Fechar").performTouchInput { click() }
        passar(4_000)
        tela.onNodeWithContentDescription("Trouxe um recado").assertDoesNotExist()
        tela.onNodeWithContentDescription("Beto deu banho").assertExists()
        passar(3_000)
        tela.onNodeWithContentDescription("Beto deu banho").assertDoesNotExist()
        tocar("Beto, Feliz")
        assertEquals(listOf(Rota.HUMOR), abertas)
        passar(400)
        tela.onNodeWithContentDescription("Beto, Feliz").assertDoesNotExist()
        passar(9_000)
        tela.onNodeWithContentDescription("Contar meu humor").assertExists()
        contei = true
        passar(400)
        assertEquals(fixos, aVista().keys)
    }

    /** Com uma folha aberta por cima ninguém está vendo o balão. */
    @Test fun `atras da ficha o balao nao conta como visto`() {
        ele = filhote().copy(ultimo = banho)
        montar { Casa() }
        passar(600)
        tocar("Golden, nível 3")
        passar(12_000)
        tela.onNodeWithContentDescription("Beto deu banho").assertExists()
    }

    @Test fun `enquanto os recados nao chegam o balao espera`() {
        esperando = true
        contei = false
        montar { Casa() }
        passar(900)
        tela.onNodeWithContentDescription("Contar meu humor").assertDoesNotExist()
        esperando = false
        passar(400)
        tela.onNodeWithContentDescription("Contar meu humor").assertExists()
    }

    @Test fun `na ficha cada medidor tem o seu cuidado, e os ajustes moram la`() {
        montar { Casa() }
        passar(600)
        fun naFicha(onde: SemanticsMatcher) {
            tocar("Golden, nível 3")
            passar(900)
            tela.onNodeWithText("12 dias cuidados").assertExists()
            tela.onNode(onde).performTouchInput { click() }
            passar(600)
            tela.onNodeWithText("12 dias cuidados").assertDoesNotExist()
        }
        fun naFicha(botao: String) = naFicha(hasText(botao))
        naFicha("Comer")
        naFicha("Banho")
        naFicha(hasContentDescription("Limpeza", substring = true))
        naFicha("Ajustes")
        assertEquals(listOf(Rota.COMER, Rota.BANHO, Rota.BANHO, Rota.AJUSTES), abertas)
        naFicha("Carinho")
        tela.onNodeWithText("Passe o dedo nele").assertExists()
        assertEquals(emptyList<Acao>(), cuidados)
        tela.onNodeWithContentDescription("Golden").performTouchInput { down(center); moveBy(Offset(90f, 0f)); up() }
        passar(500)
        assertEquals(listOf(Acao.CARINHO), cuidados)
    }
}
