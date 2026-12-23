package com.victormenegate.ninho.humor

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoFigura
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.Cabecalho
import com.victormenegate.ninho.tela.pecas.Campo
import com.victormenegate.ninho.tela.pecas.Cartao
import com.victormenegate.ninho.tela.pecas.Rosto
import java.time.LocalDate

@Composable
fun TelaHumor(s: Sessao.Juntos, nav: Navegador) {
    val hoje = hoje(s)
    val todos by remember(s.casalId, hoje) { humores(s) }.collectAsStateWithLifecycle(emptyList())
    HumorConteudo(s, hoje, todos, nav::voltar) { humor, frase ->
        contarHumor(s, humor, frase)
        nav.voltar()
    }
}

@Composable
fun HumorConteudo(
    s: Sessao.Juntos,
    hoje: LocalDate,
    humores: List<HumorDoDia>,
    aoVoltar: () -> Unit = {},
    aoSalvar: (Humor, String) -> Unit = { _, _ -> },
) {
    val jaContei = humores.firstOrNull { it.autor == s.uid && it.dia == hoje }
    // `null` enquanto a pessoa não mexe: vale o que já foi contado hoje, mesmo que chegue depois.
    var tocado by rememberSaveable { mutableStateOf<Humor?>(null) }
    var escrito by rememberSaveable { mutableStateOf<String?>(null) }
    val humor = tocado ?: jaContei?.humor
    val frase = escrito ?: jaContei?.frase.orEmpty()

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Cabecalho("Como você está?", aoVoltar = aoVoltar)
        Humor.entries.chunked(3).forEach { linha ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                for (um in linha) {
                    BotaoFigura(
                        um.figura, um.nome, { tocado = um }, Modifier.weight(1f),
                        if (um == humor) paleta.forte else Papel, figuraDp = 80.dp, escolhido = um == humor,
                    )
                }
            }
        }
        Campo(frase, { escrito = it }, "Uma frase (se quiser)", maximo = 140)
        BotaoGordo("Salvar", { humor?.let { aoSalvar(it, frase.trim()) } }, Modifier.fillMaxWidth(), ligado = humor != null)
        Tirinha(s, hoje, humores)
    }
}

/** Os últimos 14 dias dos dois, com hoje à direita. */
@Composable
private fun Tirinha(s: Sessao.Juntos, hoje: LocalDate, humores: List<HumorDoDia>) {
    val por = remember(humores) { humores.associateBy { it.autor to it.dia } }
    val dias = remember(hoje) { List(14) { hoje.minusDays(it.toLong()) } }
    Cartao(Modifier.fillMaxWidth().padding(top = 6.dp), recuo = 12.dp) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (quem in listOf(s.uid, s.outroUid)) {
                    Box(Modifier.height(48.dp), Alignment.Center) { Rosto(s.nomeDe(quem), s.corDe(quem)) }
                }
            }
            LazyRow(Modifier.weight(1f), reverseLayout = true, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(dias, key = { it.toString() }) { dia ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (dia == hoje) "Hoje" else "${dia.dayOfMonth}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (dia == hoje) paleta.tinta else paleta.tintaFraca,
                        )
                        for (quem in listOf(s.uid, s.outroUid)) {
                            val um = por[quem to dia]
                            Box(
                                Modifier.width(48.dp).height(48.dp).clip(CircleShape).background(s.corDe(quem).macio.copy(alpha = if (um == null) .45f else 1f))
                                    .semantics { if (um != null) contentDescription = "${s.nomeDe(quem)}, dia ${dia.dayOfMonth}: ${um.humor.nome}" },
                                Alignment.Center,
                            ) {
                                if (um != null) Image(painterResource(um.humor.figura), null, Modifier.size(40.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
