package com.victormenegate.ninho

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.aviso.Novidade
import com.victormenegate.ninho.aviso.selo
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Folha
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.pecas.BarraDeBaixo
import com.victormenegate.ninho.tela.pecas.BotaoFigura
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.Cabecalho
import com.victormenegate.ninho.tela.pecas.Campo
import com.victormenegate.ninho.tela.pecas.Cartao
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.FaixaDeNovidade
import com.victormenegate.ninho.tela.pecas.Rosto
import org.junit.Test

class PecasFotos : Fotos() {
    @Test fun azul() = foto("pecas-azul") { Pecas() }
    @Test fun roxo() = foto("pecas-roxo", Paleta.ROXO) { Pecas() }

    @Test fun novidade() = foto("novidade") {
        val contexto = LocalContext.current
        val figura = remember { selo(contexto, "recado", null, Paleta.ROXO) }
        Box(Modifier.fillMaxSize()) {
            FaixaDeNovidade(Novidade("Beto mandou um recado", null, Rota.CASA, figura), Paleta.ROXO.forte, {}, {})
            BarraDeBaixo(Rota.CASA, {}, Modifier.align(Alignment.BottomCenter), pendentes = 3)
        }
    }

    @Composable
    private fun Pecas() = Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Cabecalho("Pedidos", aoVoltar = {}) { Etiqueta("42", icone = R.drawable.obj_ossinho) }
            BotaoGordo("Pedir algo", {}, Modifier.fillMaxWidth(), icone = R.drawable.obj_lapis)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BotaoGordo("Mel", {}, Modifier.weight(1f), Mel)
                BotaoGordo("Folha", {}, Modifier.weight(1f), Folha)
                BotaoGordo("Coral", {}, Modifier.weight(1f), Coral)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BotaoFigura(R.drawable.obj_bolinha, "Bolinha", {}, Modifier.weight(1f))
                BotaoFigura(R.drawable.obj_esponja, "Banho", {}, Modifier.weight(1f), escolhido = true)
                BotaoFigura(R.drawable.obj_coleira, "Passeio", {}, Modifier.weight(1f), ligado = false)
            }
            Cartao(Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Rosto("Ana", Paleta.AZUL); Rosto("Beto", Paleta.ROXO)
                    Text("Lavar a louça", style = MaterialTheme.typography.titleMedium)
                }
                Campo("", {}, "O que você quer?", Modifier.padding(top = 12.dp))
                BotaoTexto("Agora não", {})
            }
        }
        BarraDeBaixo(Rota.CASA, {})
    }
}
