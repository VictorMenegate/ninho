package com.victormenegate.ninho.desenho

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.casa.Confete
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.recados.CenaDaEntrega
import com.victormenegate.ninho.recados.Entrega
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import kotlinx.coroutines.delay

/** A folha vira envelope, ele leva e volta contente. O desenho já foi mandado: aqui é só a festa. */
@Composable
internal fun EntregaDoDesenho(
    desenho: Desenho,
    s: Sessao.Juntos,
    vestindo: Map<Lugar, String>,
    chegou: Boolean,
    aoDesenharOutro: () -> Unit,
    aoSair: () -> Unit,
) {
    val entrega = remember { Entrega() }
    var vez by remember { mutableIntStateOf(0) }
    val tela = LocalWindowInfo.current.containerDpSize
    BackHandler(onBack = aoSair)
    LaunchedEffect(Unit) {
        delay(120)
        entrega.levar()
        entrega.voltar()
    }
    CenaDaEntrega(
        s, vestindo, entrega, altoDoPapel = .32f, chegou = chegou, vez = vez, aoAcabar = { vez++ },
        frente = {
            if (entrega.entregue) {
                if (chegou) Confete(Modifier.fillMaxSize())
                Row(
                    Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BotaoGordo("Mais um", aoDesenharOutro, Modifier.weight(1f), icone = R.drawable.obj_lapis)
                    BotaoGordo("Pronto", aoSair, Modifier.weight(1f), Mel)
                }
            }
        },
    ) {
        Folha(desenho, Modifier.size(min(tela.width - 24.dp, tela.height * .5f)).clip(MaterialTheme.shapes.large))
    }
}
