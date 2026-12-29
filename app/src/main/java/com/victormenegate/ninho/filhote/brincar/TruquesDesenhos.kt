package com.victormenegate.ninho.filhote.brincar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.paleta
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

/** Quantas estrelas ele junta em cada truque, precise de quantos treinos precisar. */
internal const val ESTRELAS = 5

@Composable
internal fun Estrelas(cheias: Int, total: Int, lado: Dp, apagada: Color = paleta.macio) =
    Estrelas(cheias.toFloat(), total, lado, "$cheias de $total estrelas", apagada)

/** As [cheias] em amarelo, a última até onde der; a que acabou de ganhar luz dá um pulo. */
@Composable
internal fun Estrelas(cheias: Float, total: Int, lado: Dp, descricao: String, apagada: Color = paleta.macio) {
    val pulo = remember { Animatable(1f) }
    var antes by remember { mutableFloatStateOf(cheias) }
    val daVez = ceil(cheias).toInt() - 1
    LaunchedEffect(cheias) {
        if (cheias > antes) {
            pulo.snapTo(1.9f)
            pulo.animateTo(1f, spring(dampingRatio = .4f, stiffness = 260f))
        }
        antes = cheias
    }
    Row(Modifier.semantics { contentDescription = descricao }) {
        repeat(total) { i ->
            Spacer(
                Modifier.size(lado)
                    .graphicsLayer {
                        val escala = if (i == daVez) pulo.value else 1f
                        scaleX = escala
                        scaleY = escala
                    }
                    .drawBehind {
                        val raio = size.width * .4f
                        val luz = (cheias - i).coerceIn(0f, 1f)
                        if (luz < 1) estrela(center, raio, apagada)
                        // Enche de baixo para cima, como um copo.
                        if (luz > 0) clipRect(top = center.y + raio * 1.15f - raio * 2.3f * luz) { estrela(center, raio, Mel.face) }
                    },
            )
        }
    }
}

internal fun DrawScope.estrela(meio: Offset, raio: Float, cor: Color) {
    val caminho = Path().apply {
        repeat(10) { i ->
            val a = i * PI.toFloat() / 5 - PI.toFloat() / 2
            val r = if (i % 2 == 0) raio else raio * .52f
            val x = meio.x + cos(a) * r
            val y = meio.y + sin(a) * r
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    // O contorno arredonda as pontas.
    drawPath(caminho, cor, style = Stroke(raio * .3f, join = StrokeJoin.Round))
    drawPath(caminho, cor)
}

/** Onde a mão está em [ms] da lição, nas medidas do quadro. */
internal fun maoEm(caminho: List<Ponto>, ms: Long): Offset {
    val depois = caminho.indexOfFirst { it.ms >= ms }
    if (depois <= 0) return (if (depois == 0) caminho.first() else caminho.last()).let { Offset(it.x, it.y) }
    val a = caminho[depois - 1]
    val b = caminho[depois]
    val t = (ms - a.ms) / (b.ms - a.ms).coerceAtLeast(1).toFloat()
    return Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
}
