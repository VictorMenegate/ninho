package com.victormenegate.ninho

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.datas.Data
import com.victormenegate.ninho.desenho.Desenho
import com.victormenegate.ninho.desenho.Traco
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Cuidado
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Necessidade
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.Tesouro
import com.victormenegate.ninho.filhote.casa.Brincadeiras
import com.victormenegate.ninho.filhote.casa.CasaConteudo
import com.victormenegate.ninho.humor.Humor
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.recados.Recado
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.pecas.BarraDeBaixo
import com.victormenegate.ninho.tela.pecas.ConteudoDaFolha
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlin.math.cos
import kotlin.math.sin

class CasaFotos : Fotos() {
    private val agora = ZonedDateTime.parse("2026-12-23T15:00:00-03:00").toInstant().toEpochMilli()
    private val cuidados = mutableListOf<Acao>()
    private val abertas = mutableListOf<Rota>()

    private fun filhote(barriga: Int = 82, banho: Int = 64, energia: Int = 91, carinho: Int = 70) = Filhote(
        nome = "Golden", nasceu = 0, xp = 105,
        necessidades = mapOf(
            Necessidade.BARRIGA to barriga, Necessidade.BANHO to banho, Necessidade.ENERGIA to energia, Necessidade.CARINHO to carinho,
        ).mapValues { Filhote.Medida(it.value.toDouble(), agora) },
        ultimo = Cuidado("beto", "banho", agora - 600_000),
    )

    private val natal = Data("d", "Natal", LocalDate.of(2020, 12, 25), true, "presente", "ana")
    private val coracao = Desenho(
        0xFFFFF6E3.toInt(),
        listOf(
            Traco(0xFFF0574A.toInt(), 60, (0..40).flatMap { i ->
                val t = i / 40.0 * 2 * Math.PI
                val x = 16 * sin(t) * sin(t) * sin(t)
                val y = 13 * cos(t) - 5 * cos(2 * t) - 2 * cos(3 * t) - cos(4 * t)
                listOf((500 + x * 20).toInt(), (470 - y * 20).toInt())
            }),
            Traco(0xFF2F6BFF.toInt(), 36, listOf(180, 860, 400, 820, 600, 880, 820, 840)),
        ),
    )
    private val recado = Recado("r", "beto", "Deixei chocolate na gaveta de cima", agora, false)

    @Composable
    private fun Casa(
        s: Sessao.Juntos, filhote: Filhote,
        desenho: Desenho? = coracao, data: Data? = natal, humor: Humor? = Humor.FELIZ, contei: Boolean = true,
        recado: Recado? = null, premio: Premio = Premio(2, 0, subiu = false, aprendeu = false), figurinhaNova: Boolean = false,
    ) = Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            CasaConteudo(
                s, filhote, Contrato.de(LocalContext.current), agora, { abertas += it }, { cuidados += it; premio },
                desenho = desenho, data = data, humorDoOutro = humor, conteiMeuHumor = contei, recado = recado, figurinhaNova = figurinhaNova,
            )
        }
        BarraDeBaixo(Rota.CASA, {})
    }

    @Test fun cheia() {
        foto("casa-cheia") { Casa(ana, filhote()) }
        tela.onNodeWithContentDescription("Energia, 91 de 100").performTouchInput { click() }
        denovo("casa-dormindo", 3_000)
        assertEquals(listOf(Acao.DORMIR), cuidados)
    }

    @Test fun vazia() = foto("casa-vazia-roxo", Paleta.ROXO) {
        Casa(
            Fotos.beto.copy(ossinhos = 1250), filhote(barriga = 18, banho = 45, carinho = 26).copy(
                nome = "Bartolomeu", xp = 290, cenario = "estrelas", ultimo = null, vestindo = mapOf(Lugar.CABECA to "coroa"),
            ),
            desenho = null, data = null, humor = null, contei = false, figurinhaNova = true,
        )
    }

    /** Carinho com o dedo chama o servidor uma vez só, e as estrelas voam para o nível. */
    @Test fun carinho() {
        foto("casa-recado") {
            Casa(ana, filhote(), data = natal.copy(titulo = "Aniversário de namoro", dia = LocalDate.of(2020, 5, 14), icone = "alianca"), contei = false, recado = recado)
        }
        val dele = tela.onNodeWithContentDescription("Golden")
        dele.performTouchInput { down(center) }
        repeat(20) { i ->
            dele.performTouchInput { moveBy(Offset(if (i / 5 % 2 == 0) 40f else -40f, -6f)) }
            tela.mainClock.advanceTimeBy(40)
        }
        denovo("casa-carinho", 60)
        assertEquals(emptyList<Acao>(), cuidados)
        dele.performTouchInput { up() }
        tela.mainClock.advanceTimeBy(750)
        assertEquals(listOf(Acao.CARINHO), cuidados)
        tela.mainClock.advanceTimeBy(1_500)
        dele.performTouchInput { click() }
        denovo("casa-bilhete", 900)
        assertEquals(listOf(Acao.CARINHO), cuidados)
    }

    @Test fun nivel() {
        foto("casa-ensinando", depoisMs = 100) { Casa(ana, filhote(carinho = 20).copy(cenario = "praia"), premio = Premio(10, 5, subiu = true, aprendeu = false)) }
        tela.onNodeWithContentDescription("Carinho, 20 de 100").performTouchInput { click() }
        denovo("casa-ensinando", 1_300)
        tela.onNodeWithContentDescription("Golden. Quero carinho").performTouchInput { down(center); moveBy(Offset(90f, 0f)); up() }
        denovo("casa-premio", 780)
        denovo("casa-nivel", 2_600)
    }

    /** Dormir tem espera: enquanto ela dura ele não pede o que ninguém pode dar. */
    @Test fun `com sono e sem poder dormir ele nao pede`() {
        foto("casa-sem-sono") { Casa(ana, filhote(energia = 12).copy(ultimas = mapOf("dormir" to agora - 600_000))) }
        tela.onNodeWithText("Tô com sono").assertDoesNotExist()
        tela.onNodeWithContentDescription("Energia, 12 de 100").performTouchInput { click() }
        denovo("casa-sem-sono", 600)
        tela.onNodeWithText("Sono em 80\u00A0min").assertExists()
        assertEquals(emptyList<Acao>(), cuidados)
    }

    /** Com a hora do celular dez minutos atrasada, o último carinho parece estar no futuro. */
    @Test fun `quem decide a espera do carinho e o servidor`() {
        foto("casa-carinho-de-novo") { Casa(ana, filhote().copy(ultimas = mapOf("carinho" to agora + 480_000))) }
        tela.onNodeWithContentDescription("Golden").performTouchInput { down(center); moveBy(Offset(90f, 0f)); up() }
        tela.mainClock.advanceTimeBy(500)
        assertEquals(listOf(Acao.CARINHO), cuidados)
    }

    @Test fun brincar() = foto("casa-brincar") {
        ConteudoDaFolha("Brincar") {
            Brincadeiras(filhote().copy(ultimas = mapOf("cabo" to agora - 120_000), truques = mapOf("sentar" to 5)), Contrato.de(LocalContext.current), agora) {}
        }
    }

    /** Num celular baixo as seis cabem sem rolar, e o tesouro já achado para de chamar. */
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun brincarBaixo() {
        foto("casa-brincar-baixa", Paleta.ROXO) {
            // O que a folha perde para a barra de status e a alça.
            Box(Modifier.padding(top = 72.dp)) {
                ConteudoDaFolha("Brincar") { Brincadeiras(filhote(), Contrato.de(LocalContext.current), agora, temTesouro = false) { abertas += it } }
            }
        }
        tela.onNodeWithContentDescription("Truques").assertIsDisplayed().performTouchInput { click() }
        assertEquals(listOf(Rota.TRUQUES), abertas)
    }

    @Test fun `a pa no chao leva ao tesouro, e some quando um dos dois acha`() {
        var ele by mutableStateOf(filhote())
        foto("casa-tesouro") { Casa(ana, ele) }
        tela.onNodeWithContentDescription("Tesouro do dia").performTouchInput { click() }
        assertEquals(listOf(Rota.TESOURO), abertas)
        ele = ele.copy(tesouro = Tesouro("2026-12-23", "beto", 5, null))
        tela.mainClock.advanceTimeBy(200)
        tela.onNodeWithContentDescription("Tesouro do dia").assertDoesNotExist()
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun baixa() = foto("casa-baixa") { Casa(ana, filhote(banho = 12)) }

    @Config(qualifiers = "w360dp-h760dp-xhdpi")
    @Test fun estreita() = foto("casa-estreita") { Casa(ana, filhote(energia = 12), contei = false) }
}
