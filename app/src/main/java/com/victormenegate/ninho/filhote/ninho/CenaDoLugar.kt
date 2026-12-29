package com.victormenegate.ninho.filhote.ninho

import android.graphics.RectF
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSizeIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.scale
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Cantinho
import com.victormenegate.ninho.filhote.Peca
import com.victormenegate.ninho.filhote.casa.Noite
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.Cadeado
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.figura
import com.victormenegate.ninho.tela.pecas.imagem
import com.victormenegate.ninho.tela.pecas.pintura
import kotlin.math.min
import kotlin.math.roundToInt

/** Até onde do fundo a tela precisa mostrar: dali para baixo é só chão. */
private const val PISO = .82f

/** Onde o fundo cai numa vista de [largura] por [altura]: inteiro na largura, com o chão das peças sempre à vista. */
internal fun fundoEm(largura: Float, altura: Float): RectF {
    val alto = largura * 2
    val topo = min(0f, altura - PISO * alto)
    return RectF(0f, topo, largura, topo + alto)
}

/** Como uma peça está agora. [batidas] são os ossinhos que já chegaram nela, e [saltos], as vezes que ficou pronta à vista. */
internal data class NaCena(val posto: Int, val pronta: Boolean, val batidas: Int = 0, val saltos: Int = 0)

/**
 * Um lugar do ninho: o que já está lá e, em silhueta, o que falta, que se enche de cor com o que os dois põem. Trancado, ele aparece
 * inteiro no escuro: dá vontade de chegar lá.
 */
@Composable
internal fun CenaDoLugar(
    lugar: Cantinho,
    trancado: Boolean,
    como: (Peca) -> NaCena,
    escolhida: Peca,
    aoEscolher: (Peca) -> Unit,
    /** Onde cada peça está, em coordenadas da raiz. */
    aoSituar: (Peca, Offset) -> Unit,
    /** O que cobre o alto e o pé da vista. */
    coberto: Dp,
    embaixo: Dp,
    modifier: Modifier = Modifier,
) = BoxWithConstraints(modifier.fillMaxSize().clipToBounds()) {
    val densidade = LocalDensity.current
    val teto = with(densidade) { coberto.toPx() }
    val onde = with(densidade) { fundoEm(maxWidth.toPx(), (maxHeight - embaixo).toPx()) }
    val fundo = imagem(figura(Lar("sala", lugar.id).fundo))
    Spacer(
        Modifier.fillMaxSize().drawBehind {
            drawImage(
                fundo, dstOffset = IntOffset(0, onde.top.roundToInt()), dstSize = IntSize(size.width.roundToInt(), onde.height().roundToInt()),
                filterQuality = FilterQuality.Medium,
            )
        },
    )
    val figuras = VAGAS.getValue(lugar.id).map { vaga ->
        val peca = lugar.pecas.first { it.id == vaga.peca }
        val quadro = vaga.quadro(onde)
        // Em tela baixa o alto do céu fica de fora, e o que voa desce.
        if (vaga.v < .5f && quadro.top < teto) quadro.offset(0f, teto - quadro.top)
        val imagem = imagem(figura(vaga.figura))
        NoQuadro(vaga, peca, quadro, imagem, remember(imagem) { imagem.recheio() }, if (trancado) NaCena(peca.preco, pronta = true) else como(peca))
    }
    for (f in figuras) NoLugar(
        f, onde, escolhida = f.peca == escolhida && !trancado,
        aoTocar = { aoEscolher(f.peca) }.takeIf { !trancado },
        aoSituar = { aoSituar(f.peca, it) },
    )
    // Por cima de todas: a silhueta da peça da frente apagaria a placa da de trás.
    for (f in figuras) if (!f.como.pronta && f.como.posto < f.peca.preco) Box(Modifier.no(f.quadro), Alignment.TopCenter) {
        val lado = with(densidade) { f.quadro.width().toDp() }
        Placa(f.peca.preco - f.como.posto, f.peca == escolhida, Modifier.offset(lado * (f.cheio.center.x - .5f), lado * (f.cheio.top + f.vaga.placa) - 16.dp))
    }
    if (trancado) Box(Modifier.fillMaxSize().background(Noite.copy(alpha = .66f)).padding(bottom = embaixo), Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Cadeado(Color.White, 96.dp)
            Etiqueta("Nível ${lugar.nivel}", cor = Color.White)
        }
    }
}

/** Uma peça e o [quadro] em que ela cai na vista; o desenho ocupa dele só o que vai em [cheio]. */
private class NoQuadro(val vaga: Vaga, val peca: Peca, val quadro: RectF, val imagem: ImageBitmap, val cheio: Rect, val como: NaCena)

/** Solto das medidas da tela: a peça mais larga do que ela sairia espremida. */
@Composable
private fun Modifier.no(quadro: RectF): Modifier = offset { IntOffset(quadro.left.roundToInt(), quadro.top.roundToInt()) }
    .wrapContentSize(Alignment.TopStart, unbounded = true).size(with(LocalDensity.current) { quadro.width().toDp() })

/** De onde até onde o desenho ocupa o quadro dele, em fração. */
private fun ImageBitmap.recheio(): Rect {
    val lado = 48
    val pontos = IntArray(lado * lado)
    asAndroidBitmap().scale(lado, lado).getPixels(pontos, 0, lado, 0, 0, lado, lado)
    val cheios = pontos.indices.filter { pontos[it] ushr 24 > 60 }
    if (cheios.isEmpty()) return Rect(0f, 0f, 1f, 1f)
    return Rect(
        cheios.minOf { it % lado } / lado.toFloat(), cheios.first() / lado / lado.toFloat(),
        (cheios.maxOf { it % lado } + 1) / lado.toFloat(), (cheios.last() / lado + 1) / lado.toFloat(),
    )
}

/** Sobe e desce sem parar enquanto [ligada]. */
@Composable
private fun lembrarPulso(ligada: Boolean): State<Float> =
    if (ligada) rememberInfiniteTransition(label = "chamando")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulso")
    else remember { mutableFloatStateOf(0f) }

@Composable
private fun NoLugar(f: NoQuadro, fundo: RectF, escolhida: Boolean, aoTocar: (() -> Unit)?, aoSituar: (Offset) -> Unit) {
    val peca = f.peca
    val como = f.como
    val cheio = f.cheio
    val imagem = f.imagem
    val cor by animateFloatAsState(como.posto / peca.preco.toFloat(), spring(dampingRatio = .8f, stiffness = 160f), label = "cor")
    val pulso = lembrarPulso(escolhida && !como.pronta)
    val batida = remember { Animatable(0f) }
    LaunchedEffect(como.batidas) {
        if (como.batidas == 0) return@LaunchedEffect
        batida.snapTo(1f)
        batida.animateTo(0f, spring(dampingRatio = .4f, stiffness = 500f))
    }
    val salto = remember { Animatable(0f) }
    LaunchedEffect(como.saltos) {
        if (como.saltos == 0) return@LaunchedEffect
        salto.snapTo(1f)
        salto.animateTo(0f, spring(dampingRatio = .28f, stiffness = 260f))
    }
    val lado = with(LocalDensity.current) { f.quadro.width().toDp() }

    Box(Modifier.no(f.quadro)) {
        Spacer(
            Modifier.fillMaxSize()
                .drawBehind {
                    drawIntoCanvas {
                        // A sombra se mede no fundo inteiro, e aqui o canto é o do quadro.
                        val daqui = RectF(fundo).apply { offset(-f.quadro.left, -f.quadro.top) }
                        f.vaga.sombra(it.nativeCanvas, daqui, if (como.pronta) 1f else cor * cor)
                    }
                }
                .graphicsLayer {
                    // Achata e estica pelo pé, como o que acaba de cair no chão.
                    transformOrigin = TransformOrigin(.5f, 1f)
                    scaleX = 1 + .22f * salto.value + .05f * batida.value
                    scaleY = 1 - .22f * salto.value + .05f * batida.value
                }
                .drawBehind {
                    if (como.pronta) figura(imagem) else {
                        figura(imagem, alfa = if (escolhida) .5f + .28f * pulso.value else .36f, filtro = BRANCA)
                        val altura = (cheio.bottom - cheio.top) * cor * size.height
                        if (altura > 0) clipRect(top = cheio.bottom * size.height - altura) { figura(imagem) }
                    }
                },
        )
        Box(
            Modifier.offset(lado * cheio.left, lado * cheio.top).size(lado * cheio.width, lado * cheio.height)
                .onGloballyPositioned { aoSituar(it.boundsInRoot().center) },
            Alignment.Center,
        ) {
            if (aoTocar != null) Spacer(
                Modifier.requiredSizeIn(48.dp, 48.dp).size(lado * cheio.width, lado * cheio.height).semantics {
                    contentDescription = peca.nome
                    stateDescription = if (como.pronta) "Pronta" else "${como.posto} de ${peca.preco}"
                    selected = escolhida
                }.clickable(null, null, role = Role.Button) { Sons.noBotao(aoTocar) },
            )
        }
    }
}

private val BRANCA = ColorFilter.tint(Color.White)

private fun DrawScope.figura(imagem: ImageBitmap, alfa: Float = 1f, filtro: ColorFilter? = null) = drawImage(
    imagem, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), alpha = alfa, colorFilter = filtro, filterQuality = FilterQuality.Medium,
)

/** Quanto falta, em ossinhos. O leitor de tela já ouve isso da peça. */
@Composable
private fun Placa(falta: Int, escolhida: Boolean, modifier: Modifier) = Row(
    modifier.clearAndSetSemantics {}.clip(CircleShape).background(if (escolhida) paleta.forte.face else Color.White.copy(alpha = .86f)).padding(start = 5.dp, end = 9.dp, top = 3.dp, bottom = 3.dp),
    horizontalArrangement = Arrangement.spacedBy(3.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Image(pintura(R.drawable.obj_ossinho), null, Modifier.size(18.dp))
    Text("$falta", style = MaterialTheme.typography.labelMedium, color = if (escolhida) Color.White else paleta.tinta, maxLines = 1, softWrap = false)
}
