package com.victormenegate.ninho.tela.pecas

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.math.roundToInt

private const val RAIO = 100f

/** Um jeito de sombra: [sobra] é o raio, em larguras da coisa, e [achatada] a altura, porque o chão é visto quase de lado. */
class Tinta internal constructor(internal val sobra: Float, internal val achatada: Float, vararg tons: Pair<Float, Color>) {
    internal val pincel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            0f, 0f, RAIO, IntArray(tons.size) { tons[it].second.toArgb() }, FloatArray(tons.size) { tons[it].first }, Shader.TileMode.CLAMP,
        )
    }
}

private fun preto(alfa: Float) = Color.Black.copy(alpha = alfa)

/** Mais larga que a coisa, porque a beirada some. */
val PENUMBRA = Tinta(.6f, .17f, 0f to preto(.4f), .65f to preto(.24f), 1f to Color.Transparent)

/** Escura e justa: a de onde a coisa encosta. */
val PISADA = Tinta(.62f, .2f, 0f to preto(.62f), .6f to preto(.46f), .82f to preto(.16f), 1f to Color.Transparent)

/** A sombra de uma coisa de [largura] que encosta no chão em ([x], [y]). [forca] vai de 0 a 1. */
fun Canvas.sombra(x: Float, y: Float, largura: Float, forca: Float = 1f, tinta: Tinta = PENUMBRA) {
    val escala = largura * tinta.sobra / RAIO
    save()
    translate(x, y)
    scale(escala, escala * tinta.achatada)
    // O widget desenha fora da linha da tela, com o mesmo pincel.
    synchronized(tinta) {
        tinta.pincel.alpha = (255 * forca).roundToInt()
        drawCircle(0f, 0f, RAIO, tinta.pincel)
    }
    restore()
}

fun DrawScope.sombra(pe: Offset, largura: Float, forca: Float = 1f) =
    drawIntoCanvas { it.nativeCanvas.sombra(pe.x, pe.y, largura, forca.coerceIn(0f, 1f)) }
