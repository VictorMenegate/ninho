package com.victormenegate.ninho.filhote.casa

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import kotlinx.coroutines.flow.collectLatest

/** Coisinhas que nascem, se mexem e somem: corações, ossinhos voando, zzz. Desenhe com [CamadaDe]. */
@Stable
class Particulas {
    private class Uma(val atraso: Long, val vida: Long, val aoAcabar: () -> Unit, val desenho: DrawScope.(Float) -> Unit) {
        var nasce = -1L
    }

    private val vivas = mutableStateListOf<Uma>()
    private var agora by mutableLongStateOf(0L)

    /** [desenho] recebe quanto da vida dela já passou, de 0 a 1. */
    fun soltar(vidaMs: Long, atrasoMs: Long = 0, aoAcabar: () -> Unit = {}, desenho: DrawScope.(Float) -> Unit) {
        vivas += Uma(atrasoMs, vidaMs, aoAcabar, desenho)
    }

    internal suspend fun correr() = snapshotFlow { vivas.isNotEmpty() }.collectLatest { tem ->
        while (tem) withFrameMillis { quadro ->
            agora = quadro
            // O relógio só anda com alguma viva, então a hora de nascer é a do primeiro quadro dela.
            vivas.forEach { if (it.nasce < 0) it.nasce = quadro + it.atraso }
            val mortas = vivas.filter { quadro >= it.nasce + it.vida }
            vivas.removeAll(mortas)
            mortas.forEach { it.aoAcabar() }
        }
    }

    internal fun desenhar(tela: DrawScope) = vivas.forEach {
        val t = (agora - it.nasce) / it.vida.toFloat()
        if (it.nasce >= 0 && t in 0f..1f) it.desenho(tela, t)
    }
}

@Composable
fun CamadaDe(particulas: Particulas, modifier: Modifier = Modifier) {
    LaunchedEffect(particulas) { particulas.correr() }
    Spacer(modifier.drawBehind { particulas.desenhar(this) })
}

/** Uma figura quadrada, pelo [centro]. */
fun DrawScope.desenharFigura(figura: Painter, centro: Offset, lado: Float, graus: Float = 0f, alfa: Float = 1f) =
    withTransform({
        translate(centro.x - lado / 2, centro.y - lado / 2)
        rotate(graus, Offset(lado / 2, lado / 2))
    }) {
        with(figura) { draw(Size(lado, lado), alfa.coerceIn(0f, 1f)) }
    }
