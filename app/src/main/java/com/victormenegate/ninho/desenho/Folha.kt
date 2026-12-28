package com.victormenegate.ninho.desenho

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.core.graphics.createBitmap
import kotlin.math.roundToInt

/** Um desenho pronto. A camada própria o pinta uma vez só: rolar a parede não refaz os traços de cada um. */
@Composable
fun Folha(desenho: Desenho, modifier: Modifier = Modifier) {
    val pintor = remember { Pintor() }
    Canvas(modifier.aspectRatio(1f).graphicsLayer(clip = true, compositingStrategy = CompositingStrategy.Offscreen)) {
        drawRect(Color(desenho.papel))
        drawIntoCanvas { pintor.pintar(it.nativeCanvas, desenho.tracos, size.width) }
    }
}

/** A folha em uso. A cada toque só o que está na mão é pintado; o resto do desenho já é uma imagem. */
@Composable
internal fun FolhaViva(r: Rascunho, modifier: Modifier = Modifier) {
    val pintor = remember { Pintor() }
    val seco = remember { DesenhoSeco() }
    Canvas(modifier.aspectRatio(1f).clipToBounds()) {
        drawIntoCanvas {
            it.nativeCanvas.drawBitmap(seco.imagem(r.papel, r.tracos, size.width.roundToInt()), 0f, 0f, null)
            pintor.pintar(it.nativeCanvas, r.naMao, size.width)
        }
    }
}

/** Os traços prontos numa imagem só. Traço novo é somado; qualquer outra mudança pinta tudo de novo. */
internal class DesenhoSeco {
    private val pintor = Pintor()
    private var imagem: Bitmap? = null
    private var papel = 0
    private var quantos = 0
    private var ultimo: Traco? = null

    fun imagem(papel: Int, tracos: List<Traco>, lado: Int): Bitmap {
        val antiga = imagem
        val continua = antiga != null && antiga.width == lado && this.papel == papel &&
            tracos.size >= quantos && (quantos == 0 || tracos[quantos - 1] === ultimo)
        val atual = if (antiga != null && continua) antiga else createBitmap(lado, lado)
        val tela = Canvas(atual)
        if (!continua) tela.drawColor(papel)
        pintor.pintar(tela, if (continua) tracos.drop(quantos) else tracos, lado.toFloat())
        imagem = atual
        this.papel = papel
        quantos = tracos.size
        ultimo = tracos.lastOrNull()
        return atual
    }
}
