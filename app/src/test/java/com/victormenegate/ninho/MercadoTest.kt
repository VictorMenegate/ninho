package com.victormenegate.ninho

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import com.victormenegate.ninho.mercado.Item
import com.victormenegate.ninho.mercado.MercadoConteudo
import com.victormenegate.ninho.mercado.faltando
import com.victormenegate.ninho.mercado.noCarrinho
import com.victormenegate.ninho.tela.Paleta
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config

class MercadoTest : Fotos() {
    private var itens by mutableStateOf(emptyList<Item>())
    private val limpos = mutableListOf<List<String>>()

    private fun abrir(nome: String, cor: Paleta = Paleta.AZUL, letra: Float = 1f) = foto(nome, cor) {
        val eu = if (cor == Paleta.AZUL) ana else beto
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, letra)) {
            MercadoConteudo(
                eu, itens,
                aoPor = { itens = itens + Item("${itens.size}", it, em = itens.size.toLong()) },
                aoPegar = { id, pego -> itens = itens.map { if (it.id == id) it.copy(pegoPor = eu.uid.takeIf { pego }) else it } },
                aoLimpar = { ids -> limpos += ids; itens = itens.filter { it.id !in ids } },
            )
        }
    }

    /** Um quadro antes, para a tela já ter visto o toque ou a mudança quando o relógio correr. */
    private fun passar(ms: Long = 700) {
        tela.mainClock.advanceTimeByFrame()
        tela.waitForIdle()
        tela.mainClock.advanceTimeBy(ms)
    }

    private fun tocar(texto: String) {
        tela.onNodeWithText(texto).performClick()
        passar(0)
    }

    private val cheia = listOf(
        "Arroz", "Tomate", "Detergente", "Iogurte de morango daquele potinho pequeno que vem com quatro", "Café", "Banana", "Queijo",
    ).mapIndexed { i, nome -> Item("$i", nome, em = i.toLong()) } +
        listOf(Item("p", "Pão", "ana", 20), Item("l", "Leite", "beto", 21), Item("o", "Ovos", "beto", 22))

    @Test fun `o novo entra no alto, e o carrinho fica separado`() {
        assertEquals(listOf("Queijo", "Banana", "Café"), cheia.faltando().map { it.texto }.take(3))
        assertEquals(listOf("Ovos", "Leite", "Pão"), cheia.noCarrinho().map { it.texto })
    }

    @Test fun `escrever e confirmar poe na lista, e o campo continua pronto para o proximo`() {
        abrir("mercado-vazio")
        tela.onNodeWithContentDescription("Pôr na lista").assertIsNotEnabled()
        val campo = tela.onNode(hasSetTextAction())
        for (um in listOf("Arroz", "  ", "Feijão ")) {
            campo.performTextInput(um)
            campo.performImeAction()
            passar(100)
        }
        campo.assertIsFocused()
        assertEquals(listOf("Arroz", "Feijão"), itens.map { it.texto })
    }

    @Test fun `ideia de um toque`() {
        abrir("mercado-vazio-roxo", Paleta.ROXO)
        tocar("Café")
        passar()
        assertEquals(listOf("Café"), itens.map { it.texto })
        tela.onNodeWithText("O que falta em casa?").assertDoesNotExist()
    }

    @Test fun `tocar poe no carrinho e tocar de novo devolve`() {
        itens = cheia
        abrir("mercado-cheio")
        tocar("Tomate")
        denovo("mercado-pegando", 180)
        assertEquals("ana", itens.first { it.texto == "Tomate" }.pegoPor)
        denovo("mercado-pego", 900)
        tocar("Pão")
        passar()
        assertEquals(null, itens.first { it.texto == "Pão" }.pegoPor)
    }

    @Test fun `limpar apaga so o que ficou no carrinho, e da para desfazer`() {
        itens = cheia
        abrir("mercado-cheio-roxo", Paleta.ROXO)
        tocar("Limpar")
        denovo("mercado-limpando", 600)
        tela.onNodeWithText("Ovos").assertDoesNotExist()
        tocar("Desfazer")
        passar(6_000)
        assertEquals(emptyList<List<String>>(), limpos)
        tela.onNodeWithText("Ovos").assertExists()

        tocar("Limpar")
        passar(1_000)
        // A outra pessoa devolve o leite antes de o prazo acabar.
        itens = itens.map { if (it.id == "l") it.copy(pegoPor = null) else it }
        passar(5_000)
        assertEquals(listOf(listOf("o", "p")), limpos)
    }

    @Test fun `tudo no carrinho`() {
        itens = cheia.takeLast(3)
        abrir("mercado-tudo-pego")
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun pequena() {
        itens = cheia
        abrir("mercado-pequeno", Paleta.ROXO, 1.3f)
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun vaziaPequena() = abrir("mercado-vazio-pequeno", letra = 1.3f)
}
