package com.victormenegate.ninho.filhote.casa

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import kotlin.math.max
import kotlin.math.roundToInt

/** Onde o chão começa nas imagens de cenário. */
private const val HORIZONTE = .70f

/** O cenário em tela cheia, deslocado para o chão dele passar logo atrás das patas, em [pe]. */
@Composable
fun Cenario(imagem: ImageBitmap, pe: Dp, modifier: Modifier = Modifier) = Spacer(
    modifier.drawBehind {
        // Um pouco maior que a tela, para haver o que deslocar.
        val escala = max(size.width / imagem.width, size.height / imagem.height) * 1.08f
        val largura = imagem.width * escala
        val altura = imagem.height * escala
        val topo = (pe.toPx() - 44.dp.toPx() - altura * HORIZONTE).coerceAtMost(0f)
        fun pintar() = drawImage(
            imagem,
            dstOffset = IntOffset(((size.width - largura) / 2).roundToInt(), topo.roundToInt()),
            dstSize = IntSize(largura.roundToInt(), altura.roundToInt()),
            filterQuality = FilterQuality.Medium,
        )
        pintar()
        // Em tela baixa a imagem acaba antes do fim: o chão continua espelhado, sem emenda, atrás dos botões.
        val fim = topo.roundToInt() + altura.roundToInt() - 1f
        if (fim < size.height) clipRect(top = fim) { scale(1f, -1f, Offset(0f, fim)) { pintar() } }
    },
)

/** Passa por baixo dos cantos arredondados da barra de abas. */
fun Modifier.sangrar(): Modifier = layout { medivel, limites ->
    val filho = medivel.measure(Constraints.fixed(limites.maxWidth, limites.maxHeight + 30.dp.roundToPx()))
    layout(limites.maxWidth, limites.maxHeight) { filho.place(0, 0) }
}

/** Se a faixa atrás do relógio é escura. */
fun ImageBitmap.escuroEmCima(): Boolean {
    val bitmap = asAndroidBitmap()
    return (1..5).map { Color(bitmap.getPixel(bitmap.width * it / 6, bitmap.height / 40)).luminance() }.average() < .3
}

/** Hora e bateria em branco enquanto o fundo é escuro. */
@Composable
fun RelogioClaro(claro: Boolean) {
    val janela = LocalActivity.current?.window ?: return
    DisposableEffect(janela, claro) {
        val barras = WindowCompat.getInsetsController(janela, janela.decorView)
        barras.isAppearanceLightStatusBars = !claro
        onDispose { barras.isAppearanceLightStatusBars = true }
    }
}
