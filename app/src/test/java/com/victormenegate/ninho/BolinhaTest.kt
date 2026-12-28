package com.victormenegate.ninho

import com.victormenegate.ninho.filhote.brincar.ALTO_DO_BALDE
import com.victormenegate.ninho.filhote.brincar.Bola
import com.victormenegate.ninho.filhote.brincar.Busca
import com.victormenegate.ninho.filhote.brincar.Fase
import com.victormenegate.ninho.filhote.brincar.LANCAMENTOS
import com.victormenegate.ninho.filhote.brincar.Lance
import com.victormenegate.ninho.filhote.brincar.METAS
import com.victormenegate.ninho.filhote.brincar.NA_MOSCA
import com.victormenegate.ninho.filhote.brincar.PEGA_PEGA
import com.victormenegate.ninho.filhote.brincar.Local
import com.victormenegate.ninho.filhote.brincar.arrastoPara
import com.victormenegate.ninho.filhote.brincar.avancar
import com.victormenegate.ninho.filhote.brincar.fujao
import com.victormenegate.ninho.filhote.brincar.lancamento
import com.victormenegate.ninho.filhote.brincar.mirar
import com.victormenegate.ninho.filhote.brincar.noAr
import com.victormenegate.ninho.filhote.brincar.outraVez
import com.victormenegate.ninho.filhote.brincar.parada
import com.victormenegate.ninho.filhote.brincar.quandoChega
import java.util.Random
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BolinhaTest {
    private val quadro = 1f / 60

    private fun arrastar(o: Local): Bola = arrastoPara(o).let { (x, y) -> lancamento(x, y, 0f, 0f, 1f) }

    /** Lança e deixa correr até poder lançar de novo, ou acabar. Quem [pega] toca no fujão. */
    private fun Busca.ate(b: Bola, pega: Boolean = false, lances: MutableList<Lance> = mutableListOf()): Busca {
        var j = lancar(b)
        var quadros = 0
        while (!j.podeLancar && !j.acabou) {
            check(quadros++ < 60 * 14) { "não acaba: $j" }
            val (novo, novos) = avancar(j, quadro)
            j = novo
            lances += novos
            if (pega && j.tempo > .8f) j = j.pegar()
        }
        return j
    }

    /** Onde o balde vai estar quando a bola chegar. */
    private fun Busca.alvo(): Local = balde(quandoChega(arrastar(balde())))

    @Test fun `o arrasto leva a bola para onde se quis`() {
        for (o in listOf(Local(.2f, .38f), Local(-.5f, .6f), Local(.6f, .8f), Local(0f, .5f))) {
            val b = arrastar(o)
            val cai = noAr(b, quandoChega(b))
            assertTrue("$o $cai", cai.longeDe(o) < .03f)
            assertEquals(ALTO_DO_BALDE, cai.h, .01f)
        }
    }

    @Test fun `mirar no balde da mosca, a bola pula de volta e ele pega no ar`() {
        for (semente in 0..40) {
            val lances = mutableListOf<Lance>()
            val j = Busca(semente).let { it.ate(mirar(it, arrastar(it.alvo())), lances = lances) }
            assertEquals("$semente", listOf(NA_MOSCA), j.marcas)
            assertEquals("$semente", listOf(Lance.MARCOU, Lance.CUSPIU, Lance.PEGOU, Lance.ENTREGOU), lances.filter { it != Lance.ESBARROU })
        }
    }

    @Test fun `quanto mais perto do balde, mais vale, e errar feio ainda vale um`() {
        fun vale(lado: Float) = Busca(2).let { it.ate(arrastar(it.balde().copy(x = it.balde().x + lado))) }.marcas.single()
        assertEquals(listOf(NA_MOSCA, 3, 2, 1), listOf(0f, .18f, .42f, -.8f).map(::vale))
    }

    @Test fun `cinco lancamentos, o ultimo em dobro, e o balde muda de lado a cada um`() {
        var j = Busca(8)
        val lados = mutableListOf<Boolean>()
        repeat(LANCAMENTOS) {
            assertEquals(it == LANCAMENTOS - 1, j.valeDobro)
            // Ele espera do outro lado, para não tapar o balde.
            val alvo = parada(8, it).x
            assertTrue(j.caoX * alvo < 0)
            lados += alvo > 0
            j = j.ate(mirar(j, arrastar(j.alvo())))
        }
        assertTrue(j.acabou && !j.podeLancar)
        assertEquals(j.marcas.last(), NA_MOSCA * 2)
        assertTrue(lados.zipWithNext().all { (a, b) -> a != b })
        assertEquals(0f, j.caoX, 0f)
    }

    @Test fun `de novo ele sai do meio com a bola e a traz`() {
        var j = Busca(8)
        repeat(LANCAMENTOS) { j = j.ate(arrastar(j.alvo())) }
        j = outraVez(j, 9)
        assertTrue(j.naBoca && !j.podeLancar && j.pontos == 0)
        var quadros = 0
        while (!j.podeLancar && quadros++ < 120) j = avancar(j, quadro).first
        assertTrue(j.podeLancar)
        assertEquals(Busca(9).caoX, j.caoX, 0f)
    }

    @Test fun `as vezes ele foge com a bola, pegar vale ponto, e se ninguem pega ele cansa`() {
        val foge = (0..200).first { fujao(it) == 1 }
        val primeira = Busca(foge).let { it.ate(arrastar(it.alvo())) }
        val solto = mutableListOf<Lance>()
        val sozinho = primeira.ate(arrastar(primeira.alvo()), lances = solto)
        assertTrue(Lance.FUGIU in solto && sozinho.pegadas == 0)
        assertEquals(PEGA_PEGA, primeira.ate(arrastar(primeira.alvo()), pega = true).pegadas)
        // Nem toda partida tem, e nunca na primeira nem na última bola.
        val quando = (0..2_000).map(::fujao)
        assertTrue(quando.count { it == null } in 600..1_000 && quando.filterNotNull().toSet() == setOf(1, 2, 3))
    }

    @Test fun `so se pega quem esta fugindo`() = assertEquals(Busca(1), Busca(1).pegar())

    @Test fun `no balde a bola nao fica presa para sempre, nem com ele longe`() {
        for (semente in 0..60) {
            var j = Busca(semente)
            repeat(LANCAMENTOS) { j = j.ate(mirar(j, arrastar(j.alvo()))) }
            assertTrue(j.acabou)
            assertNull(j.preso)
        }
    }

    /** Mira onde o balde está ([adianta] = 0) ou onde vai estar (1), com a mão tremendo alguns [graus] e errando a [forca]. */
    private fun partida(semente: Int, graus: Float, forca: Float, adianta: Float, pega: Float): Int {
        val mao = Random(semente.toLong())
        var j = Busca(semente)
        while (!j.acabou) {
            repeat(mao.nextInt(90)) { j = avancar(j, quadro).first }
            val agora = j.balde()
            val depois = j.alvo()
            val (x, y) = arrastoPara(Local(agora.x + (depois.x - agora.x) * adianta, agora.z))
            val a = Math.toRadians(mao.nextGaussian() * graus).toFloat()
            val f = 1 + mao.nextGaussian().toFloat() * forca
            val b = lancamento((x * cos(a) - y * sin(a)) * f, (x * sin(a) + y * cos(a)) * f, 0f, 0f, 1f)
            j = j.ate(mirar(j, b), pega = mao.nextFloat() < pega)
        }
        return j.pontos
    }

    /** De onde saíram as metas: a primeira estrela é de quem termina, a segunda de quem acerta quase sempre, a terceira de quem treina. */
    @Test fun `as estrelas separam quem comeca de quem treinou`() {
        fun pontos(graus: Float, forca: Float, adianta: Float, pega: Float) = (0..<2_000).map { partida(it, graus, forca, adianta, pega) }.sorted()
        val metas = METAS.getValue("bolinha")
        fun List<Int>.com(estrelas: Int) = count { metas.estrelas(it) >= estrelas } * 100 / size
        val comeca = pontos(14f, .35f, 0f, .6f)
        val casual = pontos(9f, .22f, .5f, .85f)
        val treinou = pontos(5f, .12f, .95f, 1f)
        val texto = listOf("começa" to comeca, "casual" to casual, "treinou" to treinou).joinToString("\n") { (quem, p) ->
            "$quem: pior ${p.first()} p10 ${p[200]} meio ${p[1_000]} p90 ${p[1_800]} melhor ${p.last()}, estrelas ${(1..3).map { p.com(it) }}"
        }
        println(texto)
        assertEquals(texto, 100, comeca.com(1))
        assertTrue(texto, comeca.com(3) < 10 && casual.com(2) > 75 && casual.com(3) in 10..40 && treinou.com(3) > 70)
    }

    @Test fun `a mira ajuda pouco e so quem ja ia perto`() {
        val j = Busca(2)
        val longe = arrastar(Local(-.7f, .9f))
        assertEquals(longe, mirar(j, longe))
        val quase = arrastar(j.balde().let { it.copy(x = it.x + .3f) })
        val ajudada = mirar(j, quase)
        fun erro(b: Bola) = noAr(b, quandoChega(b)).longeDe(j.balde())
        assertTrue(erro(ajudada) < erro(quase) && erro(ajudada) > erro(quase) * .4f)
        assertTrue(abs(quandoChega(ajudada) - quandoChega(quase)) < .001f)
    }
}
