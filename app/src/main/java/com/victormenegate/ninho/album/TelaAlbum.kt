package com.victormenegate.ninho.album

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.filhote.ComFilhote
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.Confete
import com.victormenegate.ninho.filhote.casa.Particulas
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.Cabecalho
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.RelogioClaro
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.coberto
import com.victormenegate.ninho.tela.pecas.granulado
import com.victormenegate.ninho.tela.pecas.pintura
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun TelaAlbum(s: Sessao.Juntos, nav: Navegador) = ComFilhote(s) { ele, contrato ->
    val contexto = LocalContext.current
    val agora = remember { System.currentTimeMillis() }
    val recortes = remember { Recortes.de(contexto) }
    val album = lembrarAlbum(s, ele, contrato, agora, conferir = true)
    val caderno = album.caderno
    LaunchedEffect(caderno.ganhas) { recortes.preparar(album.todas, caderno.ganhas, caderno.vistas) }
    AlbumConteudo(album.todas, album.fatos, caderno.ganhas, caderno.vistas, recortes, caderno::ver, nav::abrir, nav::voltar)
}

/** Três num celular; numa tela aberta cabem mais, do mesmo tamanho. */
internal fun colunasDoAlbum(largura: Dp) = (largura / 130.dp).toInt().coerceAtLeast(3)

private val INCLINACOES = listOf(-5f, 3f, -2f, 6f, -4f, 2f, 5f)
private fun inclinacao(i: Int) = INCLINACOES[i % INCLINACOES.size]

/** Com mais que isto de uma vez, elas colam depressa: ninguém espera trinta. */
private const val POUCAS = 3

/** A que está no ar: descendo para colar na parede. */
private class Voo(val figurinha: Figurinha, val inclina: Float, val desce: Animatable<Float, *> = Animatable(0f))

@Composable
fun AlbumConteudo(
    todas: List<Figurinha>,
    fatos: Fatos,
    ganhas: Set<String>,
    vistas: Set<String>,
    recortes: Recortes,
    aoVer: (String) -> Unit,
    abrir: (Rota) -> Unit,
    aoVoltar: () -> Unit,
    modifier: Modifier = Modifier,
) = BoxWithConstraints(modifier.fillMaxSize()) {
    val colunas = colunasDoAlbum(maxWidth)
    val densidade = LocalDensity.current
    val tremor = LocalHapticFeedback.current
    val particulas = remember { Particulas() }
    val estrela = pintura(R.drawable.obj_estrela)
    /** Onde cada vaga está agora. Só é lido ao desenhar o que voa; estado aqui redesenharia a parede a cada rolagem. */
    val vagas = remember { HashMap<String, Rect>() }
    val traz = remember(todas) { todas.associate { it.id to BringIntoViewRequester() } }
    var camada by remember { mutableStateOf(Offset.Zero) }
    var voo by remember { mutableStateOf<Voo?>(null) }
    var aberta by remember { mutableStateOf<Figurinha?>(null) }
    var completou by remember { mutableStateOf(false) }

    val fila by rememberUpdatedState(novas(todas, ganhas, vistas))
    val completo by rememberUpdatedState(ganhas.size >= todas.size)
    val colou by rememberUpdatedState(aoVer)
    LaunchedEffect(Unit) {
        delay(450)
        // A tela demora um quadro para tirar da fila a que acabou de colar.
        val foram = mutableSetOf<String>()
        var seguidas = 0
        while (true) {
            val f = snapshotFlow { fila.firstOrNull { it.id !in foram } }.filterNotNull().first()
            snapshotFlow { recortes.de(f, true) }.filterNotNull().first()
            val calma = seguidas == 0 || fila.size <= POUCAS
            foram += f.id
            traz.getValue(f.id).mostrar(with(densidade) { 150.dp.toPx() })
            val novo = Voo(f, inclinacao(todas.indexOf(f)))
            voo = novo
            if (calma) Sons.tocar(Som.PULO, .8f, .5f)
            novo.desce.animateTo(.35f, if (calma) tween(420, easing = FastOutSlowInEasing) else tween(90))
            novo.desce.animateTo(1f, tween(if (calma) 200 else 130, easing = FastOutLinearInEasing))
            colou(f.id)
            voo = null
            tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
            Sons.tocar(Som.QUIQUE, 1.2f, .7f)
            Sons.tocar(Som.ESTRELA, (1f + seguidas * .06f).coerceAtMost(1.9f))
            vagas[f.id]?.let { particulas.brilhar(estrela, it.center - camada, if (calma) 8 else 5) }
            seguidas++
            delay(if (calma) 420 else 60)
            if (fila.any { it.id !in foram }) continue
            seguidas = 0
            if (!completo) continue
            Sons.tocar(Som.NIVEL)
            completou = true
            delay(6_000)
            completou = false
        }
    }

    // A parede inteira de uma vez travaria a entrada: ela cresce uma folha por quadro, e as de baixo ninguém vê chegar.
    var montadas by remember { mutableIntStateOf(1) }
    LaunchedEffect(Unit) { while (montadas < Grupo.entries.size) withFrameNanos { montadas++ } }

    // Com uma figurinha na mão, o leitor de tela só acha a figurinha.
    Column(Modifier.fillMaxSize().coberto(aberta != null).statusBarsPadding()) {
        Cabecalho("Álbum", Modifier.padding(horizontal = 16.dp), aoVoltar) {
            Etiqueta("${vistas.count { it in ganhas }} de ${todas.size}", cor = Color.White, icone = R.drawable.obj_estrela)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            for (grupo in Grupo.entries.take(montadas)) Pagina(
                grupo, colunas, todas.filter { it.grupo == grupo }, primeira = todas.indexOfFirst { it.grupo == grupo },
                naParede = vistas intersect ganhas, naMao = aberta?.id, recortes,
                vaga = { f -> Modifier.bringIntoViewRequester(traz.getValue(f.id)).onGloballyPositioned { vagas[f.id] = Rect(it.positionInRoot(), it.size.toSize()) } },
            ) { aberta = it }
        }
    }

    Box(Modifier.matchParentSize().onGloballyPositioned { camada = it.positionInRoot() }) {
        voo?.let { v ->
            val imagem = recortes.de(v.figurinha, true)
            if (imagem != null) Image(
                imagem, null,
                Modifier.requiredSize(LADO_NO_AR).graphicsLayer {
                    val vaga = vagas[v.figurinha.id] ?: return@graphicsLayer
                    val t = v.desce.value
                    // Primeiro ela aparece grande acima da vaga; depois desce de uma vez.
                    val chega = (t / .35f).coerceAtMost(1f)
                    val cai = ((t - .35f) / .65f).coerceAtLeast(0f)
                    val fim = vaga.minDimension * NA_VAGA / size.width
                    val e = lerp(1f, fim, cai) * lerp(.9f, 1f, chega)
                    alpha = (chega * 2).coerceAtMost(1f)
                    scaleX = e
                    scaleY = e
                    rotationZ = lerp(v.inclina - 16, v.inclina, cai)
                    val meio = vaga.center - camada - Offset(0f, lerp(70.dp.toPx(), 0f, cai))
                    translationX = meio.x - size.width / 2
                    translationY = meio.y - size.height / 2
                },
            )
        }
        CamadaDe(particulas, Modifier.fillMaxSize())
        AnimatedVisibility(completou, Modifier.matchParentSize(), enter = fadeIn(), exit = fadeOut()) { Confete(Modifier.fillMaxSize()) }
    }

    aberta?.let { f ->
        Verso(
            f, fatos, colada = f.id in ganhas, recortes, inclinacao(todas.indexOf(f)),
            de = vagas[f.id]?.translate(-camada) ?: Rect.Zero,
            aoIr = f.rota?.let { { abrir(it) } },
        ) { aberta = null }
    }
}

private val LADO_NO_AR = 190.dp

/** O lado da figurinha colada, no menor lado da vaga. */
private const val NA_VAGA = 1.06f

/** Rola até a vaga, com folga em volta. Se a pessoa estiver rolando, o dedo dela manda. */
private suspend fun BringIntoViewRequester.mostrar(folga: Float) {
    try {
        bringIntoView(Rect(0f, -folga, 1f, folga * 2))
    } catch (e: CancellationException) {
        currentCoroutineContext().ensureActive()
    }
}

/** Estrelinhas e um anel que abre no lugar da batida. */
private fun Particulas.brilhar(estrela: Painter, onde: Offset, quantas: Int) {
    soltar(380) { t ->
        val abre = 1 - (1 - t) * (1 - t)
        drawCircle(Color.White.copy(alpha = .7f * (1 - t)), 74.dp.toPx() * abre, onde, style = Stroke(9.dp.toPx() * (1 - t)))
    }
    repeat(quantas) { i ->
        val rumo = (i / quantas.toFloat() * 2 * PI).toFloat() + .4f
        soltar(720, i * 12L) { t ->
            val longe = 92.dp.toPx() * (1 - (1 - t) * (1 - t))
            desenharFigura(estrela, onde + Offset(cos(rumo), sin(rumo)) * longe, 24.dp.toPx() * (1 - t * .4f), t * 120, (1 - t) * 2)
        }
    }
}

/** Uma folha do álbum: o nome do grupo e as vagas dele. */
@Composable
private fun Pagina(
    grupo: Grupo,
    colunas: Int,
    figurinhas: List<Figurinha>,
    primeira: Int,
    naParede: Set<String>,
    /** A que a pessoa está olhando de perto: a vaga dela fica vazia. */
    naMao: String?,
    recortes: Recortes,
    vaga: (Figurinha) -> Modifier,
    aoTocar: (Figurinha) -> Unit,
) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(paleta.macio).granulado().padding(horizontal = 10.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
) {
    val coladas = figurinhas.count { it.id in naParede }
    val cheia = coladas == figurinhas.size
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(grupo.nome, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium, color = paleta.tinta)
        if (cheia) Etiqueta("Completo", cor = Mel.face, corDoTexto = Mel.texto, icone = R.drawable.ic_certo)
        else Etiqueta("$coladas de ${figurinhas.size}", cor = Color.White)
    }
    for ((i, linha) in figurinhas.chunked(colunas).withIndex()) Row(
        Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for ((j, f) in linha.withIndex()) Vaga(
            f, f.id in naParede, inclinacao(primeira + i * colunas + j), recortes,
            Modifier.weight(1f).then(vaga(f)).alpha(if (f.id == naMao) 0f else 1f),
        ) { aoTocar(f) }
        repeat(colunas - linha.size) { Spacer(Modifier.weight(1f)) }
    }
}

/** Colada, ela enche a vaga; faltando, é a silhueta com o que fazer. */
@Composable
private fun Vaga(f: Figurinha, colada: Boolean, inclina: Float, recortes: Recortes, modifier: Modifier, aoTocar: () -> Unit) {
    // Já colada ao abrir a tela fica quieta; a que acaba de bater amassa e volta.
    val batida = remember { Animatable(1f) }
    val brilho = remember { Animatable(1f) }
    var estava by remember { mutableStateOf(colada) }
    LaunchedEffect(colada) {
        if (!colada || estava) return@LaunchedEffect
        estava = true
        launch { brilho.snapTo(0f); brilho.animateTo(1f, tween(650, delayMillis = 60, easing = LinearEasing)) }
        batida.snapTo(.82f)
        batida.animateTo(1f, spring(dampingRatio = .35f, stiffness = 500f))
    }
    val toque = remember { MutableInteractionSource() }
    val letra = MaterialTheme.typography.labelMedium
    // Crescem com a letra do celular: numa altura fixa, a segunda linha sumia. A conta parte do tamanho da
    // letra porque o Android aumenta menos o que já é grande, e a altura da linha acompanha a letra.
    val duasLinhas = with(LocalDensity.current) { letra.fontSize.toDp() } * (2 * letra.lineHeight.value / letra.fontSize.value) + 8.dp
    BoxWithConstraints(
        modifier.height(84.dp + duasLinhas).clickable(toque, null, role = Role.Button, onClick = aoTocar)
            .semantics(mergeDescendants = true) { contentDescription = if (colada) "${f.nome}, colada" else "Falta: ${f.dica}" },
        contentAlignment = Alignment.Center,
    ) {
        val imagem = recortes.de(f, colada) ?: return@BoxWithConstraints
        val lado = min(maxWidth, maxHeight)
        if (colada) {
            Image(
                imagem, null,
                Modifier.requiredSize(lado * NA_VAGA)
                    .graphicsLayer { rotationZ = inclina; scaleX = batida.value; scaleY = batida.value }
                    .reluzir { brilho.value },
            )
        } else Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                imagem, null, Modifier.requiredSize(min(lado * .76f, 82.dp)),
                colorFilter = ColorFilter.tint(lerp(paleta.macio, paleta.forte.quina, .3f)),
            )
            Text(
                f.dica, Modifier.height(duasLinhas),
                style = letra, color = paleta.tinta, textAlign = TextAlign.Center,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun Float.passando() = this > 0f && this < 1f

/** Uma faixa de luz que atravessa a figurinha, só por cima do que é desenho. [quanto] vai de 0 a 1. */
private fun Modifier.reluzir(quanto: () -> Float): Modifier =
    graphicsLayer { compositingStrategy = if (quanto().passando()) CompositingStrategy.Offscreen else CompositingStrategy.Auto }.drawWithContent {
        drawContent()
        val t = quanto()
        if (!t.passando()) return@drawWithContent
        val x = lerp(-size.width * .5f, size.width * 1.5f, t)
        val meia = size.width * .17f
        drawRect(
            Brush.linearGradient(
                0f to Color.Transparent, .5f to Color.White.copy(alpha = .6f), 1f to Color.Transparent,
                start = Offset(x - meia, 0f), end = Offset(x + meia, meia),
            ),
            blendMode = BlendMode.SrcAtop,
        )
    }

/** Ela sai da vaga, vira no ar e mostra as costas: o que é e o que foi feito, ou o que falta fazer. */
@Composable
private fun Verso(
    f: Figurinha,
    fatos: Fatos,
    colada: Boolean,
    recortes: Recortes,
    inclina: Float,
    de: Rect,
    aoIr: (() -> Unit)?,
    aoFechar: () -> Unit,
) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val escopo = rememberCoroutineScope()
    val vira = remember { Animatable(0f) }
    val brilho = remember { Animatable(0f) }
    val grande by produceState(recortes.de(f, colada), f) { value = recortes.grande(f, colada) }
    var saindo by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        Sons.tocar(Som.ENVIO, 1.3f, .5f)
        launch {
            delay(420)
            if (colada) {
                Sons.tocar(Som.ESTRELA)
                while (true) {
                    brilho.snapTo(0f)
                    brilho.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
                    delay(2_200)
                }
            }
        }
        vira.animateTo(1f, spring(dampingRatio = .62f, stiffness = 170f))
    }
    fun fechar() {
        if (saindo) return
        saindo = true
        escopo.launch {
            vira.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
            aoFechar()
        }
    }
    BackHandler { fechar() }
    RelogioClaro()

    val largura = min(maxWidth - 64.dp, 290.dp)
    val centro = with(LocalDensity.current) { Offset(maxWidth.toPx() / 2, maxHeight.toPx() / 2) }
    val fundo = paleta.tinta
    Box(
        Modifier.fillMaxSize().drawBehind { drawRect(fundo, alpha = .72f * vira.value.coerceIn(0f, 1f)) }
            .pointerInput(Unit) { detectTapGestures { fechar() } },
    )
    Box(
        Modifier.align(Alignment.Center).graphicsLayer {
            val t = vira.value
            val e = lerp(de.minDimension / size.width, 1f, t)
            scaleX = e
            scaleY = e
            val meio = lerp(de.center, centro, t)
            translationX = meio.x - centro.x
            translationY = meio.y - centro.y
            rotationZ = lerp(inclina, 0f, t)
            rotationY = 180 * (1 - t)
            cameraDistance = 14 * density
        },
        contentAlignment = Alignment.Center,
    ) {
        // Do meio da volta em diante aparecem as costas; antes, a própria figurinha.
        val deCostas by remember { derivedStateOf { vira.value > .5f } }
        if (deCostas) Costas(f, fatos, colada, grande, largura, { brilho.value }, aoIr)
        else grande?.let {
            Image(
                it, null, Modifier.requiredSize(largura).graphicsLayer { scaleX = -1f },
                colorFilter = if (colada) null else ColorFilter.tint(lerp(paleta.macio, paleta.forte.quina, .3f)),
            )
        }
    }
}

@Composable
private fun Costas(
    f: Figurinha,
    fatos: Fatos,
    colada: Boolean,
    imagem: ImageBitmap?,
    largura: Dp,
    brilho: () -> Float,
    aoIr: (() -> Unit)?,
) = Column(
    Modifier.width(largura).clip(RoundedCornerShape(34.dp)).background(Color.White).granulado()
        .pointerInput(Unit) { detectTapGestures {} }.padding(20.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
) {
    Box(Modifier.size(largura - 40.dp, largura * .72f).clip(RoundedCornerShape(24.dp)).background(paleta.macio).granulado(), Alignment.Center) {
        if (imagem != null) Image(
            imagem, null, Modifier.size(largura * .66f).then(if (colada) Modifier.reluzir(brilho) else Modifier),
            colorFilter = if (colada) null else ColorFilter.tint(lerp(paleta.macio, paleta.forte.quina, .3f)),
        )
    }
    Text(
        if (colada) f.nome else f.dica, Modifier.padding(top = 6.dp),
        style = MaterialTheme.typography.headlineSmall, color = paleta.tinta, textAlign = TextAlign.Center,
    )
    if (colada) {
        Text(f.feito, style = MaterialTheme.typography.bodyLarge, color = paleta.tintaFraca, textAlign = TextAlign.Center)
        return@Column
    }
    if (f.meta > 1) Andamento(f.quanto(fatos), f.meta)
    if (aoIr != null) BotaoGordo("Bora!", aoIr, Modifier.fillMaxWidth().padding(top = 8.dp), Mel, R.drawable.obj_pata)
}

@Composable
private fun Andamento(quanto: Int, meta: Int) = Row(
    Modifier.fillMaxWidth().padding(vertical = 6.dp).semantics(mergeDescendants = true) { contentDescription = "$quanto de $meta" },
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    val trilho = paleta.macio
    val cor = paleta.forte.face
    Spacer(
        Modifier.weight(1f).height(16.dp).clip(CircleShape).drawBehind {
            val canto = CornerRadius(size.height / 2)
            drawRoundRect(trilho, cornerRadius = canto)
            if (quanto > 0) drawRoundRect(cor, size = Size((size.width * quanto / meta).coerceAtLeast(size.height), size.height), cornerRadius = canto)
        },
    )
    Text("$quanto de $meta", style = MaterialTheme.typography.labelLarge, color = paleta.tinta)
}
