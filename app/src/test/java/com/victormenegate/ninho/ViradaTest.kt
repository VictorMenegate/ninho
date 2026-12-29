package com.victormenegate.ninho

import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.Boneco
import com.victormenegate.ninho.filhote.arte.Corpo
import com.victormenegate.ninho.filhote.arte.PASSAGEM
import com.victormenegate.ninho.filhote.arte.Pose
import com.victormenegate.ninho.filhote.arte.encenar
import com.victormenegate.ninho.filhote.arte.encontro
import com.victormenegate.ninho.filhote.arte.rampa
import com.victormenegate.ninho.filhote.arte.virar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Um corpo dá lugar ao outro sem a cabeça sair do lugar, e o olho muda de desenho sem se ver a troca. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ViradaTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private fun pose(a: Animacao, t: Float) = Boneco.de(app, encenar(a).corpo(t)).novaPose().also { encenar(a).posar(it, t) }

    /** A que distância, em fração do quadro, ficam as duas cabeças. */
    private fun pulo(um: Pair<Corpo, Pose>, outro: Pair<Corpo, Pose>) =
        listOf(um, outro).map { (corpo, pose) -> Boneco.de(app, corpo).ponto(pose, "cabeca", 361f, 200f) }.let { (a, b) -> (a - b).getDistance() }

    @Test fun `parado, de qualquer corpo para qualquer outro`() {
        for (a in Corpo.entries) for (b in Corpo.entries) if (a != b) {
            val sai = Boneco.de(app, a).novaPose().also { it.virar(a, b, -.0001f) }
            val entra = Boneco.de(app, b).novaPose().also { it.virar(b, a, 0f) }
            assertTrue("$a para $b: ${pulo(a to sai, b to entra)}", pulo(a to sai, b to entra) < .02f)
        }
    }

    @Test fun `no meio de uma animacao`() {
        val fora = Animacao.entries.flatMap { a ->
            val cena = encenar(a)
            (1..4_000).mapNotNull { i ->
                val antes = (i - 1) / 4_000f
                val depois = (i / 4_000f).coerceAtMost(.9999f)
                if (cena.corpo(antes) == cena.corpo(depois)) return@mapNotNull null
                val d = pulo(cena.corpo(antes) to pose(a, antes), cena.corpo(depois) to pose(a, depois))
                // Girando no lugar ele vai tão depressa que a cabeça anda isso entre dois quadros.
                "$a em $depois: $d".takeIf { d > if (a in GIRANDO) .04f else .03f }
            }
        }
        assertEquals(emptyList<String>(), fora)
    }

    @Test fun `de uma animacao para outra, mesmo com o focinho no chao`() {
        for ((a, b) in listOf(
            Animacao.PARADO to Animacao.FAREJANDO, Animacao.FAREJANDO to Animacao.PARADO, Animacao.COMENDO to Animacao.DORMINDO,
            Animacao.DORMINDO to Animacao.FELIZ, Animacao.CORRENDO to Animacao.VINDO, Animacao.PARADO to Animacao.INDO,
        )) {
            val de = encenar(a).corpo(.3f)
            val para = encenar(b).corpo(0f)
            val sai = pose(a, .3f).also { it.encontrar(pose(b, 0f), encontro(0f)); it.virar(de, para, -.0001f) }
            val entra = pose(b, 0f).also { it.encontrar(pose(a, .3f), encontro(0f)); it.virar(para, de, 0f) }
            assertTrue("$a para $b: ${pulo(de to sai, para to entra)}", pulo(de to sai, para to entra) < .04f)
        }
    }

    /** Onde está a pata que se vê, a do braço ou a patinha, contada do ombro, em fração do quadro. */
    private fun pata(pose: Pose) = Boneco.de(app, Corpo.FRENTE).run {
        val pata = if (pose["patinha_e"].alfa > .5f) ponto(pose, "patinha_e", 148f, 455f) else ponto(pose, "braco_e", 265f, 634f)
        pata - ponto(pose, "tronco", 255f, 450f)
    }

    /** O pé de trás com que ele se coça, o da coxa ou o erguido, em fração do quadro. */
    private fun pe(pose: Pose) = Boneco.de(app, Corpo.FRENTE).run {
        if (pose["perna_erguida"].alfa > .5f) ponto(pose, "pe_erguido", 522f, 370f) else ponto(pose, "coxa_d", 522f, 650f)
    }

    /** O que [onde] anda entre um quadro e o seguinte: na hora em que a perna do chão dá lugar à [erguida], ou o contrário, e no pior quadro. */
    private fun andou(poses: List<Pose>, erguida: String = "patinha_e", onde: (Pose) -> Offset = ::pata): Pair<Float, Float> {
        val passos = poses.zipWithNext { a, b -> (a[erguida].alfa != b[erguida].alfa) to (onde(a) - onde(b)).getDistance() }
        assertTrue("nenhuma troca", passos.any { it.first })
        return passos.filter { it.first }.maxOf { it.second } to passos.maxOf { it.second }
    }

    @Test fun `o braco vira patinha com a pata ainda embaixo`() {
        val parado = pose(Animacao.PARADO, 0f)
        val fora = listOf(Animacao.PATA, Animacao.PASSO_E, Animacao.PASSO_ALTO, Animacao.VITORIA).flatMap { a ->
            val quadros = (encenar(a).segundos * 60).toInt()
            fun em(i: Int) = pose(a, i / quadros.toFloat())
            val sobe = (0 until quadros).map { i -> em(i).also { it.vir(parado, rampa(i / 60f, 0f, PASSAGEM)) } }
            // Outra animação o pega de pata erguida.
            val alto = (0 until quadros).map(::em).first { it["patinha_e"].alfa > .5f && it["patinha_e"].graus > -40 }
            val desce = (0..15).map { i -> pose(Animacao.PARADO, 0f).also { it.vir(alto, rampa(i / 60f, 0f, PASSAGEM)) } }
            listOf("sobe" to sobe, "desce" to desce).mapNotNull { (como, poses) ->
                val (troca, pior) = andou(poses)
                "$a $como: troca $troca, pior $pior".takeIf { troca > .06f || pior > .09f }
            }
        }
        assertEquals(emptyList<String>(), fora)
    }

    @Test fun `a perna de tras sobe do chao e volta a ele, mesmo interrompida no alto`() {
        val quadros = (encenar(Animacao.COCAR).segundos * 60).toInt()
        val coca = (0..quadros).map { i -> pose(Animacao.COCAR, i / quadros.toFloat()) }
        val alto = coca[quadros / 2]
        assertEquals("no meio ela está no ar", 1f, alto["perna_erguida"].alfa, 0f)
        val larga = (0..15).map { i -> pose(Animacao.PARADO, 0f).also { it.vir(alto, rampa(i / 60f, 0f, PASSAGEM)) } }
        for ((como, poses) in listOf("inteira" to coca, "interrompida" to larga)) {
            val (troca, pior) = andou(poses, "perna_erguida", ::pe)
            assertTrue("$como: troca $troca, pior $pior", troca < .06f && pior < .09f)
        }
    }

    @Test fun `o olho troca de desenho com a palpebra quase fechada`() {
        val aberto = pose(Animacao.PARADO, 0f)
        fun em(q: Float) = pose(Animacao.CARINHO, 0f).also { it.vir(aberto, q) }
        for (q in listOf(0f, .2f, .45f, .49f, .5f, .55f, .8f, 1f)) {
            assertEquals("$q", 1f, em(q)["aberto_e"].alfa + em(q)["contente_e"].alfa, .001f)
        }
        assertTrue(em(.49f)["aberto_d"].sy < .25f)
        assertTrue(em(.51f)["contente_d"].sy < .25f)
        assertEquals(1f, em(0f)["aberto_d"].sy, .001f)
    }

    private companion object {
        val GIRANDO = setOf(
            Animacao.RODAR, Animacao.FESTA,
            Animacao.DESFILAR, Animacao.PASSARELA,
        )
    }
}
