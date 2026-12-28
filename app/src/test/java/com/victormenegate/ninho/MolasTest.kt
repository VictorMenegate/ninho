package com.victormenegate.ninho

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.Boneco
import com.victormenegate.ninho.filhote.arte.Corpo
import com.victormenegate.ninho.filhote.arte.Molas
import com.victormenegate.ninho.filhote.arte.Pose
import com.victormenegate.ninho.filhote.arte.encenar
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class MolasTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val molas = Molas()
    private var agora = 1_000_000_000L

    /** Um quadro a mais, com ele na pose que [encena] monta. */
    private fun quadro(porSegundo: Int, corpo: Corpo = Corpo.FRENTE, encena: Pose.() -> Unit = {}) {
        val boneco = Boneco.de(app, corpo)
        agora += 1_000_000_000L / porSegundo
        molas.seguir(boneco, boneco.novaPose().apply(encena), corpo, agora)
    }

    private fun balanco(osso: String, corpo: Corpo = Corpo.FRENTE): Float {
        val pose = Boneco.de(app, corpo).novaPose()
        val antes = pose[osso].graus
        molas.balancar(pose)
        return pose[osso].graus - antes
    }

    private fun pulando(porSegundo: Int): List<Float> {
        val cena = encenar(Animacao.PULO)
        val salto = porSegundo / 60
        return (0..66 * salto).mapNotNull { i ->
            quadro(porSegundo) { cena.posar(this, (i / (66f * salto)).coerceAtMost(.999f)) }
            if (i % salto == 0) balanco("orelha_e") else null
        }
    }

    @Test fun `da no mesmo em tela de 60 e de 120 quadros`() {
        val a = pulando(60)
        repeat(300) { quadro(60) }
        val b = pulando(120)
        assertTrue("${a.maxOf(::abs)}", a.maxOf(::abs) > 5)
        for (i in a.indices) assertEquals("quadro $i", a[i], b[i], 1f)
    }

    @Test fun `a orelha chega depois da cabeca, passa do ponto e assenta em zero`() {
        repeat(10) { quadro(60) }
        // A cabeça vai toda para um lado em 100 ms e para.
        val conta = (1..240).map { i ->
            quadro(60) { this["cabeca"].graus += 20 * (i / 6f).coerceAtMost(1f) }
            balanco("orelha_e")
        }
        assertTrue("${conta.take(6)}", conta[5] < -4)
        assertTrue("${conta.max()}", conta.max() > 1)
        assertEquals(0f, conta.last(), 0f)
        assertTrue(molas.quietas)
    }

    @Test fun `por mais que ele se sacuda, nada passa do limite`() {
        for (i in 0..300) {
            quadro(60) {
                this["cabeca"].graus += if (i / 4 % 2 == 0) 60 else -60
                this["tudo"].x += if (i / 5 % 2 == 0) 150 else -150
            }
            for (osso in listOf("orelha_e", "orelha_d", "rabo", "lingua")) assertTrue("$osso ${balanco(osso)}", abs(balanco(osso)) < 24.1f)
        }
    }

    @Test fun `quem some da tela volta assentado, e trocar de corpo nao puxa o rabo`() {
        repeat(8) { i -> quadro(60) { this["cabeca"].graus += 6 * i } }
        assertTrue(abs(balanco("orelha_d")) > 2)
        agora += 2_000_000_000L
        quadro(60)
        assertEquals(0f, balanco("orelha_d"), 0f)
        quadro(60, Corpo.PERFIL)
        assertEquals(0f, balanco("rabo", Corpo.PERFIL), 0f)
    }
}
