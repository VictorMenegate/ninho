package com.victormenegate.ninho

import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.TipoDeItem
import com.victormenegate.ninho.filhote.casa.Vida
import com.victormenegate.ninho.filhote.casa.ponto
import com.victormenegate.ninho.filhote.ninho.Lar
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class VidaNoCenarioTest {
    private val quadros = (0 until 60 * 30).map { it / 30f }

    @Test fun `cada vida e de um cenario que existe`() {
        val contrato = Contrato.de(RuntimeEnvironment.getApplication())
        val lugares = contrato.itens.filter { it.tipo == TipoDeItem.CENARIO }.map { it.id } + contrato.ninho.map { Lar("sala", it.id).nome }
        val vivos = Vida.entries.flatMap { it.cenarios }
        assertEquals(emptyList<String>(), vivos - lugares.toSet())
        assertEquals("um cenário, uma vida só", vivos.distinct(), vivos)
    }

    @Test fun `sao poucos pontos, pequenos e dentro da imagem`() {
        for (v in Vida.entries) {
            assertTrue(v.name, v.pontos <= 14)
            for (t in quadros) for (i in 0 until v.pontos) with(v.ponto(i, t)) {
                assertTrue("$v $i em $t: $x, $y", x in -.03f..1.03f && y in 0f..<.9f)
                assertTrue("$v $i em $t: $alfa", alfa in 0f..1f)
            }
        }
    }

    @Test fun `quem se ve nunca pula de um quadro para o outro`() {
        for (v in Vida.entries) for (i in 0 until v.pontos) for ((a, b) in quadros.map { v.ponto(i, it) }.zipWithNext()) {
            if (a.alfa > .3f && b.alfa > .3f) assertTrue("$v $i: ${a.x}, ${a.y} para ${b.x}, ${b.y}", hypot(b.x - a.x, (b.y - a.y) * 2) < .03f)
        }
    }

    @Test fun `o que cai ou sobe perto dele fica dos lados, longe do rosto`() {
        for (v in listOf(Vida.PETALAS, Vida.FOLHAS, Vida.CORACOES, Vida.BALOES, Vida.BRASAS, Vida.BORBOLETAS)) for (t in quadros) for (i in 0 until v.pontos) {
            val x = v.ponto(i, t).x
            assertTrue("$v $i em $t: $x", x < .3f || x > .7f)
        }
    }

    @Test fun `a chuva fica nos quatro vidros`() {
        for (t in quadros) for (i in 0 until Vida.CHUVA.pontos) with(Vida.CHUVA.ponto(i, t)) {
            assertTrue("$i em $t: $x, $y", (x in .37f..<.487f || x in .505f..<.62f) && (y in .22f..<.316f || y in .329f..<.38f))
        }
    }

    @Test fun `a estrela cadente e rara`() {
        val vista = quadros.count { Vida.CADENTE.ponto(0, it).alfa > 0 } / quadros.size.toFloat()
        assertTrue("$vista", vista in .02f..<.08f)
    }
}
