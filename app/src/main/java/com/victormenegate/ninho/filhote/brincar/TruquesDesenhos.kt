package com.victormenegate.ninho.filhote.brincar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.paleta
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** O gesto de cada truque em um desenho, para entender sem ler. */
@Composable
internal fun IconeDoTruque(truque: String, cor: Color, lado: Dp) {
    if (truque == "pata") return Image(painterResource(R.drawable.obj_pata), null, Modifier.size(lado))
    Canvas(Modifier.size(lado)) {
        val l = size.width
        val traco = Stroke(l * .13f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun ponto(x: Float, y: Float) = Offset(l * x, l * y)
        fun risco(p: List<Offset>) = drawPath(
            Path().apply {
                moveTo(p[0].x, p[0].y)
                p.drop(1).forEach { lineTo(it.x, it.y) }
            },
            cor, style = traco,
        )
        when (truque) {
            "sentar" -> {
                risco(listOf(ponto(.5f, .14f), ponto(.5f, .82f)))
                risco(listOf(ponto(.24f, .58f), ponto(.5f, .84f), ponto(.76f, .58f)))
            }
            "deitar" -> {
                risco(listOf(ponto(.5f, .1f), ponto(.5f, .62f)))
                risco(listOf(ponto(.27f, .42f), ponto(.5f, .64f), ponto(.73f, .42f)))
                risco(listOf(ponto(.18f, .88f), ponto(.82f, .88f)))
            }
            "rolar" -> {
                drawArc(cor, -50f, 290f, false, ponto(.17f, .19f), Size(l * .66f, l * .66f), style = traco)
                risco(listOf(ponto(.34f, .1f), ponto(.36f, .29f), ponto(.17f, .33f)))
            }
            // Balão de fala.
            else -> {
                drawRoundRect(cor, ponto(.08f, .14f), Size(l * .84f, l * .56f), CornerRadius(l * .24f))
                drawPath(
                    Path().apply {
                        moveTo(l * .26f, l * .64f)
                        lineTo(l * .2f, l * .9f)
                        lineTo(l * .5f, l * .68f)
                        close()
                    },
                    cor,
                )
                for (x in listOf(.31f, .5f, .69f)) drawCircle(Color.White, l * .065f, ponto(x, .42f))
            }
        }
    }
}

/** As [cheias] em amarelo; a que acabou de chegar dá um pulo. */
@Composable
internal fun Estrelas(cheias: Int, total: Int, lado: Dp, apagada: Color = paleta.macio) {
    val pulo = remember { Animatable(1f) }
    var antes by remember { mutableIntStateOf(cheias) }
    LaunchedEffect(cheias) {
        if (cheias > antes) {
            pulo.snapTo(1.9f)
            pulo.animateTo(1f, spring(dampingRatio = .4f, stiffness = 260f))
        }
        antes = cheias
    }
    Row(Modifier.semantics { contentDescription = "$cheias de $total estrelas" }) {
        repeat(total) { i ->
            Spacer(
                Modifier.size(lado)
                    .graphicsLayer {
                        val escala = if (i == cheias - 1) pulo.value else 1f
                        scaleX = escala
                        scaleY = escala
                    }
                    .drawBehind { estrela(center, size.width * .4f, if (i < cheias) Mel.face else apagada) },
            )
        }
    }
}

private fun DrawScope.estrela(meio: Offset, raio: Float, cor: Color) {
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

@Composable
internal fun Cadeado(cor: Color, lado: Dp) = Canvas(Modifier.size(lado)) {
    val l = size.width
    drawArc(cor, 180f, 180f, false, Offset(l * .3f, l * .12f), Size(l * .4f, l * .46f), style = Stroke(l * .11f))
    drawRect(cor, Offset(l * .245f, l * .34f), Size(l * .11f, l * .14f))
    drawRect(cor, Offset(l * .645f, l * .34f), Size(l * .11f, l * .14f))
    drawRoundRect(cor, Offset(l * .16f, l * .44f), Size(l * .68f, l * .46f), CornerRadius(l * .14f))
    drawCircle(Color.White, l * .075f, Offset(l * .5f, l * .64f))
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
