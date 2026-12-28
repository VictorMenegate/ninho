package com.victormenegate.ninho

import com.victormenegate.ninho.filhote.brincar.Achado
import com.victormenegate.ninho.filhote.brincar.Caminhada
import com.victormenegate.ninho.filhote.brincar.Coisa
import com.victormenegate.ninho.filhote.brincar.ESTRELA_VALE
import com.victormenegate.ninho.filhote.brincar.METAS
import com.victormenegate.ninho.filhote.brincar.PASSO
import com.victormenegate.ninho.filhote.brincar.PULOU_VALE
import com.victormenegate.ninho.filhote.brincar.Passada
import com.victormenegate.ninho.filhote.brincar.Trilha
import com.victormenegate.ninho.filhote.brincar.andar
import com.victormenegate.ninho.filhote.brincar.gerarTrilha
import com.victormenegate.ninho.filhote.brincar.passada
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CaminhadaTest {
    /** Passeia inteiro dando um toquinho quando a poça fica a [antes] da beirada dela. */
    private fun passear(trilha: Trilha, antes: Float?): Caminhada {
        var c = Caminhada()
        var passos = 0
        while (!c.chegou && passos++ < 10_000) {
            val pular = antes != null && c.noChao && trilha.coisas.any {
                it.tipo == Achado.POCA && it.x - it.largura / 2 - c.x in antes - 3f..antes
            }
            c = andar(c, trilha, apertou = pular)
        }
        return c
    }

    @Test fun todaPocaEPulavelComUmToquinho() {
        // Vale saltar cedo ou em cima da hora: a janela é larga.
        for (semente in 0 until 300) for (antes in listOf(16f, 26f, 34f)) {
            val trilha = gerarTrilha(semente)
            val c = passear(trilha, antes)
            assertTrue(c.chegou)
            assertEquals("semente $semente, antes $antes", 0, c.quantos(trilha, Achado.POCA))
        }
    }

    @Test fun semTocarChegaSujoMasChega() {
        val trilha = gerarTrilha(7)
        val c = passear(trilha, null)
        assertTrue(c.chegou)
        assertTrue(c.quantos(trilha, Achado.POCA) > 0)
        assertTrue(c.quantos(trilha, Achado.BOLINHA) > 0)
        assertEquals(1, c.quantos(trilha, Achado.ESQUILO) + c.quantos(trilha, Achado.FLOR))
    }

    @Test fun duraUnsQuarentaSegundos() {
        val c = passear(gerarTrilha(1), 26f)
        assertTrue("${c.tempo}", c.tempo in 39f..42f)
    }

    @Test fun segurarPulaMaisAlto() {
        fun topo(segura: Int): Float {
            var c = andar(Caminhada(), Trilha(emptyList()), apertou = true, segurando = segura > 0)
            var alto = c.h
            var i = 1
            while (!c.noChao) {
                c = andar(c, Trilha(emptyList()), segurando = i++ < segura)
                alto = maxOf(alto, c.h)
            }
            return alto
        }
        val toquinho = topo(0)
        val seguro = topo((1f / PASSO).toInt())
        assertTrue("$toquinho $seguro", seguro > toquinho + 40f && seguro < 220f)
    }

    private fun sozinha(coisa: Coisa) = Trilha(listOf(coisa))

    /** Corre até passar da coisa, pulando na hora em que o alto do pulo cai nela, com o dedo na tela por [segura] passos. */
    private fun pularNela(coisa: Coisa, segura: Int): Caminhada {
        val trilha = sozinha(coisa)
        var c = Caminhada(x = coisa.x - 300)
        var resta = -1
        while (c.x < coisa.x + 80) {
            val pula = resta < 0 && coisa.x - c.x < 62
            if (pula) resta = segura
            c = andar(c, trilha, apertou = pula, segurando = resta-- > 0)
        }
        return c
    }

    @Test fun `a estrela so se alcanca segurando o pulo`() {
        val estrela = gerarTrilha(1).coisas.first { it.tipo == Achado.ESTRELA }.copy(x = 400f)
        assertEquals(0, pularNela(estrela, 1).quantos(sozinha(estrela), Achado.ESTRELA))
        val alto = pularNela(estrela, 20)
        assertEquals(1, alto.quantos(sozinha(estrela), Achado.ESTRELA))
        assertEquals(ESTRELA_VALE, alto.pontos(sozinha(estrela)))
    }

    @Test fun `o osso magico atrai o que esta no alto, e uma hora acaba`() {
        val longe = Coisa(Achado.BOLINHA, 700f, 240f)
        val tarde = Coisa(Achado.BOLINHA, 1_900f, 240f)
        fun correr(coisas: List<Coisa>): Int {
            val trilha = Trilha(coisas, 2_200f)
            var c = Caminhada()
            while (!c.chegou) c = andar(c, trilha)
            return c.quantos(trilha, Achado.BOLINHA)
        }
        assertEquals(0, correr(listOf(longe, tarde)))
        assertEquals("só a de perto", 1, correr(listOf(Coisa(Achado.OSSO, 500f, 45f), longe, tarde)))
    }

    @Test fun `ele corre cada vez mais, e a festa nao tem poca`() {
        assertEquals(Passada.entries, Passada.entries.sortedBy { it.velocidade })
        for (semente in 0 until 200) {
            val trilha = gerarTrilha(semente)
            assertTrue(trilha.coisas.none { it.tipo == Achado.POCA && passada(it.x / trilha.comprimento) == Passada.FESTA })
            assertEquals(2, trilha.coisas.count { it.tipo == Achado.OSSO })
            assertEquals(3, trilha.coisas.count { it.tipo == Achado.ESTRELA })
            assertTrue("sobra chão até a casa", trilha.coisas.last().x <= trilha.comprimento - 200)
        }
    }

    @Test fun `a poca zera a fila, que sobe a cada uma que ele pega`() {
        val trilha = Trilha(listOf(Coisa(Achado.BOLINHA, 100f, 45f), Coisa(Achado.CORACAO, 160f, 45f), Coisa(Achado.POCA, 300f, largura = 50f)))
        var c = Caminhada()
        while (c.x < 200) c = andar(c, trilha)
        assertEquals(2, c.seguidas)
        while (c.x < 300) c = andar(c, trilha)
        assertEquals(0, c.seguidas)
    }

    @Test fun `passar por cima da poca vale, pisar nao`() {
        val trilha = Trilha(listOf(Coisa(Achado.POCA, 300f, largura = 50f)))
        assertEquals(PULOU_VALE, passear(trilha.copy(comprimento = 500f), 26f).pontos(trilha))
        assertEquals(0, passear(trilha.copy(comprimento = 500f), null).pontos(trilha))
    }

    /** As chances de pular para a [poca], para o que está no [alto] e para a [estrela], com até [erro] segundos de atraso ou de pressa. */
    private fun jogar(semente: Int, sorte: Random, poca: Float, alto: Float, estrela: Float, erro: Float): Int {
        val trilha = gerarTrilha(semente)
        val decididas = mutableSetOf<Int>()
        var c = Caminhada()
        var segura = 0
        while (!c.chegou) {
            var aperta = false
            val velocidade = passada(c.x / trilha.comprimento).velocidade
            if (c.noChao) for ((i, coisa) in trilha.coisas.withIndex()) {
                if (aperta || i in decididas || i in c.feitas) continue
                val (chance, adianta) = when {
                    coisa.tipo == Achado.POCA -> poca to .37f
                    coisa.tipo == Achado.ESTRELA -> estrela to .48f
                    (coisa.tipo == Achado.BOLINHA || coisa.tipo == Achado.CORACAO || coisa.tipo == Achado.OSSO) && coisa.h > 125 -> alto to .33f
                    else -> continue
                }
                val falta = (coisa.x - c.x) / velocidade
                if (falta < 0 || falta > adianta + erro * (Random(semente * 1_000 + i).nextFloat() * 2 - 1)) continue
                decididas += i
                if (sorte.nextFloat() < chance) {
                    aperta = true
                    segura = if (coisa.tipo == Achado.ESTRELA) 16 else 1
                }
            }
            c = andar(c, trilha, aperta, segura-- > 0)
        }
        return c.pontos(trilha)
    }

    @Test fun `quem chega leva uma estrela, e a terceira pede treino`() {
        val metas = METAS.getValue("passeio")
        fun muitos(poca: Float, alto: Float, estrela: Float, erro: Float): List<Int> {
            val sorte = Random(5)
            return List(400) { jogar(it, sorte, poca, alto, estrela, erro) }.sorted()
        }
        fun parte(jogos: List<Int>, estrelas: Int) = jogos.count { metas.estrelas(it) >= estrelas } * 100 / jogos.size
        val comeca = muitos(.5f, .3f, 0f, .2f)
        val casual = muitos(.85f, .6f, .35f, .12f)
        val treinou = muitos(1f, .95f, .9f, .04f)
        for ((quem, jogos) in listOf("comeca" to comeca, "casual" to casual, "treinou" to treinou)) {
            println("passeio $quem p10 ${jogos[40]} meio ${jogos[200]} p90 ${jogos[360]} estrelas ${(1..3).map { parte(jogos, it) }}")
        }
        assertEquals(100, parte(comeca, 1))
        assertTrue(parte(comeca, 3) < 10)
        assertTrue(parte(casual, 2) > 70)
        assertTrue(parte(casual, 3) in 5..45)
        assertTrue(parte(treinou, 3) > 60)
    }

    @Test fun aMesmaSementeDaOMesmoCaminho() {
        assertEquals(gerarTrilha(42), gerarTrilha(42))
    }
}
