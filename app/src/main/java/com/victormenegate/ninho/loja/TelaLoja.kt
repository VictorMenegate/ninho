package com.victormenegate.ninho.loja

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Cuidador
import com.victormenegate.ninho.filhote.CuidadorDaNuvem
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Item
import com.victormenegate.ninho.filhote.TipoDeItem
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.casa.Cenario
import com.victormenegate.ninho.filhote.casa.Confete
import com.victormenegate.ninho.filhote.filhoteDe
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Folha
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.Cabecalho
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.figura
import com.victormenegate.ninho.tela.pecas.granulado
import com.victormenegate.ninho.tela.pecas.lembrarTarefa
import kotlinx.coroutines.delay

@Composable
fun TelaLoja(s: Sessao.Juntos, nav: Navegador) {
    val contexto = LocalContext.current
    val contrato = remember { Contrato.de(contexto) }
    val filhote by remember(s.casalId) { filhoteDe(s) }.collectAsStateWithLifecycle(null)
    val ele = filhote
    if (ele == null) Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
    else LojaConteudo(s, ele, contrato, CuidadorDaNuvem, nav::abrir, nav::voltar)
}

@Composable
fun LojaConteudo(
    s: Sessao.Juntos,
    filhote: Filhote,
    contrato: Contrato,
    cuidador: Cuidador,
    abrir: (Rota) -> Unit,
    aoVoltar: () -> Unit,
    modifier: Modifier = Modifier,
) = BoxWithConstraints(modifier.fillMaxSize()) {
    var prova by remember { mutableStateOf(Prova()) }
    val tarefa = lembrarTarefa()
    var compras by remember { mutableIntStateOf(0) }
    var festejando by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(compras) {
        if (compras > 0) {
            delay(2_200)
            festejando = null
        }
    }
    val alturaDoPalco = min(280.dp, maxHeight * .32f)
    val item = prova.item?.let(contrato::item)

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp)) {
        Cabecalho("Loja", aoVoltar = aoVoltar) { Saldo(s.ossinhos) }
        Palco(
            filhote, contrato, prova, compras, festejando,
            Modifier.fillMaxWidth().height(alturaDoPalco),
        )
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TipoDeItem.entries.forEach { tipo ->
                Aba(tipo, tipo == prova.aba, Modifier.weight(1f)) {
                    tarefa.erro = null
                    prova = prova.abrir(tipo)
                }
            }
        }
        // Cada aba começa do alto.
        key(prova.aba) {
            LazyVerticalGrid(
                GridCells.Fixed(if (prova.aba == TipoDeItem.CENARIO) 2 else 3),
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(contrato.itens.filter { it.tipo == prova.aba }, key = { it.id }) { i ->
                    Peca(i, filhote, i.id == prova.item) {
                        tarefa.erro = null
                        prova = prova.tocar(i.id)
                    }
                }
            }
        }
        tarefa.erro?.let {
            Text(it, Modifier.fillMaxWidth().padding(bottom = 4.dp), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
        }
        Box(Modifier.fillMaxWidth().padding(bottom = 12.dp).height(68.dp), Alignment.Center) {
            if (item == null) {
                Text(
                    when (prova.aba) {
                        TipoDeItem.COMIDA -> "Escolha uma comida"
                        TipoDeItem.ROUPA -> "Toque para provar"
                        TipoDeItem.CENARIO -> "Toque para olhar"
                    },
                    style = MaterialTheme.typography.titleMedium, color = paleta.tintaFraca,
                )
            } else {
                BotaoUnico(botaoDe(item, filhote, s.ossinhos), !tarefa.ocupada) { botao ->
                    when (botao) {
                        is BotaoDaLoja.Comprar -> tarefa.fazer {
                            cuidador.comprar(item.id)
                            festejando = if (item.tipo == TipoDeItem.COMIDA) "Na mochila!" else "É seu!"
                            compras++
                        }
                        is BotaoDaLoja.Faltam -> abrir(Rota.PEDIDOS)
                        is BotaoDaLoja.Vestir -> tarefa.fazer { cuidador.vestir(botao.lugar, botao.item) }
                        is BotaoDaLoja.Tirar -> tarefa.fazer {
                            cuidador.vestir(botao.lugar, null)
                            // Sem isto a peça tirada continuaria nele, como prova.
                            prova = prova.copy(item = null)
                        }
                        is BotaoDaLoja.Morar -> tarefa.fazer { cuidador.morarEm(botao.cenario) }
                        BotaoDaLoja.DarRacao -> abrir(Rota.COMER)
                        BotaoDaLoja.Morando -> {}
                    }
                }
            }
        }
    }
}

@Composable
private fun Saldo(ossinhos: Int) = Row(
    Modifier.height(44.dp).clip(CircleShape).background(Color.White).padding(horizontal = 14.dp)
        .semantics(mergeDescendants = true) { contentDescription = "$ossinhos ossinhos" },
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Image(painterResource(R.drawable.obj_ossinho), null, Modifier.size(28.dp))
    Text("$ossinhos", style = MaterialTheme.typography.titleMedium)
}

/** Ele ao vivo, na cor da pessoa ou dentro da casa que está sendo olhada. */
@Composable
private fun Palco(
    filhote: Filhote,
    contrato: Contrato,
    prova: Prova,
    compras: Int,
    festejando: String?,
    modifier: Modifier,
) = BoxWithConstraints(modifier.clip(RoundedCornerShape(30.dp)).background(paleta.macio).granulado().clipToBounds()) {
    val pe = maxHeight - 20.dp
    // Sobra em cima para o chapéu, que passa do quadro dele, e para o pulo.
    val lado = min(pe / (CHAO + .09f), maxWidth)
    val cenario = cenarioNoPalco(prova, filhote)
    if (cenario != null) Cenario(ImageBitmap.imageResource(figura("cenario_$cenario")), pe + 20.dp, Modifier.matchParentSize())

    // O tapete onde ele pisa.
    val tapete = if (cenario == null) paleta.forte.face.copy(alpha = .28f) else Color.Black.copy(alpha = .12f)
    Spacer(
        Modifier.fillMaxSize().drawBehind {
            val largura = lado.toPx() * .78f
            val alto = 30.dp.toPx()
            drawOval(tapete, Offset((size.width - largura) / 2, pe.toPx() - alto / 2), Size(largura, alto))
        },
    )

    var pulando by remember { mutableStateOf(false) }
    LaunchedEffect(compras) { if (compras > 0) pulando = true }
    FilhoteAnimado(
        if (pulando) Animacao.PULO else Animacao.FELIZ,
        Modifier.align(Alignment.TopCenter).offset(y = pe - lado * CHAO).size(lado),
        vestidoNoPalco(prova, filhote, contrato),
        vez = compras,
    ) { pulando = false }

    AnimatedVisibility(festejando != null, Modifier.matchParentSize(), enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize()) {
            Confete(Modifier.fillMaxSize(), 30)
            val entra = remember { Animatable(.9f) }
            LaunchedEffect(Unit) { entra.animateTo(1f, spring(dampingRatio = .4f, stiffness = 400f)) }
            var ultima by remember { mutableStateOf("") }
            if (festejando != null) ultima = festejando
            Etiqueta(
                ultima,
                Modifier.align(Alignment.TopStart).padding(14.dp).graphicsLayer { scaleX = entra.value; scaleY = entra.value },
                cor = Color.White, icone = R.drawable.obj_estrela,
            )
        }
    }
}

@Composable
private fun Aba(tipo: TipoDeItem, escolhida: Boolean, modifier: Modifier, aoTocar: () -> Unit) {
    val nome = when (tipo) {
        TipoDeItem.COMIDA -> "Comidas"
        TipoDeItem.ROUPA -> "Roupas"
        TipoDeItem.CENARIO -> "Casas"
    }
    Tecla(
        aoTocar,
        modifier.semantics { contentDescription = nome; selected = escolhida },
        if (escolhida) paleta.forte else Papel,
        RoundedCornerShape(20.dp), altura = 5.dp,
    ) {
        Row(
            Modifier.defaultMinSize(minHeight = 50.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (tipo) {
                TipoDeItem.COMIDA -> Image(painterResource(R.drawable.obj_biscoito), null, Modifier.size(24.dp))
                TipoDeItem.ROUPA -> Image(painterResource(R.drawable.obj_gorro), null, Modifier.size(24.dp))
                TipoDeItem.CENARIO -> Janela(R.drawable.cenario_quintal, Modifier.size(22.dp).clip(RoundedCornerShape(7.dp)))
            }
            Text(nome, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

/** Um pedaço do cenário, com a linha do chão à vista. */
@Composable
private fun Janela(@DrawableRes cenario: Int, modifier: Modifier) =
    Image(painterResource(cenario), null, modifier, contentScale = ContentScale.Crop, alignment = BiasAlignment(0f, .45f))

@Composable
private fun Peca(item: Item, filhote: Filhote, escolhida: Boolean, aoTocar: () -> Unit) {
    val tom = if (escolhida) Tom(paleta.macio, paleta.forte.face, paleta.tinta) else Papel.copy(texto = paleta.tinta)
    val guardadas = filhote.mochila[item.id] ?: 0
    val emUso = if (item.tipo == TipoDeItem.CENARIO) filhote.cenario == item.id else item.lugar?.let { filhote.vestindo[it] } == item.id
    Box {
        Tecla(
            aoTocar,
            Modifier.fillMaxWidth().semantics { contentDescription = item.nome; selected = escolhida },
            tom,
        ) {
            Column(
                Modifier.padding(horizontal = 2.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if (item.tipo == TipoDeItem.CENARIO) {
                    Janela(figura(item.figura), Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(16.dp)))
                } else {
                    Image(painterResource(figura(item.figura)), null, Modifier.size(62.dp))
                }
                val letra = MaterialTheme.typography.labelMedium
                Text(
                    item.nome,
                    style = if (item.nome.length > 13) letra.copy(fontSize = 12.sp) else letra,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                // Na peça escolhida o fundo já é a cor suave: a etiqueta vira branca para não sumir.
                val chapa = if (escolhida) Color.White else paleta.macio
                when {
                    emUso -> Etiqueta(
                        if (item.tipo == TipoDeItem.CENARIO) "Morando" else "Vestindo",
                        cor = Folha.face, corDoTexto = Folha.texto,
                    )
                    item.tipo != TipoDeItem.COMIDA && item.id in filhote.tem -> Etiqueta("Seu", cor = chapa)
                    item.preco == 0 -> Etiqueta("Grátis", cor = chapa)
                    else -> Etiqueta(
                        "${item.preco}",
                        cor = if (escolhida) Color.White else lerp(Color.White, Mel.face, .28f),
                        icone = R.drawable.obj_ossinho,
                    )
                }
            }
        }
        if (guardadas > 0) Box(
            Modifier.align(Alignment.TopEnd).padding(6.dp).defaultMinSize(28.dp, 28.dp).clip(CircleShape)
                .background(paleta.forte.face).padding(horizontal = 6.dp)
                .semantics { contentDescription = "$guardadas na mochila" },
            Alignment.Center,
        ) { Text("$guardadas", style = MaterialTheme.typography.labelMedium, color = Color.White) }
    }
}

@Composable
private fun BotaoUnico(botao: BotaoDaLoja, ligado: Boolean, aoTocar: (BotaoDaLoja) -> Unit) {
    val (texto, tom) = when (botao) {
        is BotaoDaLoja.Comprar -> "Comprar ${botao.preco}" to Mel
        is BotaoDaLoja.Faltam -> "Ganhar mais" to paleta.forte
        is BotaoDaLoja.Vestir -> "Vestir" to paleta.forte
        is BotaoDaLoja.Tirar -> "Tirar" to Papel
        is BotaoDaLoja.Morar -> "Morar aqui" to paleta.forte
        BotaoDaLoja.Morando -> "Morando aqui" to Folha
        BotaoDaLoja.DarRacao -> "Dar ração" to paleta.forte
    }
    Tecla(
        { aoTocar(botao) },
        Modifier.fillMaxWidth().height(68.dp),
        tom,
        ligado = ligado && botao != BotaoDaLoja.Morando,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (botao is BotaoDaLoja.Comprar || botao is BotaoDaLoja.Faltam) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(Color.White), Alignment.Center) {
                    Image(painterResource(R.drawable.obj_ossinho), null, Modifier.size(30.dp))
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(texto, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                if (botao is BotaoDaLoja.Faltam) {
                    Text(
                        if (botao.quanto == 1) "falta 1" else "faltam ${botao.quanto}",
                        style = MaterialTheme.typography.labelMedium, maxLines = 1,
                    )
                }
            }
        }
    }
}
