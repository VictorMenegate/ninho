package com.victormenegate.ninho

import androidx.compose.ui.geometry.Offset
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Tesouro
import com.victormenegate.ninho.filhote.brincar.CAMADAS_DE_TERRA
import com.victormenegate.ninho.filhote.brincar.Caca
import com.victormenegate.ninho.filhote.brincar.Enterrado
import com.victormenegate.ninho.filhote.brincar.EtapaDoTesouro
import com.victormenegate.ninho.filhote.brincar.LATIDO_S
import com.victormenegate.ninho.filhote.brincar.MONTINHO_S
import com.victormenegate.ninho.filhote.brincar.Montinho
import com.victormenegate.ninho.filhote.brincar.PEDRA_DURA
import com.victormenegate.ninho.filhote.brincar.RASTRO_S
import com.victormenegate.ninho.filhote.brincar.Temperatura
import com.victormenegate.ninho.filhote.brincar.ateOProximo
import com.victormenegate.ninho.filhote.brincar.avancar
import com.victormenegate.ninho.filhote.brincar.bater
import com.victormenegate.ninho.filhote.brincar.cavar
import com.victormenegate.ninho.filhote.brincar.distancia
import com.victormenegate.ninho.filhote.brincar.enterrar
import com.victormenegate.ninho.filhote.brincar.esconder
import com.victormenegate.ninho.filhote.brincar.espalhar
import com.victormenegate.ninho.filhote.brincar.guiar
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TesouroTest {
    private fun passar(c: Caca, segundos: Float): Caca {
        var agora = c
        repeat((segundos * 60).toInt()) { agora = avancar(agora, 1 / 60f) }
        return agora
    }

    @Test fun `o lugar e o mesmo para os dois, cabe na tela e comeca frio ou morno`() {
        for (semente in 0..500) {
            val alvo = enterrar(semente)
            assertEquals(alvo, enterrar(semente))
            assertTrue(alvo.x in .14f..(.86f) && alvo.y in 0f..1f)
            assertTrue(Caca(alvo).temperatura != Temperatura.QUENTE)
        }
    }

    @Test fun `esquenta chegando perto`() {
        val c = Caca(Offset(.2f, .2f))
        val calores = listOf(Offset(.9f, 1f), Offset(.6f, .6f), Offset(.35f, .4f), Offset(.2f, .2f)).map { c.copy(ele = it).calor }
        assertEquals(calores.sorted(), calores)
        assertEquals(1f, calores.last())
        assertEquals(Temperatura.FRIO, c.copy(ele = Offset(.9f, 1f)).temperatura)
        assertEquals(Temperatura.QUENTE, c.copy(ele = Offset(.3f, .25f)).temperatura)
    }

    @Test fun `ele anda ate onde o dedo pediu, sem correr`() {
        val c = guiar(Caca(Offset(.2f, .1f)), Offset(.85f, .9f))
        val um = passar(c, .3f)
        assertTrue(um.andando && um.paraDireita)
        assertTrue(um.ele.x < .75f)
        val la = passar(c, 3f)
        assertEquals(Offset(.85f, .9f), la.ele)
        assertFalse(la.andando)
        assertEquals(EtapaDoTesouro.FAREJANDO, la.etapa)
    }

    @Test fun `atras de um dedo lento ele segue farejando e olha para onde vai`() {
        var c = passar(guiar(Caca(Offset(.2f, .1f)), Offset(.8f, .8f)), 1f)
        repeat(60) {
            c = avancar(guiar(c, c.ele - Offset(.003f, 0f)), 1 / 60f)
            assertTrue(c.andando)
        }
        assertFalse(c.paraDireita)
        assertFalse(passar(c, .5f).andando)
    }

    @Test fun `perto do tesouro ele vai sozinho, late e deixa cavar`() {
        val alvo = Offset(.2f, .1f)
        val c = passar(guiar(Caca(alvo), Offset(.27f, .16f)), 2.5f)
        assertEquals(EtapaDoTesouro.LATINDO, c.etapa)
        assertEquals(alvo, c.ele)
        assertEquals(EtapaDoTesouro.CAVANDO, passar(c, LATIDO_S).etapa)
    }

    @Test fun `quem nao acha ganha um brilho no lugar`() {
        val c = Caca(Offset(.2f, .1f))
        assertEquals(0f, passar(c, 10f).ajuda)
        assertTrue(passar(c, 17f).ajuda > .3f)
        assertEquals(1f, passar(c, 25f).ajuda)
    }

    @Test fun `os montinhos sao os mesmos para os dois, longe do tesouro e um do outro`() {
        for (semente in 0..500) {
            val alvo = enterrar(semente)
            val (a, b) = espalhar(semente)
            assertEquals(listOf(a, b), espalhar(semente))
            assertTrue(a.coisa != b.coisa)
            for (p in listOf(a, b)) {
                assertTrue(p.onde.x in .1f..(.9f) && p.onde.y in 0f..1f)
                assertTrue("semente $semente", distancia(p.onde, alvo) > .2f)
            }
            assertTrue(distancia(a.onde, b.onde) > .2f)
        }
    }

    @Test fun `num montinho ele para, acha uma coisa a toa e segue para onde ia com o cheiro do tesouro`() {
        val alvo = Offset(.2f, .1f)
        val monte = Montinho(Offset(.7f, .5f), Enterrado.TENIS)
        val achou = generateSequence(guiar(Caca(alvo, montinhos = listOf(monte)), Offset(.85f, .3f))) { avancar(it, 1 / 60f) }
            .first { it.etapa == EtapaDoTesouro.MONTINHO }
        assertEquals("para com o focinho nele, e nao em cima", monte.aoLado(.5f), achou.ele)
        assertTrue(achou.paraDireita && achou.ele.x < monte.onde.x)
        assertEquals(listOf(monte.copy(achada = true)), achou.montinhos)
        assertEquals(achou.montinhos.single(), achou.vendo)
        assertEquals("o dedo nao o tira dali", EtapaDoTesouro.MONTINHO, avancar(guiar(achou, Offset(.1f, .9f)), 1 / 60f).etapa)
        val depois = passar(achou, MONTINHO_S + .1f)
        assertEquals(EtapaDoTesouro.FAREJANDO, depois.etapa)
        assertTrue(depois.rastro > RASTRO_S - .2f)
        val la = passar(depois, 3f)
        assertEquals("cada montinho so uma vez", EtapaDoTesouro.FAREJANDO, la.etapa)
        assertEquals(Offset(.85f, .3f), la.ele)
        assertEquals(0f, passar(la, RASTRO_S).rastro)
    }

    @Test fun `quem aponta o proprio montinho nao o leva para dentro do buraco, e parado ele nao vai sozinho`() {
        val monte = Montinho(Offset(.7f, .5f), Enterrado.LIMAO)
        val c = Caca(Offset(.2f, .1f), montinhos = listOf(monte))
        val la = passar(guiar(c, monte.onde), 6f)
        assertEquals(monte.aoLado(.5f), la.ele)
        assertTrue(la.montinhos.single().achada)
        val perto = c.copy(ele = Offset(.6f, .5f))
        assertEquals(perto.ele, passar(perto, 3f).ele)
    }

    @Test fun `o cheiro do primeiro montinho leva para o quente, e o do segundo acerta`() {
        for (semente in 0..500) {
            val c = esconder(semente)
            val um = c.copy(montinhos = c.montinhos.mapIndexed { i, m -> m.copy(achada = i == 0) })
            val la = um.copy(ele = um.cheiro)
            assertEquals("semente $semente", Temperatura.QUENTE, la.temperatura)
            assertEquals("ainda falta um pouco", EtapaDoTesouro.FAREJANDO, passar(la, .1f).etapa)
            assertEquals(c.alvo, c.copy(montinhos = c.montinhos.map { it.copy(achada = true) }).cheiro)
        }
    }

    @Test fun `ao lado do montinho ele sempre cabe na tela, e a coisa tambem`() {
        for (semente in 0..500) for (p in espalhar(semente)) for (vem in listOf(0f, .5f, 1f)) {
            assertTrue("semente $semente", p.aoLado(vem).x in .1f..(.9f))
            assertTrue(p.caiu.y < 1.1f)
        }
    }

    @Test fun `na camada dela aparece uma pedra, que so sai batendo`() {
        var c = Caca(Offset(.2f, .1f), etapa = EtapaDoTesouro.CAVANDO, pedraEm = 2)
        while (c.pedra == 0) c = cavar(c, .3f)
        assertEquals(2, c.camadas)
        assertEquals("esfregar nao adianta", c, cavar(c, 1f))
        repeat(PEDRA_DURA) { c = bater(c) }
        assertEquals(0, c.pedra)
        var pedras = 0
        while (c.etapa == EtapaDoTesouro.CAVANDO) {
            c = cavar(c, .3f)
            if (c.pedra > 0) pedras++
        }
        assertEquals("so ha uma", 0, pedras)
        assertEquals(EtapaDoTesouro.FECHADO, c.etapa)
    }

    @Test fun `cavar abre em camadas e para no bau`() {
        var c = Caca(Offset(.2f, .1f), etapa = EtapaDoTesouro.CAVANDO)
        val camadas = mutableListOf<Int>()
        var vezes = 0
        while (c.etapa == EtapaDoTesouro.CAVANDO) {
            c = cavar(c, .3f)
            camadas += c.camadas
            vezes++
        }
        assertEquals((0..CAMADAS_DE_TERRA).toList(), camadas.distinct())
        assertTrue(vezes in 15..30)
        assertEquals(EtapaDoTesouro.FECHADO, c.etapa)
        assertEquals(c, cavar(c, 1f))
    }

    @Test fun `antes de achar nao se cava, e um puxao so nao abre tudo`() {
        val c = Caca(Offset(.2f, .1f))
        assertEquals(c, cavar(c, 1f))
        assertTrue(cavar(c.copy(etapa = EtapaDoTesouro.CAVANDO), 50f).cavado < .1f)
    }

    @Test fun `o proximo vem na meia-noite do casal`() {
        fun as_(hora: Int, minuto: Int) = ZonedDateTime.of(2026, 12, 23, hora, minuto, 0, 0, ZoneId.of("America/Sao_Paulo")).toInstant().toEpochMilli()
        assertEquals("9\u00A0h", ateOProximo(as_(15, 0), "America/Sao_Paulo"))
        assertEquals("20\u00A0min", ateOProximo(as_(23, 40), "America/Sao_Paulo"))
    }

    @Test fun `ha tesouro ate um dos dois achar o do dia`() {
        val hoje = LocalDate.of(2026, 12, 23)
        val f = Filhote("Golden", 0, 0, emptyMap())
        assertTrue(f.temTesouro(hoje))
        assertTrue(f.copy(tesouro = Tesouro("2026-12-22", "ana", 5, null)).temTesouro(hoje))
        assertFalse(f.copy(tesouro = Tesouro("2026-12-23", "ana", 5, null)).temTesouro(hoje))
        val lido = Filhote.de(mapOf("nome" to "Golden", "tesouro" to mapOf("dia" to "2026-12-23", "quem" to "beto", "ossinhos" to 0L, "item" to "bolo")))
        assertEquals(Tesouro("2026-12-23", "beto", 0, "bolo"), lido.tesouro)
    }
}
