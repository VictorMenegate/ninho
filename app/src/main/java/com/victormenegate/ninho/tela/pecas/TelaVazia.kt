package com.victormenegate.ninho.tela.pecas

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R

/** Marcador de lugar enquanto a tela de verdade não existe. */
@Composable
fun TelaVazia(titulo: String, nav: Navegador) = Column(Modifier.fillMaxSize().padding(16.dp)) {
    Cabecalho(titulo, aoVoltar = nav::voltar.takeIf { nav.podeVoltar })
    Vazio(R.drawable.filhote, titulo)
}
