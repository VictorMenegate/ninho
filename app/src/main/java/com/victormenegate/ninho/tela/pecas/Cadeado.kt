package com.victormenegate.ninho.tela.pecas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp

@Composable
fun Cadeado(cor: Color, lado: Dp, modifier: Modifier = Modifier) = Canvas(modifier.size(lado)) {
    val l = size.width
    drawArc(cor, 180f, 180f, false, Offset(l * .3f, l * .12f), Size(l * .4f, l * .46f), style = Stroke(l * .11f))
    drawRect(cor, Offset(l * .245f, l * .34f), Size(l * .11f, l * .14f))
    drawRect(cor, Offset(l * .645f, l * .34f), Size(l * .11f, l * .14f))
    drawRoundRect(cor, Offset(l * .16f, l * .44f), Size(l * .68f, l * .46f), CornerRadius(l * .14f))
    drawCircle(Color.White, l * .075f, Offset(l * .5f, l * .64f))
}
