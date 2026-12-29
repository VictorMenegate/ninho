package com.victormenegate.ninho.loja

import android.content.Context
import android.graphics.BitmapFactory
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
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.filhote.ComFilhote
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.CuidadorDaNuvem
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Item
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.TipoDeItem
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.arte.Manias
import com.victormenegate.ninho.filhote.arte.NO_CHAO
import com.victormenegate.ninho.filhote.arte.lembrarMania
import com.victormenegate.ninho.filhote.brincar.lembrarAgora
import com.victormenegate.ninho.filhote.casa.Cenario
import com.victormenegate.ninho.filhote.casa.Confete
import com.victormenegate.ninho.filhote.casa.contar
import com.victormenegate.ninho.filhote.ninho.imagemDo
import com.victormenegate.ninho.humor.lembrarHoje
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.pedidos.Pedido
import com.victormenegate.ninho.pedidos.paraVoce
import com.victormenegate.ninho.pedidos.pedidosDe
import com.victormenegate.ninho.tela.Folha
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.aoVivo
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.Cabecalho
import com.victormenegate.ninho.tela.pecas.Cadeado
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.FolhaDeBaixo
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.continuaEmbaixo
import com.victormenegate.ninho.tela.pecas.figura
import com.victormenegate.ninho.tela.pecas.figuraDe
import com.victormenegate.ninho.tela.pecas.granulado
import com.victormenegate.ninho.tela.pecas.lembrarTarefa
import com.victormenegate.ninho.tela.pecas.pintura
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun TelaLoja(s: Sessao.Juntos, nav: Navegador) = ComFilhote(s) { ele, contrato ->
    val pedidos by aoVivo<List<Pedido>?>(s, "pedidos", null) { pedidosDe(s) }
    val hoje = lembrarHoje(s)
    LojaConteudo(
        s, ele, contrato, lembrarAgora(), hoje,
        comprar = CuidadorDaNuvem::comprar, vestir = CuidadorDaNuvem::vestir, morar = CuidadorDaNuvem::morarEm,
        // Quem veio de dar comida volta para lá, em vez de empilhar outra.
        abrir = { if (nav.pilha.getOrNull(nav.pilha.size - 2) == it) nav.voltar() else nav.abrir(it) },
        aoVoltar = nav::voltar,
        pedido = paraVoce(s.uid, pedidos.orEmpty(), emptyList(), hoje).fazer.maxByOrNull { it.ossinhos },
        inicio = Prova(item = nav.item),
    )
}

@Composable
fun LojaConteudo(
    s: Sessao.Juntos,
    filhote: Filhote,
    contrato: Contrato,
    agora: Long,
    hoje: LocalDate,
    comprar: suspend (String) -> Unit,
    /** `null` tira o que estiver no lugar. */
    vestir: suspend (Lugar, String?) -> Unit,
    morar: suspend (String) -> Unit,
    abrir: (Rota) -> Unit,
    aoVoltar: () -> Unit,
    modifier: Modifier = Modifier,
    /** O que o outro pediu e ainda não foi feito. */
    pedido: Pedido? = null,
    inicio: Prova = Prova(),
) = BoxWithConstraints(modifier.fillMaxSize()) {
    var prova by rememberSaveable { mutableStateOf(inicio) }
    // A comida que faltou vale mais que a peça em que a loja tinha ficado.
    LaunchedEffect(inicio) { if (inicio.item != null) prova = inicio }
    var ganhando by rememberSaveable { mutableStateOf(false) }
    val tarefa = lembrarTarefa()
    var compras by remember { mutableIntStateOf(0) }
    var festejando by remember { mutableStateOf<String?>(null) }
    /** Como ele recebe o que acabou de ganhar, e quantas vezes já foi: a mesma alegria de novo recomeça. */
    var alegria by remember { mutableStateOf<Animacao?>(null) }
    var alegrias by remember { mutableIntStateOf(0) }
    fun alegrar(com: Animacao) {
        alegria = com
        alegrias++
    }
    LaunchedEffect(compras) {
        if (compras > 0) {
            delay(2_200)
            festejando = null
        }
    }
    val miniaturas = lembrarMiniaturas(contrato)
    val alturaDoPalco = min(280.dp, maxHeight * .32f)
    val item = prova.item?.let(contrato::item)

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp)) {
        Cabecalho("Loja", aoVoltar = aoVoltar) { Saldo(s.ossinhos) }
        Palco(
            filhote, contrato, prova, alegria, alegrias, { alegria = null }, festejando,
            Modifier.fillMaxWidth().height(alturaDoPalco),
        )
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TipoDeItem.entries.forEach { tipo ->
                Aba(tipo, tipo == prova.aba, miniaturas["quintal"], Modifier.weight(1f)) {
                    tarefa.erro = null
                    prova = prova.abrir(tipo)
                }
            }
        }
        // Cada aba começa do alto.
        key(prova.aba) {
            val lista = rememberLazyGridState()
            LazyVerticalGrid(
                GridCells.Fixed(if (prova.aba == TipoDeItem.CENARIO) 2 else 3),
                Modifier.weight(1f).fillMaxWidth().continuaEmbaixo(lista, paleta.fundo),
                lista,
                contentPadding = PaddingValues(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(contrato.naPrateleira(prova.aba), key = { it.id }) { i ->
                    Peca(i, filhote, i.id == prova.item, filhote.trancado(i, contrato), miniaturas[i.id]) {
                        tarefa.erro = null
                        // A próxima peça não espera ele acabar de mostrar esta.
                        alegria = null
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
                val botoes = botoesDe(item, filhote, contrato, s.ossinhos)
                // Enquanto o servidor trabalha os botões não mudam: entre comprar e vestir apareceria "Vestir".
                val estes = remember(item.id, botoes.takeIf { !tarefa.ocupada }) { botoes }
                fun aoTocar(botao: BotaoDaLoja) {
                    when (botao) {
                        is BotaoDaLoja.Comprar -> tarefa.fazer {
                            comprar(item.id)
                            festejando = if (item.tipo == TipoDeItem.COMIDA) "Na mochila!" else "É seu!"
                            compras++
                            alegrar(if (item.tipo == TipoDeItem.ROUPA) Animacao.DESFILAR else Animacao.PULO)
                            Sons.tocar(if (item.tipo == TipoDeItem.COMIDA) Som.CERTO else Som.PREMIO)
                            // Comprou, já usa. Se só esta parte falhar, a peça é dele e o botão vira "Vestir".
                            if (item.tipo == TipoDeItem.CENARIO) morar(item.id)
                            else item.lugar?.let { vestir(it, item.id) }
                        }
                        is BotaoDaLoja.Faltam -> ganhando = true
                        is BotaoDaLoja.Vestir -> tarefa.fazer {
                            vestir(botao.lugar, botao.item)
                            alegrar(Animacao.DESFILAR)
                            Sons.tocar(Som.CERTO)
                        }
                        is BotaoDaLoja.Tirar -> tarefa.fazer {
                            vestir(botao.lugar, null)
                            // Sem isto a peça tirada continuaria nele, como prova.
                            prova = prova.copy(item = null)
                        }
                        is BotaoDaLoja.Morar -> tarefa.fazer {
                            morar(botao.cenario)
                            Sons.tocar(Som.CERTO)
                        }
                        BotaoDaLoja.Dar -> abrir(Rota.COMER)
                        BotaoDaLoja.Morando, is BotaoDaLoja.NoNivel -> {}
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (b in estes) Botao(b, !tarefa.ocupada, Modifier.weight(if (b == BotaoDaLoja.Dar) 1f else 1.5f)) { aoTocar(b) }
                }
            }
        }
    }

    if (ganhando) FolhaDeBaixo({ ganhando = false }, "Ganhar mais") {
        GanharMais(s, filhote, contrato, agora, hoje, pedido) { ganhando = false; abrir(it) }
    }
}

@Composable
internal fun Saldo(ossinhos: Int, modifier: Modifier = Modifier) = Row(
    modifier.height(44.dp).clip(CircleShape).background(Color.White).padding(horizontal = 14.dp)
        .semantics(mergeDescendants = true) { contentDescription = contar(ossinhos, "ossinho", "ossinhos") },
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Image(pintura(R.drawable.obj_ossinho), null, Modifier.size(28.dp))
    Text("$ossinhos", style = MaterialTheme.typography.titleMedium, maxLines = 1, softWrap = false)
}

/** Ele ao vivo na casa dele, com o que está sendo provado: a roupa no corpo, a comida na boca, a casa em volta. */
@Composable
private fun Palco(
    filhote: Filhote,
    contrato: Contrato,
    prova: Prova,
    alegria: Animacao?,
    vez: Int,
    aoAcabarAlegria: () -> Unit,
    festejando: String?,
    modifier: Modifier,
) = BoxWithConstraints(modifier.clip(RoundedCornerShape(30.dp)).background(paleta.macio).granulado().clipToBounds()) {
    val pe = maxHeight - 20.dp
    // Sobra em cima para o chapéu, que passa do quadro dele, e para o pulo.
    val lado = min(pe / (CHAO + .06f), maxWidth)
    Cenario(imagemDo(larNoPalco(prova, filhote)), pe + 20.dp, Modifier.matchParentSize())
    val comida = prova.item?.let(contrato::item)?.takeIf { it.tipo == TipoDeItem.COMIDA }

    // Atrás dele, para o papel picado não tapar a roupa nova.
    AnimatedVisibility(festejando != null, Modifier.matchParentSize(), enter = fadeIn(), exit = fadeOut()) {
        Confete(Modifier.fillMaxSize(), 30)
    }
    // Ele se alegra com cada coisa que prova.
    val mania by key(prova.item) {
        lembrarMania(if (comida == null) Manias.SENTADO else Manias.BOCA_CHEIA, livre = alegria == null, aoChegar = Animacao.FELIZ)
    }
    FilhoteAnimado(
        alegria ?: mania ?: Animacao.PARADO,
        Modifier.align(Alignment.TopCenter).offset(y = pe - lado * CHAO).size(lado),
        vestidoNoPalco(prova, filhote, contrato),
        vez = vez,
        segurando = comida?.id,
        chao = NO_CHAO,
        aoAcabar = aoAcabarAlegria,
    )

    // O que a comida enche, com as figuras dos medidores da casa.
    if (comida != null && festejando == null) Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((necessidade, quanto) in comida.efeito) Etiqueta(
            "+$quanto", Modifier.semantics { contentDescription = "${necessidade.nome}, mais $quanto" },
            cor = Color.White, icone = necessidade.figura,
        )
    }

    AnimatedVisibility(festejando != null, Modifier.matchParentSize(), enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize()) {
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
private fun Aba(tipo: TipoDeItem, escolhida: Boolean, quintal: ImageBitmap?, modifier: Modifier, aoTocar: () -> Unit) {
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
            Modifier.defaultMinSize(minHeight = 50.dp).padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (tipo) {
                TipoDeItem.COMIDA -> Image(pintura(R.drawable.obj_biscoito), null, Modifier.size(24.dp))
                TipoDeItem.ROUPA -> Image(pintura(R.drawable.obj_gorro), null, Modifier.size(24.dp))
                TipoDeItem.CENARIO -> Janela(quintal, Modifier.size(22.dp).clip(RoundedCornerShape(7.dp)))
            }
            val letra = MaterialTheme.typography.labelLarge
            // Encolhe para caber em celular estreito ou com a letra aumentada.
            Text(nome, style = letra, autoSize = TextAutoSize.StepBased(10.sp, letra.fontSize), maxLines = 1, softWrap = false)
        }
    }
}

/** Um pedaço do cenário, com a linha do chão à vista. Até a miniatura chegar, a cor da pessoa. */
@Composable
private fun Janela(cenario: ImageBitmap?, modifier: Modifier) =
    if (cenario == null) Spacer(modifier.background(paleta.macio))
    else Image(cenario, null, modifier, contentScale = ContentScale.Crop, alignment = BiasAlignment(0f, .45f))

@Volatile private var miniaturas = emptyMap<String, ImageBitmap>()

/** Os cenários com um quarto do lado: inteiros são 9 MB cada, e abrir todos de uma vez parava a tela. */
internal fun lerMiniaturas(contexto: Context, contrato: Contrato): Map<String, ImageBitmap> = miniaturas.ifEmpty {
    val opcoes = BitmapFactory.Options().apply {
        inScaled = false
        inSampleSize = 4
    }
    contrato.itens.filter { it.tipo == TipoDeItem.CENARIO }.associate {
        it.id to BitmapFactory.decodeResource(contexto.resources, figuraDe(contexto, it.figura), opcoes).asImageBitmap()
    }.also { miniaturas = it }
}

@Composable
private fun lembrarMiniaturas(contrato: Contrato): Map<String, ImageBitmap> {
    val contexto = LocalContext.current
    return produceState(miniaturas) { value = withContext(Dispatchers.Default) { lerMiniaturas(contexto, contrato) } }.value
}

@Composable
private fun Peca(item: Item, filhote: Filhote, escolhida: Boolean, trancada: Boolean, miniatura: ImageBitmap?, aoTocar: () -> Unit) {
    val tom = if (escolhida) Tom(paleta.macio, paleta.forte.face, paleta.tinta) else Papel.copy(texto = paleta.tinta)
    val guardadas = filhote.mochila[item.id] ?: 0
    val emUso = if (item.tipo == TipoDeItem.CENARIO) filhote.lar.nome == item.id else item.lugar?.let { filhote.vestindo[it] } == item.id
    Box {
        Tecla(
            aoTocar,
            Modifier.fillMaxWidth().semantics {
                contentDescription = item.nome
                selected = escolhida
                if (trancada) stateDescription = "Nível ${item.nivel}"
            },
            tom,
        ) {
            Column(
                Modifier.padding(horizontal = 2.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if (item.tipo == TipoDeItem.CENARIO) {
                    Janela(miniatura, Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(16.dp)))
                } else {
                    // Trancada ela aparece apagada, e nele, provada, inteira: dá vontade de chegar lá.
                    Image(pintura(figura(item.figura)), null, Modifier.size(62.dp), alpha = if (trancada) .45f else 1f)
                }
                val letra = MaterialTheme.typography.labelMedium
                Text(
                    item.nome,
                    style = letra, autoSize = TextAutoSize.StepBased(9.sp, letra.fontSize),
                    maxLines = 1, softWrap = false,
                )
                // Na peça escolhida o fundo já é a cor suave: a etiqueta vira branca para não sumir.
                val chapa = if (escolhida) Color.White else paleta.macio
                when {
                    emUso -> Etiqueta(
                        if (item.tipo == TipoDeItem.CENARIO) "Morando" else "Vestindo",
                        cor = Folha.face, corDoTexto = Folha.texto,
                    )
                    item.tipo != TipoDeItem.COMIDA && item.id in filhote.tem -> Etiqueta("Seu", cor = chapa)
                    trancada -> Row(
                        Modifier.clip(CircleShape).background(chapa).padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Trava(item.exclusivo, 20.dp)
                        Text("Nível ${item.nivel}", style = letra, color = paleta.tintaFraca, maxLines = 1, softWrap = false)
                    }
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

/** Cadeado no que se compra, presente no que vem de graça. */
@Composable
private fun Trava(presente: Boolean, lado: Dp) =
    if (presente) Image(pintura(R.drawable.obj_presente), null, Modifier.size(lado)) else Cadeado(paleta.tintaFraca, lado)

@Composable
private fun Botao(botao: BotaoDaLoja, ligado: Boolean, modifier: Modifier, aoTocar: () -> Unit) {
    val (texto, tom) = when (botao) {
        is BotaoDaLoja.Comprar -> "Comprar" to Mel
        is BotaoDaLoja.Faltam -> "Ganhar mais" to paleta.forte
        is BotaoDaLoja.Vestir -> "Vestir" to paleta.forte
        is BotaoDaLoja.Tirar -> "Tirar" to Papel
        is BotaoDaLoja.Morar -> "Morar aqui" to paleta.forte
        is BotaoDaLoja.NoNivel -> "No nível ${botao.nivel}" to Papel
        BotaoDaLoja.Morando -> "Morando aqui" to Folha
        BotaoDaLoja.Dar -> "Dar" to paleta.forte
    }
    Tecla(
        aoTocar,
        modifier.height(68.dp).semantics {
            if (botao is BotaoDaLoja.Comprar) contentDescription = "Comprar por " + contar(botao.preco, "ossinho", "ossinhos")
        },
        tom,
        ligado = ligado && botao != BotaoDaLoja.Morando && botao !is BotaoDaLoja.NoNivel,
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (botao == BotaoDaLoja.Dar) Image(pintura(R.drawable.obj_tigela), null, Modifier.size(36.dp))
            if (botao is BotaoDaLoja.NoNivel) Trava(botao.presente, 32.dp)
            if (botao is BotaoDaLoja.Faltam) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(Color.White), Alignment.Center) {
                    Image(pintura(R.drawable.obj_ossinho), null, Modifier.size(30.dp))
                }
            }
            Column(Modifier.weight(1f, fill = false), horizontalAlignment = Alignment.CenterHorizontally) {
                val letra = MaterialTheme.typography.titleMedium
                Text(texto, style = letra, autoSize = TextAutoSize.StepBased(10.sp, letra.fontSize), maxLines = 1, softWrap = false)
                if (botao is BotaoDaLoja.Faltam) {
                    Text(
                        if (botao.quanto == 1) "falta 1" else "faltam ${botao.quanto}",
                        style = MaterialTheme.typography.labelMedium, maxLines = 1,
                    )
                }
            }
            // Etiqueta de preço: solto depois de "Comprar", o número parecia quantidade.
            if (botao is BotaoDaLoja.Comprar) Row(
                Modifier.clip(CircleShape).background(Color.White).padding(start = 8.dp, end = 14.dp, top = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(pintura(R.drawable.obj_ossinho), null, Modifier.size(28.dp))
                Text("${botao.preco}", style = MaterialTheme.typography.titleMedium, maxLines = 1)
            }
        }
    }
}
