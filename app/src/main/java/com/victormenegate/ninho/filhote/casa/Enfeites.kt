package com.victormenegate.ninho.filhote.casa

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.datas.Epoca
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.sombra
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private val FIO = Color(0xFFB07A45)
private val VAO_NO_VARAL = 50.dp
private val PENDENTE = 36.dp

/** Quanto o meio do varal desce em relação às pontas. */
private val CEDE = 16.dp

/** O varal da festa, de uma ponta à outra da tela em [alto]. Passa atrás do desenho e do calendário. */
@Composable
internal fun Varal(epoca: Epoca, alto: Dp, modifier: Modifier = Modifier) {
    val figuras = epoca.varal.map { pintura(it) }
    val vento by rememberInfiniteTransition(label = "varal")
        .animateFloat(0f, 2 * PI.toFloat(), infiniteRepeatable(tween(4_600, easing = LinearEasing)), label = "vento")
    Spacer(modifier.graphicsLayer().drawBehind {
        fun no(u: Float) = Offset(u * size.width, (alto + CEDE * (1 - (2 * u - 1) * (2 * u - 1))).toPx())
        val quantos = (size.width / VAO_NO_VARAL.toPx()).roundToInt()
        val fio = Path().apply {
            moveTo(0f, no(0f).y)
            quadraticTo(size.width / 2, (alto + CEDE * 2).toPx(), size.width, no(1f).y)
        }
        drawPath(fio, FIO, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
        val lado = PENDENTE.toPx()
        for (i in 0 until quantos) withTransform({
            no((i + .5f) / quantos).let { translate(it.x, it.y) }
            rotate(7 * sin(vento + i * 1.9f), Offset.Zero)
        }) {
            drawLine(FIO, Offset.Zero, Offset(0f, 6.dp.toPx()), 1.5.dp.toPx())
            translate(-lado / 2, 3.dp.toPx()) { with(figuras[i % figuras.size]) { draw(Size(lado, lado)) } }
        }
    })
}

/** O enfeite que fica no chão, um pouco atrás dele. */
@Composable
internal fun EnfeiteNoChao(epoca: Epoca, lado: Dp, modifier: Modifier = Modifier) = Image(
    pintura(epoca.noChao), null,
    modifier.size(lado).drawBehind { sombra(Offset(size.width * .5f, size.height * .97f), size.width * .74f) },
)
