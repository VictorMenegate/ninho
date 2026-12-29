package com.victormenegate.ninho

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.ninho.Lar
import com.victormenegate.ninho.foto.Cena
import com.victormenegate.ninho.foto.Enquadre
import com.victormenegate.ninho.foto.Moldura
import com.victormenegate.ninho.foto.PoseDaFoto
import com.victormenegate.ninho.loja.GanharMais
import com.victormenegate.ninho.loja.LojaConteudo
import com.victormenegate.ninho.loja.Prova
import com.victormenegate.ninho.loja.lerMiniaturas
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.pedidos.Pedido
import com.victormenegate.ninho.recados.Recado
import com.victormenegate.ninho.recados.RecadoConteudo
import com.victormenegate.ninho.recados.fechados
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.pecas.ConteudoDaFolha
import java.time.LocalDate
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

class LojaFotos : Fotos() {
    private val feitos = mutableListOf<String>()
    private val abertas = mutableListOf<Rota>()
    private var filhote by mutableStateOf(
        Filhote(
            nome = "Golden", nasceu = 0, xp = 105, necessidades = emptyMap(),
            mochila = mapOf("biscoito" to 3, "bolo" to 1), tem = setOf("sala", "laco", "gravata"),
            vestindo = mapOf(Lugar.PESCOCO to "gravata"),
        ),
    )

    @Composable
    private fun Loja(s: Sessao.Juntos, inicio: Prova = Prova()) =
        LojaConteudo(
            s, filhote, Contrato.de(LocalContext.current), agora, hoje,
            comprar = { feitos += "comprar $it" },
            vestir = { lugar, item ->
                feitos += "vestir $item"
                filhote = filhote.copy(tem = filhote.tem + item!!, vestindo = filhote.vestindo + (lugar to item))
            },
            morar = {
                feitos += "morar $it"
                filhote = filhote.copy(tem = filhote.tem + it, cenario = it)
            },
            abrir = { abertas += it }, aoVoltar = {}, inicio = inicio,
        )

    private fun tocar(descricao: String) = tela.onNodeWithContentDescription(descricao).performClick()

    @Test fun abertaNaComidaQueFaltou() {
        foto("loja-faltou") { Loja(ana, Prova(item = "cenoura")) }
        tela.onNodeWithText("Comprar").assertExists()
    }

    @Test fun comidas() {
        foto("loja-comidas") { Loja(ana) }
        tocar("Biscoito")
        denovo("loja-comida-escolhida")
        tela.onNodeWithText("Comprar").performClick()
        denovo("loja-comprou", 600)
        assertEquals(listOf("comprar biscoito"), feitos)
        tela.onNodeWithText("Dar").performClick()
        assertEquals(listOf(Rota.COMER), abertas)
    }

    @Test fun roupas() {
        foto("loja-roupas", Paleta.ROXO) { Loja(beto) }
        tocar("Roupas")
        denovo("loja-roupas", 300)
        tocar("Coroa")
        denovo("loja-prova-roxo")
        tela.onNodeWithText("Ganhar mais").performClick()
        tela.mainClock.advanceTimeBy(800)
        // Abre ali mesmo o que dá ossinho; truque não dá.
        assertEquals(emptyList<Rota>(), abertas)
        tela.onNodeWithContentDescription("Truques").assertDoesNotExist()
        tela.onNodeWithContentDescription("Bolinha").performClick()
        assertEquals(listOf(Rota.BOLINHA), abertas)
    }

    /** De volta da brincadeira, a peça que ela queria continua escolhida. */
    @Test fun `quem sai para ganhar ossinho volta para a mesma peca`() {
        val estado = SairEVoltar(tela)
        montar { estado.Guardando { Loja(ana) } }
        tocar("Roupas")
        tela.mainClock.advanceTimeBy(300)
        tocar("Coroa")
        tela.mainClock.advanceTimeBy(300)
        estado.agora()
        tela.mainClock.advanceTimeBy(300)
        tela.onNodeWithText("Ganhar mais").assertExists()
        tela.onNodeWithText("faltam 18").assertExists()
    }

    /** Saiu da loja para dar o biscoito, faltou bolo, e a loja abre de novo: no bolo, com o preço dele. */
    @Test fun `aberta atras de uma comida, a loja larga a peca de antes`() {
        var inicio by mutableStateOf(Prova())
        val estado = SairEVoltar(tela)
        montar { estado.Guardando { Loja(ana, inicio) } }
        tocar("Biscoito")
        tela.mainClock.advanceTimeBy(300)
        estado.agora { inicio = Prova(item = "bolo") }
        tela.mainClock.advanceTimeBy(300)
        tela.onNodeWithContentDescription("Biscoito").assertIsNotSelected()
        tela.onNodeWithContentDescription("Bolo").assertIsSelected()
    }

    @Test fun ganhar() {
        foto("loja-ganhar") {
            Box(Modifier.background(Color.White)) {
                ConteudoDaFolha("Ganhar mais") {
                    GanharMais(
                        ana, filhote.jaGanhou(ana, agora, "banho", "bolinha"),
                        Contrato.de(LocalContext.current), agora, hoje, Pedido("p", "beto", "ana", "Lavar a louça", 10),
                    ) { abertas += it }
                }
            }
        }
        tela.onNodeWithText("Lavar a louça").performClick()
        assertEquals(listOf(Rota.PEDIDOS), abertas)
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun `o programa a dois fica na folha ate render`() {
        var ela by mutableStateOf(ana)
        foto("loja-ganhar-programa") {
            Box(Modifier.background(Color.White)) {
                ConteudoDaFolha("Ganhar mais") { GanharMais(ela, filhote, Contrato.de(LocalContext.current), agora, hoje, null) { abertas += it } }
            }
        }
        tela.onNodeWithText("Fazer juntos").performClick()
        assertEquals(listOf(Rota.NOSSO), abertas)
        tela.runOnIdle { ela = ana.copy(ultimoPrograma = hoje) }
        tela.mainClock.advanceTimeBy(300)
        tela.onNodeWithText("Fazer juntos").assertDoesNotExist()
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
        tocar("Comidas")
        tela.mainClock.advanceTimeBy(300)
        tocar("Biscoito")
        denovo("loja-baixa-comida")
    }

    @Config(qualifiers = "w360dp-h740dp-xhdpi")
    @Test fun letraGrande() {
        var ossinhos by mutableIntStateOf(2)
        foto("loja-letra-grande") {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) { Loja(ana.copy(ossinhos = ossinhos)) }
        }
        tocar("Biscoito")
        denovo("loja-letra-grande")
        fun cabe(texto: String) {
            val textos = mutableListOf<TextLayoutResult>()
            tela.onNodeWithText(texto, useUnmergedTree = true).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { ver -> ver(textos) }
            assertEquals(texto, false, textos.single().hasVisualOverflow)
        }
        listOf("Dar", "Ganhar mais").forEach(::cabe)
        ossinhos = 42
        denovo("loja-letra-grande-comprar")
        listOf("Dar", "Comprar").forEach(::cabe)
    }

    private val hoje = LocalDate.of(2026, 12, 23)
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
        denovo("recado-voando", 400)
        denovo("recado-na-boca", 350)
        denovo("recado-correndo", 500)
        denovo("recado-chegando", 560)
        denovo("recado-entregando", 460)
        denovo("recado-foi", 280)
        tela.mainClock.advanceTimeBy(1_000)
        assertEquals(listOf("Te amo"), mandados)
        assertEquals(1, saidas)
    }

    private fun polaroide(legenda: String, pose: PoseDaFoto, moldura: Moldura, cor: Paleta) = Cena(
        Lar("praia"), mapOf(Lugar.CABECA to "coroa"), pose, Enquadre(), moldura, legenda, hoje, cor, if (cor == Paleta.AZUL) Paleta.ROXO else Paleta.AZUL,
    )

    @Test fun recadoComFoto() {
        val lista = listOf(
            Recado("7", "beto", "", agora, false, polaroide("Saudade de vocês", PoseDaFoto.PATA, Moldura.CORACOES, Paleta.ROXO)),
            Recado("6", "ana", "", agora - 600_000, true, polaroide("Nosso bebê", PoseDaFoto.CONTENTE, Moldura.METADES, Paleta.AZUL)),
        ) + bilhetes.takeLast(2)
        foto("recado-foto") { Recados(ana, lista) }
        fun revelar(nome: String) {
            Thread.sleep(1_200)
            tela.waitForIdle()
            denovo(nome, 900)
        }
        revelar("recado-foto")
        tela.onNodeWithText("Foto nova").performClick()
        tela.mainClock.advanceTimeBy(600)
        revelar("recado-foto-aberta")
        tela.onNodeWithText("Responder").assertExists()
        tela.onNodeWithText("Fechar").performClick()
        tela.mainClock.advanceTimeBy(600)
        // A que eu mandei abre de novo, sem ter a quem responder.
        tela.onNodeWithContentDescription("Foto: Nosso bebê", useUnmergedTree = true).performClick()
        tela.mainClock.advanceTimeBy(600)
        revelar("recado-foto-minha")
        tela.onNodeWithText("Para Beto").assertExists()
        tela.onNodeWithText("Responder").assertDoesNotExist()
    }

    /** O que sobra de um celular pequeno com a barra de três botões: a foto encolhe e os botões ficam inteiros. */
    @Config(qualifiers = "w360dp-h568dp-xhdpi")
    @Test fun recadoComFotoEmTelaBaixa() {
        foto("recado-foto-baixa") { Recados(ana, listOf(Recado("7", "beto", "", agora, false, polaroide("Saudade", PoseDaFoto.PATA, Moldura.CORACOES, Paleta.ROXO)))) }
        tela.onNodeWithText("Foto nova").performClick()
        tela.mainClock.advanceTimeBy(600)
        Thread.sleep(1_200)
        tela.waitForIdle()
        denovo("recado-foto-baixa", 900)
        assertTrue("${tela.onNodeWithText("Fechar").getUnclippedBoundsInRoot()}", tela.onNodeWithText("Fechar").getUnclippedBoundsInRoot().bottom <= 568.dp)
    }

    @Test fun recadoVazio() {
        foto("recado-vazio-roxo", Paleta.ROXO) { Recados(beto, emptyList()) }
        tela.onNodeWithContentDescription("Seu recado")
            .performTextInput("Passei no mercado e trouxe aquele queijo que você gosta, mais pão quentinho. Chego em vinte minutos, põe a água do café pra ferver!")
        denovo("recado-comprido")
    }
}
