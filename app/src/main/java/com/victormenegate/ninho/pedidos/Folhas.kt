package com.victormenegate.ninho.pedidos

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.Campo
import com.victormenegate.ninho.tela.pecas.FolhaDeBaixo
import com.victormenegate.ninho.tela.pecas.Tecla

private val PEDIDOS_PRONTOS = listOf("Buscar o bolo", "Lavar a louça", "Fazer um café", "Comprar pão", "Arrumar a cama", "Me ligar")
private val VALES_PRONTOS = listOf("Massagem", "Escolher o filme", "Café na cama", "Jantar especial", "Sem louça hoje")

@Composable
fun FolhaDoPedido(outro: String, aoFechar: () -> Unit, pedir: (String, Tamanho) -> Unit) =
    FolhaDeBaixo(aoFechar, "Pedir a $outro") { NovoPedido(pedir) }

@Composable
fun FolhaDoVale(aoFechar: () -> Unit, oferecer: (String, Int) -> Unit) =
    FolhaDeBaixo(aoFechar, "Criar vale") { NovoVale(oferecer) }

@Composable
fun FolhaDaPergunta(titulo: String, botao: String, tom: Tom, aoFechar: () -> Unit, sim: () -> Unit) =
    FolhaDeBaixo(aoFechar, titulo) {
        BotaoGordo(botao, sim, Modifier.fillMaxWidth(), tom)
        BotaoTexto("Agora não", aoFechar, Modifier.align(Alignment.CenterHorizontally), cor = paleta.tintaFraca)
    }

/** O miolo que rola; o botão fica sempre à vista, mesmo com o teclado aberto. */
@Composable
private fun ColumnScope.Miolo(conteudo: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    content = conteudo,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Sugestoes(opcoes: List<String>, escolher: (String) -> Unit) = FlowRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
) {
    val tom = Tom(paleta.fundo, lerp(paleta.macio, paleta.forte.face, .25f), paleta.tinta)
    for (opcao in opcoes) {
        Tecla({ escolher(opcao) }, Modifier.heightIn(min = 48.dp), tom, altura = 4.dp) {
            Text(opcao, Modifier.padding(horizontal = 14.dp, vertical = 9.dp), style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun ColumnScope.NovoPedido(pedir: (String, Tamanho) -> Unit) {
    var titulo by rememberSaveable { mutableStateOf("") }
    var tamanho by rememberSaveable { mutableStateOf(Tamanho.MEDIO) }
    Miolo {
        Campo(titulo, { titulo = it }, "O que você quer?", maximo = 60)
        Sugestoes(PEDIDOS_PRONTOS) { titulo = it }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (t in Tamanho.entries) {
                val escolhido = t == tamanho
                Tecla(
                    { tamanho = t },
                    Modifier.weight(1f).height(142.dp).semantics { contentDescription = "${t.nome}, ${t.ossinhos} ossinhos" },
                    if (escolhido) Mel else Papel, presa = escolhido,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Column(Modifier.height(62.dp), verticalArrangement = Arrangement.Center) {
                            Image(painterResource(R.drawable.obj_ossinho), null, Modifier.size((28 + t.ordinal * 17).dp))
                        }
                        Text("${t.ossinhos}", style = MaterialTheme.typography.headlineSmall)
                        Text(t.nome, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
    BotaoGordo("Pedir", { pedir(titulo.trim(), tamanho) }, Modifier.fillMaxWidth(), ligado = titulo.isNotBlank())
}

@Composable
fun ColumnScope.NovoVale(oferecer: (String, Int) -> Unit) {
    var titulo by rememberSaveable { mutableStateOf("") }
    var preco by rememberSaveable { mutableIntStateOf(30) }
    Miolo {
        Campo(titulo, { titulo = it }, "Que mimo é?", maximo = 60)
        Sugestoes(VALES_PRONTOS) { titulo = it }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Passo("−", "Menos") { preco = (preco - 5).coerceAtLeast(1) }
            Column(Modifier.size(width = 120.dp, height = 96.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(painterResource(R.drawable.obj_ossinho), null, Modifier.size(42.dp))
                Text("$preco", style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
            }
            // De 1 o próximo é 5, para voltar aos números redondos.
            Passo("+", "Mais") { preco = if (preco < 5) 5 else (preco + 5).coerceAtMost(200) }
        }
    }
    Spacer(Modifier.height(2.dp))
    BotaoGordo("Criar vale", { oferecer(titulo.trim(), preco) }, Modifier.fillMaxWidth(), ligado = titulo.isNotBlank())
}

@Composable
private fun Passo(sinal: String, descricao: String, aoTocar: () -> Unit) =
    Tecla(aoTocar, Modifier.size(64.dp).semantics { contentDescription = descricao }, paleta.forte) {
        Text(sinal, style = MaterialTheme.typography.displaySmall)
    }
