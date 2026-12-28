package com.victormenegate.ninho.mercado

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.pedidos.Sossego
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.aoVivo
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BarraDeDesfazer
import com.victormenegate.ninho.tela.pecas.BotaoFigura
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.Cabecalho
import com.victormenegate.ninho.tela.pecas.Campo
import com.victormenegate.ninho.tela.pecas.Cartao
import com.victormenegate.ninho.tela.pecas.Esperando
import com.victormenegate.ninho.tela.pecas.LinhaDeMarcar
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.lembrarApagando
import com.victormenegate.ninho.tela.pecas.pintura

private val IDEIAS = listOf(
    "Pão" to R.drawable.obj_pao, "Leite" to R.drawable.obj_leite, "Ovos" to R.drawable.obj_ovos, "Café" to R.drawable.obj_cafe,
)

@Composable
fun TelaMercado(s: Sessao.Juntos, nav: Navegador) {
    // `null` enquanto não chegou, para o vazio não piscar em quem já tem lista.
    val itens by aoVivo<List<Item>?>(s, "mercado", null) { itensDe(s) }
    MercadoConteudo(s, itens, nav::voltar, { porNaLista(s, it) }, { id, pego -> pegarItem(s, id, pego) }, { limparCarrinho(s, it) })
}

@Composable
fun MercadoConteudo(
    s: Sessao.Juntos,
    itens: List<Item>?,
    aoVoltar: () -> Unit = {},
    aoPor: (String) -> Unit = {},
    aoPegar: (id: String, pego: Boolean) -> Unit = { _, _ -> },
    aoLimpar: (List<String>) -> Unit = {},
) {
    var texto by rememberSaveable { mutableStateOf("") }
    val rolagem = rememberLazyListState()
    // O que a outra pessoa tirou do carrinho enquanto dava para desfazer continua na lista.
    val limpando = lembrarApagando<ArrayList<String>> { ids -> aoLimpar(itens.orEmpty().noCarrinho().map { it.id }.filter { it in ids }) }
    val faltam = itens.orEmpty().faltando()
    val carrinho = itens.orEmpty().noCarrinho().filter { it.id !in limpando.um.orEmpty() }

    fun por(um: String) {
        if (um.isBlank()) return
        Sons.tocar(Som.TOQUE)
        aoPor(um.trim())
        texto = ""
        rolagem.requestScrollToItem(0)
    }

    // A lista não corre atrás da linha que trocou de lugar.
    fun pegar(um: Item, pego: Boolean) {
        rolagem.requestScrollToItem(rolagem.firstVisibleItemIndex, rolagem.firstVisibleItemScrollOffset)
        aoPegar(um.id, pego)
    }

    Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Cabecalho("Mercado", aoVoltar = aoVoltar)
            Cartao(Modifier.fillMaxWidth().padding(vertical = 4.dp), recuo = 8.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Campo(texto, { texto = it }, "Falta o quê?", Modifier.weight(1f), maximo = 60) { por(texto) }
                    BotaoRedondo(R.drawable.ic_mais, "Pôr na lista", { por(texto) }, tom = paleta.forte, ligado = texto.isNotBlank())
                }
            }
            if (itens == null) Esperando()
            else LazyColumn(
                Modifier.fillMaxSize(), rolagem,
                contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (faltam.isEmpty()) item(key = "vazia") {
                    if (carrinho.isEmpty()) Ideias(::por) else Sossego(Animacao.FELIZ, "Tudo no carrinho!", 120.dp)
                }
                items(faltam, key = { it.id }) { um ->
                    LinhaDeMarcar(um.texto, false, s.minhaCor.forte.face, { pego, _ -> pegar(um, pego) }, Modifier.animateItem(), alto = 58.dp)
                }
                if (carrinho.isNotEmpty()) item(key = "carrinho") {
                    Row(Modifier.animateItem().fillMaxWidth().padding(start = 6.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("No carrinho", Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                        BotaoTexto("Limpar", { limpando.pedir(ArrayList(carrinho.map { it.id })) })
                    }
                }
                items(carrinho, key = { it.id }) { um ->
                    LinhaDeMarcar(um.texto, true, s.corDe(um.pegoPor!!).forte.face, { pego, _ -> pegar(um, pego) }, Modifier.animateItem(), alto = 58.dp)
                }
            }
        }
        if (limpando.um != null) BarraDeDesfazer(limpando::desfazer, Modifier.align(Alignment.BottomCenter))
    }
}

/** A lista vazia: o que quase sempre falta, de um toque. */
@Composable
private fun Ideias(aoTocar: (String) -> Unit) = Column(
    Modifier.fillMaxWidth().padding(top = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(12.dp),
) {
    Image(pintura(R.drawable.obj_feira), null, Modifier.size(104.dp))
    Text("O que falta em casa?", style = MaterialTheme.typography.titleMedium)
    for (par in IDEIAS.chunked(2)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
        for ((nome, figura) in par) BotaoFigura(figura, nome, { aoTocar(nome) }, Modifier.weight(1f), Papel, figuraDp = 76.dp)
    }
}

/** A porta em Nosso, no alto da aba. [faltam] vazio é a lista que ainda não chegou. */
@Composable
internal fun CartaoDoMercado(faltam: Int?, aoTocar: () -> Unit) =
    Tecla(
        aoTocar,
        Modifier.height(56.dp).semantics { contentDescription = "Mercado" + if (faltam == null || faltam == 0) "" else ", " + if (faltam == 1) "falta 1" else "faltam $faltam" },
        Papel, altura = 4.dp,
    ) {
        Row(
            Modifier.fillMaxHeight().padding(start = 10.dp, end = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(pintura(R.drawable.obj_feira), null, Modifier.size(38.dp))
            Text("Mercado", style = MaterialTheme.typography.titleMedium, color = paleta.tinta, maxLines = 1)
            if (faltam != null && faltam > 0) Box(
                Modifier.defaultMinSize(28.dp, 28.dp).clip(CircleShape).background(paleta.macio).padding(horizontal = 8.dp).clearAndSetSemantics {},
                contentAlignment = Alignment.Center,
            ) { Text("$faltam", style = MaterialTheme.typography.labelMedium, color = paleta.tinta) }
        }
    }
