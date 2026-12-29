package com.victormenegate.ninho

import android.app.Application
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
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
import com.victormenegate.ninho.filhote.casa.Ficha
import com.victormenegate.ninho.filhote.ninho.Lar
import com.victormenegate.ninho.foto.Cena
import com.victormenegate.ninho.foto.Enquadre
import com.victormenegate.ninho.foto.Moldura
import com.victormenegate.ninho.foto.PoseDaFoto
import com.victormenegate.ninho.humor.Humor
import com.victormenegate.ninho.nuvem.DiasCuidados
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.recados.Recado
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.pecas.BarraDeBaixo
import com.victormenegate.ninho.tela.pecas.ConteudoDaFolha
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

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

    /** Mesmo sem ele precisar, todo cuidado fica a dois toques: o nível e o botão. */
    @Test fun cheia() {
        foto("casa-cheia") { Casa(ana, filhote()) }
        abrirFicha()
        tela.onNodeWithText("Dormir").performTouchInput { click() }
        denovo("casa-dormindo", 3_000)
        assertEquals(listOf(Acao.DORMIR), cuidados)
    }

    private fun abrirFicha() {
        tela.onNodeWithContentDescription("nível", substring = true).performTouchInput { click() }
        tela.mainClock.advanceTimeBy(800)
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
        tela.onNodeWithContentDescription("Golden. Quer carinho").performTouchInput { down(center); moveBy(Offset(90f, 0f)); up() }
        denovo("casa-premio", 780)
        denovo("casa-nivel", 2_600)
    }

    /** Dormir tem espera: enquanto ela dura ele não pede o que ninguém pode dar. */
    @Test fun `com sono e sem poder dormir ele nao pede`() {
        foto("casa-sem-sono") { Casa(ana, filhote(energia = 12).copy(ultimas = mapOf("dormir" to agora - 600_000))) }
        tela.onNodeWithContentDescription("Energia", substring = true).assertDoesNotExist()
        abrirFicha()
        tela.onNodeWithText("Dormir").performTouchInput { click() }
        denovo("casa-sem-sono", 600)
        tela.onNodeWithText("Sono em 80\u00A0min").assertExists()
        tela.onNodeWithContentDescription("Sem sono").assertExists()
        assertEquals(emptyList<Acao>(), cuidados)
    }

    /** Com a hora do celular dez minutos atrasada, o último carinho parece estar no futuro. */
    @Test fun `quem decide a espera do carinho e o servidor`() {
        foto("casa-carinho-de-novo") { Casa(ana, filhote().copy(ultimas = mapOf("carinho" to agora + 480_000))) }
        tela.onNodeWithContentDescription("Golden").performTouchInput { down(center); moveBy(Offset(90f, 0f)); up() }
        tela.mainClock.advanceTimeBy(500)
        assertEquals(listOf(Acao.CARINHO), cuidados)
    }

    /** Sobre branco, como na folha de verdade. Cada jogo com as estrelas do recorde dele; a dança, com as do melhor dos dois ritmos. */
    @Test fun brincar() {
        recordes("bolinha" to 30, "petiscos" to 95, "bolhas" to 20, "copinhos" to 3, "danca" to 80, "danca-agitada" to 270, "show" to 50)
        foto("casa-brincar") {
            Box(Modifier.background(Color.White)) {
                ConteudoDaFolha("Brincar") {
                    Brincadeiras(ana, filhote().copy(truques = mapOf("sentar" to 5)).jaGanhou(ana, agora, "cabo"), Contrato.de(LocalContext.current), agora) {}
                }
            }
        }
        for ((jogo, quantas) in listOf("Bolinha" to 3, "Petiscos" to 2, "Bolhas" to 1, "Copinhos" to 1, "Dança" to 3, "Truques" to 2, "Cabo de guerra" to 0)) {
            tela.onNodeWithContentDescription(jogo).assertContentDescriptionContains("$quantas de 3 estrelas")
        }
    }

    private fun recordes(vararg quais: Pair<String, Int>) =
        ApplicationProvider.getApplicationContext<Application>().getSharedPreferences("brincar", Context.MODE_PRIVATE).edit(commit = true) {
            for ((jogo, pontos) in quais) putInt("recorde-$jogo", pontos)
        }

    /** Num celular baixo as dez cabem sem rolar, e o tesouro já achado para de chamar. */
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun brincarBaixo() {
        recordes("petiscos" to 200, "esconde" to 50, "show" to 120)
        foto("casa-brincar-baixa", Paleta.ROXO) {
            // O que a folha perde para a barra de status e a alça.
            Box(Modifier.padding(top = 72.dp).background(Color.White)) {
                ConteudoDaFolha("Brincar") { Brincadeiras(beto, filhote().copy(tesouro = Tesouro(beto.diaEm(agora).toString(), "ana", 5, null)), Contrato.de(LocalContext.current), agora) { abertas += it } }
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

    /** Sem precisar de nada ele ainda diz por onde começar, e depois do primeiro cuidado o medidor sai. */
    @Test fun `na primeira vez ele diz por onde comecar`() {
        var ele by mutableStateOf(filhote(barriga = 60, carinho = 55, banho = 80).copy(xp = 0, ultimo = null))
        foto("casa-comeco") {
            Casa(ana.copy(ossinhos = 0, cuidados = DiasCuidados()), ele, desenho = null, data = null, humor = null, contei = false)
        }
        tela.onNodeWithContentDescription("Barriga, 60 de 100").performTouchInput { click() }
        assertEquals(listOf(Rota.COMER), abertas)
        ele = ele.copy(xp = 3)
        tela.mainClock.advanceTimeBy(600)
        tela.onNodeWithContentDescription("Barriga", substring = true).assertDoesNotExist()
    }

    /** Em tela baixa o lado dele depende do topo e do pé, que só se medem depois do primeiro quadro. */
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun `a casa abre com ele quieto no lugar`() {
        montar { Casa(ana, filhote()) }
        tela.mainClock.advanceTimeBy(64)
        val lado = { tela.onNodeWithContentDescription("Golden").getUnclippedBoundsInRoot().height }
        val ao = lado()
        repeat(12) {
            tela.mainClock.advanceTimeBy(48)
            assertEquals(ao.value, lado().value, .1f)
        }
    }

    /** Nada cobra antes: sem cuidado hoje a casa fica quieta. */
    @Test fun `o primeiro cuidado do dia conta quantos dias ja sao`() {
        var s by mutableStateOf(ana.copy(cuidados = DiasCuidados(12, "2026-12-20")))
        montar { Casa(s, filhote()) }
        tela.mainClock.advanceTimeBy(400)
        tela.onNodeWithText("dias cuidados", substring = true).assertDoesNotExist()
        s = s.copy(cuidados = DiasCuidados(13, "2026-12-23"))
        denovo("casa-dias-cuidados", 400)
        tela.onNodeWithText("13 dias cuidados!").assertExists()
        tela.mainClock.advanceTimeBy(3_000)
        tela.onNodeWithText("13 dias cuidados!").assertDoesNotExist()
    }

    /** Com a letra do Android em 130% o nome de cada medidor e o de cada cuidado ainda cabem. */
    @Test fun letraGrande() {
        var ele by mutableStateOf(filhote(barriga = 9, energia = 12))
        foto("casa-letra-grande") {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) { Casa(ana, ele, contei = false) }
        }
        fun cabe(texto: String) {
            val textos = mutableListOf<TextLayoutResult>()
            tela.onNodeWithText(texto, useUnmergedTree = true).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { ver -> ver(textos) }
            assertEquals(texto, false, textos.single().hasVisualOverflow)
        }
        cabe("Barriga")
        cabe("Energia")
        ele = filhote(banho = 9, carinho = 12)
        tela.mainClock.advanceTimeBy(600)
        cabe("Limpeza")
        cabe("Carinho")
    }

    @Test fun ficha() = foto("casa-ficha") { Ficha(barriga = 18, dias = 12) }

    /** Perto do fim não falta o que esperar. */
    @Test fun fichaDeLonge() = foto("casa-ficha-longe", Paleta.ROXO) { Ficha(barriga = 82, dias = 160, nivel = 29) }

    /** A tela mais estreita com a letra em 130%. */
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun fichaApertada() = foto("casa-ficha-apertada", Paleta.ROXO) {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) { Ficha(barriga = 82, dias = 1_340) }
    }

    @Composable
    private fun Ficha(barriga: Int, dias: Int, nivel: Int = 4) = Box(Modifier.background(Color.White)) {
        ConteudoDaFolha("Golden") {
            Ficha(
                filhote().copy(nivel = nivel, pontos = 62), Contrato.de(LocalContext.current),
                mapOf(Necessidade.BARRIGA to barriga, Necessidade.BANHO to 64, Necessidade.ENERGIA to 91, Necessidade.CARINHO to 45), dias, {}, {},
            )
        }
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun baixa() {
        foto("casa-baixa") { Casa(ana, filhote(banho = 12)) }
        tela.onNodeWithText("Natal").assertExists()
    }

    /** Com a barra de abas embaixo sobra menos ainda para a foto que chegou. */
    @Config(qualifiers = "w360dp-h592dp-xhdpi")
    @Test fun fotoEmTelaBaixa() {
        val foto = Cena(Lar("praia"), emptyMap(), PoseDaFoto.PATA, Enquadre(), Moldura.CORACOES, "Saudade", LocalDate.of(2026, 12, 23), Paleta.ROXO, Paleta.AZUL)
        foto("casa-foto-baixa") { Casa(ana, filhote(), recado = recado.copy(texto = "", foto = foto)) }
        tela.onNodeWithContentDescription("Trouxe uma foto").performTouchInput { click() }
        tela.mainClock.advanceTimeBy(600)
        Thread.sleep(1_200)
        tela.waitForIdle()
        denovo("casa-foto-baixa", 900)
        val barra = tela.onNodeWithText("Pedidos", useUnmergedTree = true).getUnclippedBoundsInRoot().top
        assertTrue(tela.onNodeWithText("Fechar").getUnclippedBoundsInRoot().bottom < barra)
    }

    @Config(qualifiers = "w360dp-h760dp-xhdpi")
    @Test fun estreita() = foto("casa-estreita") { Casa(ana, filhote(energia = 12), contei = false) }

    /** O pior caso do topo: tela estreita, letra em 130% e números de três algarismos. O nome dele encolhe, não some. */
    @Config(qualifiers = "w360dp-h760dp-xhdpi")
    @Test fun estreitaComLetraGrande() = foto("casa-estreita-letra-grande") {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) {
            Casa(ana.copy(ossinhos = 120), filhote(energia = 12))
        }
    }
}
