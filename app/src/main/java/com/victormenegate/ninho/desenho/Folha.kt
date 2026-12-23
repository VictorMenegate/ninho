package com.victormenegate.ninho.desenho

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas

@Composable
fun Folha(desenho: Desenho, modifier: Modifier = Modifier) {
    val pintor = remember { Pintor() }
    Canvas(modifier.aspectRatio(1f).clipToBounds()) {
        drawRect(Color(desenho.papel))
        drawIntoCanvas { pintor.pintar(it.nativeCanvas, desenho.tracos, size.width) }
    }
}
