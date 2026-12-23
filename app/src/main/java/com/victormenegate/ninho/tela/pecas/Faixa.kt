package com.victormenegate.ninho.tela.pecas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.aviso.Novidade
import com.victormenegate.ninho.tela.Tom
import kotlinx.coroutines.delay

private const val FICA = 4_500L

/** Desce do topo por uns segundos. Tocar abre a tela da [novidade]; empurrar para cima tira. */
@Composable
fun FaixaDeNovidade(novidade: Novidade?, tom: Tom, abrir: (Novidade) -> Unit, sumiu: (Novidade) -> Unit, modifier: Modifier = Modifier) {
    // Guarda a última para ela sair da tela ainda com o conteúdo.
    var ultima by remember { mutableStateOf(novidade) }
    LaunchedEffect(novidade) {
        if (novidade == null) return@LaunchedEffect
        ultima = novidade
        delay(FICA)
        sumiu(novidade)
    }
    AnimatedVisibility(
        novidade != null, modifier,
        enter = slideInVertically(spring(dampingRatio = .7f, stiffness = 500f)) { -it },
        exit = slideOutVertically(tween(160)) { -it },
    ) {
        val n = novidade ?: ultima ?: return@AnimatedVisibility
        Tecla(
            { abrir(n) },
            Modifier.statusBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp).fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite }
                .pointerInput(n) { detectVerticalDragGestures { _, dy -> if (dy < -4) sumiu(n) } },
            tom,
        ) {
            Row(
                Modifier.fillMaxWidth().padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(n.figura.asImageBitmap(), null, Modifier.size(48.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                Column(Modifier.weight(1f)) {
                    Text(n.titulo, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (n.texto != null) Text(n.texto, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
