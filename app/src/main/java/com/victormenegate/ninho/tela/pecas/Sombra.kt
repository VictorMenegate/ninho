package com.victormenegate.ninho.tela.pecas

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.toArgb

private const val RAIO = 100f

/** Mais larga que a coisa, porque a beirada some, e baixinha: o chão é visto quase de lado. */
private const val SOBRA = .6f
private const val ACHATADA = .17f
private val TONS = arrayOf(0f to Color.Black.copy(alpha = .4f), .65f to Color.Black.copy(alpha = .24f), 1f to Color.Transparent)
private val PENUMBRA = Brush.radialGradient(*TONS, center = Offset.Zero, radius = RAIO)

/** A sombra de uma coisa de [largura] que encosta no chão em [pe]. [forca] vai de 0 a 1. */
fun DrawScope.sombra(pe: Offset, largura: Float, forca: Float = 1f) {
    val escala = largura * SOBRA / RAIO
    withTransform({
        translate(pe.x, pe.y)
        scale(escala, escala * ACHATADA, Offset.Zero)
    }) { drawCircle(PENUMBRA, RAIO, Offset.Zero, forca) }
}

/** A mesma, para as imagens que se montam fora da tela: widget e foto. */
fun Canvas.sombra(x: Float, y: Float, largura: Float) {
    val escala = largura * SOBRA / RAIO
    save()
    translate(x, y)
    scale(escala, escala * ACHATADA)
    drawCircle(0f, 0f, RAIO, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(0f, 0f, RAIO, TONS.map { it.second.toArgb() }.toIntArray(), TONS.map { it.first }.toFloatArray(), Shader.TileMode.CLAMP)
    })
    restore()
}
