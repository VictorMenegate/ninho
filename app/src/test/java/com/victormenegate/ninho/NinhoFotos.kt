package com.victormenegate.ninho

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Necessidade
import com.victormenegate.ninho.filhote.Posto
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.ninho.JUNTA_MS
import com.victormenegate.ninho.filhote.ninho.NinhoConteudo
import com.victormenegate.ninho.nuvem.FalhaDeRegra
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Paleta
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

/** O ninho com um servidor de mentira, que faz a conta como o de verdade. */
class NinhoFotos : Fotos() {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val contrato = Contrato.de(app)
    private val pedidos = mutableListOf<String>()
    private val abertas = mutableListOf<Rota>()
    private var falha: Exception? = null
    private var ossinhos by mutableIntStateOf(42)
    private var aberta by mutableStateOf(true)
    private var filhote by mutableStateOf(
        Filhote(
            "Golden", 0, 900, Necessidade.entries.associateWith { Filhote.Medida(80.0, 1_000L) }, nivel = 4, pontos = 40,
            vestindo = mapOf(Lugar.PESCOCO to "bandana-azul"),
        ),
    )

    private fun pecas(vararg quais: String) = quais.toSet().also { jaViu(it) }

    private fun jaViu(pecas: Set<String>) = app.getSharedPreferences("ninho", 0).edit { putStringSet("vistas", pecas) }

    private fun juntar(s: Sessao.Juntos, id: String, quanto: Int): Posto {
        pedidos += "$id $quanto"
        falha?.let { throw it }
        val peca = contrato.ninho.flatMap { it.pecas }.first { it.id == id }
        val pos = minOf(quanto, peca.preco - filhote.posto(peca))
        ossinhos -= pos
        val postos = filhote.vaquinhas[id].orEmpty()
        val pronta = filhote.posto(peca) + pos == peca.preco
        filhote = filhote.copy(
            vaquinhas = filhote.vaquinhas + (id to postos + (s.uid to (postos[s.uid] ?: 0) + pos)),
            pecas = if (pronta) filhote.pecas + id else filhote.pecas,
        )
        return Posto(pos, pronta, Premio(if (pronta) peca.preco else 0, 0, subiu = false, aprendeu = false))
    }

    @Composable
    private fun Ninho(s: Sessao.Juntos = ana) {
        if (aberta) NinhoConteudo(
            s.copy(ossinhos = ossinhos), filhote, contrato, 1_000L, { peca, quanto -> juntar(s, peca, quanto) },
            { pedidos += "morar $it"; filhote = filhote.copy(mora = it) }, { abertas += it }, { aberta = false },
        )
    }

    private fun tocar(texto: String) = tela.onNodeWithText(texto).performClick()

    @Test fun vazio() {
        ossinhos = 3
        filhote = filhote.copy(nivel = 1, pontos = 8)
        foto("ninho-vazio") { Ninho() }
        tela.onNodeWithText("0 de 10").assertExists()
        tela.onNodeWithText("Segure para pôr").assertIsEnabled()
        tela.onNodeWithText("Morar").assertDoesNotExist()
    }

    @Test fun jardim() {
        filhote = filhote.copy(
            pecas = pecas("casinha", "canteiro"), nivel = 8,
            vaquinhas = mapOf("horta" to mapOf("ana" to 14, "beto" to 9), "banco" to mapOf("beto" to 12), "balanco" to mapOf("ana" to 30)),
        )
        foto("ninho-jardim") { Ninho() }
        // Abre na que está mais perto de ficar pronta.
        tela.onNodeWithContentDescription("Horta").assertIsSelected()
        tela.onNodeWithText("23 de 40").assertExists()
        tela.onNodeWithContentDescription("Casinha").performClick()
        denovo("ninho-pronta")
        tocar("Próxima")
        tela.mainClock.advanceTimeBy(300)
        tela.onNodeWithContentDescription("Horta").assertIsSelected()
        tocar("Morar")
        denovo("ninho-morando", 700)
        assertEquals(listOf("morar jardim"), pedidos)
        tela.onNodeWithText("Mora aqui").assertExists()
        // De novo não pede outra vez.
        tocar("Mora aqui")
        tela.mainClock.advanceTimeBy(300)
        assertEquals(1, pedidos.size)
    }

    @Test fun lugares() {
        val quase = contrato.ninho.flatMap { l -> l.pecas.take(3) }.map { it.id }
        filhote = filhote.copy(
            nivel = 30, pecas = pecas(*quase.toTypedArray()),
            vaquinhas = contrato.ninho.associate { it.pecas[3].id to mapOf("ana" to it.pecas[3].preco / 3, "beto" to it.pecas[3].preco / 4) },
        )
        montar(Paleta.ROXO) { Ninho(beto) }
        for (l in contrato.ninho) {
            tela.onNodeWithContentDescription(l.nome).performClick()
            denovo("ninho-lugar-${l.id}", 1_200)
        }
    }

    @Test fun trancado() {
        filhote = filhote.copy(pecas = pecas("casinha"))
        montar { Ninho() }
        tela.onNodeWithContentDescription("Lago").performClick()
        denovo("ninho-trancado", 1_200)
        tela.onNodeWithText("Abre no nível 8").assertExists()
        tela.onNodeWithContentDescription("Moinho").assertDoesNotExist()
        tocar("Brincar")
        tela.mainClock.advanceTimeBy(600)
        tela.onNodeWithText("Tesouro do dia").assertExists()
    }

    @Test fun `quem segura poe de uma vez, e so vai um pedido`() {
        montar { Ninho() }
        tela.mainClock.advanceTimeBy(600)
        filhote = filhote.copy(pecas = pecas("casinha", "canteiro", "correios"))
        tela.waitForIdle()
        tela.mainClock.advanceTimeBy(300)
        val botao = tela.onNodeWithText("Segure para pôr")
        botao.performTouchInput { down(center) }
        denovo("ninho-pondo", 1_100)
        assertEquals("ainda com o dedo no botão", emptyList<String>(), pedidos)
        botao.performTouchInput { up() }
        tela.mainClock.advanceTimeBy(200)
        val naTela = (0..40).single { n -> runCatching { tela.onNodeWithText("$n de 40").assertExists() }.isSuccess }
        assertTrue("pôs $naTela", naTela in 7..12)
        tela.onNodeWithContentDescription("${42 - naTela} ossinhos").assertExists()
        tela.mainClock.advanceTimeBy(JUNTA_MS + 100)
        assertEquals(listOf("horta $naTela"), pedidos)
        // A resposta chegou e o ninho também: nada conta duas vezes.
        tela.onNodeWithText("$naTela de 40").assertExists()
        assertEquals(42 - naTela, ossinhos)
    }

    @Test fun `a peca pronta salta, ele comemora e o cartao diz`() {
        filhote = filhote.copy(vaquinhas = mapOf("casinha" to mapOf("beto" to 8)))
        montar { Ninho() }
        tela.mainClock.advanceTimeBy(600)
        tela.onNodeWithText("Segure para pôr").performTouchInput { click() }
        tela.mainClock.advanceTimeBy(120)
        assertEquals("um ossinho espera o próximo", emptyList<String>(), pedidos)
        tela.onNodeWithText("Segure para pôr").performTouchInput { click() }
        tela.mainClock.advanceTimeBy(32)
        assertEquals("o último vai na hora", listOf("casinha 2"), pedidos)
        for (ms in listOf(120, 260, 420, 700)) denovo("ninho-pronta-$ms", if (ms == 120) 560 else 160)
        tela.onNodeWithText("Pronta!").assertExists()
        tela.onNodeWithText("Próxima").assertExists()
    }

    @Test fun completo() {
        val jardim = contrato.ninho.first()
        filhote = filhote.copy(nivel = 9, pecas = pecas(*jardim.pecas.dropLast(1).map { it.id }.toTypedArray()), vaquinhas = mapOf("balanco" to mapOf("ana" to 40, "beto" to 49)))
        montar { Ninho() }
        tela.mainClock.advanceTimeBy(600)
        tela.onNodeWithText("Segure para pôr").performTouchInput { click() }
        tela.mainClock.advanceTimeBy(1_400)
        tela.onNodeWithText("Jardim\nTudo pronto!").assertDoesNotExist()
        denovo("ninho-completo", 1_600)
        tela.onNodeWithText("Jardim\nTudo pronto!").assertExists()
        tocar("Oba!")
        denovo("ninho-cheio", 1_000)
        tocar("Morar aqui")
        tela.mainClock.advanceTimeBy(300)
        tela.onNodeWithText("Morando aqui").assertExists()
        tela.onNodeWithText("Morando aqui").assertIsNotEnabled()
    }

    @Test fun `sem internet os ossinhos voltam e a tela explica`() {
        falha = IOException("sem rede")
        montar { Ninho() }
        tela.mainClock.advanceTimeBy(600)
        repeat(3) { tela.onNodeWithText("Segure para pôr").performTouchInput { click() }; tela.mainClock.advanceTimeBy(100) }
        tela.onNodeWithText("3 de 10").assertExists()
        denovo("ninho-sem-internet", JUNTA_MS + 200)
        tela.onNodeWithText("0 de 10").assertExists()
        tela.onNodeWithContentDescription("42 ossinhos").assertExists()
        tela.onNodeWithText("Sem internet. Tente de novo.").assertExists()
        tela.mainClock.advanceTimeBy(4_200)
        tela.onNodeWithText("Sem internet. Tente de novo.").assertDoesNotExist()
    }

    @Test fun `se o outro terminou antes, nada se perde e nada se diz`() {
        falha = FalhaDeRegra("ja-tem")
        montar { Ninho() }
        tela.mainClock.advanceTimeBy(600)
        tela.onNodeWithText("Segure para pôr").performTouchInput { click() }
        filhote = filhote.copy(pecas = setOf("casinha"), vaquinhas = mapOf("casinha" to mapOf("beto" to 10)))
        tela.waitForIdle()
        tela.mainClock.advanceTimeBy(JUNTA_MS + 200)
        assertEquals(listOf("casinha 1"), pedidos)
        tela.onNodeWithContentDescription("42 ossinhos").assertExists()
        tela.onNodeWithText("Jardim: 1 de 6").assertExists()
        tela.onNodeWithText("Pronta!").assertExists()
    }

    @Test fun `sair da tela manda o que estava na mao`() {
        montar { Ninho() }
        tela.mainClock.advanceTimeBy(600)
        repeat(2) { tela.onNodeWithText("Segure para pôr").performTouchInput { click() }; tela.mainClock.advanceTimeBy(60) }
        assertEquals(emptyList<String>(), pedidos)
        tela.onNodeWithContentDescription("Voltar").performClick()
        tela.mainClock.advanceTimeBy(100)
        assertEquals(listOf("casinha 2"), pedidos)
    }

    @Test fun `trocar de peca com ossinho na mao manda cada um para a sua`() {
        montar { Ninho() }
        tela.mainClock.advanceTimeBy(600)
        tela.onNodeWithText("Segure para pôr").performTouchInput { click() }
        tela.onNodeWithContentDescription("Balanço").performClick()
        tela.mainClock.advanceTimeBy(60)
        repeat(2) { tela.onNodeWithText("Segure para pôr").performTouchInput { click() }; tela.mainClock.advanceTimeBy(60) }
        tela.mainClock.advanceTimeBy(JUNTA_MS + 200)
        assertEquals(listOf("casinha 1", "balanco 2"), pedidos)
        assertEquals(39, ossinhos)
    }

    @Test fun semOssinhos() {
        ossinhos = 0
        filhote = filhote.copy(vaquinhas = mapOf("casinha" to mapOf("ana" to 3)))
        foto("ninho-sem-ossinhos") { Ninho() }
        tocar("Ganhar mais")
        tela.mainClock.advanceTimeBy(600)
        tela.onNodeWithText("Fazer juntos").assertExists()
    }

    @Test fun letraGrande() = foto("ninho-letra-grande") {
        filhote = filhote.copy(pecas = pecas("casinha"), nivel = 8)
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) { Ninho() }
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h640dp-xhdpi")
    fun baixa() {
        filhote = filhote.copy(nivel = 30, pecas = pecas("casinha", "fogueira"))
        montar { Ninho() }
        denovo("ninho-baixa", 800)
        tela.onNodeWithContentDescription("Noite").performClick()
        denovo("ninho-baixa-noite", 1_200)
        tela.onNode(hasStateDescription("0 de 500")).assertExists()
    }
}
