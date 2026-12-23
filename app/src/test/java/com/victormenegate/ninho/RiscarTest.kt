package com.victormenegate.ninho

import android.app.Application
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import com.victormenegate.ninho.desenho.Carimbo
import com.victormenegate.ninho.desenho.DesenharConteudo
import com.victormenegate.ninho.desenho.Rascunho
import com.victormenegate.ninho.tela.TemaNinho
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w411dp-h891dp-xhdpi", application = Application::class)
class RiscarTest {
    @get:Rule val tela = createComposeRule()

    private val r = Rascunho()
    private var saiu = 0
    private lateinit var voltar: OnBackPressedDispatcher
    private val folha get() = tela.onNodeWithContentDescription("Folha de desenho")

    @Before fun abrir() {
        tela.mainClock.autoAdvance = false
        tela.setContent {
            voltar = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            BackHandler { saiu++ }
            TemaNinho { DesenharConteudo(r, Fotos.ana, null, emptyMap(), false, {}, {}, {}) }
        }
        passar()
    }

    private fun passar() = tela.mainClock.advanceTimeBy(100)

    @Test fun `risco que o sistema tomou como gesto de voltar nao suja a folha nem sai dela`() {
        folha.performTouchInput { down(Offset(4f, 300f)); moveBy(Offset(60f, 0f)); moveBy(Offset(60f, 0f)) }
        passar()
        assertEquals(1, r.naMao.size)
        folha.performTouchInput { cancel() }
        passar()
        assertTrue(r.tracos.isEmpty() && r.naMao.isEmpty())

        tela.runOnUiThread { voltar.onBackPressed() }
        assertEquals(0, saiu)
        // Só essa volta era do risco; a seguinte é de verdade.
        passar()
        tela.runOnUiThread { voltar.onBackPressed() }
        assertEquals(1, saiu)
    }

    @Test fun `depois de um risco inteiro voltar sai`() {
        folha.performTouchInput { down(center); moveBy(Offset(80f, 0f)); up() }
        passar()
        assertEquals(1, r.tracos.size)
        tela.runOnUiThread { voltar.onBackPressed() }
        assertEquals(1, saiu)
    }

    @Test fun `o tremor da mao sai do risco e a ponta fica onde o dedo parou`() {
        val passos = 40
        folha.performTouchInput {
            down(Offset(100f, 400f))
            for (i in 1..passos) moveTo(Offset(100f + i * 12, 400f + if (i % 2 == 0) 8 else -8))
            moveTo(Offset(100f + passos * 12, 400f))
            up()
        }
        passar()
        val pontos = r.tracos.single().pontos.chunked(2) { it[0] to it[1] }
        // A folha tem perto de 774 px para mil unidades: 8 px de tremor seriam 10 unidades para cada lado.
        val meio = pontos.first().second
        assertTrue(pontos.toString(), pontos.drop(4).all { abs(it.second - meio) <= 6 })
        assertTrue(abs(pontos.last().first - pontos.first().first - passos * 12 * 1000 / 774) <= 12)
    }

    @Test fun `carimbo sai inteiro num toque e a lixeira apaga quando nao ha o que limpar`() {
        tela.onNodeWithContentDescription("Limpar").assertIsNotEnabled()
        r.pegarCarimbo(Carimbo.PATA)
        folha.performTouchInput { down(center); up() }
        passar()
        assertEquals(6, r.tracos.size)
        r.desfazer()
        assertTrue(r.tracos.isEmpty())
    }
}
