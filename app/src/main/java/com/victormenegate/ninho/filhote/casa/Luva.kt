package com.victormenegate.ninho.filhote.casa

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp

/** Luva branca de desenho animado que mostra os gestos, com a ponta do dedo em [ponta]. */
internal fun DrawScope.luva(ponta: Offset, apertando: Boolean = true, alfa: Float = 1f) {
    val u = 1.dp.toPx() * if (apertando) .92f else 1f
    val borda = Color(0xFF24304D).copy(alpha = alfa)
    val branco = Color.White.copy(alpha = alfa)
    withTransform({
        translate(ponta.x, ponta.y)
        rotate(-24f, Offset.Zero)
    }) {
        val pecas = listOf(
            Triple(Offset(-11f, -6f), Size(22f, 56f), 11f),
            Triple(Offset(-13f, 32f), Size(48f, 40f), 18f),
            Triple(Offset(-25f, 40f), Size(20f, 24f), 10f),
        )
        // Primeiro o contorno de tudo, depois o branco por cima: fica um só desenho.
        for ((o, s, r) in pecas) drawRoundRect(borda, (o - Offset(4f, 4f)) * u, Size(s.width + 8, s.height + 8) * u, CornerRadius((r + 4) * u))
        for ((o, s, r) in pecas) drawRoundRect(branco, o * u, s * u, CornerRadius(r * u))
        for (x in listOf(12f, 23f)) drawLine(borda, Offset(x, 36f) * u, Offset(x, 46f) * u, 3 * u, StrokeCap.Round)
    }
}
