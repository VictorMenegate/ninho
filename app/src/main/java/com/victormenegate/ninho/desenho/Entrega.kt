package com.victormenegate.ninho.desenho

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.BOCA
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.casa.Confete
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import kotlinx.coroutines.delay

/** A folha vira envelope, ele leva correndo e volta contente. O desenho já foi mandado: aqui é só a festa. */
@Composable
internal fun Entrega(
    desenho: Desenho,
    s: Sessao.Juntos,
    vestindo: Map<Lugar, String>,
    chegou: Boolean,
    aoDesenharOutro: () -> Unit,
    aoSair: () -> Unit,
) {
    val dobra = remember { Animatable(0f) }
    val voo = remember { Animatable(0f) }
    /** Em larguras de tela, a partir do meio. */
    val passo = remember { Animatable(0f) }
    var animacao by remember { mutableStateOf(Animacao.PARADO) }
    var naBoca by remember { mutableStateOf(false) }
    var entregou by remember { mutableStateOf(false) }
    var vez by remember { mutableIntStateOf(0) }
    val tremor = LocalHapticFeedback.current
    BackHandler(onBack = aoSair)

    LaunchedEffect(Unit) {
        delay(120)
        dobra.animateTo(1f, tween(460, easing = FastOutSlowInEasing))
        voo.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        naBoca = true
        delay(260)
        animacao = Animacao.CORRENDO
        passo.animateTo(1f, tween(760, easing = FastOutLinearInEasing))
        naBoca = false
        entregou = true
        tremor.performHapticFeedback(HapticFeedbackType.Confirm)
        Sons.tocar(Som.ENVIO)
        passo.snapTo(-1f)
        passo.animateTo(0f, tween(800, easing = LinearOutSlowInEasing))
        animacao = Animacao.PULO
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(paleta.macio).clipToBounds()) {
        val largura = maxWidth
        val lado = min(maxWidth * .86f, maxHeight * .42f)
        val esquerda = (maxWidth - lado) / 2
        val topo = maxHeight * .7f - lado * CHAO
        val folha = min(maxWidth - 24.dp, maxHeight * .5f)
        val alto = maxHeight * .32f

        Text(
            when {
                !entregou -> "Ele leva!"
                chegou -> "Foi pra ${s.outroNome}!"
                else -> "Vai assim que tiver internet"
            },
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = maxHeight * if (entregou) .14f else .74f),
            style = if (entregou && chegou) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        FilhoteAnimado(
            animacao,
            Modifier.offset(esquerda, topo).size(lado).graphicsLayer { translationX = passo.value * largura.toPx() },
            vestindo, vez,
            segurando = if (naBoca) "envelope" else null,
        ) { vez++ }

        if (dobra.value < 1f) Folha(
            desenho,
            Modifier.offset((maxWidth - folha) / 2, alto - folha / 2).size(folha).graphicsLayer {
                val d = dobra.value
                scaleX = 1 - .62f * d
                scaleY = 1 - .72f * d
                rotationZ = -8f * d
                alpha = 1 - ((d - .6f) / .4f).coerceIn(0f, 1f)
            }.clip(MaterialTheme.shapes.large),
        )
        if (!naBoca && !entregou && dobra.value > .5f) {
            val grande = 150.dp
            Image(
                painterResource(R.drawable.obj_envelope), null,
                Modifier.size(grande).graphicsLayer {
                    val boca = Offset((esquerda + lado * BOCA.x).toPx(), (topo + lado * BOCA.y).toPx())
                    val onde = lerp(Offset(largura.toPx() / 2, alto.toPx()), boca, voo.value)
                    translationX = onde.x - size.width / 2
                    translationY = onde.y - size.height / 2
                    // Chega do tamanho que o envelope tem na boca dele.
                    val escala = 1f + (lado * .22f / grande - 1f) * voo.value
                    scaleX = escala
                    scaleY = escala
                    alpha = ((dobra.value - .5f) / .5f).coerceIn(0f, 1f)
                },
            )
        }
        if (entregou) {
            if (chegou) Confete(Modifier.fillMaxSize())
            Row(
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BotaoGordo("Mais um", aoDesenharOutro, Modifier.weight(1f), icone = R.drawable.obj_lapis)
                BotaoGordo("Pronto", aoSair, Modifier.weight(1f), Mel)
            }
        }
    }
}
