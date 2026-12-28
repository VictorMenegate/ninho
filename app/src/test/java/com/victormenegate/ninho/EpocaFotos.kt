package com.victormenegate.ninho

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import com.victormenegate.ninho.datas.Data
import com.victormenegate.ninho.datas.Epoca
import com.victormenegate.ninho.desenho.Desenho
import com.victormenegate.ninho.desenho.Traco
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Necessidade
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.Tesouro
import com.victormenegate.ninho.filhote.casa.CasaConteudo
import com.victormenegate.ninho.humor.Humor
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.pecas.BarraDeBaixo
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Test
import org.robolectric.annotation.Config

/** A casa nas semanas de festa. */
class EpocaFotos : Fotos() {
    private val desenho = Desenho(
        0xFFFFF6E3.toInt(),
        listOf(Traco(0xFFF0574A.toInt(), 60, listOf(250, 420, 330, 330, 430, 330, 500, 420, 570, 330, 670, 330, 750, 420, 700, 540, 500, 740, 300, 540, 250, 420))),
    )

    private fun filhote(agora: Long, bem: Boolean, cenario: String) = Filhote(
        nome = "Golden", nasceu = 0, xp = 105, cenario = cenario,
        necessidades = Necessidade.entries.associateWith { Filhote.Medida(if (bem || it == Necessidade.CARINHO) 82.0 else 12.0, agora) },
        tesouro = if (bem) Tesouro(LocalDate.ofEpochDay(agora / 86_400_000).toString(), "ana", 8, null) else null,
    )

    @Composable
    private fun Casa(s: Sessao.Juntos, epoca: Epoca, faltam: Long = 2, bem: Boolean = true, cenario: String = "sala") = Column(Modifier.fillMaxSize()) {
        val dia = epoca.cai(2027).minusDays(faltam)
        val agora = dia.atTime(15, 0).atZone(ZoneId.of(s.fuso)).toInstant().toEpochMilli()
        Box(Modifier.weight(1f)) {
            CasaConteudo(
                s, filhote(agora, bem, cenario), Contrato.de(LocalContext.current), agora, {}, { Premio(2, 0, subiu = false, aprendeu = false) },
                desenho = desenho, data = Data("d", "Nosso namoro", LocalDate.of(2020, 5, 14), true, "coracao", "ana"),
                humorDoOutro = if (bem) null else Humor.FELIZ, figurinhaNova = !bem, epoca = epoca,
            )
        }
        BarraDeBaixo(Rota.CASA, {}, pendentes = if (bem) 0 else 3, epoca = epoca)
    }

    @Test fun semanas() {
        var epoca by mutableStateOf(Epoca.entries.first())
        montar { Casa(ana, epoca) }
        for (e in Epoca.entries) {
            epoca = e
            denovo("festa-${e.name.lowercase()}", 2_400)
        }
    }

    @Test fun `no dia ele da os parabens`() {
        foto("festa-no-dia", Paleta.ROXO) { Casa(beto, Epoca.NATAL, faltam = 0, cenario = "neve") }
        tela.onNodeWithText("Feliz Natal!").assertExists()
        tela.mainClock.advanceTimeBy(3_000)
        tela.onNodeWithText("Feliz Natal!").assertDoesNotExist()
    }

    @Test fun `na semana ainda nao e o dia`() {
        foto("festa-tudo", Paleta.ROXO) { Casa(beto, Epoca.HALLOWEEN, bem = false, cenario = "quintal") }
        tela.onNodeWithText("Feliz Halloween!").assertDoesNotExist()
    }

    /** O pior caso: tela baixa, letra em 130% e tudo acontecendo. */
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun baixa() = foto("festa-baixa", depoisMs = 2_000) {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) { Casa(ana, Epoca.NATAL, bem = false) }
    }
}
