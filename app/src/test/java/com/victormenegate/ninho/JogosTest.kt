package com.victormenegate.ninho

import com.victormenegate.ninho.filhote.brincar.ACENDE
import com.victormenegate.ninho.filhote.brincar.Acerto
import com.victormenegate.ninho.filhote.brincar.BOLHAS_S
import com.victormenegate.ninho.filhote.brincar.Bolhas
import com.victormenegate.ninho.filhote.brincar.CHUVA_S
import com.victormenegate.ninho.filhote.brincar.Caindo
import com.victormenegate.ninho.filhote.brincar.Copinhos
import com.victormenegate.ninho.filhote.brincar.DEMORA_S
import com.victormenegate.ninho.filhote.brincar.DENTRO_DA_GIGANTE
import com.victormenegate.ninho.filhote.brincar.Danca
import com.victormenegate.ninho.filhote.brincar.FINAL_DOS_PETISCOS_S
import com.victormenegate.ninho.filhote.brincar.FOLGA_S
import com.victormenegate.ninho.filhote.brincar.Jeito
import com.victormenegate.ninho.filhote.brincar.Lado
import com.victormenegate.ninho.filhote.brincar.MAIOR_SALTO
import com.victormenegate.ninho.filhote.brincar.METAS
import com.victormenegate.ninho.filhote.brincar.Momento
import com.victormenegate.ninho.filhote.brincar.OURO_VALE
import com.victormenegate.ninho.filhote.brincar.PETISCOS_S
import com.victormenegate.ninho.filhote.brincar.Petisco
import com.victormenegate.ninho.filhote.brincar.Petiscos
import com.victormenegate.ninho.filhote.brincar.REVELA_S
import com.victormenegate.ninho.filhote.brincar.RODADAS
import com.victormenegate.ninho.filhote.brincar.RODADAS_DOS_COPINHOS
import com.victormenegate.ninho.filhote.brincar.Recheio
import com.victormenegate.ninho.filhote.brincar.RelogioDaDanca
import com.victormenegate.ninho.filhote.brincar.VezDosCopos
import com.victormenegate.ninho.filhote.brincar.Voadora
import com.victormenegate.ninho.filhote.brincar.avancar
import com.victormenegate.ninho.filhote.brincar.bolhaEm
import com.victormenegate.ninho.filhote.brincar.escolher
import com.victormenegate.ninho.filhote.brincar.ir
import com.victormenegate.ninho.filhote.brincar.novaDanca
import com.victormenegate.ninho.filhote.brincar.pontosPela
import com.victormenegate.ninho.filhote.brincar.pular
import com.victormenegate.ninho.filhote.brincar.seguir
import com.victormenegate.ninho.filhote.brincar.tocar
import com.victormenegate.ninho.filhote.brincar.tomDaMelodia
import com.victormenegate.ninho.filhote.brincar.vento
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** As regras das quatro brincadeiras novas, sem tela. */
class JogosTest {
    private val quadro = 1f / 60

    // ---- petiscos ----

    /** Joga a partida inteira levando ele, a cada quadro, para onde [aonde] disser. Devolve o fim e tudo que ele mordeu. */
    private fun partida(semente: Int, aonde: (Petiscos) -> Float): Pair<Petiscos, List<Petisco>> {
        var j = Petiscos(semente, alto = 1.8f)
        val mordeu = mutableListOf<Petisco>()
        var quadros = 0
        while (!j.acabou && quadros++ < 60 * 60) {
            val passo = avancar(ir(j, aonde(j)), quadro, j.x, .3f)
            j = passo.jogo
            mordeu += passo.pegou.map { it.o.qual }
        }
        assertTrue("a partida acaba", j.acabou)
        return j to mordeu
    }

    @Test fun `antes do primeiro toque nada cai`() {
        var j = Petiscos(1, alto = 1.8f)
        repeat(300) { j = avancar(j, quadro, .5f, .3f).jogo }
        assertEquals(1f, j.resta)
        assertEquals(emptyList<Caindo>(), j.caindo)
    }

    /** O sorteio nunca pede o impossível: quem vai sempre atrás do próximo pega quase tudo, sem ter de morder limão. */
    @Test fun `da para pegar quase tudo`() {
        for (semente in 1..12) {
            val (fim, mordeu) = partida(semente) { it.proximo?.x ?: it.x }
            val limoes = mordeu.count { it == Petisco.LIMAO }
            assertTrue("$semente: ${mordeu.size} de ${fim.soltos}", mordeu.size - limoes >= (fim.soltos * .75f))
            assertTrue("$semente: $limoes limões", limoes <= 4)
            assertEquals("$semente: ${fim.pontos}", 3, METAS.getValue("petiscos").estrelas(fim.pontos))
        }
    }

    @Test fun `o dourado abre uma chuva so de coisa boa, e o relogio espera por ela`() {
        val dourado = Caindo(0, Petisco.DOURADO, .5f, 2f, andou = .85f)
        val limao = Caindo(1, Petisco.LIMAO, .5f, 2f, andou = .3f)
        var j = Petiscos(1, alto = 1.8f, comecou = true, tempo = 9f, caindo = listOf(dourado, limao), soltos = 2, marcados = 1)
        var chuvas = 0
        while (chuvas == 0) {
            val p = avancar(j, quadro, .5f, .3f)
            if (p.momento == Momento.CHUVA) chuvas++
            j = p.jogo
        }
        val parou = j.tempo
        var antes = j.x
        var pegou = 0
        repeat((CHUVA_S * 60).toInt() - 1) {
            assertTrue("nada de limão na chuva", j.caindo.none { it.qual == Petisco.LIMAO && it.andou < 1f })
            // Quem acompanha o próximo com o dedo pega a chuva inteira: as gotas vêm num vaivém.
            val p = avancar(ir(j, j.proximo?.x ?: j.x), quadro, j.x, .3f)
            j = p.jogo
            pegou += p.pegou.size
            assertTrue("não pula", abs(j.x - antes) < .06f)
            antes = j.x
        }
        assertEquals(parou, j.tempo)
        assertTrue("pegou $pegou", pegou >= 16)
        repeat(10) { j = avancar(j, quadro, j.x, .3f).jogo }
        assertTrue(j.tempo > parou)
    }

    @Test fun `quem perde o dourado ganha outra chance antes do final`() {
        for (semente in 1..12) {
            var j = Petiscos(semente, alto = 1.8f, comecou = true)
            var vieram = 0
            while (!j.acabou) {
                val p = avancar(j, quadro, 9f, .3f)
                if (p.momento == Momento.DOURADO) vieram++
                j = p.jogo
            }
            assertEquals("$semente", 2, vieram)
        }
    }

    @Test fun `no final tudo vale o dobro`() {
        fun vale(tempo: Float): Int {
            val osso = Caindo(0, Petisco.OSSO, .5f, 2f, andou = .85f)
            var p = avancar(Petiscos(1, alto = 1.8f, comecou = true, tempo = tempo, caindo = listOf(osso), proximoEm = 99f, marcados = 9), quadro, .5f, .3f)
            while (p.pegou.isEmpty()) p = avancar(p.jogo, quadro, .5f, .3f)
            return p.pegou.single().pontos
        }
        assertEquals(3, vale(10f))
        assertEquals(6, vale(PETISCOS_S - FINAL_DOS_PETISCOS_S + .1f))
    }

    @Test fun `as macas esperam no galho e a melancia cai mais devagar`() {
        var j = Petiscos(1, alto = 1.8f, comecou = true)
        while (j.marcados == 0) j = avancar(j, quadro, 9f, .3f).jogo
        val macas = j.caindo.filter { it.qual == Petisco.MACA }
        assertEquals(4, macas.size)
        assertTrue(macas.all { it.espera > 0 && it.ondeX > .7f })
        assertTrue("nunca duas juntas", macas.map { it.espera }.sorted().zipWithNext().all { (a, b) -> b - a > .3f })
        assertTrue(Petisco.MELANCIA.peso > Petisco.BISCOITO.peso && Petisco.CENOURA.peso < Petisco.BISCOITO.peso)
    }

    @Test fun `limao tira pontos, para a sequencia e nunca deixa devendo`() {
        val limao = Caindo(0, Petisco.LIMAO, .5f, 2f, andou = .85f)
        val j = Petiscos(1, alto = 1.8f, comecou = true, caindo = listOf(limao), pontos = 1, seguidos = 4, proximoEm = 99f)
        var passo = avancar(j, quadro, .5f, .3f)
        repeat(30) { if (passo.pegou.isEmpty()) passo = avancar(passo.jogo, quadro, .5f, .3f) }
        assertEquals(listOf(-2), passo.pegou.map { it.pontos })
        assertEquals(0, passo.jogo.pontos)
        assertEquals(0, passo.jogo.seguidos)
        // Fazendo careta ele não anda.
        val parado = avancar(ir(passo.jogo, .9f), quadro, .5f, .3f).jogo
        assertEquals(passo.jogo.x, parado.x)
        assertFalse(parado.correndo)
    }

    @Test fun `depois de cinco em seguida cada um vale mais, e deixar cair recomeca`() {
        fun comUm(seguidos: Int, x: Float) = Petiscos(
            1, alto = 1.8f, comecou = true, caindo = listOf(Caindo(0, Petisco.BISCOITO, x, 2f, andou = .85f)), seguidos = seguidos, proximoEm = 99f,
        )
        fun ate(j: Petiscos): Pair<Int?, Petiscos> {
            var atual = j
            repeat(60) {
                val p = avancar(atual, quadro, .5f, .3f)
                atual = p.jogo
                p.pegou.firstOrNull()?.let { return it.pontos to atual }
            }
            return null to atual
        }
        assertEquals(1, ate(comUm(4, .5f)).first)
        assertEquals(2, ate(comUm(5, .5f)).first)
        val (nada, caiu) = ate(comUm(5, .9f))
        assertNull(nada)
        assertEquals(0, caiu.seguidos)
    }

    @Test fun `o tempo acaba mas o que esta no ar ainda vale`() {
        var j = Petiscos(3, alto = 1.8f, comecou = true)
        while (j.tempo < PETISCOS_S) j = avancar(j, quadro, 9f, .3f).jogo
        assertTrue(j.caindo.any { it.andou < 1f })
        assertFalse(j.acabou)
        val soltos = j.soltos
        repeat(180) { j = avancar(j, quadro, 9f, .3f).jogo }
        assertTrue(j.acabou)
        assertEquals("nada de novo depois do fim", soltos, j.soltos)
    }

    // ---- copinhos ----

    private fun ate(j: Copinhos, vez: VezDosCopos): Copinhos {
        var atual = j
        var quadros = 0
        while (atual.vez != vez && quadros++ < 60 * 60) atual = avancar(atual, quadro)
        assertEquals(vez, atual.vez)
        return atual
    }

    @Test fun `quem segue o copo certo acerta todas e joga a de ouro`() {
        for (semente in 1..20) {
            var j = Copinhos(semente)
            repeat(RODADAS_DOS_COPINHOS + 1) { rodada ->
                j = ate(j, VezDosCopos.ESCOLHENDO)
                assertEquals(rodada, j.rodada)
                assertEquals((0..<RODADAS[rodada].copos).toList(), j.ordem.sorted())
                j = escolher(j, j.certo)
                assertTrue(j.acertou)
                j = avancar(j, quadro)
            }
            assertTrue(j.deOuro)
            j = ate(j, VezDosCopos.FIM)
            assertEquals(RODADAS_DOS_COPINHOS + 1, j.acertos)
            // De primeira em todas: cinco de quinze e a de ouro de trinta.
            assertEquals(5 * 15 + 30, j.pontos)
        }
    }

    @Test fun `quem erra uma nao ve a de ouro, e quem joga ate o fim ja tem estrela`() {
        var j = Copinhos(4)
        repeat(RODADAS_DOS_COPINHOS) { rodada ->
            j = ate(j, VezDosCopos.ESCOLHENDO)
            j = avancar(escolher(j, if (rodada == 2) j.ordem.first { it != j.certo } else j.certo), quadro)
        }
        j = ate(j, VezDosCopos.FIM)
        assertEquals(listOf(true, true, false, true, true), j.placar)
        val metas = METAS.getValue("copinhos")
        assertEquals(1, metas.estrelas(0))
        assertEquals("quatro certas são duas estrelas", 2, metas.estrelas(j.pontos))
        assertEquals("todas e a de ouro, mesmo devagar, são três", 3, metas.estrelas(5 * 10 + 25))
    }

    @Test fun `responder na hora vale mais, e na duvida vale o de sempre`() {
        assertEquals(15, pontosPela(.5f, ouro = false))
        assertEquals(10, pontosPela(5f, ouro = false))
        assertEquals(25, pontosPela(5f, ouro = true))
        val esperas = listOf(.5f, 1f, 1.5f, 2f, 3f, 4f).map { pontosPela(it, false) }
        assertEquals(esperas.sortedDescending(), esperas)
    }

    /** No meio da troca os copos se cruzam sem pular: de um quadro para o outro ninguém anda mais que um pedacinho. */
    @Test fun `os copos nunca pulam de lugar`() {
        for (semente in 1..8) for (rodada in RODADAS.indices) {
            var j = Copinhos(semente, rodada)
            while (j.vez != VezDosCopos.ESCOLHENDO) {
                val novo = avancar(j, quadro)
                for (copo in j.ordem) {
                    val andou = abs(novo.onde(copo).lugar - j.onde(copo).lugar)
                    assertTrue("$semente: o copo $copo andou $andou", andou < .25f)
                }
                j = novo
            }
            assertEquals(RODADAS[rodada].trocas, j.feitas)
        }
    }

    @Test fun `na finta eles comecam a trocar e voltam, e na dupla trocam dois pares`() {
        var fintas = 0
        var duplas = 0
        for (semente in 1..10) for (rodada in RODADAS.indices) {
            var j = Copinhos(semente, rodada)
            while (j.vez != VezDosCopos.ESCOLHENDO) {
                val vez = j.trocas.getOrNull(j.feitas).takeIf { j.vez == VezDosCopos.MISTURANDO }
                val antes = j.ordem
                var longe = 0f
                val feitas = j.feitas
                while (j.feitas == feitas && j.vez != VezDosCopos.ESCOLHENDO) {
                    j = avancar(j, quadro)
                    if (vez != null) longe = maxOf(longe, abs(j.onde(antes[vez[0].a]).lugar - vez[0].a))
                    if (vez == null && j.vez == VezDosCopos.MISTURANDO) break
                }
                if (vez == null) continue
                if (vez[0].finta) {
                    fintas++
                    assertEquals(antes, j.ordem)
                    assertTrue("$longe", longe > .3f)
                } else assertEquals("mudam os da troca, e só eles", vez.flatMap { listOf(it.a, it.b) }.toSet(), antes.indices.filter { antes[it] != j.ordem[it] }.toSet())
                if (vez.size == 2) duplas++
            }
        }
        assertEquals(10 * RODADAS.sumOf { it.fintas }, fintas)
        assertEquals(10 * RODADAS.sumOf { it.duplas }, duplas)
    }

    @Test fun `errar mostra o vazio, depois o certo, e a partida segue`() {
        var j = ate(Copinhos(5), VezDosCopos.ESCOLHENDO)
        val errado = j.ordem.first { it != j.certo }
        j = escolher(j, errado)
        repeat(24) { j = avancar(j, quadro) }
        assertEquals(1f, j.levantado(errado), .01f)
        assertEquals(0f, j.levantado(j.certo))
        while (j.tempo < REVELA_S + .3f) j = avancar(j, quadro)
        assertEquals(1f, j.levantado(j.certo), .01f)
        // Mudar de ideia não vale.
        assertEquals(j, escolher(j, j.certo))
        j = ate(j, VezDosCopos.MOSTRANDO)
        assertEquals(1, j.rodada)
        assertEquals(0, j.acertos)
    }

    @Test fun `nas primeiras os olhos dele entregam, e depois so para quem demora`() {
        val j = ate(Copinhos(9), VezDosCopos.ESCOLHENDO)
        assertEquals(j.ordem.indexOf(j.certo).toFloat(), j.palpite)
        val dificil = ate(Copinhos(9, rodada = 3), VezDosCopos.ESCOLHENDO)
        val palpites = generateSequence(dificil) { avancar(it, quadro) }.take(230).map { it.palpite }.toList()
        assertTrue("na quarta ele procura em todos", palpites.min() < .3f && palpites.max() > 2.7f)
        val demorou = generateSequence(dificil) { avancar(it, quadro) }.first { it.tempo > DEMORA_S }
        assertTrue(demorou.ajudando)
        assertEquals(demorou.ordem.indexOf(demorou.certo).toFloat(), demorou.palpite)
    }

    // ---- bolhas ----

    @Test fun `sem tocar o tempo nao corre, mas ja ha bolha para tocar`() {
        var j = Bolhas(1, alto = 1.8f)
        repeat(120) { j = avancar(j, quadro).jogo }
        assertEquals(1f, j.resta)
        assertTrue(j.bolhas.any { it.h in .2f..1.5f })
    }

    @Test fun `de bolha em bolha sem pousar cada uma vale mais`() {
        var j = Bolhas(2, alto = 1.8f)
        val ganhou = mutableListOf<Int>()
        var quadros = 0
        while (ganhou.size < 5 && quadros++ < 2_000) {
            // Espera começar a cair para mirar a próxima, como quem joga bem.
            if (j.alvo == null && j.vh <= 0) j.bolhas.filter { it.h in .45f..1.5f }.minByOrNull { abs(it.h - j.h) }?.let { j = pular(j, it) }
            val passo = avancar(j, quadro)
            j = passo.jogo
            passo.estouros.forEach { ganhou += it.pontos - it.bolha.tipo.bonus }
        }
        assertEquals(listOf(1, 2, 3, 4, 5), ganhou)
        // Dali em diante todas valem o mesmo.
        val perto = Voadora(99, .7f, .8f, .1f, 0f, 0f)
        var passo = avancar(pular(Bolhas(1, alto = 1.8f, x = .5f, h = .5f, noAr = 8, bolhas = listOf(perto)), perto), quadro)
        while (passo.estouros.isEmpty()) passo = avancar(passo.jogo, quadro)
        assertEquals(MAIOR_SALTO, passo.estouros.single().pontos)
        assertEquals(9, passo.jogo.noAr)
    }

    @Test fun `quando ele pousa a conta recomeca`() {
        var j = Bolhas(2, alto = 1.8f)
        repeat(30) { j = avancar(j, quadro).jogo }
        j = pular(j, j.bolhas.first { it.h > .4f })
        var pousos = 0
        repeat(240) {
            val passo = avancar(j, quadro)
            passo.estouros.forEach { assertEquals(1, it.noAr) }
            if (passo.pousou) pousos++
            j = passo.jogo
        }
        assertEquals(1, pousos)
        assertEquals(0f, j.h)
        assertEquals(0, j.noAr)
    }

    @Test fun `o dedo do lado da bolha ainda vale, e no vazio nao`() {
        var j = Bolhas(4, alto = 1.8f)
        repeat(20) { j = avancar(j, quadro).jogo }
        val b = j.bolhas.first()
        assertEquals(b, bolhaEm(j, b.ondeX + b.raio + .04f, b.h))
        assertNull(bolhaEm(j, b.ondeX, 9f))
    }

    @Test fun `ele acaba de voar antes de a partida acabar, e nunca da um tranco de lado`() {
        for (semente in 1..6) {
            var j = Bolhas(semente, alto = 1.8f)
            var quadros = 0
            while (!j.acabou && quadros++ < 60 * 60) {
                if (j.alvo == null) j.bolhas.randomOrNull(Random(quadros))?.let { j = pular(j, it) }
                val antes = j
                j = avancar(j, quadro).jogo
                assertTrue("dentro da tela: ${j.x} ${j.h}", j.x in .139f..0.861f && j.h in -.25f..2.1f)
                assertTrue("andou ${j.x - antes.x}", abs(j.x - antes.x) <= 3.6f * quadro + .001f)
            }
            assertTrue(j.acabou)
            assertEquals(0f, j.h)
            assertTrue("${j.tempo}", j.tempo >= BOLHAS_S)
            assertTrue("${j.pontos}", j.pontos > 60)
        }
    }

    @Test fun `dedo mais rapido que ele nao se perde, as bolhas entram na fila`() {
        fun parada(n: Int, x: Float) = Voadora(n, x, .8f, .09f, 0f, 0f)
        val tres = listOf(parada(90, .2f), parada(91, .5f), parada(92, .8f))
        var j = Bolhas(1, alto = 1.8f, bolhas = tres, sopradas = 50, proximaEm = 99f)
        for (b in tres) j = pular(j, b)
        // Tocar de novo na mesma não a põe na fila duas vezes.
        j = pular(j, tres[2])
        val ordem = mutableListOf<Int>()
        repeat(120) { val p = avancar(j, quadro); j = p.jogo; ordem += p.estouros.map { it.bolha.numero } }
        assertEquals(listOf(90, 91, 92), ordem)
        assertEquals(1 + 2 + 3, j.pontos)
    }

    @Test fun `a gigante aguenta duas batidas e na terceira se parte em varias`() {
        val gigante = Voadora(90, .5f, .8f, .2f, 0f, 0f, Recheio.GIGANTE, vidas = 3)
        var j = Bolhas(1, alto = 1.8f, bolhas = listOf(gigante), sopradas = 91, proximaEm = 99f)
        repeat(3) { j = pular(j, gigante) }
        val batidas = mutableListOf<Boolean>()
        var quadros = 0
        while (batidas.size < 3 && quadros++ < 600) { val p = avancar(j, quadro); j = p.jogo; batidas += p.estouros.map { it.inteira } }
        assertEquals(listOf(true, true, false), batidas)
        assertEquals(DENTRO_DA_GIGANTE, j.bolhas.size)
        assertEquals("cada uma com o seu número", DENTRO_DA_GIGANTE, j.bolhas.map { it.numero }.toSet().size)
    }

    @Test fun `o arco-iris leva as vizinhas uma a uma, e as de longe ficam`() {
        fun parada(n: Int, x: Float, h: Float, tipo: Recheio = Recheio.COMUM) = Voadora(n, x, h, .09f, 0f, 0f, tipo)
        val arco = parada(90, .5f, .8f, Recheio.ARCO_IRIS)
        var j = Bolhas(1, alto = 1.8f, bolhas = listOf(arco, parada(91, .3f, .8f), parada(92, .8f, .9f), parada(93, .5f, 1.6f)), sopradas = 94, proximaEm = 99f)
        j = pular(j, arco)
        val vieram = mutableListOf<Int>()
        repeat(90) { val p = avancar(j, quadro); j = p.jogo; vieram += p.estouros.map { it.bolha.numero } }
        assertEquals(listOf(90, 91, 92), vieram)
        assertEquals(listOf(93), j.bolhas.map { it.numero })
    }

    @Test fun `as que sobram no fim estouram sozinhas e contam`() {
        var j = Bolhas(3, alto = 1.8f, comecou = true)
        while (j.resta > 0f) j = avancar(j, quadro).jogo
        val sobraram = j.bolhas.size
        assertTrue("$sobraram", sobraram >= 5 && !j.acabou && j.latindo)
        var quadros = 0
        while (!j.acabou && quadros++ < 600) j = avancar(j, quadro).jogo
        assertTrue(j.acabou)
        assertTrue("${j.pontos} de $sobraram", j.pontos in sobraram - 4..sobraram)
    }

    @Test fun `o vento empurra e nenhuma bolha sai pelos lados`() {
        assertEquals(0f, vento(1f))
        assertTrue(vento(9.5f) > .2f && vento(20.5f) < -.2f)
        var j = Bolhas(8, alto = 1.8f, comecou = true)
        while (!j.acabou) {
            j = avancar(j, quadro).jogo
            assertTrue(j.bolhas.all { it.x in .04f..0.96f })
        }
    }

    // ---- dança ----

    private val NOTAS = Jeito.CALMA.notas

    /** Acerta tudo, na hora. */
    private fun perfeita(jeito: Jeito, ouro: Int? = null) =
        jeito.notas.fold(Danca(jeito, ouro)) { d, n -> d.seguir(n.em).tocar(n.lado).first }

    @Test fun `as notas caem no tempo da musica, da entrada ao fim`() {
        assertEquals(63, NOTAS.size)
        assertEquals(4f, NOTAS.first().em)
        // As três batidas que fecham a música.
        assertEquals(listOf(36f, 36.75f, 37.5f), NOTAS.takeLast(3).map { it.em })
        // Quatro palmas chamam o refrão.
        assertEquals(listOf(27f, 27.25f, 27.5f, 27.75f), NOTAS.filter { it.em in 27f..<28f }.map { it.em })
        assertTrue(NOTAS.zipWithNext().all { (a, b) -> b.em - a.em >= .25f })
    }

    @Test fun `na hora e perfeito, perto e bom, longe nao acontece nada`() {
        val nota = NOTAS.first()
        fun em(t: Float) = Danca().seguir(t).tocar(nota.lado).second
        assertEquals(Acerto.PERFEITO, em(nota.em + .05f))
        assertEquals(Acerto.BOM, em(nota.em - .15f))
        assertNull(em(nota.em - .4f))
        val outro = Lado.entries.first { it != nota.lado }
        assertNull(Danca().seguir(nota.em).tocar(outro).second)
        // A mesma nota não paga duas vezes.
        val (uma, _) = Danca().seguir(nota.em).tocar(nota.lado)
        assertNull(uma.tocar(nota.lado).second)
        assertEquals(2, uma.pontos)
    }

    @Test fun `deixar passar zera as seguidas mas nao tira ponto`() {
        var d = Danca()
        for (n in NOTAS.take(4)) d = d.seguir(n.em).tocar(n.lado).first
        assertEquals(4, d.seguidas)
        d = d.seguir(NOTAS[4].em + FOLGA_S + .02f)
        assertEquals(0, d.seguidas)
        assertEquals(8, d.pontos)
        assertTrue(d.perdida(NOTAS[4]))
    }

    @Test fun `quem danca ate o fim ja tem estrela, e quem acerta tudo tem tres`() {
        for (jeito in Jeito.entries) {
            val metas = METAS.getValue(jeito.id)
            assertEquals(1, metas.estrelas(Danca(jeito).seguir(39f).pontos))
            val d = perfeita(jeito)
            assertEquals(3, metas.estrelas(d.pontos))
            // As nove primeiras simples, o resto em dobro.
            assertEquals(9 * 2 + (jeito.notas.size - 9) * 4, d.pontos)
            assertFalse(d.acabou)
            assertTrue(d.seguir(39f).acabou)
        }
    }

    @Test fun `a agitada tem mais notas, pares para as duas maos e o mesmo fim`() {
        val notas = Jeito.AGITADA.notas
        assertTrue(notas.size > NOTAS.size * 1.5f)
        val horas = notas.groupBy { it.em }
        for (juntas in horas.values) {
            if (juntas.size == 1) assertFalse(juntas.single().dupla)
            else assertEquals(listOf(Lado.ESQUERDA to true, Lado.DIREITA to true), juntas.map { it.lado to it.dupla })
        }
        assertTrue(horas.values.count { it.size == 2 } >= 10)
        assertTrue(horas.keys.sorted().zipWithNext().all { (a, b) -> b - a >= .25f })
        assertEquals(listOf(36f, 36.75f, 37.5f), horas.keys.sorted().takeLast(3))
        // Um dedo de cada lado, no mesmo instante.
        val par = notas.first { it.dupla }
        val d = Danca(Jeito.AGITADA).seguir(par.em).tocar(Lado.ESQUERDA).first.tocar(Lado.DIREITA).first
        assertEquals(2, d.feitas.size)
    }

    @Test fun `dez em seguida acendem o palco e tudo vale o dobro, ate deixar passar uma`() {
        var d = Danca()
        for (n in NOTAS.take(ACENDE - 1)) d = d.seguir(n.em).tocar(n.lado).first
        assertFalse(d.aceso)
        assertEquals(18, d.pontos)
        d = NOTAS[ACENDE - 1].let { d.seguir(it.em).tocar(it.lado).first }
        assertTrue(d.aceso)
        assertEquals(22, d.pontos)
        d = d.seguir(NOTAS[ACENDE].em + FOLGA_S + .02f)
        assertFalse(d.aceso)
        d = NOTAS[ACENDE + 1].let { d.seguir(it.em).tocar(it.lado).first }
        assertEquals(24, d.pontos)
    }

    @Test fun `a nota de ouro vem sozinha, no meio da musica, e vale mais`() {
        for (jeito in Jeito.entries) for (semente in 1..60) {
            val d = novaDanca(jeito, Random(semente))
            val nota = jeito.notas.single { it.numero == d.ouro }
            assertFalse(nota.dupla)
            assertTrue(nota.em in 12f..<36f)
            assertEquals(OURO_VALE, d.seguir(nota.em).tocar(nota.lado).first.pontos)
        }
        assertEquals(perfeita(Jeito.CALMA).pontos + 2 * (OURO_VALE - 2), perfeita(Jeito.CALMA, 40).pontos)
    }

    @Test fun `cada acerto toca a nota que o xilofone esta tocando`() {
        // O som de estrela é um sol agudo, a gravação aceita de meia a duas vezes a velocidade.
        for (jeito in Jeito.entries) assertTrue(jeito.notas.all { tomDaMelodia(it.em) in .5f..2f })
        val sol = 1567.98f
        assertEquals("dó, mi, sol, lá, uma oitava acima", listOf(1046.5f, 1318.5f, 1568f, 1760f), List(4) { tomDaMelodia(4 + it * .25f) * sol }.map { Math.round(it * 2) / 2f })
        assertEquals("as batidas do fim", listOf(1568f, 2093f, 2093f), listOf(36f, 36.75f, 37.5f).map { Math.round(tomDaMelodia(it) * sol).toFloat() })
    }

    @Test fun `o relogio segue a musica, e sem ela anda sozinho`() {
        val mudo = RelogioDaDanca()
        repeat(90) { mudo.andar(quadro, null) }
        assertEquals(1f, mudo.tempo, .05f)

        // A música demora a sair e o aparelho só conta de 40 em 40 ms: ele não treme nem se perde.
        val r = RelogioDaDanca()
        repeat(12) { r.andar(quadro, null) }
        assertEquals(0f, r.tempo)
        var antes = 0f
        for (i in 0..600) {
            val musica = i * quadro
            val t = r.andar(quadro, (musica * 1000 / 40).toInt() * 40)
            assertTrue("não volta", t >= antes)
            assertEquals(musica, t, .06f)
            antes = t
        }
        // Se a música se atrasou de verdade, ele vai aonde ela está.
        assertEquals(5f, r.andar(quadro, 5_000), .001f)
    }

    @Test fun `todo lado tem nota`() = Lado.entries.forEach { l -> assertNotNull(NOTAS.firstOrNull { it.lado == l }) }
}
