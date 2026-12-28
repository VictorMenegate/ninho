package com.victormenegate.ninho.tela.pecas

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.tela.Creme
import com.victormenegate.ninho.tela.Papel
import kotlinx.coroutines.delay

/** Tela de carregar: ele espera junto. Só aparece se demorar, para não piscar em quem abre rápido. */
@Composable
fun Esperando(texto: String? = null, modifier: Modifier = Modifier, cor: Color = Creme) {
    val surge = remember { Animatable(0f) }
    // A espera fica fora da animação: com as animações do celular desligadas, o atraso dela seria zerado.
    LaunchedEffect(Unit) {
        delay(300)
        surge.animateTo(1f, tween(200))
    }
    Column(
        modifier.fillMaxSize().background(cor).graphicsLayer { alpha = surge.value },
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FilhoteAnimado(Animacao.PARADO, Modifier.size(200.dp))
        if (texto != null) Text(texto, style = MaterialTheme.typography.headlineSmall, color = Papel.texto)
    }
}
