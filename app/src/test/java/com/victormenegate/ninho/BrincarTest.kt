package com.victormenegate.ninho

import com.victormenegate.ninho.filhote.brincar.Bola
import com.victormenegate.ninho.filhote.brincar.Busca
import com.victormenegate.ninho.filhote.brincar.CABO_MAXIMO_S
import com.victormenegate.ninho.filhote.brincar.CABO_MINIMO_S
import com.victormenegate.ninho.filhote.brincar.Cabo
import com.victormenegate.ninho.filhote.brincar.Fase
import com.victormenegate.ninho.filhote.brincar.LANCAMENTOS
import com.victormenegate.ninho.filhote.brincar.Lance
import com.victormenegate.ninho.filhote.brincar.Vencedor
import com.victormenegate.ninho.filhote.brincar.Vista
import com.victormenegate.ninho.filhote.brincar.avancar
import com.victormenegate.ninho.filhote.brincar.deformacao
import com.victormenegate.ninho.filhote.brincar.forcaDaDica
import com.victormenegate.ninho.filhote.brincar.ladoVisivel
import com.victormenegate.ninho.filhote.brincar.lancamento
import com.victormenegate.ninho.filhote.brincar.momentoDaDica
import com.victormenegate.ninho.filhote.brincar.voar
import org.junit.Assert.assertFalse
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BrincarTest {
    private val quadro = 1f / 60
    private val largura = 1000f

    /** Para os lados, para baixo, sem força nenhuma, com força demais. */
    private val gestos = listOf(
        lancamento(0f, -300f, 0f, -4_000f, largura),
        lancamento(0f, 0f, 0f, 0f, largura),
        lancamento(400f, 0f, 30_000f, 0f, largura),
        lancamento(-400f, 80f, -30_000f, 30_000f, largura),
        lancamento(200f, 80f, 0f, 0f, largura),
        lancamento(0f, -900f, 0f, -90_000f, largura),
    )

    @Test fun `todo gesto joga para a frente`() {
        for (b in gestos) assertTrue("$b", b.vz > 0 && b.vh > 0 && b.h >= 0)
    }

    @Test fun `puxar para baixo e soltar devagar sai para o outro lado`() =
        assertTrue(lancamento(200f, 80f, 0f, 0f, largura).vx < 0)

    @Test fun `a bola quica, fica na tela e para`() {
        for (inicio in gestos) {
            var b = inicio
            var quiques = 0
            repeat(60 * 12) {
                b = voar(b, quadro)
                if (b.quique == 0f) quiques++
                assertTrue("$b", b.h >= 0 && b.z in 0f..1f && abs(b.x) <= ladoVisivel(b.z) + 1e-4f)
            }
            assertTrue("$inicio", quiques >= 2 && b.parada)
        }
    }

    @Test fun `quadro engasgado anda so um passo`() {
        val b = gestos.first()
        assertEquals(voar(b, 1f / 30), voar(b, 2f))
    }

    @Test fun `quicando ela achata`() {
        val (sx, sy) = deformacao(Bola(quique = 0f, batida = 1.6f))
        assertTrue(sx > 1f && sy < 1f)
    }

    @Test fun `ele sempre busca e entrega, lance onde lancar`() {
        for (gesto in gestos) for (semente in 0..9) {
            var j = Busca(semente)
            repeat(LANCAMENTOS) { i ->
                j = j.lancar(gesto)
                assertEquals(Fase.BUSCANDO, j.fase)
                val lances = mutableListOf<Lance>()
                var quadros = 0
                while (!j.podeLancar && !j.acabou && quadros++ < 60 * 14) {
                    val (novo, novos) = avancar(j, quadro)
                    j = novo
                    lances += novos
                }
                assertEquals(listOf(Lance.MARCOU, Lance.PEGOU, Lance.ENTREGOU), lances.filter { it in setOf(Lance.MARCOU, Lance.PEGOU, Lance.ENTREGOU) })
                assertEquals(i + 1, j.buscas)
            }
            assertTrue(j.acabou)
        }
    }

    @Test fun `ele vai de costas e volta de frente, sem ficar piscando`() {
        for (gesto in gestos) {
            var j = Busca(2).lancar(gesto)
            val vistas = mutableListOf(j.vista)
            while (!j.podeLancar) {
                j = avancar(j, quadro).first
                if (j.vista != vistas.last()) vistas += j.vista
                assertTrue("${j.aparencia}", j.aparencia.largura in .65f..1f)
            }
            assertTrue("$gesto: $vistas", Vista.COSTAS in vistas && vistas.size <= 6)
            assertEquals("$gesto: $vistas", Vista.FRENTE, vistas.last { it != null })
        }
    }

    @Test fun `na meia-volta ele passa de lado`() {
        val j = Busca(vista = Vista.FRENTE, vinhaDe = Vista.COSTAS)
        assertEquals(listOf(Vista.COSTAS, Vista.LADO, Vista.FRENTE), listOf(.02f, .1f, .19f).map { j.copy(virou = it).aparencia.vista })
        // De lado para o fundo é um giro só.
        val curta = Busca(vista = Vista.COSTAS, vinhaDe = Vista.LADO)
        assertEquals(listOf(Vista.LADO, Vista.COSTAS, Vista.COSTAS), listOf(.02f, .1f, .3f).map { curta.copy(virou = it).aparencia.vista })
    }

    @Test fun `com a bola no ar nao se lanca de novo`() {
        val j = Busca().lancar(gestos[0])
        assertEquals(j, j.lancar(gestos[2]))
    }

    /** [puxao] a cada [cadaS] segundos, começando no zero. */
    private fun disputa(puxao: Float, cadaS: Float): Cabo {
        var c = Cabo().puxar(.01f)
        var desde = 0f
        repeat(60 * 20) {
            if (c.vencedor != null) return c
            desde += quadro
            if (desde >= cadaS) {
                desde = 0f
                c = c.puxar(puxao)
            }
            c = avancar(c, quadro)
        }
        return c
    }

    @Test fun `sem puxar ele ganha`() {
        val c = disputa(0f, 1f)
        assertEquals(Vencedor.ELE, c.vencedor)
        assertTrue("${c.tempo}", c.tempo in CABO_MINIMO_S..CABO_MAXIMO_S + .1f)
    }

    @Test fun `no ritmo a pessoa ganha`() {
        val c = disputa(.45f, .7f)
        assertEquals(Vencedor.PESSOA, c.vencedor)
        assertTrue("${c.tempo}", c.tempo in CABO_MINIMO_S..CABO_MAXIMO_S)
    }

    @Test fun `puxar feito doido nao acaba antes da hora`() {
        val c = disputa(3f, .05f)
        assertEquals(Vencedor.PESSOA, c.vencedor)
        assertTrue("${c.tempo}", c.tempo >= CABO_MINIMO_S)
    }

    @Test fun `quem vence leva a barra ate a ponta, mesmo vencendo por pouco`() {
        for ((onde, ponta) in listOf(.1f to 1f, -.1f to -1f)) {
            var c = Cabo(posicao = onde, tempo = CABO_MAXIMO_S, comecou = true)
            repeat(60) { c = avancar(c, quadro) }
            assertEquals(ponta, c.posicao, .01f)
        }
    }

    @Test fun `os tres segundos finais avisam`() {
        assertFalse(Cabo(tempo = 11.9f, comecou = true).acabando)
        assertTrue(Cabo(tempo = 12.1f, comecou = true).acabando)
        assertFalse(Cabo(tempo = 15f, comecou = true, vencedor = Vencedor.ELE).acabando)
    }

    /** Com "Remover animações" o Compose entrega o fim da volta, em que a luva já sumiu. */
    @Test fun `sem animacoes a luva da dica continua a vista`() = assertEquals(1f, forcaDaDica(momentoDaDica(1f, animada = false)))

    @Test fun `ninguem passa do tempo maximo`() {
        for (puxao in listOf(.1f, .2f, .25f, .3f)) assertTrue(disputa(puxao, .8f).tempo <= CABO_MAXIMO_S + .1f)
    }

    @Test fun `antes do primeiro puxao nada anda`() = assertEquals(Cabo(), avancar(Cabo(), quadro))
}
