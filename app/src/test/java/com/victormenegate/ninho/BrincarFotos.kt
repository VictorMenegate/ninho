package com.victormenegate.ninho

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.brincar.CaboConteudo
import com.victormenegate.ninho.filhote.brincar.espirro
import com.victormenegate.ninho.filhote.brincar.naFrente
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Paleta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

/** O cabo de guerra jogado do começo ao fim. */
class BrincarFotos : Fotos() {
    private val agora = 1_800_000_000_000
    private var cuidados = 0
    private val premio = Premio(6, 2, subiu = false, aprendeu = false)
    private val filhote = Filhote("Golden", 0, 105, emptyMap(), tem = setOf("sala", "quintal"))
    private val vestido = filhote.copy(vestindo = mapOf(Lugar.CABECA to "festa", Lugar.PESCOCO to "bandana-roxa"))

    @Composable
    private fun CaboDeGuerra(f: Filhote = filhote, s: Sessao.Juntos = ana, semente: Int = 4, ensinar: Boolean = false) =
        CaboConteudo(s, f, Contrato.de(LocalContext.current), agora, {}, { cuidados++; premio }, semente = semente, ensinar = ensinar)

    private fun passar(ms: Long) = tela.mainClock.advanceTimeBy(ms)
    private val corda get() = tela.onNodeWithContentDescription("Puxar a corda")
    private fun diz(texto: String) = tela.onAllNodesWithText(texto).fetchSemanticsNodes().isNotEmpty()

    private val temCorda get() = tela.onAllNodesWithContentDescription("Puxar a corda").fetchSemanticsNodes().isNotEmpty()

    private fun puxar() {
        corda.performTouchInput { down(Offset(width * .35f, height * .85f)) }
        for (i in 1..5) {
            // A partida acabou no meio do puxão: solta o dedo, que o de agora é outro toque.
            if (!temCorda) {
                tela.onRoot().performTouchInput { up() }
                return
            }
            corda.performTouchInput { moveBy(Offset(width * .08f, 0f)) }
            passar(32)
        }
        tela.onRoot().performTouchInput { up() }
        passar(64)
    }

    /** Joga bem até aparecer o [texto]: puxa, e quando é para segurar, segura. */
    private fun jogarAte(texto: String) {
        var vezes = 0
        while (!diz(texto)) {
            check(vezes++ < 400) { "não apareceu $texto" }
            if (diz("Segure!")) {
                corda.performTouchInput { down(center) }
                while (diz("Segure!")) passar(32)
                corda.performTouchInput { up() }
            } else if (temCorda) puxar() else passar(64)
        }
    }

    private fun esperar(ate: () -> Boolean) {
        var quadros = 0
        while (!ate() && quadros++ < 1_500) passar(16)
        assertTrue("não chegou", ate())
    }

    @Test fun `o leitor de tela sabe quem esta ganhando`() {
        assertEquals(listOf("Ele na frente", "Empatados", "Você na frente"), listOf(-.4f, .1f, .4f).map(::naFrente))
    }

    @Test fun cabo() {
        foto("cabo-dica") { CaboDeGuerra(ensinar = true) }
        repeat(3) { puxar() }
        denovo("cabo-puxando", 0)
        jogarAte("Segure!")
        corda.performTouchInput { down(center) }
        passar(900)
        denovo("cabo-segurando", 300)
        while (diz("Segure!")) passar(16)
        corda.performTouchInput { up() }
        denovo("cabo-aguentou", 150)
        jogarAte("Agora!")
        puxar()
        denovo("cabo-passarinho", 250)
        jogarAte("Você ganhou!")
        denovo("cabo-ganhou", 500)
        denovo("cabo-sacode", 1_050)
        esperar { diz("Mais forte!") }
        denovo("cabo-de-volta", 100)
        assertEquals(0, cuidados)
        jogarAte("Você ganhou!")
        esperar { diz("Última!") }
        jogarAte("Você ganhou!")
        esperar { cuidados == 1 }
        denovo("cabo-fim", 3_400)
        tela.onNodeWithText("De novo").performClick()
        passar(400)
        assertTrue(diz("Puxe!"))
        assertEquals(1, tela.onAllNodesWithContentDescription("Força, 0 a 0").fetchSemanticsNodes().size)
    }

    /** Quem não segura perde: ele dá a volta da vitória e a mão fica na neve. */
    @Test fun caboEle() {
        foto("cabo-roxo", Paleta.ROXO) { CaboDeGuerra(vestido, beto) }
        corda.performTouchInput { down(center); up() }
        esperar { diz("Segure!") }
        passar(900)
        puxar()
        denovo("cabo-escorregou", 0)
        esperar { diz("Ele ganhou!") }
        denovo("cabo-ele-ganhou", 450)
        denovo("cabo-ele-voltando", 1_100)
        repeat(2) {
            esperar { diz(if (it == 0) "Mais forte!" else "Última!") }
            corda.performTouchInput { down(center); up() }
            esperar { diz("Ele ganhou!") }
        }
        esperar { cuidados == 1 }
        denovo("cabo-ele-fim", 3_400)
    }

    @Test fun caboEspirro() {
        val semente = (0..200).first { espirro(it) == 1 }
        montar { CaboDeGuerra(semente = semente) }
        passar(500)
        jogarAte("Você ganhou!")
        esperar { diz("Mais forte!") }
        // Só segura: a queda vai longe o bastante para o espirro chegar.
        corda.performTouchInput { down(center); moveBy(Offset(60f, 0f)) }
        esperar { diz("Saúde!") }
        denovo("cabo-espirro", 120)
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi", fontScale = 1.3f)
    @Test fun caboBaixo() {
        foto("cabo-baixo") { CaboDeGuerra(vestido, ensinar = true) }
        jogarAte("Você ganhou!")
        denovo("cabo-baixo-ganhou", 400)
    }

    @Config(qualifiers = "w900dp-h700dp-xhdpi")
    @Test fun caboLargo() = foto("cabo-largo") { CaboDeGuerra(vestido) }
}
