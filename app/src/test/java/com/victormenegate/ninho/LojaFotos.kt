package com.victormenegate.ninho

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Cuidador
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.loja.LojaConteudo
import com.victormenegate.ninho.loja.lerMiniaturas
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.recados.Recado
import com.victormenegate.ninho.recados.RecadoConteudo
import com.victormenegate.ninho.recados.fechados
import com.victormenegate.ninho.tela.Paleta
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config
import java.time.ZonedDateTime

class LojaFotos : Fotos() {
    private val feitos = mutableListOf<String>()
    private val abertas = mutableListOf<Rota>()
    private val cuidador = object : Cuidador {
        override suspend fun cuidar(acao: Acao, item: String?) = Premio(0, 0, false, false)
        override suspend fun comprar(item: String) { feitos += "comprar $item" }
        override suspend fun vestir(lugar: Lugar, item: String?) {
            feitos += "vestir $item"
            filhote = filhote.copy(tem = filhote.tem + item!!, vestindo = filhote.vestindo + (lugar to item))
        }
        override suspend fun morarEm(cenario: String) {
            feitos += "morar $cenario"
            filhote = filhote.copy(tem = filhote.tem + cenario, cenario = cenario)
        }
        override suspend fun batizar(nome: String) {}
    }
    private var filhote by mutableStateOf(
        Filhote(
            nome = "Golden", nasceu = 0, xp = 105, necessidades = emptyMap(),
            mochila = mapOf("biscoito" to 3, "bolo" to 1), tem = setOf("sala", "laco", "gravata"),
            vestindo = mapOf(Lugar.PESCOCO to "gravata"),
        ),
    )

    @Composable
    private fun Loja(s: Sessao.Juntos) =
        LojaConteudo(s, filhote, Contrato.de(LocalContext.current), cuidador, { abertas += it }, {})

    private fun tocar(descricao: String) = tela.onNodeWithContentDescription(descricao).performClick()

    @Test fun comidas() {
        foto("loja-comidas") { Loja(ana) }
        tocar("Biscoito")
        denovo("loja-comida-escolhida")
        tela.onNodeWithText("Comprar").performClick()
        denovo("loja-comprou", 600)
        assertEquals(listOf("comprar biscoito"), feitos)
    }

    @Test fun roupas() {
        foto("loja-roupas", Paleta.ROXO) { Loja(beto) }
        tocar("Roupas")
        denovo("loja-roupas", 300)
        tocar("Coroa")
        denovo("loja-prova-roxo")
        tela.onNodeWithText("Ganhar mais").performClick()
        assertEquals(listOf(Rota.PEDIDOS), abertas)
    }

    @Test fun `roupa comprada ja fica nele`() {
        foto("loja-roupa-comprada") { Loja(ana) }
        tocar("Roupas")
        tela.mainClock.advanceTimeBy(300)
        tocar("Flor")
        tela.mainClock.advanceTimeBy(300)
        tela.onNodeWithText("Comprar").performClick()
        denovo("loja-roupa-comprada", 600)
        assertEquals(listOf("comprar flor", "vestir flor"), feitos)
        tela.onNodeWithText("Tirar").assertExists()
    }

    @Test fun casas() {
        // Já lidas, para a foto não depender da outra thread.
        lerMiniaturas(ApplicationProvider.getApplicationContext(), Contrato.de(ApplicationProvider.getApplicationContext()))
        foto("loja-casas", conteudo = { Loja(ana) })
        tocar("Casas")
        denovo("loja-casas", 300)
        tocar("Quintal")
        denovo("loja-casa-prova")
        tela.onNodeWithText("Comprar").performClick()
        denovo("loja-casa-comprada", 600)
        assertEquals(listOf("comprar quintal", "morar quintal"), feitos)
        tela.onNodeWithText("Morando aqui").assertExists()
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun baixa() {
        foto("loja-baixa") { Loja(ana) }
        tocar("Roupas")
        tela.mainClock.advanceTimeBy(300)
        tocar("Laço")
        denovo("loja-baixa")
    }

    private val agora = ZonedDateTime.parse("2026-12-23T15:00:00-03:00").toInstant().toEpochMilli()
    private val bilhetes = listOf(
        Recado("3", "ana", "Deixei chocolate na gaveta de cima, não conta pra ninguém", agora, false),
        Recado("4", "beto", "Cheguei", agora - 1_800_000, false),
        Recado("2", "beto", "Saudade", agora - 3_600_000, true),
        Recado("1", "ana", "Cheguei bem", agora - 90_000_000, true),
    )
    private val mandados = mutableListOf<String>()
    private var saidas = 0

    @Composable
    private fun Recados(s: Sessao.Juntos, lista: List<Recado>) =
        RecadoConteudo(
            s, lista, mapOf(Lugar.CABECA to "laco"), { _, texto -> mandados += texto }, { saidas++ },
            fechados = lista.fechados(s, emptySet()),
        )

    @Test fun recado() {
        foto("recado-cheio") { Recados(ana, bilhetes) }
        tela.onNodeWithText("Te amo").performClick()
        denovo("recado-escrito")
        tela.onNodeWithText("Mandar").performClick()
        denovo("recado-dobrando", 330)
        denovo("recado-voando", 560)
        denovo("recado-na-boca", 450)
        denovo("recado-correndo", 800)
        tela.mainClock.advanceTimeBy(2_000)
        assertEquals(listOf("Te amo"), mandados)
        assertEquals(1, saidas)
    }

    @Test fun recadoVazio() {
        foto("recado-vazio-roxo", Paleta.ROXO) { Recados(beto, emptyList()) }
        tela.onNodeWithContentDescription("Seu recado")
            .performTextInput("Passei no mercado e trouxe aquele queijo que você gosta, mais pão quentinho. Chego em vinte minutos, põe a água do café pra ferver!")
        denovo("recado-comprido")
    }
}
