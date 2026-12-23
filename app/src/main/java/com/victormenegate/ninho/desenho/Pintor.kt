package com.victormenegate.ninho.desenho

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.core.graphics.createBitmap

/** O mesmo pintor serve a tela, a notificação e o widget. */
class Pintor {
    private val tinta = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val caminho = Path()

    fun pintar(tela: Canvas, tracos: List<Traco>, lado: Float) {
        tela.save()
        tela.scale(lado / LADO, lado / LADO)
        tracos.forEach { pintar(tela, it) }
        tela.restore()
    }

    private fun pintar(tela: Canvas, traco: Traco) {
        val p = traco.pontos
        tinta.color = traco.cor
        tinta.strokeWidth = traco.largura.toFloat()
        if (p.size == 2) {
            tela.drawPoint(p[0].toFloat(), p[1].toFloat(), tinta)
            return
        }
        // Curva pelos pontos médios: tira o serrilhado do dedo sem guardar mais pontos.
        caminho.rewind()
        caminho.moveTo(p[0].toFloat(), p[1].toFloat())
        for (i in 2 until p.size - 2 step 2) {
            caminho.quadTo(p[i].toFloat(), p[i + 1].toFloat(), (p[i] + p[i + 2]) / 2f, (p[i + 1] + p[i + 3]) / 2f)
        }
        caminho.lineTo(p[p.size - 2].toFloat(), p[p.size - 1].toFloat())
        tela.drawPath(caminho, tinta)
    }
}

fun Desenho.paraBitmap(lado: Int): Bitmap = createBitmap(lado, lado).also {
    val tela = Canvas(it)
    tela.drawColor(papel)
    Pintor().pintar(tela, tracos, lado.toFloat())
}
