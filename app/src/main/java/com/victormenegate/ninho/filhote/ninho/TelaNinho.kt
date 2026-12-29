package com.victormenegate.ninho.filhote.ninho

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.filhote.Cantinho
import com.victormenegate.ninho.filhote.ComFilhote
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.CuidadorDaNuvem
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Peca
import com.victormenegate.ninho.filhote.Posto
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.arte.Manias
import com.victormenegate.ninho.filhote.arte.NO_CHAO
import com.victormenegate.ninho.filhote.arte.lembrarMania
import com.victormenegate.ninho.filhote.brincar.lembrarAgora
import com.victormenegate.ninho.filhote.casa.AlvoDaFesta
import com.victormenegate.ninho.filhote.casa.Brincadeiras
import com.victormenegate.ninho.filhote.casa.CamadaDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.CenaDeFesta
import com.victormenegate.ninho.filhote.casa.Particulas
import com.victormenegate.ninho.filhote.casa.alvoDaFesta
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.filhote.casa.escuroEmCima
import com.victormenegate.ninho.filhote.casa.estouro
import com.victormenegate.ninho.filhote.casa.lembrarFesta
import com.victormenegate.ninho.loja.GanharMais
import com.victormenegate.ninho.loja.Saldo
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
import com.victormenegate.ninho.tela.pecas.BotaoFigura
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.Cadeado
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.FolhaDeBaixo
import com.victormenegate.ninho.tela.pecas.RelogioClaro
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.abrirImagem
import com.victormenegate.ninho.tela.pecas.figura
import com.victormenegate.ninho.tela.pecas.figuraDe
import com.victormenegate.ninho.tela.pecas.imagem
import com.victormenegate.ninho.tela.pecas.lembrarTarefa
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.porQueNaoFoi
import com.victormenegate.ninho.tela.pecas.tomSubindo
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Quem sai da tela logo depois de pôr não perde o que ainda ia para o servidor. */
private val alemDaTela = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

@Composable
fun TelaNinho(s: Sessao.Juntos, nav: Navegador) = ComFilhote(s) { ele, contrato ->
    val pedidos by aoVivo<List<Pedido>?>(s, "pedidos", null) { pedidosDe(s) }
    val agora = lembrarAgora()
    NinhoConteudo(
        s, ele, contrato, agora, CuidadorDaNuvem::juntar, CuidadorDaNuvem::morarNoNinho, nav::abrir, nav::voltar,
        pedido = paraVoce(s.uid, pedidos.orEmpty(), emptyList(), s.diaEm(agora)).fazer.maxByOrNull { it.ossinhos },
        escopo = alemDaTela,
    )
}

/** O tempo de ver a peça nova no lugar antes de qualquer festa por cima. */
private const val VER_A_PECA_MS = 1_700L

/** Segurando por este tempo, o botão passa a pôr sozinho. */
private const val SEGUROU_MS = 320L
private const val ENTRE_OSSINHOS_MS = 90L
private const val VOO_MS = 520L

/** O quanto a cena passa por trás dos cantos redondos do cartão. */
private val CANTO = 30.dp

@Composable
fun NinhoConteudo(
    s: Sessao.Juntos,
    filhote: Filhote,
    contrato: Contrato,
    agora: Long,
    juntar: suspend (peca: String, quanto: Int) -> Posto,
    morar: suspend (lugar: String) -> Unit,
    abrir: (Rota) -> Unit,
    aoVoltar: () -> Unit,
    modifier: Modifier = Modifier,
    pedido: Pedido? = null,
    escopo: CoroutineScope = rememberCoroutineScope(),
    vistas: PecasVistas = lembrarPecasVistas(),
) = Box(modifier.fillMaxSize()) {
    val contexto = LocalContext.current
    val nivel = filhote.nivel(contrato)
    val paginas = rememberPagerState(remember { filhote.lugarDaVez(contrato, filhote.pecas - vistas.quais) }) { contrato.ninho.size }
    val lugar = contrato.ninho[paginas.currentPage]
    val trancado = nivel < lugar.nivel
    // A que a pessoa escolheu em cada lugar. Quem põe ossinho também escolhe: pronta, é ela que continua à vista.
    var escolhas by rememberSaveable { mutableStateOf(emptyMap<String, String>()) }
    fun escolhidaEm(l: Cantinho) = l.pecas.firstOrNull { it.id == escolhas[l.id] } ?: filhote.pecaDaVez(l)
    val escolhida = escolhidaEm(lugar)

    val gestos = rememberCoroutineScope()
    val punhado = remember { Punhado(escopo, juntar) }
    fun daquiPosto(peca: String) = filhote.vaquinhas[peca]?.get(s.uid) ?: 0
    fun meus(p: Peca) = punhado.meus(p.id, daquiPosto(p.id))
    fun posto(p: Peca) = if (p.id in filhote.pecas) p.preco else minOf(p.preco, meus(p) + (filhote.vaquinhas[p.id]?.get(s.outroUid) ?: 0))
    fun sobra() = punhado.sobra(s.ossinhos, ::daquiPosto)

    val festa = lembrarFesta()
    val mudanca = lembrarTarefa()
    var erro by remember { mutableStateOf<String?>(null) }
    var ganhando by rememberSaveable { mutableStateOf(false) }
    var brincando by rememberSaveable { mutableStateOf(false) }
    var completo by remember { mutableStateOf<Cantinho?>(null) }

    val soltas = remember { Particulas() }
    val batidas = remember { mutableStateMapOf<String, Int>() }
    val saltos = remember { mutableStateMapOf<String, Int>() }
    // Só lidos na hora de soltar alguma coisa; estado aqui redesenharia a tela à toa.
    val alvos = remember { mutableMapOf<String, Offset>() }
    val saida = remember { arrayOf(Offset.Zero) }
    val camada = remember { arrayOf(Offset.Zero) }
    val ossinho = pintura(R.drawable.obj_ossinho)
    val estrela = pintura(R.drawable.obj_estrela)
    val tremor = LocalHapticFeedback.current

    /** O que ele faz com o que acontece no ninho, e quantas vezes já foi: a mesma alegria de novo recomeça. */
    var alegria by remember { mutableStateOf<Animacao?>(null) }
    var alegrias by remember { mutableIntStateOf(0) }
    fun alegrar(com: Animacao) {
        alegria = com
        alegrias++
    }

    SideEffect {
        punhado.aoFalhar = { erro = porQueNaoFoi(it) }
        punhado.aoChegar = { peca, r ->
            if (r.pronta) {
                val cheio = contrato.ninho.first { l -> l.pecas.any { it.id == peca } }.takeIf { l -> l.pecas.all { it.id == peca || it.id in filhote.pecas } }
                // Uma festa de cada vez: a do nível espera a do lugar.
                festa.segura = cheio != null
                festa.comemorar(r.premio, nivel, alvos[peca] ?: Offset.Unspecified)
                if (cheio != null) gestos.launch {
                    delay(VER_A_PECA_MS)
                    completo = cheio
                }
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            punhado.aoChegar = { _, _ -> }
            punhado.aoFalhar = {}
            punhado.mandar()
        }
    }
    LaunchedEffect(erro) {
        if (erro == null) return@LaunchedEffect
        delay(4_000)
        erro = null
    }
    // A peça salta quando esta pessoa a vê pronta pela primeira vez, seja de quem for o último ossinho.
    LaunchedEffect(filhote.pecas) {
        val novas = filhote.pecas - vistas.quais
        if (novas.isEmpty()) return@LaunchedEffect
        vistas.ver(filhote.pecas)
        // Na chegada, a tela acaba de entrar primeiro.
        if (saltos.isEmpty() && batidas.isEmpty()) delay(450)
        Sons.tocar(Som.PREMIO)
        alegrar(Animacao.VITORIA)
        for (peca in novas) {
            saltos[peca] = (saltos[peca] ?: 0) + 1
            if (lugar.pecas.any { it.id == peca }) alvos[peca]?.let { onde -> soltas.estouro(estrela, .7f) { onde - camada[0] } }
        }
    }
    LaunchedEffect(lugar.id) {
        // As vizinhas abertas antes do dedo: decodificar no meio do gesto engasgaria a passagem.
        withContext(Dispatchers.Default) {
            for (l in listOfNotNull(contrato.ninho.getOrNull(paginas.currentPage + 1), contrato.ninho.getOrNull(paginas.currentPage - 1))) {
                for (nome in listOf(Lar("sala", l.id).fundo) + l.pecas.map { it.figura }) abrirImagem(contexto, figuraDe(contexto, nome))
            }
        }
    }

    /** `false` quando não há mais o que pôr. */
    fun por(quanto: Int): Boolean {
        val peca = escolhida
        val antes = posto(peca)
        val vai = minOf(quanto, peca.preco - antes, sobra())
        if (vai <= 0 || trancado) return false
        escolhas = escolhas + (lugar.id to peca.id)
        erro = null
        punhado.por(peca.id, daquiPosto(peca.id), vai)
        if (antes + vai == peca.preco) punhado.mandar()
        Sons.tocar(Som.OSSINHO, tomSubindo(antes + vai, peca.preco + 1), .6f, espera = 60)
        tremor.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        if (alegria == null) alegrar(Animacao.FELIZ)
        val de = saida[0]
        val lado = if (batidas.size % 2 == 0) 1 else -1
        soltas.soltar(VOO_MS, aoAcabar = { batidas[peca.id] = (batidas[peca.id] ?: 0) + 1 }) { t ->
            val ate = alvos[peca.id] ?: return@soltar
            val reta = lerp(de, ate, t * t * (3 - 2 * t)) - camada[0]
            // Em arco: em linha reta todos andariam colados.
            desenharFigura(ossinho, reta + Offset(sin(t * PI.toFloat()) * 46.dp.toPx() * lado, 0f), 34.dp.toPx() * (1 - .35f * t), 300 * t * lado)
        }
        return true
    }

    val ceu = imagem(figura(Lar("sala", lugar.id).fundo))
    RelogioClaro(trancado || remember(ceu) { ceu.escuroEmCima() })
    val alto = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 68.dp

    // O cartão é medido antes: a cena ocupa o que sobra, por trás dos cantos redondos dele.
    Layout(
        content = {
            Box {
                HorizontalPager(paginas, Modifier.fillMaxSize(), key = { contrato.ninho[it].id }) { i ->
                    val l = contrato.ninho[i]
                    CenaDoLugar(
                        l, nivel < l.nivel, { NaCena(posto(it), it.id in filhote.pecas, batidas[it.id] ?: 0, saltos[it.id] ?: 0) }, escolhidaEm(l),
                        aoEscolher = {
                            erro = null
                            escolhas = escolhas + (l.id to it.id)
                        },
                        aoSituar = { peca, onde -> alvos[peca.id] = onde },
                        coberto = alto, embaixo = CANTO,
                    )
                }
                Ele(filhote, VAGAS.getValue(lugar.id).first { it.peca == escolhida.id }, alegria, alegrias, Modifier.fillMaxSize()) { alegria = null }
            }
            CartaoDaVez(
                s, filhote, contrato, lugar, escolhida, nivel, meus(escolhida), posto(escolhida), erro ?: mudanca.erro,
                Modifier.fillMaxWidth(),
            ) {
                val pecasDaqui = lugar.pecas.count { it.id in filhote.pecas }
                val botao = filhote.botaoDo(lugar, escolhida, contrato, sobra())
                if (pecasDaqui in 1 until lugar.pecas.size) Morada(filhote.mora == lugar.id, Modifier.weight(1f).fillMaxHeight()) {
                    mudanca.fazer {
                        morar(lugar.id)
                        alegrar(Animacao.PULO)
                        Sons.tocar(Som.CERTO)
                    }
                }
                Principal(
                    botao, posto(escolhida) < escolhida.preco && !mudanca.ocupada || botao !is BotaoDoNinho.Por,
                    Modifier.weight(2.6f).fillMaxHeight().onGloballyPositioned { saida[0] = it.boundsInRoot().run { Offset(center.x, top) } },
                    // Não `::por`: duas referências à mesma função se dizem iguais, e o botão ficaria com a peça de antes.
                    por = { por(it) },
                ) {
                    when (botao) {
                        BotaoDoNinho.Brincar -> brincando = true
                        BotaoDoNinho.GanharMais -> ganhando = true
                        is BotaoDoNinho.Proxima -> escolhas = escolhas + (lugar.id to botao.peca.id)
                        BotaoDoNinho.Morar -> mudanca.fazer {
                            morar(lugar.id)
                            alegrar(Animacao.PULO)
                            Sons.tocar(Som.CERTO)
                        }
                        BotaoDoNinho.Por, BotaoDoNinho.Morando -> {}
                    }
                }
            }
        },
        Modifier.fillMaxSize(),
    ) { (cena, cartao), limites ->
        val baixo = cartao.measure(limites.copy(minHeight = 0))
        val cima = cena.measure(Constraints.fixed(limites.maxWidth, (limites.maxHeight - baixo.height + CANTO.roundToPx()).coerceAtLeast(0)))
        layout(limites.maxWidth, limites.maxHeight) {
            cima.place(0, 0)
            baixo.place(0, limites.maxHeight - baixo.height)
        }
    }

    BoxWithConstraints(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp)) {
        val lado = if (maxWidth < 360.dp) 40.dp else 46.dp
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            BotaoRedondo(R.drawable.ic_voltar, "Voltar", aoVoltar)
            Row(horizontalArrangement = Arrangement.spacedBy(if (lado < 46.dp) 4.dp else 6.dp)) {
                contrato.ninho.forEachIndexed { i, l -> Ida(l, i == paginas.currentPage, nivel < l.nivel, lado) { gestos.launch { paginas.animateScrollToPage(i) } } }
            }
            Saldo(sobra(), Modifier.alvoDaFesta(festa, AlvoDaFesta.OSSINHOS))
        }
    }

    CamadaDe(soltas, Modifier.matchParentSize().onGloballyPositioned { camada[0] = it.positionInRoot() })
    CamadaDaFesta(festa, Modifier.matchParentSize(), filhote.vestindo)
    AnimatedContent(
        completo, Modifier.matchParentSize(), transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(160)) }, label = "completo",
    ) { l ->
        if (l != null) CenaDeFesta(Animacao.FESTA, filhote.vestindo, { completo = null; festa.segura = false }) {
            LaunchedEffect(Unit) { Sons.tocar(Som.NIVEL) }
            Text("${l.nome}\nTudo pronto!", style = MaterialTheme.typography.displaySmall, color = Color.White, textAlign = TextAlign.Center)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { for (p in l.pecas) Image(pintura(figura(p.figura)), null, Modifier.size(46.dp)) }
        }
    }

    if (ganhando) FolhaDeBaixo({ ganhando = false }, "Ganhar mais") {
        GanharMais(s, filhote, contrato, agora, s.diaEm(agora), pedido) { ganhando = false; abrir(it) }
    }
    if (brincando) FolhaDeBaixo({ brincando = false }, "Brincar") {
        Brincadeiras(s, filhote, contrato, agora) { brincando = false; abrir(it) }
    }
}

/** Ele no meio do chão, pequeno para o lugar caber em volta, de olho na peça escolhida. */
@Composable
private fun Ele(filhote: Filhote, olhando: Vaga, alegria: Animacao?, vez: Int, modifier: Modifier, aoAcabar: () -> Unit) =
    BoxWithConstraints(modifier) {
        val lado = minOf(maxWidth * .34f, 190.dp)
        val mania by lembrarMania(Manias.SENTADO, livre = alegria == null, aoChegar = Animacao.FELIZ)
        val x by animateFloatAsState((olhando.x - .5f) * 2, spring(stiffness = 120f), label = "olhar")
        val y by animateFloatAsState(((olhando.v - .72f) * 3).coerceIn(-1f, .4f), spring(stiffness = 120f), label = "olhar")
        FilhoteAnimado(
            alegria ?: mania ?: Animacao.PARADO,
            Modifier.offset((maxWidth - lado) / 2, maxHeight - CANTO - 12.dp - lado * CHAO).size(lado),
            filhote.vestindo, vez = vez, olhar = { Offset(x, y) }, chao = NO_CHAO, aoAcabar = aoAcabar,
        )
    }

/** Um lugar no alto da tela, com a cara da peça maior dele. */
@Composable
private fun Ida(lugar: Cantinho, aqui: Boolean, trancado: Boolean, lado: Dp, aoTocar: () -> Unit) = Tecla(
    aoTocar,
    Modifier.size(width = lado, height = lado + 4.dp).semantics {
        contentDescription = lugar.nome
        selected = aqui
        if (trancado) stateDescription = "Nível ${lugar.nivel}"
    },
    if (aqui) paleta.forte else Papel, CircleShape, altura = 4.dp, presa = aqui,
) {
    Image(pintura(figura(lugar.pecas.last().figura)), null, Modifier.size(lado * .7f), alpha = if (trancado) .35f else 1f)
    if (trancado) Cadeado(if (aqui) Color.White else paleta.tintaFraca, lado * .48f)
}

/** O que falta na peça escolhida, com o que cada um já pôs, e o que dá para fazer. */
@Composable
private fun CartaoDaVez(
    s: Sessao.Juntos,
    filhote: Filhote,
    contrato: Contrato,
    lugar: Cantinho,
    peca: Peca,
    nivel: Int,
    meus: Int,
    posto: Int,
    erro: String?,
    modifier: Modifier,
    botoes: @Composable RowScope.() -> Unit,
) = Column(
    modifier.clip(RoundedCornerShape(topStart = CANTO, topEnd = CANTO)).background(Color.White).navigationBarsPadding()
        .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
) {
    val trancado = nivel < lugar.nivel
    val pronta = peca.id in filhote.pecas
    val letra = MaterialTheme.typography
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(56.dp).clip(RoundedCornerShape(18.dp)).background(paleta.fundo), Alignment.Center) {
            if (trancado) Cadeado(paleta.tintaFraca, 34.dp) else Image(pintura(figura(peca.figura)), null, Modifier.size(48.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                erro ?: if (trancado) "Abre no nível ${lugar.nivel}" else "${lugar.nome}: ${lugar.pecas.count { it.id in filhote.pecas }} de ${lugar.pecas.size}",
                Modifier.semantics { if (erro != null) liveRegion = LiveRegionMode.Polite },
                style = letra.labelMedium, autoSize = TextAutoSize.StepBased(9.sp, letra.labelMedium.fontSize), maxLines = 1,
                color = if (erro != null) MaterialTheme.colorScheme.error else paleta.tintaFraca,
            )
            Text(
                if (trancado) lugar.nome else peca.nome,
                style = letra.headlineSmall, autoSize = TextAutoSize.StepBased(14.sp, letra.headlineSmall.fontSize), maxLines = 1,
            )
        }
        when {
            trancado -> Etiqueta("Nível $nivel", icone = R.drawable.obj_estrela)
            pronta -> Etiqueta("Pronta!", cor = Folha.face, corDoTexto = Folha.texto)
            else -> Etiqueta("$posto de ${peca.preco}", cor = paleta.fundo, icone = R.drawable.obj_ossinho)
        }
    }
    if (trancado) Barra(listOf((nivel - 1 + filhote.progresso(contrato)) / (lugar.nivel - 1) to Mel.face), "Nível $nivel de ${lugar.nivel}")
    else Barra(
        // De quem é cada pedaço, pela cor de cada um.
        listOf(meus / peca.preco.toFloat() to s.minhaCor.forte.face, (posto - meus) / peca.preco.toFloat() to s.corDoOutro.forte.face),
        "Você pôs $meus, ${s.outroNome} pôs ${posto - meus}",
    )
    Row(
        Modifier.fillMaxWidth().padding(top = 2.dp).height(IntrinsicSize.Max).heightIn(min = 72.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), content = botoes,
    )
}

/** Um pedaço depois do outro, cada um com a sua cor e o quanto dele, de 0 a 1. */
@Composable
private fun Barra(pedacos: List<Pair<Float, Color>>, descricao: String) {
    val cheios = pedacos.map { (quanto, cor) -> animateFloatAsState(quanto, spring(dampingRatio = .85f, stiffness = 220f), label = "barra") to cor }
    val trilho = paleta.fundo
    Spacer(
        Modifier.fillMaxWidth().height(16.dp).clip(CircleShape).semantics { contentDescription = descricao }.drawBehind {
            drawRect(trilho)
            var x = 0f
            for ((cheio, cor) in cheios) {
                val largura = cheio.value * size.width
                drawRect(cor, Offset(x, 0f), Size(largura, size.height))
                x += largura
            }
        },
    )
}

@Composable
private fun Morada(mora: Boolean, modifier: Modifier, aoTocar: () -> Unit) = BotaoFigura(
    R.drawable.obj_casinha, if (mora) "Mora aqui" else "Morar", { if (!mora) aoTocar() }, modifier,
    if (mora) Folha else Tom(paleta.fundo, paleta.macio, paleta.tinta), figuraDp = 32.dp, escolhido = mora,
)

/** Um toque põe um ossinho; segurando, eles vão saindo, cada vez mais depressa. */
@Composable
private fun Principal(botao: BotaoDoNinho, ligado: Boolean, modifier: Modifier, por: (Int) -> Boolean, aoTocar: () -> Unit) {
    val toque = remember { MutableInteractionSource() }
    val apertado by toque.collectIsPressedAsState()
    val porAgora by rememberUpdatedState(por)
    // Só lido ao soltar o dedo: quem segurou já pôs, e o toque que vem depois não conta.
    val segurou = remember { booleanArrayOf(false) }
    LaunchedEffect(apertado) {
        if (!apertado || botao !is BotaoDoNinho.Por) return@LaunchedEffect
        segurou[0] = false
        delay(SEGUROU_MS)
        segurou[0] = true
        var ja = 0
        while (true) {
            val vez = deUmaVez(ja)
            if (!porAgora(vez)) break
            ja += vez
            delay(ENTRE_OSSINHOS_MS)
        }
    }
    Tecla(
        {
            if (segurou[0]) segurou[0] = false
            else if (botao is BotaoDoNinho.Por) por(1)
            else aoTocar()
        },
        modifier,
        when (botao) {
            BotaoDoNinho.Por -> Mel
            BotaoDoNinho.Morando -> Folha
            else -> paleta.forte
        },
        altura = 8.dp, ligado = ligado && botao != BotaoDoNinho.Morando, toque = toque,
    ) {
        val letra = MaterialTheme.typography.labelLarge
        Row(
            Modifier.padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
        ) {
            when (botao) {
                // Dourado no dourado sumiria.
                BotaoDoNinho.Por, BotaoDoNinho.GanharMais -> Box(Modifier.size(40.dp).clip(CircleShape).background(Color.White), Alignment.Center) {
                    Image(pintura(R.drawable.obj_ossinho), null, Modifier.size(30.dp))
                }
                BotaoDoNinho.Brincar -> Image(pintura(R.drawable.obj_bolinha), null, Modifier.size(36.dp))
                is BotaoDoNinho.Proxima -> Image(pintura(figura(botao.peca.figura)), null, Modifier.size(38.dp))
                BotaoDoNinho.Morar, BotaoDoNinho.Morando -> Image(pintura(R.drawable.obj_casinha), null, Modifier.size(38.dp))
            }
            Text(
                when (botao) {
                    BotaoDoNinho.Por -> "Segure para pôr"
                    BotaoDoNinho.GanharMais -> "Ganhar mais"
                    BotaoDoNinho.Brincar -> "Brincar"
                    is BotaoDoNinho.Proxima -> "Próxima"
                    BotaoDoNinho.Morar -> "Morar aqui"
                    BotaoDoNinho.Morando -> "Morando aqui"
                },
                style = letra, autoSize = TextAutoSize.StepBased(10.sp, letra.fontSize), maxLines = 1, softWrap = false,
            )
        }
    }
}
