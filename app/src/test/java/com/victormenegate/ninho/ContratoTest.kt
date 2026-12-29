package com.victormenegate.ninho

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Jeito
import com.victormenegate.ninho.filhote.Necessidade
import com.victormenegate.ninho.filhote.TipoDeItem
import com.victormenegate.ninho.filhote.casa.contar
import com.victormenegate.ninho.filhote.casa.minutos
import com.victormenegate.ninho.filhote.ninho.Lar
import com.victormenegate.ninho.filhote.ninho.VAGAS
import com.victormenegate.ninho.tela.pecas.figuraDe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ContratoTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val contrato = Contrato.de(app)
    private val hora = 3_600_000L

    private fun filhote(barriga: Double = 100.0) = Filhote.de(
        mapOf(
            "xp" to 50L,
            "necessidades" to Necessidade.entries.associate {
                it.id to mapOf("valor" to if (it == Necessidade.BARRIGA) barriga else 100.0, "em" to 0L)
            },
            "ultimas" to mapOf("banho" to 0L),
        ),
    )

    @Test fun `todo item do contrato tem desenho`() {
        for (i in contrato.itens) assertNotEquals(i.id, R.drawable.obj_estrela, figuraDe(app, i.figura))
        assertEquals(11, contrato.itens.count { it.tipo == TipoDeItem.CENARIO })
    }

    @Test fun `toda peca do ninho tem lugar e desenho`() {
        assertEquals(contrato.ninho.associate { l -> l.id to l.pecas.map { it.id }.toSet() }, VAGAS.mapValues { (_, vagas) -> vagas.map { it.peca }.toSet() })
        for (l in contrato.ninho) assertNotEquals(l.id, R.drawable.obj_estrela, figuraDe(app, Lar("sala", l.id).fundo))
        for (p in contrato.ninho.flatMap { it.pecas }) assertNotEquals(p.id, R.drawable.obj_estrela, figuraDe(app, p.figura))
    }

    @Test fun `no ninho ele mora com as pecas daquele lugar, e em lugar desconhecido fica no cenario da loja`() {
        val ele = filhote().copy(cenario = "praia", pecas = setOf("casinha", "patinhos"))
        assertEquals(Lar("praia"), ele.lar)
        assertEquals(Lar("praia", "lago", setOf("patinhos")), ele.copy(mora = "lago").lar)
        assertEquals(Lar("praia"), ele.copy(mora = "vulcao").lar)
    }

    @Test fun `a barriga esvazia com o tempo e nunca passa do zero`() {
        val f = filhote()
        assertEquals(50, f.quanto(Necessidade.BARRIGA, contrato, 15 * hora))
        assertEquals(0, f.quanto(Necessidade.BARRIGA, contrato, 300 * hora))
    }

    @Test fun `o jeito vem da necessidade mais baixa`() {
        assertEquals(Jeito.FELIZ, filhote().jeito(contrato, 0))
        assertEquals(Jeito.BEM, filhote(45.0).jeito(contrato, 0))
        assertEquals(Jeito.FAMINTO, filhote(10.0).jeito(contrato, 0))
    }

    @Test fun `sono so conta quando da para dormir`() {
        fun cansado(dormiuEm: Long) = filhote(45.0).copy(
            necessidades = filhote(45.0).necessidades + (Necessidade.ENERGIA to Filhote.Medida(5.0, 0)),
            ultimas = mapOf("dormir" to dormiuEm),
        )
        assertEquals(Jeito.BEM, cansado(-hora).jeito(contrato, 0))
        assertEquals(Necessidade.BARRIGA, cansado(-hora).maisPrecisa(contrato, 0).first)
        assertEquals(Jeito.COM_SONO, cansado(-2 * hora).jeito(contrato, 0))
    }

    @Test fun `o leitor de tela acerta o singular`() {
        assertEquals("1 dia seguido", contar(1, "dia seguido", "dias seguidos"))
        assertEquals("2 dias seguidos", contar(2, "dia seguido", "dias seguidos"))
    }

    @Test fun `nivel, progresso e espera`() {
        val f = filhote()
        assertEquals(2, f.nivel(contrato))
        assertEquals(.25f, f.progresso(contrato), .001f)
        assertEquals(30 * 60_000L, f.esperaMs(Acao.BANHO, contrato, hora / 2))
        assertEquals(0, f.esperaMs(Acao.CARINHO, contrato, 0))
    }

    @Test fun `com o relogio do celular atrasado a espera nao passa da regra`() {
        assertEquals("60\u00A0min", minutos(filhote().esperaMs(Acao.BANHO, contrato, -400)))
        assertEquals(hora, filhote().esperaMs(Acao.BANHO, contrato, -15 * 60_000L))
    }
}
