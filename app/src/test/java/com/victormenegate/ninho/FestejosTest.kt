package com.victormenegate.ninho

import android.animation.ValueAnimator
import android.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Premio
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
import com.victormenegate.ninho.filhote.arte.longeNaChegada
import com.victormenegate.ninho.filhote.brincar.BOLHAS_S
import com.victormenegate.ninho.filhote.brincar.Bolhas
import com.victormenegate.ninho.filhote.brincar.BolhasConteudo
import com.victormenegate.ninho.filhote.brincar.Recorde
import com.victormenegate.ninho.filhote.brincar.comemorando
import com.victormenegate.ninho.filhote.brincar.foiVitoria
import com.victormenegate.ninho.filhote.casa.CamadaDaFesta
import com.victormenegate.ninho.filhote.casa.FilhoteVivo
import com.victormenegate.ninho.filhote.casa.Festa
import com.victormenegate.ninho.filhote.casa.Saudade
import com.victormenegate.ninho.filhote.casa.Subida
import com.victormenegate.ninho.filhote.casa.mereceBeijo
import com.victormenegate.ninho.filhote.casa.sentiuFalta
import com.victormenegate.ninho.filhote.casa.ultimoBeijo
import com.victormenegate.ninho.filhote.casa.vemCorrendo
import com.victormenegate.ninho.filhote.casa.lembrarFesta
import com.victormenegate.ninho.loja.LojaConteudo
import com.victormenegate.ninho.tela.pecas.Caixa
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import java.time.LocalDate
import kotlin.math.abs
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        mudar { festa.subiu = Subida(6, 3) }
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

    @Test fun `tres estrelas ou recorde dao um pulo de vitoria, e so um`() {
        assertTrue(foiVitoria("bolinha", 25, bateu = false))
        assertFalse(foiVitoria("bolinha", 24, bateu = false))
        assertTrue(foiVitoria("bolinha", 3, bateu = true))
        var pontos by mutableStateOf<Int?>(null)
        var bateu by mutableStateOf(false)
        montar { FilhoteAnimado(comemorando("bolinha", pontos, bateu), Modifier.size(300.dp)) }
        tela.mainClock.advanceTimeBy(300)
        assertEquals(listOf(Animacao.FELIZ), fazendo())
        mudar { pontos = 20 }
        tela.mainClock.advanceTimeBy(300)
        assertEquals("duas estrelas sem recorde", listOf(Animacao.FELIZ), fazendo())
        mudar { pontos = null }
        tela.mainClock.advanceTimeBy(300)
        mudar {
            pontos = 20
            bateu = true
        }
        tela.mainClock.advanceTimeBy(1_000)
        assertEquals("recorde", listOf(Animacao.VITORIA), fazendo())
        tela.mainClock.advanceTimeBy(400)
        assertEquals(listOf(Animacao.FELIZ), fazendo())
        tela.mainClock.advanceTimeBy(3_000)
        assertEquals(listOf(Animacao.FELIZ), fazendo())
    }

    @Test fun `no fim do jogo ele pula com recorde e so abana sem ele`() {
        var recorde by mutableStateOf(300)
        montar {
            key(recorde) {
                BolhasConteudo(
                    ana, Filhote("Golden", 0, 45, emptyMap()), Contrato.de(LocalContext.current), 0L, {}, { Premio(2, 0, subiu = false, aprendeu = false) },
                    recorde = remember { Recorde(recorde) {} },
                    inicio = Bolhas(5, alto = 1.8f, comecou = true, tempo = BOLHAS_S - .1f, pontos = 40),
                )
            }
        }
        fun noFim(): List<Animacao> {
            val fez = mutableListOf<Animacao>()
            repeat(120) {
                tela.mainClock.advanceTimeBy(50)
                fazendo().single().let { if (fez.lastOrNull() != it) fez += it }
            }
            return fez
        }
        assertEquals(listOf(Animacao.FELIZ), noFim().filter { it == Animacao.FELIZ || it == Animacao.VITORIA })
        mudar { recorde = 10 }
        assertEquals(listOf(Animacao.VITORIA, Animacao.FELIZ), noFim().filter { it == Animacao.FELIZ || it == Animacao.VITORIA })
    }

    @Test fun `vestindo a roupa ele desfila, e outra peca escolhida nao espera`() {
        var dele by mutableStateOf(Filhote("Golden", 0, 105, emptyMap(), tem = setOf("sala", "laco", "gravata")))
        montar {
            LojaConteudo(
                ana, dele, Contrato.de(LocalContext.current), 0L, LocalDate.of(2026, 12, 23),
                comprar = {}, vestir = { lugar, item -> dele = dele.copy(vestindo = mapOf(lugar to item!!)) }, morar = {}, abrir = {}, aoVoltar = {},
            )
        }
        fun tocar(descricao: String) = tela.onNodeWithContentDescription(descricao).performClick()
        tela.mainClock.advanceTimeBy(500)
        tocar("Roupas")
        tela.mainClock.advanceTimeBy(300)
        tocar("Laço")
        tela.mainClock.advanceTimeBy(300)
        tela.onNodeWithText("Vestir").performClick()
        tela.mainClock.advanceTimeBy(300)
        assertEquals(listOf(Animacao.DESFILAR), fazendo())
        assertEquals(mapOf(Lugar.CABECA to "laco"), dele.vestindo)
        // No meio da volta, outra peça.
        tocar("Gravatinha")
        tela.mainClock.advanceTimeBy(100)
        assertTrue("${fazendo()}", Animacao.DESFILAR !in fazendo())
        tela.onNodeWithText("Vestir").performClick()
        tela.mainClock.advanceTimeBy(1_300)
        assertEquals(listOf(Animacao.DESFILAR), fazendo())
        tela.mainClock.advanceTimeBy(500)
        assertTrue("${fazendo()}", Animacao.DESFILAR !in fazendo())
        assertTrue(encenar(Animacao.DESFILAR).segundos <= 1.5f)
    }

    @Test fun `beijo so depois de carinho comprido, e nao toda vez`() {
        assertFalse(mereceBeijo(2_000, null))
        assertTrue(mereceBeijo(3_000, null))
        assertFalse(mereceBeijo(3_000, 60_000))
        assertTrue(mereceBeijo(3_000, 120_000))
    }

    @Test fun `depois do carinho comprido ele lambe a tela, uma vez`() {
        ultimoBeijo = null
        var carinhos = 0
        montar { FilhoteVivo(Animacao.PARADO, "dele", Modifier.size(300.dp)) { carinhos++ } }
        val dele = tela.onNodeWithContentDescription("dele")
        fun acariciar(ms: Long) {
            dele.performTouchInput { down(center) }
            repeat((ms / 50).toInt()) { i ->
                dele.performTouchInput { moveBy(Offset(if (i / 5 % 2 == 0) 20f else -20f, 0f), 50) }
                tela.mainClock.advanceTimeBy(50)
            }
            assertEquals(listOf(Animacao.CARINHO), fazendo())
            dele.performTouchInput { up() }
            tela.mainClock.advanceTimeBy(300)
        }
        acariciar(1_000)
        assertEquals(listOf(Animacao.CARINHO), fazendo())
        tela.mainClock.advanceTimeBy(1_000)
        acariciar(3_000)
        assertEquals(listOf(Animacao.BEIJO), fazendo())
        tela.mainClock.advanceTimeBy(2_200)
        assertEquals(listOf(Animacao.PARADO), fazendo())
        acariciar(3_000)
        assertEquals("cedo demais para outro", listOf(Animacao.CARINHO), fazendo())
        assertEquals(3, carinhos)
        ultimoBeijo = null
    }

    @Test fun `so quem ficou uma hora fora e recebido na corrida, e so ao abrir`() {
        val hora = 3_600_000L
        assertFalse("nunca saiu", sentiuFalta(null, 5 * hora))
        assertFalse(sentiuFalta(hora, 2 * hora - 1))
        assertTrue(sentiuFalta(hora, 2 * hora))
        assertFalse("o relógio voltou", sentiuFalta(5 * hora, hora))
        assertFalse(vemCorrendo(null, hora))
        assertTrue(vemCorrendo(hora, hora + 4_000))
        assertFalse("passeou por outra tela antes", vemCorrendo(hora, hora + 30_000))
    }

    @Test fun `ele entra correndo uma vez, ja da para tocar, e voltar de outra tela nao repete`() {
        var agora = 10_000_000L
        Saudade.relogio = { agora }
        Saudade.foiParaTras(app)
        agora += 2 * 3_600_000
        Saudade.veioParaFrente(app)
        var naCasa by mutableStateOf(true)
        var toques = 0
        montar {
            if (naCasa) FilhoteVivo(
                Animacao.PARADO, "dele", Modifier.size(300.dp), chegando = Saudade.vemCorrendo, aoChegar = Saudade::veio, aoTocar = { toques++ },
            )
        }
        assertEquals("desde o primeiro quadro", listOf(Animacao.CHEGADA), fazendo())
        tela.onNodeWithContentDescription("dele").performClick()
        assertEquals(1, toques)
        tela.mainClock.advanceTimeBy(1_500)
        assertEquals(listOf(Animacao.CHEGADA), fazendo())
        tela.mainClock.advanceTimeBy(500)
        assertEquals(listOf(Animacao.PARADO), fazendo())
        mudar { naCasa = false }
        tela.mainClock.advanceTimeBy(200)
        mudar { naCasa = true }
        tela.mainClock.advanceTimeBy(200)
        assertEquals(listOf(Animacao.PARADO), fazendo())
        // Com a casa aberta atrás, sai e volta: cinco minutos não bastam, duas horas sim.
        for ((fora, faz) in listOf(300_000L to Animacao.PARADO, 7_200_000L to Animacao.CHEGADA)) {
            Saudade.foiParaTras(app)
            agora += fora
            mudar { Saudade.veioParaFrente(app) }
            tela.mainClock.advanceTimeBy(200)
            assertEquals("$fora", listOf(faz), fazendo())
        }
        Saudade.relogio = System::currentTimeMillis
    }

    @Test fun `ele nasce fora da tela, vem sempre para a frente e para no lugar dele`() {
        assertTrue(longeNaChegada(0f) < -1.3f)
        val caminho = (0..200).map { longeNaChegada(it / 200f) }
        assertTrue(caminho.zipWithNext().all { (a, b) -> b >= a })
        assertEquals(0f, caminho.last(), 0f)
        assertTrue(encenar(Animacao.CHEGADA).segundos <= 1.8f)
    }

    private companion object {
        val FESTEJOS = listOf(
            Animacao.FESTA,
            Animacao.VITORIA,
            Animacao.DESFILAR,
            Animacao.BEIJO,
            Animacao.CHEGADA,
        )
    }
}
