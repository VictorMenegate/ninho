package com.victormenegate.ninho.foto

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A foto que veio num recado, revelada neste aparelho: o papel nasce em branco e ela aparece. */
@Composable
fun Polaroide(cena: Cena, largura: Dp, modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    val pixels = with(LocalDensity.current) { largura.roundToPx() }.coerceAtMost(LARGURA)
    val foto by produceState<ImageBitmap?>(null, cena, pixels) {
        value = withContext(Dispatchers.Default) { revelar(contexto, cena, pixels).asImageBitmap() }
    }
    val revelada by animateFloatAsState(if (foto == null) 0f else 1f, tween(450), label = "polaroide")
    val forma = RoundedCornerShape(6.dp)
    Box(
        modifier.size(largura, largura * ALTURA / LARGURA).shadow(6.dp, forma).clip(forma).background(Color.White)
            .semantics { contentDescription = "Foto: ${cena.legenda}" },
    ) { foto?.let { Image(it, null, Modifier.fillMaxSize().graphicsLayer { alpha = revelada }) } }
}
