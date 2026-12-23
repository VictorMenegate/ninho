package com.victormenegate.ninho

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.TipoDeItem
import com.victormenegate.ninho.loja.BotaoDaLoja
import com.victormenegate.ninho.loja.Prova
import com.victormenegate.ninho.loja.botaoDe
import com.victormenegate.ninho.loja.cenarioNoPalco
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

    private fun botao(id: String, ossinhos: Int = 30) = botaoDe(contrato.item(id)!!, filhote, ossinhos)

    @Test fun botaoMudaConformeOCaso() {
        assertEquals(BotaoDaLoja.Comprar(25), botao("oculos"))
        assertEquals(BotaoDaLoja.Faltam(30), botao("coroa"))
        assertEquals(BotaoDaLoja.Vestir(Lugar.CABECA, "laco"), botao("laco"))
        assertEquals(BotaoDaLoja.Tirar(Lugar.CABECA), botao("gorro"))
        assertEquals(BotaoDaLoja.Morando, botao("sala"))
        assertEquals(BotaoDaLoja.Morar("quintal"), botao("quintal"))
        assertEquals(BotaoDaLoja.Faltam(10), botao("praia", ossinhos = 50))
    }

    @Test fun comidaSeCompraSempreEARacaoNunca() {
        assertEquals(BotaoDaLoja.Comprar(3), botao("biscoito", ossinhos = 3))
        assertEquals(BotaoDaLoja.Faltam(1), botao("biscoito", ossinhos = 2))
        assertEquals(BotaoDaLoja.DarRacao, botao("racao", ossinhos = 0))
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

    @Test fun casaOlhadaSoValeNaAbaDasCasas() {
        val casas = Prova(TipoDeItem.CENARIO)
        assertEquals("sala", cenarioNoPalco(casas, filhote))
        assertEquals("praia", cenarioNoPalco(casas.tocar("praia"), filhote))
        // Nas outras abas ele está na casa em que mora.
        assertEquals("sala", cenarioNoPalco(Prova().tocar("biscoito"), filhote))
    }
}
