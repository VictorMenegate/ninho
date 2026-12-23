package com.victormenegate.ninho

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.pedidos.Acoes
import com.victormenegate.ninho.pedidos.Estado
import com.victormenegate.ninho.pedidos.Guardado
import com.victormenegate.ninho.pedidos.NovoPedido
import com.victormenegate.ninho.pedidos.NovoVale
import com.victormenegate.ninho.pedidos.Pedido
import com.victormenegate.ninho.pedidos.PedidosConteudo
import com.victormenegate.ninho.pedidos.Vale
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.pecas.BarraDeBaixo
import com.victormenegate.ninho.tela.pecas.ConteudoDaFolha
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config

class PedidosFotos : Fotos() {
    private val feitas = mutableListOf<String>()
    private val acoes = Acoes(
        fazer = { feitas += "fazer $it" },
        confirmar = { id, ok -> feitas += "confirmar $id $ok" },
        comprar = { feitas += "comprar $it" },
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
        Guardado("h", "x", "beto", "ana", "Sem louça hoje", 25, usado = true),
    )

    @Composable
    private fun Tela(s: Sessao.Juntos, p: List<Pedido> = pedidos, v: List<Vale> = vales, g: List<Guardado> = guardados) =
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) { PedidosConteudo(s, p, v, g, acoes) }
            BarraDeBaixo(Rota.PEDIDOS, {})
        }

    @Test fun cheio() {
        foto("pedidos-cheio") { Tela(ana) }
        tela.onNodeWithText("Confirmar").performClick()
        denovo("pedidos-confirmando", 800)
        assertEquals(listOf("confirmar 2 true"), feitas)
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

    @Test fun novoPedido() = foto("pedidos-novo") { Folha { ConteudoDaFolha("Pedir a Beto") { NovoPedido { _, _ -> } } } }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun novoVale() = foto("vales-novo-baixo", Paleta.ROXO) { Folha { ConteudoDaFolha("Criar vale") { NovoVale { _, _ -> } } } }
}
