package com.victormenegate.ninho.tela.pecas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta

/** Folha que sobe de baixo para criar ou escolher algo sem sair da tela. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolhaDeBaixo(aoFechar: () -> Unit, titulo: String, conteudo: @Composable ColumnScope.() -> Unit) = ModalBottomSheet(
    aoFechar,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    containerColor = Color.White,
    contentColor = paleta.tinta,
) {
    ConteudoDaFolha(titulo, conteudo)
}

/** Separado da folha para poder ser fotografado nos testes. */
@Composable
fun ConteudoDaFolha(titulo: String, conteudo: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 20.dp).navigationBarsPadding().imePadding(),
    verticalArrangement = Arrangement.spacedBy(14.dp),
) {
    Text(titulo, style = MaterialTheme.typography.headlineSmall)
    conteudo()
}

/** O botão das folhas. Elas só fecham quando dá certo, então a espera e o erro aparecem aqui. */
@Composable
fun ColumnScope.BotaoDaFolha(texto: String, tarefa: Tarefa, tom: Tom = paleta.forte, ligado: Boolean = true, aoTocar: () -> Unit) {
    tarefa.erro?.let { Text(it, Modifier.align(Alignment.CenterHorizontally), color = MaterialTheme.colorScheme.error) }
    BotaoGordo(if (tarefa.ocupada) "Um instante…" else texto, aoTocar, Modifier.fillMaxWidth(), tom, ligado = ligado && !tarefa.ocupada)
}

@Composable
fun ColumnScope.Pergunta(botao: String, tom: Tom, tarefa: Tarefa, aoFechar: () -> Unit, ligado: Boolean = true, sim: () -> Unit) {
    BotaoDaFolha(botao, tarefa, tom, ligado, sim)
    BotaoTexto("Agora não", aoFechar, Modifier.align(Alignment.CenterHorizontally), cor = paleta.tintaFraca)
}

/** O miolo que rola; o botão fica sempre à vista, mesmo com o teclado aberto. */
@Composable
fun ColumnScope.Miolo(conteudo: @Composable ColumnScope.() -> Unit) {
    val rolagem = rememberScrollState()
    Column(
        Modifier.weight(1f, fill = false).continuaEmbaixo(rolagem, Color.White).verticalScroll(rolagem),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = conteudo,
    )
}
