package com.victormenegate.ninho

import android.animation.ValueAnimator
import androidx.compose.runtime.Recomposer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.brincar.BanhoConteudo
import com.victormenegate.ninho.filhote.brincar.Licao
import com.victormenegate.ninho.filhote.brincar.Palco
import com.victormenegate.ninho.filhote.brincar.TesouroConteudo
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter

/** O que muda a cada quadro é redesenhado, e não recomposto: é o que separa o dedo da figura num celular comum. */
class QuadrosTest : Fotos() {
    private val agora = 1_766_512_800_000
    private val filhote = Filhote("Golden", 0, 105, emptyMap(), tem = setOf("sala", "quintal"))

    /** Um segundo de dedo andando em [onde], e quantas vezes a tela se refez. */
    private fun arrastar(onde: String, ponto: TouchInjectionScope.(Int) -> Offset): Long {
        val no = tela.onNodeWithContentDescription(onde)
        no.performTouchInput { down(ponto(0)); moveTo(ponto(1)) }
        tela.mainClock.advanceTimeBy(200)
        val antes = refeitas()
        for (i in 2..62) {
            no.performTouchInput { moveTo(ponto(i)) }
            tela.mainClock.advanceTimeByFrame()
        }
        return refeitas() - antes
    }

    private fun refeitas() = Recomposer.runningRecomposers.value.sumOf { it.changeCount }

    @Test fun `farejar nao refaz a tela a cada quadro`() {
        montar { TesouroConteudo(ana, filhote, Contrato.de(LocalContext.current), agora, {}, { error("") }, {}, {}, ensinar = false) }
        tela.mainClock.advanceTimeBy(900)
        val vezes = arrastar("Guiar o faro") { Offset(width * (.3f + it * .003f), height * .8f) }
        assertTrue("$vezes vezes", vezes < 20)
    }

    @Test fun `esfregar nao refaz a tela a cada movimento`() {
        montar { BanhoConteudo(filhote, Contrato.de(LocalContext.current), agora, 42, { error("") }, aoVoltar = {}, ensinar = false) }
        tela.mainClock.advanceTimeBy(900)
        val vezes = arrastar("Golden") { Offset(width * (.3f + it * .003f), height * .7f) }
        assertTrue("$vezes vezes", vezes < 20)
    }

    /** Com "Remover animações" a volta da mão dura zero: ela correria para o fim a cada quadro. */
    @Test fun `sem animacoes a licao fica parada no meio do gesto`() {
        ReflectionHelpers.callStaticMethod<Unit>(ValueAnimator::class.java, "setDurationScale", ClassParameter.from(Float::class.java, 0f))
        montar { Licao("sentar", Palco(Offset(100f, 400f), 600f)) }
        fun quadro(): IntArray {
            tela.mainClock.advanceTimeBy(500)
            return tela.onRoot().captureToImage().let { foto -> IntArray(foto.width * foto.height).also(foto::readPixels) }
        }
        val um = quadro()
        assertTrue("nada na tela", um.any { it != um[0] })
        assertArrayEquals(um, quadro())
    }
}
