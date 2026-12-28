package com.victormenegate.ninho.recados

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.BOCA
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.pintura
import java.io.IOException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout

/** O tempo da entrega: o papel vira envelope, o envelope vai para a boca e ele sai correndo. */
internal class Entrega {
    val dobra = Animatable(0f)
    val voo = Animatable(0f)
    val corrida = Animatable(0f)
    var animacao by mutableStateOf(Animacao.PARADO)
        private set
    var naBoca by mutableStateOf(false)
        private set

    /** [mandar] grava enquanto ele corre. Se não deu, ele volta ao começo e o erro segue para a tela. */
    suspend fun levar(mandar: suspend () -> Unit) {
        try {
            coroutineScope {
                // Sem rede a chamada não pode prender a tela.
                val pedido = async { runCatching { withTimeout(15_000) { mandar() } } }
                correr()
                pedido.await().getOrElse {
                    // O estouro do prazo é um cancelamento e passaria calado pela Tarefa.
                    if (it is TimeoutCancellationException) throw IOException(it)
                    throw it
                }
            }
            Sons.tocar(Som.ENVIO)
        } catch (e: Exception) {
            voltar()
            throw e
        }
    }

    private suspend fun correr() {
        dobra.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        delay(150)
        voo.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        naBoca = true
        delay(350)
        animacao = Animacao.CORRENDO
        delay(250)
        corrida.animateTo(1f, tween(900, easing = FastOutLinearInEasing))
    }

    private suspend fun voltar() {
        dobra.snapTo(0f)
        voo.snapTo(0f)
        corrida.snapTo(0f)
        animacao = Animacao.PARADO
        naBoca = false
    }
}

/** A tela inteira da entrega. [papel] é o que ele leva, antes de virar envelope. */
@Composable
internal fun CenaDaEntrega(vestindo: Map<Lugar, String>, entrega: Entrega, papel: @Composable () -> Unit) {
    // Enquanto ele leva, voltar e tocar não fazem nada.
    BackHandler {}
    BoxWithConstraints(
        Modifier.fillMaxSize().background(paleta.macio).pointerInput(Unit) { detectTapGestures {} }.clipToBounds(),
    ) {
        val lado = min(maxWidth * .86f, maxHeight * .46f)
        val esquerda = (maxWidth - lado) / 2
        val topo = maxHeight * .72f - lado * CHAO

        Text(
            if (entrega.corrida.value < 1f) "Ele leva!" else "Entregando...",
            Modifier.fillMaxWidth().padding(top = maxHeight * .80f),
            style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center,
        )
        FilhoteAnimado(
            entrega.animacao,
            Modifier.offset(esquerda, topo).size(lado).graphicsLayer {
                translationX = entrega.corrida.value * (this@BoxWithConstraints.maxWidth - esquerda).toPx()
            },
            vestindo,
            segurando = if (entrega.naBoca) "envelope" else null,
        )

        // O papel encolhe no alto e vira o envelope, que desce até a boca.
        val partida = Offset(.5f, .22f)
        if (entrega.dobra.value < 1f) {
            Box(
                Modifier.fillMaxWidth().padding(top = maxHeight * partida.y - 60.dp).height(150.dp).wrapContentHeight(unbounded = true),
                Alignment.Center,
            ) {
                Box(
                    Modifier.graphicsLayer {
                        val d = entrega.dobra.value
                        scaleX = 1 - .6f * d
                        scaleY = 1 - .7f * d
                        rotationZ = -8f * d
                        alpha = 1 - ((d - .55f) / .45f).coerceIn(0f, 1f)
                    },
                ) { papel() }
            }
        }
        if (!entrega.naBoca && entrega.dobra.value > .5f) {
            val grande = 150.dp
            Image(
                pintura(R.drawable.obj_envelope), null,
                Modifier.size(grande).graphicsLayer {
                    val v = entrega.voo.value
                    val de = Offset(this@BoxWithConstraints.maxWidth.toPx() * partida.x, this@BoxWithConstraints.maxHeight.toPx() * partida.y)
                    val ate = Offset((esquerda + lado * BOCA.x).toPx(), (topo + lado * BOCA.y).toPx())
                    translationX = de.x + (ate.x - de.x) * v - size.width / 2
                    translationY = de.y + (ate.y - de.y) * v - size.height / 2
                    // Chega do tamanho que o envelope tem na boca dele.
                    val escala = 1f + (lado * .22f / grande - 1f) * v
                    scaleX = escala
                    scaleY = escala
                    alpha = ((entrega.dobra.value - .5f) / .5f).coerceIn(0f, 1f)
                },
            )
        }
    }
}
