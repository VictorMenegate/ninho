package com.victormenegate.ninho

import android.content.ComponentName
import android.content.pm.ActivityInfo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.album.colunasDoAlbum
import com.victormenegate.ninho.desenho.DesenharConteudo
import com.victormenegate.ninho.desenho.Rascunho
import com.victormenegate.ninho.filhote.BauAberto
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.brincar.BolhasConteudo
import com.victormenegate.ninho.filhote.brincar.BolinhaConteudo
import com.victormenegate.ninho.filhote.brincar.CaboConteudo
import com.victormenegate.ninho.filhote.brincar.Camadas
import com.victormenegate.ninho.filhote.brincar.CopinhosConteudo
import com.victormenegate.ninho.filhote.brincar.DancaConteudo
import com.victormenegate.ninho.filhote.brincar.EscondeConteudo
import com.victormenegate.ninho.filhote.brincar.PasseioConteudo
import com.victormenegate.ninho.filhote.brincar.PetiscosConteudo
import com.victormenegate.ninho.filhote.brincar.Recorde
import com.victormenegate.ninho.filhote.brincar.TesouroConteudo
import com.victormenegate.ninho.filhote.brincar.fujao
import com.victormenegate.ninho.recados.RecadoConteudo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

/** Abrir, dobrar ou dividir a tela no meio de qualquer coisa: ela se ajeita, e o que estava no meio continua. */
@Config(qualifiers = "pt-rBR-w900dp-h891dp-hdpi")
class DobraFotos : Fotos() {
    private val fechado = DpSize(411.dp, 891.dp)
    private val aberto = DpSize(852.dp, 883.dp)
    private val deitado = DpSize(900.dp, 675.dp)
    private val dividida = DpSize(852.dp, 420.dp)
    private var janela by mutableStateOf(fechado)

    private val filhote = Filhote("Golden", 0, 105, emptyMap(), tem = setOf("sala", "quintal"), vestindo = mapOf(Lugar.PESCOCO to "bandana-roxa"))
    private val recorde = Recorde(0) {}
    private val cuidar: suspend () -> Premio = { Premio(6, 2, subiu = false, aprendeu = false) }

    private fun passar(ms: Long) = tela.mainClock.advanceTimeBy(ms)
    private fun abrir(conteudo: @Composable () -> Unit) = montar { Box(Modifier.requiredSize(janela)) { conteudo() } }

    @Composable private fun regras() = Contrato.de(LocalContext.current)

    /** Quem está jogando continua a mesma partida em cada tamanho. */
    @Test fun jogos() {
        val agora = 1_800_000_000_000
        val jogos: List<Pair<String, @Composable () -> Unit>> = listOf(
            "bolinha" to { BolinhaConteudo(ana, filhote, regras(), agora, {}, cuidar, semente = 2, recorde = recorde) },
            "petiscos" to { PetiscosConteudo(ana, filhote, regras(), agora, {}, cuidar, semente = 7, recorde = recorde) },
            "copinhos" to { CopinhosConteudo(ana, filhote, regras(), agora, {}, cuidar, semente = 7, recorde = recorde) },
            "bolhas" to { BolhasConteudo(ana, filhote, regras(), agora, {}, cuidar, semente = 7, recorde = recorde) },
            "danca" to { DancaConteudo(ana, filhote, regras(), agora, {}, cuidar) },
            "cabo" to { CaboConteudo(ana, filhote, regras(), agora, {}, cuidar, semente = 4) },
            "esconde" to { EscondeConteudo(ana, filhote, regras(), agora, {}, cuidar, semente = 3, recorde = recorde) },
            "tesouro" to { TesouroConteudo(ana, filhote, regras(), agora, {}, { BauAberto(cuidar(), null) }, {}, {}) },
            "passeio" to {
                val contexto = LocalContext.current
                PasseioConteudo(filhote, regras(), 3, remember { Camadas(contexto) }, cuidar, {}, {}, recorde)
            },
        )
        var qual by mutableIntStateOf(0)
        abrir { key(qual) { jogos[qual].second() } }
        for ((i, jogo) in jogos.withIndex()) {
            janela = fechado
            qual = i
            passar(1_500)
            if (jogo.first == "passeio") tela.onNodeWithText("Vamos!").performClick()
            passar(1_000)
            janela = aberto
            denovo("dobra-${jogo.first}-aberto", 700)
            janela = dividida
            denovo("dobra-${jogo.first}-dividida", 700)
        }
    }

    /** A bola que saiu da mão com o aparelho fechado ainda cai no balde com ele aberto. */
    @Test fun `abrir no meio do lançamento não perde a jogada`() {
        var pontos = 0
        // Numa partida em que ele não foge com a bola.
        val semente = (0..500 step 2).first { fujao(it) == null }
        abrir { BolinhaConteudo(ana, filhote, regras(), 1_800_000_000_000, {}, cuidar, semente = semente, recorde = Recorde(0) { pontos = it }) }
        passar(1_000)
        repeat(20) {
            if (pontos > 0) return@repeat
            tela.onNodeWithContentDescription("Lançar a bolinha").performSemanticsAction(SemanticsActions.OnClick)
            passar(400)
            janela = if (janela == fechado) aberto else fechado
            passar(5_000)
        }
        assertTrue("a partida chegou ao fim com pontos", pontos > 0)
    }

    @Test fun desenhar() {
        val r = Rascunho()
        abrir { DesenharConteudo(r, ana, null, filhote.vestindo, false, {}, {}, {}) }
        passar(400)
        tela.onNodeWithContentDescription("Cor mel").performClick()
        fun riscar() = tela.onNodeWithContentDescription("Folha de desenho").performTouchInput {
            down(Offset(width * .2f, height * .3f))
            for (i in 1..10) moveTo(Offset(width * (.2f + .06f * i), height * if (i % 2 == 0) .3f else .7f), 16)
            up()
        }
        riscar()
        janela = deitado
        denovo("dobra-desenhar-deitado")
        riscar()
        janela = dividida
        denovo("dobra-desenhar-dividida")
        riscar()
        janela = aberto
        denovo("dobra-desenhar-aberto")
        assertEquals("os três riscos na mesma folha", 3, r.tracos.size)
        assertEquals("com a mesma tinta", 1, r.tracos.map { it.cor }.toSet().size)
    }

    @Test fun `o recado escrito continua no papel`() {
        abrir { RecadoConteudo(ana, emptyList(), emptyMap(), { _, _ -> }, {}) }
        passar(400)
        tela.onNodeWithContentDescription("Seu recado").performTextInput("Oi amor")
        janela = deitado
        denovo("dobra-recado-deitado")
        tela.onNodeWithContentDescription("Seu recado").assertTextContains("Oi amor")
    }

    @Test fun `o álbum ganha colunas em vez de figurinhas gigantes`() {
        assertEquals(listOf(3, 3, 3, 5, 6, 6), listOf(320, 411, 500, 675, 852, 900).map { colunasDoAlbum(it.dp) })
    }

    /** Sem isto o Android recriaria a tela, e tudo o que está em `remember` voltaria ao começo. */
    @Test fun `mudar de tamanho não recria a tela`() {
        val contexto = ApplicationProvider.getApplicationContext<android.app.Application>()
        val muda = contexto.packageManager.getActivityInfo(ComponentName(contexto, MainActivity::class.java), 0).configChanges
        val pede = ActivityInfo.CONFIG_ORIENTATION or ActivityInfo.CONFIG_SCREEN_SIZE or ActivityInfo.CONFIG_SMALLEST_SCREEN_SIZE or
            ActivityInfo.CONFIG_SCREEN_LAYOUT or ActivityInfo.CONFIG_DENSITY
        assertEquals(pede, muda and pede)
    }
}
