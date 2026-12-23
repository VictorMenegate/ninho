package com.victormenegate.ninho.nosso

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import kotlinx.coroutines.delay

/**
 * Apagar só vale depois do prazo de desfazer. Apagar na hora e recriar não serve: as regras não deixam
 * recriar o que era da outra pessoa em nome dela.
 */
internal class Apagando {
    class Um(val id: String, val apagar: () -> Unit)

    var um by mutableStateOf<Um?>(null)
        private set

    fun pedir(id: String, apagar: () -> Unit) {
        confirmar()
        um = Um(id, apagar)
    }

    fun confirmar() {
        um?.apagar?.invoke()
        um = null
    }

    fun desfazer() {
        um = null
    }
}

@Composable
internal fun lembrarApagando(): Apagando {
    val apagando = remember { Apagando() }
    LaunchedEffect(apagando.um) {
        if (apagando.um != null) {
            delay(5_000)
            apagando.confirmar()
        }
    }
    // Saiu da tela com o aviso aberto: vale o que a pessoa pediu.
    DisposableEffect(apagando) { onDispose { apagando.confirmar() } }
    return apagando
}

@Composable
internal fun BarraDeDesfazer(aoDesfazer: () -> Unit, modifier: Modifier = Modifier) = Row(
    modifier.fillMaxWidth().padding(16.dp).clip(RoundedCornerShape(22.dp)).background(paleta.tinta).padding(start = 20.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
) {
    Text("Apagado", color = Color.White)
    BotaoTexto("Desfazer", aoDesfazer, cor = Mel.face)
}
