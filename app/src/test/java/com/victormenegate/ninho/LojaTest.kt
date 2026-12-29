package com.victormenegate.ninho

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.TipoDeItem
import com.victormenegate.ninho.filhote.ninho.Lar
import com.victormenegate.ninho.loja.BotaoDaLoja
import com.victormenegate.ninho.loja.Prova
import com.victormenegate.ninho.loja.botoesDe
import com.victormenegate.ninho.loja.larNoPalco
import com.victormenegate.ninho.loja.naPrateleira
import com.victormenegate.ninho.loja.vestidoNoPalco
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class LojaTest {
    private val contrato = Contrato.de(ApplicationProvider.getApplicationContext<Application>())
    private val filhote = Filhote(
        nome = "Golden", nasceu = 0, xp = 0, necessidades = emptyMap(),
        tem = setOf("sala", "quintal", "gorro", "laco"), vestindo = mapOf(Lugar.CABECA to "gorro"),
    )

    private fun botoes(id: String, ossinhos: Int = 30, ele: Filhote = filhote) = botoesDe(contrato.item(id)!!, ele, contrato, ossinhos)
    private fun botao(id: String, ossinhos: Int = 30) = botoes(id, ossinhos).single()

    @Test fun botaoMudaConformeOCaso() {
        assertEquals(BotaoDaLoja.Comprar(25), botao("oculos"))
        assertEquals(BotaoDaLoja.Faltam(30), botao("coroa"))
        assertEquals(BotaoDaLoja.Vestir(Lugar.CABECA, "laco"), botao("laco"))
        assertEquals(BotaoDaLoja.Tirar(Lugar.CABECA), botao("gorro"))
        assertEquals(BotaoDaLoja.Morando, botao("sala"))
        assertEquals(BotaoDaLoja.Morar("quintal"), botao("quintal"))
        assertEquals(BotaoDaLoja.Faltam(10), botao("praia", ossinhos = 50))
    }

    @Test fun `peca de nivel mais alto espera, e a exclusiva nao se compra nunca`() {
        val noTres = filhote.copy(nivel = 3)
        assertEquals(BotaoDaLoja.NoNivel(3, presente = false), botao("bone"))
        assertEquals(BotaoDaLoja.Comprar(28), botoes("bone", ele = noTres).single())
        assertEquals(BotaoDaLoja.NoNivel(20, presente = true), botoes("medalha", ossinhos = 999, ele = filhote.copy(nivel = 30)).single())
        // A que já é dele se veste em qualquer nível.
        val dele = noTres.copy(tem = noTres.tem + setOf("medalha", "cartola"))
        assertEquals(BotaoDaLoja.Vestir(Lugar.PESCOCO, "medalha"), botoes("medalha", ele = dele).single())
        assertEquals(BotaoDaLoja.Vestir(Lugar.CABECA, "cartola"), botoes("cartola", ele = dele).single())
    }

    @Test fun `na prateleira o que falta nivel vem depois, do mais perto ao mais longe`() {
        val roupas = contrato.naPrateleira(TipoDeItem.ROUPA)
        assertEquals(roupas.sortedBy { it.nivel }, roupas)
        assertEquals("flor", roupas.first().id)
        assertEquals("coroa-real", roupas.last().id)
        assertEquals(contrato.itens.count { it.tipo == TipoDeItem.ROUPA }, roupas.size)
    }

    @Test fun comidaSeCompraSempreEARacaoNunca() {
        assertEquals(BotaoDaLoja.Comprar(3), botao("biscoito", ossinhos = 3))
        assertEquals(BotaoDaLoja.Faltam(1), botao("biscoito", ossinhos = 2))
        assertEquals(BotaoDaLoja.Dar, botao("racao", ossinhos = 0))
    }

    @Test fun `comida guardada ja da para dar, com ou sem ossinho para outra`() {
        val comBiscoito = filhote.copy(mochila = mapOf("biscoito" to 1))
        assertEquals(listOf(BotaoDaLoja.Dar, BotaoDaLoja.Comprar(3)), botoes("biscoito", ele = comBiscoito))
        assertEquals(listOf(BotaoDaLoja.Dar, BotaoDaLoja.Faltam(3)), botoes("biscoito", ossinhos = 0, ele = comBiscoito))
        assertEquals(listOf(BotaoDaLoja.Comprar(2)), botoes("cenoura", ele = comBiscoito))
    }

    @Test fun provarTrocaSoOLugarDaPeca() {
        val roupas = Prova(TipoDeItem.ROUPA)
        assertEquals(mapOf(Lugar.CABECA to "coroa"), vestidoNoPalco(roupas.tocar("coroa"), filhote, contrato))
        assertEquals(
            mapOf(Lugar.CABECA to "gorro", Lugar.ROSTO to "oculos"),
            vestidoNoPalco(roupas.tocar("oculos"), filhote, contrato),
        )
        // Tocar de novo ou mudar de aba desfaz a prova.
        assertEquals(filhote.vestindo, vestidoNoPalco(roupas.tocar("coroa").tocar("coroa"), filhote, contrato))
        assertNull(roupas.tocar("coroa").abrir(TipoDeItem.COMIDA).item)
    }

    @Test fun lojaAbreNaComidaQueFaltou() {
        val nav = Navegador().apply { abrir(Rota.COMER); abrir(Rota.LOJA, "bolo") }
        assertEquals("bolo", nav.item)
        nav.voltar()
        nav.abrir(Rota.LOJA)
        assertNull(nav.item)
    }

    @Test fun casaOlhadaSoValeNaAbaDasCasas() {
        val casas = Prova(TipoDeItem.CENARIO)
        assertEquals(Lar("sala"), larNoPalco(casas, filhote))
        assertEquals(Lar("praia"), larNoPalco(casas.tocar("praia"), filhote))
        // Nas outras abas ele está na casa em que mora.
        assertEquals(Lar("sala"), larNoPalco(Prova().tocar("biscoito"), filhote))
    }

    @Test fun `quem mora no ninho pode voltar para qualquer casa da loja`() {
        val noNinho = filhote.copy(mora = "jardim", pecas = setOf("casinha"))
        assertEquals(Lar("sala", "jardim", setOf("casinha")), larNoPalco(Prova(), noNinho))
        assertEquals(BotaoDaLoja.Morar("sala"), botoes("sala", ele = noNinho).single())
    }
}
