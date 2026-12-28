package com.victormenegate.ninho.filhote.casa

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.roundToInt

/** Onde o chão começa nas imagens de cenário. */
internal const val HORIZONTE = .70f

/** Do fundo da imagem, a faixa que estica quando falta chão: nela só há piso. */
private const val PE_DO_CHAO = .9f

private const val ZOOM = 1.08f

/** Onde a imagem inteira cai: o chão dela logo atrás das patas, em [pe]. O que sobra fica fora da tela. */
internal fun DrawScope.ondeCai(imagem: ImageBitmap, pe: Dp, zoom: Float = ZOOM): Rect {
    val escala = max(size.width / imagem.width, size.height / imagem.height) * zoom
    val largura = imagem.width * escala
    val altura = imagem.height * escala
    return Rect(Offset((size.width - largura) / 2, (pe.toPx() - 44.dp.toPx() - altura * HORIZONTE).coerceAtMost(0f)), Size(largura, altura))
}

/**
 * O cenário em tela cheia, deslocado para o chão dele passar logo atrás das patas, em [pe].
 * [zoom] é quanto ele passa da tela, para haver o que deslocar.
 */
@Composable
fun Cenario(imagem: ImageBitmap, pe: Dp, modifier: Modifier = Modifier, zoom: Float = ZOOM) = Spacer(
    modifier.drawBehind {
        val onde = ondeCai(imagem, pe, zoom)
        fun faixa(de: Int, ate: Int, emCima: Float, embaixo: Float) = drawImage(
            imagem,
            srcOffset = IntOffset(0, de), srcSize = IntSize(imagem.width, ate - de),
            dstOffset = IntOffset(onde.left.roundToInt(), emCima.roundToInt()),
            dstSize = IntSize(onde.width.roundToInt(), embaixo.roundToInt() - emCima.roundToInt()),
            filterQuality = FilterQuality.Medium,
        )
        val corte = (imagem.height * PE_DO_CHAO).roundToInt()
        val emenda = onde.top + onde.height * PE_DO_CHAO
        faixa(0, corte, onde.top, emenda)
        // Com o chão alto a imagem acaba antes da tela: o pé dela estica até a borda.
        faixa(corte, imagem.height, emenda, max(onde.bottom, size.height))
    },
)

/** O quanto [sangrar] passa por baixo da barra de abas. */
internal val SANGRIA = 30.dp

/** Passa por baixo dos cantos arredondados da barra de abas. */
fun Modifier.sangrar(): Modifier = layout { medivel, limites ->
    val filho = medivel.measure(Constraints.fixed(limites.maxWidth, limites.maxHeight + SANGRIA.roundToPx()))
    layout(limites.maxWidth, limites.maxHeight) { filho.place(0, 0) }
}

/** Se a faixa atrás do relógio é escura. */
fun ImageBitmap.escuroEmCima(): Boolean {
    val bitmap = asAndroidBitmap()
    return (1..5).map { Color(bitmap.getPixel(bitmap.width * it / 6, bitmap.height / 40)).luminance() }.average() < .3
}
