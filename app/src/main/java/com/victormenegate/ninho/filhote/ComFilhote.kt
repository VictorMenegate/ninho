package com.victormenegate.ninho.filhote

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.aoVivo
import com.victormenegate.ninho.tela.pecas.Esperando

@Composable
fun filhoteAoVivo(s: Sessao.Juntos): State<Filhote?> = aoVivo(s, "filhote", null) { filhoteDe(s) }

/** Abre a tela que precisa dele: só a primeira do app chega a esperar. */
@Composable
fun ComFilhote(s: Sessao.Juntos, conteudo: @Composable (ele: Filhote, contrato: Contrato) -> Unit) {
    val contexto = LocalContext.current
    val contrato = remember { Contrato.de(contexto) }
    val filhote by filhoteAoVivo(s)
    val ele = filhote
    if (ele == null) Esperando() else conteudo(ele, contrato)
}
