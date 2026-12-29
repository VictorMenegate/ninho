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
import androidx.compose.ui.unit.Density
import com.victormenegate.ninho.datas.Data
import com.victormenegate.ninho.desenho.Desenho
import com.victormenegate.ninho.desenho.Traco
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Cuidado
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Necessidade
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.Tesouro
import com.victormenegate.ninho.filhote.casa.CasaConteudo
import com.victormenegate.ninho.humor.Humor
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.recados.Recado
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.pecas.BarraDeBaixo
import java.time.LocalDate
import java.time.ZonedDateTime
import org.junit.Test
import org.robolectric.annotation.Config

/** A casa num dia tranquilo, num dia cheio e em cada lugar da loja. */
class CasaDiasFotos : Fotos() {
    private val agora = ZonedDateTime.parse("2026-12-23T15:00:00-03:00").toInstant().toEpochMilli()
    private val natal = Data("d", "Natal", LocalDate.of(2020, 12, 25), true, "presente", "ana")
    private val desenho = Desenho(
        0xFFFFF6E3.toInt(),
        listOf(
            Traco(0xFFF0574A.toInt(), 60, listOf(250, 420, 330, 330, 430, 330, 500, 420, 570, 330, 670, 330, 750, 420, 700, 540, 500, 740, 300, 540, 250, 420)),
            Traco(0xFF2F6BFF.toInt(), 36, listOf(180, 860, 400, 820, 600, 880, 820, 840)),
        ),
    )

    private fun filhote(barriga: Int = 82, banho: Int = 64, energia: Int = 91, carinho: Int = 70, tesouro: Boolean = false) = Filhote(
        nome = "Golden", nasceu = 0, xp = 105,
        necessidades = mapOf(
            Necessidade.BARRIGA to barriga, Necessidade.BANHO to banho, Necessidade.ENERGIA to energia, Necessidade.CARINHO to carinho,
        ).mapValues { Filhote.Medida(it.value.toDouble(), agora) },
        tesouro = if (tesouro) null else Tesouro("2026-12-23", "ana", 8, null),
    )

    private val tranquilo = filhote()
    private val cheio = filhote(barriga = 14, energia = 22, banho = 9, tesouro = true)
        .copy(ultimo = Cuidado("beto", "banho", agora - 600_000), vestindo = mapOf(Lugar.CABECA to "gorro", Lugar.PESCOCO to "cachecol"))

    @Composable
    private fun Casa(s: Sessao.Juntos, ele: Filhote, tudo: Boolean = false) = Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            CasaConteudo(
                s, ele, Contrato.de(LocalContext.current), agora, {}, { Premio(2, 0, subiu = false, aprendeu = false) },
                desenho = desenho, data = natal, humorDoOutro = if (tudo) Humor.FELIZ else null, conteiMeuHumor = !tudo,
                recado = if (tudo) Recado("r", "beto", "Deixei chocolate na gaveta", agora, false) else null, figurinhaNova = tudo,
            )
        }
        BarraDeBaixo(Rota.CASA, {})
    }

    @Test fun tranquilo() = foto("dia-tranquilo") { Casa(ana, tranquilo) }
    @Test fun tranquiloRoxo() = foto("dia-tranquilo-roxo", Paleta.ROXO) { Casa(beto, tranquilo.copy(cenario = "quintal")) }
    @Test fun fomeESono() = foto("dia-fome-e-sono") { Casa(ana, filhote(barriga = 14, energia = 22)) }
    @Test fun cheio() = foto("dia-cheio") { Casa(ana, cheio, tudo = true) }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun baixa() {
        foto("dia-tranquilo-baixa") { Casa(ana, tranquilo) }
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun baixaCheia() = foto("dia-cheio-baixa", Paleta.ROXO) {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) { Casa(beto, cheio, tudo = true) }
    }

    /** Metade de um celular aberto: ele, o que ele mais precisa e os botões. */
    @Config(qualifiers = "w852dp-h420dp-hdpi")
    @Test fun dividida() = foto("dia-cheio-dividida") { Casa(ana, cheio, tudo = true) }

    @Test fun lugares() {
        val lojas = listOf("quintal", "praia", "neve", "estrelas", "cerejeiras", "outono", "parque", "lua", "arraial", "quarto")
        var lugar by mutableStateOf(lojas.first())
        foto("dia-em-${lojas.first()}") { Casa(ana, tranquilo.copy(cenario = lugar)) }
        for (id in lojas.drop(1)) {
            lugar = id
            denovo("dia-em-$id", 600)
        }
    }
}
