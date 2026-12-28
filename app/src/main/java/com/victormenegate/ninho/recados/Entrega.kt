package com.victormenegate.ninho.recados

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.BOCA
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.brincar.Letreiro
import com.victormenegate.ninho.filhote.brincar.explosao
import com.victormenegate.ninho.filhote.brincar.poeira
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.Cenario
import com.victormenegate.ninho.filhote.casa.Particulas
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.imagem
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.sombra
import java.io.IOException
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout

/** Os passos da entrega: o papel vira envelope, ele o pega, corre até o correio da outra pessoa e volta. */
internal class Entrega {
    val dobra = Animatable(0f)
    val voo = Animatable(0f)

    /** De 0, aqui na frente, a 1, junto do correio. */
    val longe = Animatable(0f)

    /** Da boca dele para o correio. */
    val passa = Animatable(0f)

    /** Na meia-volta ele estreita e abre de novo. */
    val largura = Animatable(1f)
    var animacao by mutableStateOf(Animacao.PARADO)
        private set
    var naBoca by mutableStateOf(false)
        private set
    var entregue by mutableStateOf(false)
        private set

    /** Ele chegou lá e a resposta ainda não. */
    var esperando by mutableStateOf(false)
        private set

    /** [mandar] grava enquanto ele corre. Se não deu, ele volta com o envelope na boca e o erro segue para a tela. */
    suspend fun levar(mandar: suspend () -> Unit = {}) {
        try {
            coroutineScope {
                // Sem rede a chamada não pode prender a tela.
                val pedido = async { runCatching { withTimeout(15_000) { mandar() } } }
                ir()
                esperando = pedido.isActive
                pedido.await().getOrElse {
                    // O estouro do prazo é um cancelamento e passaria calado pela Tarefa.
                    if (it is TimeoutCancellationException) throw IOException(it)
                    throw it
                }
            }
        } catch (e: Exception) {
            esperando = false
            if (longe.value > 0) voltar()
            recomecar()
            throw e
        }
        esperando = false
        naBoca = false
        passa.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
        entregue = true
        Sons.tocar(Som.ENVIO)
        delay(520)
    }

    private suspend fun ir() {
        dobra.animateTo(1f, tween(460, easing = FastOutSlowInEasing))
        delay(80)
        voo.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        naBoca = true
        delay(260)
        virar(Animacao.INDO)
        longe.animateTo(1f, tween(860, easing = LinearOutSlowInEasing))
        virar(Animacao.PARADO)
    }

    suspend fun voltar() {
        virar(Animacao.VINDO)
        longe.animateTo(0f, tween(800, easing = FastOutLinearInEasing))
        animacao = if (naBoca) Animacao.TRISTE else Animacao.PULO
        if (naBoca) delay(450)
    }

    private suspend fun virar(para: Animacao) {
        largura.animateTo(.12f, tween(90, easing = LinearEasing))
        animacao = para
        largura.animateTo(1f, tween(110, easing = LinearEasing))
    }

    private suspend fun recomecar() {
        dobra.snapTo(0f)
        voo.snapTo(0f)
        longe.snapTo(0f)
        animacao = Animacao.PARADO
        naBoca = false
    }
}

/** O fundo do jardim e o pé dele na frente, em alturas da tela. */
private const val HORIZONTE = .5f
private const val PE = .74f

/** Em que ponto da dobra o papel está de lado e passa a ser o envelope. */
private const val VIRA = .5f

/** Do tamanho com que ele chega ao correio de quem recebe, que fica à direita: assim aparece desde o começo. */
private const val PEQUENO = .32f
private const val CHEGA_EM = .56f
private const val CORREIO_EM = .8f

/** Na figura do correio: o pé, a fresta e onde vai a letra, em fração do lado. */
private val PE_DO_CORREIO = Offset(.5f, .92f)
private val FRESTA = Offset(.45f, .27f)
private val LETRA = Offset(.44f, .37f)

/**
 * A tela inteira da entrega. [papel] é o que ele leva, antes de virar envelope, com o meio em [altoDoPapel] da altura.
 * [chegou] diz se o servidor já tem. O que mais a tela mostrar vai em [frente]; [vez] e [aoAcabar] são da comemoração dele.
 */
@Composable
internal fun CenaDaEntrega(
    s: Sessao.Juntos,
    vestindo: Map<Lugar, String>,
    entrega: Entrega,
    altoDoPapel: Float = .24f,
    chegou: Boolean = true,
    vez: Int = 0,
    aoAcabar: () -> Unit = {},
    frente: @Composable BoxScope.() -> Unit = {},
    papel: @Composable () -> Unit,
) = BoxWithConstraints(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures {} }.clipToBounds()) {
    val densidade = LocalDensity.current
    val tela = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
    val lado = min(maxWidth * .86f, maxHeight * .46f)
    val ladoPx = with(densidade) { lado.toPx() }
    val soltas = remember { Particulas() }
    val tremor = LocalHapticFeedback.current
    val envelope = pintura(R.drawable.obj_envelope)
    val coracao = pintura(R.drawable.obj_coracao)

    fun escala() = 1 / (1 + (1 / PEQUENO - 1) * entrega.longe.value)
    fun pe() = Offset(tela.width * (.5f + (CHEGA_EM - .5f) * entrega.longe.value), tela.height * (HORIZONTE + (PE - HORIZONTE) * escala()))
    fun boca() = pe() + Offset(BOCA.x - .5f, BOCA.y - CHAO) * (ladoPx * escala())

    Cenario(imagem(R.drawable.cenario_jardim), maxHeight * HORIZONTE + 44.dp, Modifier.fillMaxSize(), zoom = 1.25f)

    val caixa = lado * .44f
    val caixaPx = ladoPx * .44f
    val canto = Offset(tela.width * CORREIO_EM, tela.height * (HORIZONTE + (PE - HORIZONTE) * PEQUENO)) - PE_DO_CORREIO * caixaPx
    val fresta = canto + FRESTA * caixaPx
    val sacode = remember { Animatable(0f) }
    LaunchedEffect(entrega.entregue) {
        if (!entrega.entregue) return@LaunchedEffect
        tremor.performHapticFeedback(HapticFeedbackType.Confirm)
        soltas.explosao(fresta, caixaPx * .16f, coracao)
        sacode.snapTo(1f)
        sacode.animateTo(0f, spring(dampingRatio = .22f, stiffness = 420f))
    }
    Correio(
        s,
        Modifier.size(caixa).graphicsLayer {
            transformOrigin = TransformOrigin(PE_DO_CORREIO.x, PE_DO_CORREIO.y)
            translationX = canto.x
            translationY = canto.y
            scaleX = 1 + .14f * sacode.value
            scaleY = 1 - .18f * sacode.value
        },
        caixa,
    )

    // ---- ele ----
    val correndo by remember { derivedStateOf { entrega.animacao == Animacao.INDO || entrega.animacao == Animacao.VINDO } }
    LaunchedEffect(correndo) {
        while (correndo) {
            soltas.poeira(pe(), escala() * .7f)
            delay(130)
        }
    }
    Spacer(Modifier.fillMaxSize().drawBehind { sombra(pe() - Offset(0f, ladoPx * escala() * .008f), ladoPx * escala() * .58f) })
    FilhoteAnimado(
        entrega.animacao,
        Modifier.size(lado).graphicsLayer {
            transformOrigin = TransformOrigin(.5f, CHAO)
            val e = escala()
            translationX = pe().x - size.width / 2
            translationY = pe().y - size.height * CHAO - (1 - entrega.largura.value) * size.height * .14f * e
            scaleX = e * entrega.largura.value
            scaleY = e
        },
        vestindo, vez,
        segurando = if (entrega.naBoca) "envelope" else null,
        aoAcabar = aoAcabar,
    )
    CamadaDe(soltas, Modifier.fillMaxSize())

    // ---- no alto o papel vira e é o envelope, que desce até a boca e, lá no fundo, entra no correio ----
    val aberto by remember { derivedStateOf { entrega.dobra.value < 1f } }
    if (aberto) Box(
        Modifier.fillMaxWidth().padding(top = (maxHeight * altoDoPapel - 75.dp).coerceAtLeast(0.dp)).height(150.dp).wrapContentHeight(unbounded = true),
        Alignment.Center,
    ) {
        Box(
            Modifier.graphicsLayer {
                val ida = (entrega.dobra.value / VIRA).coerceIn(0f, 1f)
                scaleX = (1 - .45f * ida) * cos(ida * PI.toFloat() / 2)
                scaleY = 1 - .45f * ida
                alpha = if (ida < 1f) 1f else 0f
            },
        ) { papel() }
    }
    Spacer(
        Modifier.fillMaxSize().drawBehind {
            val d = entrega.dobra.value
            val grande = 150.dp.toPx()
            // O tamanho que o envelope tem na boca dele.
            val naBoca = ladoPx * .22f * escala()
            if (!entrega.naBoca && entrega.passa.value == 0f && d > VIRA) {
                val v = entrega.voo.value
                val onde = lerp(Offset(size.width / 2, size.height * altoDoPapel), boca(), v)
                scale(sin((d - VIRA) / (1 - VIRA) * PI.toFloat() / 2), 1f, onde) {
                    desenharFigura(envelope, onde, grande + (naBoca - grande) * v, -8f * sin(v * PI.toFloat()))
                }
            }
            val p = entrega.passa.value
            if (p > 0f && !entrega.entregue) desenharFigura(
                envelope, lerp(boca(), fresta, p) - Offset(0f, ladoPx * .1f * 4 * p * (1 - p)), naBoca * (1 + 1.1f * p * (1 - p) * 4 - .1f * p),
                -14f * p, alfa = ((1 - p) / .12f).coerceIn(0f, 1f),
            )
        },
    )

    val texto = when {
        entrega.entregue -> if (chegou) "Foi pra ${s.outroNome}!" else "Vai quando conectar"
        entrega.animacao == Animacao.VINDO || entrega.animacao == Animacao.TRISTE -> "Não deu"
        entrega.esperando -> "Entregando…"
        else -> "Ele leva!"
    }
    val acima = with(densidade) { canto.y.toDp() } - 44.dp
    Box(Modifier.fillMaxWidth().offset(y = if (entrega.entregue) acima else maxHeight * .81f).padding(horizontal = 16.dp), Alignment.Center) {
        key(texto) { Letreiro(texto) }
    }
    frente()
}

/** A caixa de correio de quem recebe, na cor e com a letra da pessoa. */
@Composable
private fun Correio(s: Sessao.Juntos, modifier: Modifier, lado: Dp) = Box(modifier) {
    Image(pintura(if (s.corDoOutro == Paleta.AZUL) R.drawable.obj_correio_azul else R.drawable.obj_correio_roxo), null, Modifier.fillMaxSize())
    Text(
        s.outroNome.take(1).uppercase(),
        Modifier.align(BiasAlignment(2 * LETRA.x - 1, 2 * LETRA.y - 1)).clearAndSetSemantics {},
        color = Color.White, style = MaterialTheme.typography.headlineSmall, fontSize = with(LocalDensity.current) { (lado * .17f).toSp() },
    )
}
