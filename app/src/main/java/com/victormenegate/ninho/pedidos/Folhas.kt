package com.victormenegate.ninho.pedidos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.datas.Escolha
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.Campo
import com.victormenegate.ninho.tela.pecas.Rosto
import com.victormenegate.ninho.tela.pecas.Tarefa
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.continuaEmbaixo
import com.victormenegate.ninho.tela.pecas.pintura
import java.util.UUID

/** O botão das folhas. Elas só fecham quando dá certo, então a espera e o erro aparecem aqui. */
@Composable
private fun ColumnScope.BotaoDaFolha(texto: String, tarefa: Tarefa, tom: Tom = paleta.forte, ligado: Boolean = true, aoTocar: () -> Unit) {
    tarefa.erro?.let { Text(it, Modifier.align(Alignment.CenterHorizontally), color = MaterialTheme.colorScheme.error) }
    BotaoGordo(if (tarefa.ocupada) "Um instante…" else texto, aoTocar, Modifier.fillMaxWidth(), tom, ligado = ligado && !tarefa.ocupada)
}

@Composable
internal fun ColumnScope.Pergunta(botao: String, tom: Tom, tarefa: Tarefa, aoFechar: () -> Unit, sim: () -> Unit) {
    BotaoDaFolha(botao, tarefa, tom, aoTocar = sim)
    BotaoTexto("Agora não", aoFechar, Modifier.align(Alignment.CenterHorizontally), cor = paleta.tintaFraca)
}

/** O miolo que rola; o botão fica sempre à vista, mesmo com o teclado aberto. */
@Composable
private fun ColumnScope.Miolo(conteudo: @Composable ColumnScope.() -> Unit) {
    val rolagem = rememberScrollState()
    Column(
        Modifier.weight(1f, fill = false).continuaEmbaixo(rolagem, Color.White).verticalScroll(rolagem),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = conteudo,
    )
}

/** Saem quando a pessoa escreve o dela: um esbarrão trocaria o texto sem volta. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Sugestoes(opcoes: List<String>, atual: String, escolher: (String) -> Unit) = AnimatedVisibility(atual.isBlank() || atual in opcoes) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (opcao in opcoes) Escolha(opcao, opcao == atual, { escolher(opcao) })
    }
}

/** [ideia] é o título com que a folha já abre. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColumnScope.NovoPedido(
    s: Sessao.Juntos,
    ideia: String,
    tarefa: Tarefa,
    pedir: (id: String, titulo: String, tamanho: Tamanho, repete: Repete?) -> Unit,
) {
    var titulo by rememberSaveable { mutableStateOf(ideia) }
    // `null` até a pessoa escolher: enquanto isso vale o tamanho da sugestão.
    var escolhido by rememberSaveable { mutableStateOf<Tamanho?>(null) }
    val tamanho = escolhido ?: PEDIDOS_PRONTOS.firstOrNull { it.titulo == titulo }?.tamanho ?: Tamanho.MEDIO
    var repete by rememberSaveable { mutableStateOf<Repete?>(null) }
    // Um id por rascunho: tentar de novo depois de uma resposta perdida não pede em dobro.
    val id = rememberSaveable(titulo, tamanho, repete) { UUID.randomUUID().toString() }
    Miolo {
        Campo(titulo, { titulo = it }, "O que você quer?", maximo = 60)
        Sugestoes(PEDIDOS_PRONTOS.map { it.titulo }, titulo) { titulo = it }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Rosto(s.outroNome, s.corDoOutro, lado = 34.dp)
            Text("${s.outroNome} ganha", style = MaterialTheme.typography.titleMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (t in Tamanho.entries) {
                val aqui = t == tamanho
                Tecla(
                    { escolhido = t },
                    Modifier.weight(1f).height(142.dp)
                        .semantics { contentDescription = "${t.nome}, ${t.ossinhos} ossinhos"; selected = aqui },
                    if (aqui) paleta.forte else Tom(paleta.fundo, paleta.macio, paleta.tinta), presa = aqui,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Column(Modifier.height(62.dp), verticalArrangement = Arrangement.Center) {
                            Image(pintura(R.drawable.obj_ossinho), null, Modifier.size((28 + t.ordinal * 17).dp))
                        }
                        Text("+${t.ossinhos}", style = MaterialTheme.typography.headlineSmall)
                        Text(t.nome, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        Text(
            if (tamanho == Tamanho.PEQUENO) "Fez, ganhou." else "Você confirma antes.",
            Modifier.align(Alignment.CenterHorizontally), style = MaterialTheme.typography.bodyMedium, color = paleta.tintaFraca,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (r in listOf(null) + Repete.entries) Escolha(r?.nome ?: "Uma vez", r == repete, { repete = r })
        }
    }
    BotaoDaFolha("Pedir", tarefa, ligado = titulo.isNotBlank()) { pedir(id, titulo.trim(), tamanho, repete) }
}

@Composable
fun ColumnScope.NovoVale(ideia: String, tarefa: Tarefa, oferecer: (titulo: String, preco: Int) -> Unit) {
    var titulo by rememberSaveable { mutableStateOf(ideia) }
    var escolhido by rememberSaveable { mutableStateOf<Int?>(null) }
    val preco = escolhido ?: VALES_PRONTOS.firstOrNull { it.titulo == titulo }?.preco ?: 30
    Miolo {
        Campo(titulo, { titulo = it }, "Que mimo é?", maximo = 60)
        Sugestoes(VALES_PRONTOS.map { it.titulo }, titulo) { titulo = it }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Passo("−", "Menos") { escolhido = (preco - 5).coerceAtLeast(1) }
            Column(Modifier.size(width = 120.dp, height = 96.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(pintura(R.drawable.obj_ossinho), null, Modifier.size(42.dp))
                Text("$preco", style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
            }
            // De 1 o próximo é 5, para voltar aos números redondos.
            Passo("+", "Mais") { escolhido = if (preco < 5) 5 else (preco + 5).coerceAtMost(200) }
        }
    }
    BotaoDaFolha("Criar vale", tarefa, ligado = titulo.isNotBlank()) { oferecer(titulo.trim(), preco) }
}

@Composable
private fun Passo(sinal: String, descricao: String, aoTocar: () -> Unit) =
    Tecla(aoTocar, Modifier.size(64.dp).semantics { contentDescription = descricao }, paleta.forte) {
        Text(sinal, style = MaterialTheme.typography.displaySmall)
    }
