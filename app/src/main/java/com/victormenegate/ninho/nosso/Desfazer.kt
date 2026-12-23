package com.victormenegate.ninho.nosso

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import java.io.Serializable
import kotlinx.coroutines.delay

/** O que saiu da tela e ainda pode voltar: um plano ou uma data. */
internal data class Apagado(val plano: Boolean, val id: String) : Serializable

/**
 * Apagar só vale depois do prazo de desfazer. Apagar na hora e recriar não serve: as regras não deixam
 * recriar o que era da outra pessoa em nome dela.
 */
internal class Apagando(guardado: MutableState<Apagado?>, private val apagar: (Apagado) -> Unit) {
    var um by guardado
        private set

    fun pedir(novo: Apagado) {
        confirmar()
        um = novo
    }

    fun confirmar() {
        um?.let(apagar)
        um = null
    }

    fun desfazer() {
        um = null
    }
}

@Composable
internal fun lembrarApagando(apagar: (Apagado) -> Unit): Apagando {
    val guardado = rememberSaveable { mutableStateOf<Apagado?>(null) }
    val apagarAgora by rememberUpdatedState(apagar)
    val apagando = remember { Apagando(guardado) { apagarAgora(it) } }
    LaunchedEffect(apagando.um) {
        if (apagando.um != null) {
            delay(5_000)
            apagando.confirmar()
        }
    }
    // Saiu da tela com o aviso aberto: vale o que a pessoa pediu. Girar o celular não é sair.
    val janela = LocalActivity.current
    DisposableEffect(apagando) { onDispose { if (janela?.isChangingConfigurations != true) apagando.confirmar() } }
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
