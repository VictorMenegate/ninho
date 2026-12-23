package com.victormenegate.ninho.nosso

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoFigura
import com.victormenegate.ninho.tela.pecas.Cartao

/** A parte ainda vazia: uma pergunta e as ideias de um toque, baixa o bastante para a aba toda caber na tela. */
@Composable
internal fun Comecar(frase: String, ideias: List<Pair<String, Int>>, aoTocar: (String) -> Unit) = Cartao(Modifier.fillMaxWidth(), recuo = 14.dp) {
    Text(frase, Modifier.padding(start = 4.dp), style = MaterialTheme.typography.titleMedium)
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.spacedBy(8.dp)) {
        for ((nome, figura) in ideias) {
            BotaoFigura(figura, nome, { aoTocar(nome) }, Modifier.weight(1f), Tom(paleta.fundo, paleta.macio, paleta.tinta), figuraDp = 40.dp)
        }
    }
}
