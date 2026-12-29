package com.victormenegate.ninho

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.datas.Data
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Jeito
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Necessidade
import com.victormenegate.ninho.filhote.Tesouro
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.ninho.Lar
import com.victormenegate.ninho.humor.Humor
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.widget.MAIOR_LADO
import com.victormenegate.ninho.widget.Retrato
import com.victormenegate.ninho.widget.cena
import com.victormenegate.ninho.widget.farejou
import com.victormenegate.ninho.widget.ideiaDoJeito
import com.victormenegate.ninho.widget.oQueElePede
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class)
class RetratoTest {
    private val contexto = ApplicationProvider.getApplicationContext<Context>()
    private val agora = ZonedDateTime.parse("2026-12-23T15:00:00-03:00").toInstant().toEpochMilli()
    private val retrato = Retrato(
        "Beto", Paleta.AZUL, Paleta.ROXO, "America/Sao_Paulo",
        Filhote(
            "Golden", 0, 0, Necessidade.entries.associateWith { Filhote.Medida(100.0, agora) },
            vestindo = mapOf(Lugar.CABECA to "coroa"), cenario = "praia",
            tesouro = Tesouro("2026-12-23", "", 0, null),
        ),
        Humor.BRAVO, LocalDate.of(2026, 12, 23),
        listOf(Data("d", "Natal", LocalDate.of(2020, 12, 25), true, "presente", "")),
    )

    @Test fun guardaELeIgual() = runBlocking {
        Retrato.guardar(contexto, retrato)
        assertEquals(retrato, Retrato.ler(contexto))
    }

    @Test fun `morando no ninho, a copia leva as pecas de la`() = runBlocking {
        val ele = retrato.filhote.copy(mora = "jardim", pecas = setOf("casinha", "patinhos"))
        Retrato.guardar(contexto, retrato.copy(filhote = ele))
        assertEquals(Lar("praia", "jardim", setOf("casinha")), Retrato.ler(contexto)!!.filhote.lar)
    }

    @Test fun limpaESobeAVersao() = runBlocking {
        Retrato.guardar(contexto, retrato)
        val antes = Retrato.versao.value
        Retrato.guardar(contexto, null)
        assertNull(Retrato.ler(contexto))
        assertTrue(Retrato.versao.value > antes)
    }

    @Test fun quemSaiuNaoERegravado() = runBlocking {
        Retrato.guardar(contexto, null)
        Retrato.guardar(contexto, retrato) { false }
        assertNull(Retrato.ler(contexto))
    }

    @Test fun humorSoValeHoje() {
        assertEquals(Humor.BRAVO, retrato.humorDeHoje(agora))
        assertNull(retrato.humorDeHoje(agora + 24 * 3_600_000L))
    }

    @Test fun oTempoPassaNaCopia() = runBlocking {
        Retrato.guardar(contexto, retrato)
        val contrato = Contrato.de(contexto)
        val lido = Retrato.ler(contexto)!!.filhote
        assertEquals(Jeito.FELIZ, lido.jeito(contrato, agora))
        assertTrue(lido.jeito(contrato, agora + 1000 * 3_600_000L) !in setOf(Jeito.FELIZ, Jeito.BEM))
    }

    @Test fun soFarejaComEleBemEOTesouroEnterrado() {
        assertEquals(false, retrato.farejou(Jeito.FELIZ, agora))
        assertEquals("o de ontem já foi, o de hoje espera", true, retrato.farejou(Jeito.BEM, agora + 24 * 3_600_000L))
        val enterrado = retrato.copy(filhote = retrato.filhote.copy(tesouro = null))
        assertEquals(true, enterrado.farejou(Jeito.FELIZ, agora))
        assertEquals("a fome vem primeiro", false, enterrado.farejou(Jeito.FAMINTO, agora))
        assertEquals(Rota.TESOURO, oQueElePede(Jeito.FELIZ, farejou = true).first)
    }

    @Test fun cadaJeitoMostraUmaFiguraSua() {
        assertEquals("Com fome", ideiaDoJeito(Jeito.FAMINTO).descricao)
        assertEquals(Jeito.entries.size, Jeito.entries.map { ideiaDoJeito(it).figura }.toSet().size)
    }

    @Test fun cenaCabeNoLimite() {
        for ((w, h) in listOf(110f to 110f, 360f to 500f, 500f to 180f)) {
            val b = cena(contexto, Lar("sala"), Animacao.FELIZ, emptyMap(), w, h, 34f, 62f)
            assertTrue(maxOf(b.width, b.height) <= MAIOR_LADO)
        }
    }

    @Test fun atalhosAbremRotasQueExistem() {
        val xml = contexto.resources.getXml(R.xml.atalhos)
        val rotas = mutableListOf<String>()
        while (xml.next() != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            if (xml.eventType == org.xmlpull.v1.XmlPullParser.START_TAG && xml.name == "extra") {
                rotas += xml.getAttributeValue("http://schemas.android.com/apk/res/android", "value")
            }
        }
        assertEquals(listOf(Rota.DESENHAR, Rota.COMER, Rota.RECADO, Rota.PEDIDOS), rotas.map(Rota::de))
    }
}
