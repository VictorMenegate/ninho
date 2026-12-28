package com.victormenegate.ninho

import android.animation.ValueAnimator
import android.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.Boneco
import com.victormenegate.ninho.filhote.arte.Corpo
import com.victormenegate.ninho.filhote.arte.FESTA_CAI
import com.victormenegate.ninho.filhote.arte.FESTA_SALTA
import com.victormenegate.ninho.filhote.arte.Fazendo
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.arte.Pose
import com.victormenegate.ninho.filhote.arte.desenharFilhote
import com.victormenegate.ninho.filhote.arte.encenar
import com.victormenegate.ninho.filhote.casa.CamadaDaFesta
import com.victormenegate.ninho.filhote.casa.FilhoteVivo
import com.victormenegate.ninho.filhote.casa.Festa
import com.victormenegate.ninho.filhote.casa.lembrarFesta
import com.victormenegate.ninho.tela.pecas.Caixa
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import kotlin.math.abs
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter

/** As comemorações: quando acontecem, em que hora de cada uma e o que sobra depois. */
class FestejosTest : Fotos() {
    private val app = ApplicationProvider.getApplicationContext<android.app.Application>()

    @After fun religar() {
        Sons.caixa = null
        semAnimacoes(1f)
    }

    private fun semAnimacoes(escala: Float = 0f) =
        ReflectionHelpers.callStaticMethod<Unit>(ValueAnimator::class.java, "setDurationScale", ClassParameter.from(Float::class.java, escala))

    private fun pose(a: Animacao, t: Float): Pose = Boneco.de(app, encenar(a).corpo(t)).novaPose().also { encenar(a).posar(it, t) }

    /** Mudado daqui de fora, o estado só chega à tela com este aviso. */
    private fun mudar(oQue: () -> Unit) {
        oQue()
        Snapshot.sendApplyNotifications()
    }

    /** O que cada filhote da tela está fazendo, do de trás para o da frente. */
    private fun fazendo() = tela.onAllNodes(SemanticsMatcher.keyIsDefined(Fazendo)).fetchSemanticsNodes().map { it.config[Fazendo] }

    /** As peças prontas e os traços não dão a mesma cor na beirada do pelo. */
    private fun diferentes(um: IntArray, outro: IntArray) =
        um.indices.count { abs(Color.green(um[it]) - Color.green(outro[it])) > 60 }

    private fun retrato() = tela.onRoot().captureToImage().let { foto -> IntArray(foto.width * foto.height).also(foto::readPixels) }

    @Test fun `depois da entrada a festa so repete ele sentado, sem emenda a vista`() {
        val festa = encenar(Animacao.FESTA)
        assertEquals(.3f, festa.ponto(.3f), 0f)
        val sentou = festa.ponto(1f)
        assertTrue("$sentou", sentou * festa.segundos > FESTA_CAI)
        for (i in 0..500) assertTrue(festa.ponto(1 + i / 100f) in sentou..1f)
        val frente = Boneco.de(app, Corpo.FRENTE)
        for (osso in listOf("tronco", "cabeca", "rosto", "rabo", "orelha_e", "braco_d")) {
            val pulou = (frente.ponto(pose(Animacao.FESTA, .99999f), osso, 100f, 100f) - frente.ponto(pose(Animacao.FESTA, sentou), osso, 100f, 100f)).getDistance()
            assertTrue("$osso: $pulou", pulou < .003f)
        }
    }

    @Test fun `no salto da festa ele da uma volta inteira, e so ali sai do chao de vez`() {
        val festa = encenar(Animacao.FESTA)
        val instantes = (0..600).map { it / 600f }
        fun alto(t: Float) = -pose(Animacao.FESTA, t)["tudo"].y
        assertEquals(
            listOf(Corpo.FRENTE, Corpo.PERFIL, Corpo.COSTAS, Corpo.PERFIL, Corpo.FRENTE),
            instantes.map { festa.corpo(it) }.fold(emptyList<Corpo>()) { ja, c -> if (ja.lastOrNull() == c) ja else ja + c },
        )
        for (t in instantes) {
            val s = t * festa.segundos
            if (s < FESTA_SALTA || s > FESTA_CAI) assertTrue("$s: ${alto(t)}", alto(t) < 60)
        }
        assertTrue(instantes.maxOf(::alto) > 180)
    }

    @Test fun `a musica do nivel comeca antes, para o acorde cair no salto, e fechar deixa festa para a casa`() {
        val tocou = mutableListOf<Pair<Som, Long>>()
        Sons.caixa = object : Caixa {
            override fun tocar(som: Som, tom: Float, volume: Float, voltas: Int): Int { tocou += som to tela.mainClock.currentTime; return 1 }
            override fun parar(toque: Int) {}
            override fun calar() {}
        }
        Sons.veioParaFrente()
        lateinit var festa: Festa
        montar { festa = lembrarFesta(); CamadaDaFesta(festa) }
        tela.mainClock.advanceTimeBy(100)
        mudar { festa.subiuPara = 6 }
        val abriu = tela.mainClock.currentTime
        tela.mainClock.advanceTimeBy(1_000)
        assertEquals(listOf(Animacao.FESTA), fazendo())
        val (som, quando) = tocou.single()
        assertEquals(Som.NIVEL, som)
        assertEquals("o acorde vem .32 s depois das notas", FESTA_SALTA, (quando - abriu) / 1_000f + .32f, .06f)
        assertEquals(0, festa.fechadas)
        tela.onNodeWithText("Oba!").performClick()
        tela.mainClock.advanceTimeBy(400)
        assertEquals(1, festa.fechadas)
        assertEquals(emptyList<Animacao>(), fazendo())
    }

    @Test fun `fechada a festa, em casa ele comemora mais dois segundos`() {
        var festejos by mutableStateOf(0)
        var dormindo by mutableStateOf(false)
        montar { FilhoteVivo(Animacao.PARADO, "dele", Modifier.size(300.dp), festejos = festejos, dormindo = dormindo) }
        tela.mainClock.advanceTimeBy(500)
        assertEquals(listOf(Animacao.PARADO), fazendo())
        mudar { festejos++ }
        tela.mainClock.advanceTimeBy(1_800)
        assertEquals(listOf(Animacao.DANCAR), fazendo())
        tela.mainClock.advanceTimeBy(400)
        assertEquals(listOf(Animacao.PARADO), fazendo())
        // Quem dormiu não acorda para dançar.
        mudar {
            dormindo = true
            festejos++
        }
        tela.mainClock.advanceTimeBy(500)
        assertEquals(listOf(Animacao.DORMINDO), fazendo())
    }

    @Test fun `sem animacoes cada cena e uma pose parada, a que a resume`() {
        semAnimacoes()
        var qual by mutableStateOf(Animacao.FESTA)
        var pronto by mutableStateOf(false)
        montar {
            Box(Modifier.size(300.dp)) {
                if (pronto) FilhoteAnimado(qual, Modifier.fillMaxSize())
                else LocalContext.current.let { contexto ->
                    Spacer(Modifier.fillMaxSize().drawBehind {
                        drawIntoCanvas { desenharFilhote(contexto, it.nativeCanvas, qual, emptyMap(), size.width, encenar(qual).parada) }
                    })
                }
            }
        }
        for (a in FESTEJOS) {
            mudar {
                qual = a
                pronto = false
            }
            tela.mainClock.advanceTimeBy(100)
            val certo = retrato()
            mudar { pronto = true }
            tela.mainClock.advanceTimeBy(100)
            val mostra = retrato()
            assertTrue("$a: ${diferentes(certo, mostra)}", diferentes(certo, mostra) < 40)
            tela.mainClock.advanceTimeBy(700)
            assertArrayEquals("$a parado", mostra, retrato())
        }
    }

    private companion object {
        val FESTEJOS = listOf(
            Animacao.FESTA,
        )
    }
}
