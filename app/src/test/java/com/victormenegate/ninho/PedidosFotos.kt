package com.victormenegate.ninho

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.pedidos.Acoes
import com.victormenegate.ninho.pedidos.Estado
import com.victormenegate.ninho.pedidos.Guardado
import com.victormenegate.ninho.pedidos.NovoPedido
import com.victormenegate.ninho.pedidos.NovoVale
import com.victormenegate.ninho.pedidos.Pedido
import com.victormenegate.ninho.pedidos.PedidosConteudo
import com.victormenegate.ninho.pedidos.Repete
import com.victormenegate.ninho.pedidos.Uso
import com.victormenegate.ninho.pedidos.Vale
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.pecas.BarraDeBaixo
import com.victormenegate.ninho.tela.pecas.ConteudoDaFolha
import com.victormenegate.ninho.tela.pecas.lembrarTarefa
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config

private val HOJE = LocalDate.of(2026, 12, 23)

class PedidosFotos : Fotos() {
    private val feitas = mutableListOf<String>()
    private val acoes = Acoes(
        fazer = { feitas += "fazer $it" },
        confirmar = { id, ok -> feitas += "confirmar $id $ok" },
        comprar = { feitas += "comprar $it" },
        cumprir = { feitas += "cumprir $it" },
    )

    private val pedidos = listOf(
        Pedido("1", "beto", "ana", "Buscar o bolo", 10),
        Pedido("2", "ana", "beto", "Lavar a louça", 5, Estado.FEITO),
        Pedido("3", "ana", "beto", "Passar no mercado e trazer tudo da lista que está na geladeira", 20),
        Pedido("4", "beto", "ana", "Regar as plantas", 5, Estado.FEITO),
        Pedido("5", "beto", "ana", "Fazer um café", 5, Estado.CONFIRMADO),
    )
    private val vales = listOf(
        Vale("m", "beto", "Massagem", 30),
        Vale("f", "beto", "Escolher o filme", 10),
        Vale("j", "beto", "Jantar especial feito por mim com direito a sobremesa", 120),
        Vale("c", "ana", "Café na cama", 40),
    )
    private val guardados = listOf(
        Guardado("g", "f", "beto", "ana", "Escolher o filme", 10),
        Guardado("k", "c", "ana", "beto", "Café na cama", 40, Uso.COBRADO),
        Guardado("h", "x", "beto", "ana", "Sem louça hoje", 25, Uso.CUMPRIDO),
    )

    @Composable
    private fun Tela(s: Sessao.Juntos, p: List<Pedido> = pedidos, v: List<Vale> = vales, g: List<Guardado> = guardados) =
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) { PedidosConteudo(s, p, v, g, acoes, hoje = HOJE) }
            BarraDeBaixo(Rota.PEDIDOS, {})
        }

    @Test fun cheio() {
        foto("pedidos-cheio") { Tela(ana) }
        tela.onNodeWithText("Confirmar").performClick()
        denovo("pedidos-confirmando", 800)
        assertEquals(listOf("confirmar 2 true"), feitas)
        tela.onAllNodesWithText("Fiz!")[0].performClick()
        denovo("pedidos-cumprindo")
        assertEquals("cumprir k", feitas.last())
    }

    /** Só o que espera pela outra pessoa, com o histórico aberto, numa tela estreita. */
    @Config(qualifiers = "w360dp-h1000dp-xhdpi")
    @Test fun esperando() {
        foto("pedidos-esperando") {
            Tela(
                ana,
                listOf(
                    Pedido("3", "ana", "beto", "Passar no mercado e trazer tudo da lista que está na geladeira", 20),
                    Pedido("6", "ana", "beto", "Me ligar", 5, devolvido = true),
                    Pedido("4", "beto", "ana", "Regar as plantas", 5, Estado.FEITO),
                    Pedido("5", "beto", "ana", "Fazer um café", 5, Estado.CONFIRMADO),
                ),
            )
        }
        tela.onNodeWithText("Feitos (1)").performClick()
        denovo("pedidos-esperando", 700)
    }

    /** O que eu fiz foi confirmado: a festa é aqui, não só no celular de quem confirmou. */
    @Test fun ganhei() {
        var visto = 0L
        foto("pedidos-ganhei", depoisMs = 650) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) {
                    var ate by remember { mutableLongStateOf(100L) }
                    PedidosConteudo(
                        ana,
                        listOf(
                            Pedido("5", "beto", "ana", "Fazer um café", 5, Estado.CONFIRMADO, confirmadoEm = 200),
                            Pedido("6", "beto", "ana", "Buscar o bolo", 10, Estado.CONFIRMADO, confirmadoEm = 300),
                            Pedido("7", "beto", "ana", "Lavar a louça", 10, Estado.CONFIRMADO, confirmadoEm = 90),
                            Pedido("8", "ana", "beto", "Comprar pão", 5, Estado.CONFIRMADO, confirmadoEm = 400),
                        ),
                        vales, guardados.take(1), acoes, vistoAte = ate, aoVerGanhos = { ate = it; visto = it },
                    )
                }
                BarraDeBaixo(Rota.PEDIDOS, {})
            }
        }
        tela.onNodeWithText("+15 ossinhos!").assertExists()
        denovo("pedidos-ganhei-depois", 2_500)
        assertEquals(300L, visto)
    }

    @Test fun emDia() = foto("pedidos-em-dia-roxo", Paleta.ROXO) {
        Tela(
            beto,
            listOf(Pedido("3", "beto", "ana", "Me ligar", 5), Pedido("5", "beto", "ana", "Fazer um café", 5, Estado.CONFIRMADO)),
            emptyList(), emptyList(),
        )
    }

    /** Um pedido só não pode deixar a tela mais pobre que a vazia: dá para devolver outro com um toque. */
    @Test fun umSo() {
        foto("pedidos-um-so") { Tela(ana, listOf(pedidos[0]), emptyList(), emptyList()) }
        tela.onNodeWithText("Que tal pedir?").assertExists()
        // O que a outra pessoa acabou de pedir não é ideia para pedir de volta.
        tela.onAllNodesWithText("Buscar o bolo").assertCountEquals(1)
    }

    @Test fun vazio() = foto("pedidos-vazio-roxo", Paleta.ROXO) { Tela(beto, emptyList(), emptyList(), emptyList()) }

    @Test fun vales() {
        foto("vales-cheio") { Tela(ana) }
        tela.onNodeWithText("Vales").performClick()
        denovo("vales-cheio", 700)
        tela.onNodeWithContentDescription("Trocar por 30 ossinhos").performClick()
        tela.mainClock.advanceTimeBy(900)
        tela.onNodeWithText("Trocar").performClick()
        denovo("vales-comprado", 900)
        assertEquals(listOf("comprar m"), feitas)
    }

    @Test fun valesVazio() {
        foto("vales-vazio") { Tela(ana, emptyList(), emptyList(), emptyList()) }
        tela.onNodeWithText("Vales").performClick()
        denovo("vales-vazio", 700)
    }

    @Composable
    private fun Folha(conteudo: @Composable () -> Unit) =
        Box(Modifier.fillMaxSize().background(Color(0x99000000)), Alignment.BottomCenter) {
            Box(Modifier.background(Color.White)) { conteudo() }
        }

    @Test fun novoPedido() = foto("pedidos-novo") { Folha { ConteudoDaFolha("Pedir a Beto") { NovoPedido(ana, "", lembrarTarefa()) { _, _, _, _ -> } } } }

    @Composable
    private fun LetraGrande(conteudo: @Composable () -> Unit) =
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f), conteudo)

    /** Um que se repete em cada lugar da lista, e os próximos deles à parte. */
    private val repetidos = listOf(
        Pedido("1", "beto", "ana", "Molhar as plantas", 5, repete = Repete.DIA, valeDe = HOJE.minusDays(2)),
        Pedido("2", "ana", "beto", "Lavar o carro", 20, Estado.FEITO, repete = Repete.SEMANA, valeDe = HOJE),
        Pedido("3", "ana", "beto", "Passar no mercado e trazer tudo da lista que está na geladeira", 20, repete = Repete.SEMANA, valeDe = HOJE),
        Pedido("4", "beto", "ana", "Lavar a louça", 5, repete = Repete.DIA, valeDe = HOJE.plusDays(1)),
        Pedido("5", "ana", "beto", "Levar o lixo reciclável até o ponto de coleta do bairro", 10, repete = Repete.SEMANA, valeDe = HOJE.plusDays(5)),
    )

    @Config(qualifiers = "w390dp-h1160dp-xhdpi")
    @Test fun repetidos() = foto("pedidos-repetidos") { Tela(ana, repetidos, emptyList(), emptyList()) }

    @Config(qualifiers = "w360dp-h1400dp-xhdpi")
    @Test fun repetidosLetraGrande() = foto("pedidos-repetidos-letra-grande", Paleta.ROXO) { LetraGrande { Tela(beto, repetidos, emptyList(), emptyList()) } }

    /** Feito o de hoje, só o de amanhã resta: a tela está em dia. */
    @Test fun soDepois() = foto("pedidos-so-depois") { Tela(ana, repetidos.takeLast(2), emptyList(), emptyList()) }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun novoPedidoBaixo() = foto("pedidos-novo-baixo", Paleta.ROXO) {
        LetraGrande { Folha { ConteudoDaFolha("Pedir a Ana") { NovoPedido(beto, "Comprar pão", lembrarTarefa()) { _, _, _, _ -> } } } }
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun novoVale() = foto("vales-novo-baixo", Paleta.ROXO) { Folha { ConteudoDaFolha("Criar vale") { NovoVale("", lembrarTarefa()) { _, _ -> } } } }
}
