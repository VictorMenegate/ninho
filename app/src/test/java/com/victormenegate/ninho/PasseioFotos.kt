package com.victormenegate.ninho

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.brincar.Achado
import com.victormenegate.ninho.filhote.brincar.PasseioConteudo
import com.victormenegate.ninho.filhote.brincar.gerarTrilha
import com.victormenegate.ninho.tela.Paleta
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config

class PasseioFotos : Fotos() {
    private var premios = 0

    @Composable
    private fun Passeio() = PasseioConteudo(
        Filhote(nome = "Golden", nasceu = 0, xp = 105, necessidades = emptyMap()),
        Contrato.de(LocalContext.current), semente = 3,
        cuidar = { premios++; Premio(15, 5, subiu = false, aprendeu = false) },
        voltar = {}, outraVez = {},
    )

    /** O passeio inteiro: parado, correndo, pulando, sujo e chegando, com um prêmio só. */
    @Test fun inteiro() {
        foto("passeio-antes") { Passeio() }
        tela.onNodeWithText("Vamos!").performClick()
        denovo("passeio-correndo", 2_000)
        // Sem pular, ele pisa na primeira poça.
        val poca = gerarTrilha(3).coisas.first { it.tipo == Achado.POCA }
        val pisa = ((poca.x - poca.largura / 2 - 10) / 140 * 1000).toLong()
        denovo("passeio-splash", pisa - 2_000 + 350)
        val pular = tela.onNodeWithContentDescription("Pular")
        pular.performTouchInput { down(center) }
        denovo("passeio-pulo", 330)
        pular.performTouchInput { up() }
        tela.mainClock.advanceTimeBy(36_000)
        denovo("passeio-chegada", 2_500)
        assertEquals(1, premios)
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun baixa() {
        foto("passeio-baixa", Paleta.ROXO) { Passeio() }
        tela.onNodeWithText("Vamos!").performClick()
        tela.mainClock.advanceTimeBy(43_000)
        denovo("passeio-baixa-chegada", 2_500)
    }
}
