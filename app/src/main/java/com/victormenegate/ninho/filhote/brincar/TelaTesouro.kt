package com.victormenegate.ninho.filhote.brincar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as misturar
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.BauAberto
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.CuidadorDaNuvem
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Item
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.Tesouro
import com.victormenegate.ninho.filhote.TipoDeItem
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.arte.NO_CHAO
import com.victormenegate.ninho.filhote.casa.AlvoDaFesta
import com.victormenegate.ninho.filhote.casa.Balao
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.Ideia
import com.victormenegate.ninho.filhote.casa.Particulas
import com.victormenegate.ninho.filhote.casa.alvoDaFesta
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.filhote.casa.luva
import com.victormenegate.ninho.filhote.casa.raios
import com.victormenegate.ninho.nuvem.FalhaDeRegra
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Creme
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.Cartao
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.Rosto
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.figura
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.sombra
import java.time.Instant
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

@Composable
fun TelaTesouro(s: Sessao.Juntos, nav: Navegador) =
    TelaDeBrincar(s, "tesouro", Acao.TESOURO) { filhote, contrato, agora, _, ensinar, aoAprender ->
        TesouroConteudo(
            s, filhote, contrato, agora, nav::voltar,
            abrir = CuidadorDaNuvem::acharTesouro,
            vestir = { CuidadorDaNuvem.vestir(it.lugar!!, it.id) },
            brincar = { nav.voltar(); nav.abrir(Rota.ESCONDE) },
            ensinar = ensinar, aoAprender = aoAprender,
        )
    }

private const val TREME_MS = 800L
private const val APROXIMA_S = .55f
private val CAVE_AQUI = Ideia(R.drawable.obj_pa, "Achou o lugar")

/** O pedaço da figura do buraco em que se vê o fundo, em frações dela. */
private val BOCA_DO_BURACO = Rect(Offset(.497f - .235f, .5f - .11f), Size(.47f, .22f))

/** As medidas da cena em pixels, para uma tela deste tamanho. */
private class Quintal(val tela: Size) {
    val u = minOf(tela.width, tela.height * .5f)
    val cova = Offset(tela.width / 2, tela.height * .735f)

    fun chao(p: Offset) = Offset(tela.width * p.x, tela.height * (.56f + .33f * p.y))
    fun lugar(onde: Offset) = Offset(onde.x / tela.width, (onde.y / tela.height - .56f) / .33f)

    /** O lugar do tesouro: longe, no jardim, até a cena chegar perto. */
    fun cova(c: Caca) = lerp(chao(c.alvo), cova, c.perto)
}

/** De 0 (visto de longe, no jardim) a 1 (de perto, cavando). */
private val Caca.perto: Float
    get() = when (etapa) {
        EtapaDoTesouro.FAREJANDO, EtapaDoTesouro.MONTINHO, EtapaDoTesouro.LATINDO -> 0f
        EtapaDoTesouro.CAVANDO -> (tempo / APROXIMA_S).coerceAtMost(1f).let { it * it * (3 - 2 * it) }
        else -> 1f
    }

@Composable
fun TesouroConteudo(
    s: Sessao.Juntos,
    filhote: Filhote,
    contrato: Contrato,
    agora: Long,
    voltar: () -> Unit,
    abrir: suspend () -> BauAberto,
    vestir: suspend (Item) -> Unit,
    brincar: () -> Unit,
    modifier: Modifier = Modifier,
    ensinar: Boolean = false,
    aoAprender: () -> Unit = {},
) {
    val hoje = Instant.ofEpochMilli(agora).atZone(ZoneId.of(s.fuso)).toLocalDate()
    var caca by remember { mutableStateOf(esconder(s.casalId.hashCode() * 31 + hoje.hashCode())) }
    var bau by remember { mutableStateOf<BauAberto?>(null) }
    /** Quem já tocou no baú espera a resposta dele, mesmo que o banco conte antes que o tesouro saiu. */
    var tentou by remember { mutableStateOf(false) }
    var perdeu by remember { mutableStateOf(false) }
    val jaFoi = perdeu || (!tentou && !filhote.temTesouro(hoje))
    val temperatura by remember { derivedStateOf { caca.temperatura } }
    val solto by remember { derivedStateOf { caca.solto } }

    Patio(
        s, filhote, contrato, agora, null, voltar,
        cuidar = {
            try {
                val aberto = coroutineScope {
                    val chegou = async { abrir() }
                    delay(TREME_MS)
                    chegou.await()
                }
                bau = aberto
                caca = caca.copy(etapa = EtapaDoTesouro.ABERTO, tempo = 0f)
                aberto.premio
            } catch (e: FalhaDeRegra) {
                if (e.motivo != "ja-achou") throw e
                perdeu = true
                Premio(0, 0, subiu = false, aprendeu = false)
            } finally {
                // Sem resposta o baú continua ali: tocar de novo pede o mesmo prêmio.
                if (bau == null) caca = caca.copy(etapa = EtapaDoTesouro.FECHADO, tempo = 0f)
            }
        },
        modifier = modifier,
        // Sai de dentro do baú, e não de cima do nome do que se ganhou.
        premioEm = .62f,
        placar = { patio ->
            Box(Modifier.weight(1f), Alignment.Center) {
                val meta = Modifier.alvoDaFesta(patio.festa, AlvoDaFesta.NIVEL)
                if (!jaFoi && solto) Termometro(temperatura, meta) else Spacer(meta.size(1.dp))
            }
        },
    ) { patio ->
        val quintal = remember(constraints) { Quintal(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())) }
        if (bau != null) ConfeteNoFundo()
        if (jaFoi) JaAchou(s, filhote.tesouro, contrato, filhote.vestindo, quintal, ateOProximo(agora, s.fuso), brincar)
        else Cacada(
            patio, quintal, { caca }, { caca = it }, bau, contrato, filhote.vestindo, ensinar, aoAprender,
            abrir = {
                tentou = true
                caca = caca.copy(etapa = EtapaDoTesouro.ABRINDO, tempo = 0f)
                patio.premiar()
            },
            vestir = { item -> patio.fazer { vestir(item); voltar() } },
            voltar,
        )
    }
}

@Composable
private fun Cacada(
    patio: Patio,
    quintal: Quintal,
    caca: () -> Caca,
    mudar: (Caca) -> Unit,
    bau: BauAberto?,
    contrato: Contrato,
    vestindo: Map<Lugar, String>,
    ensinar: Boolean,
    aoAprender: () -> Unit,
    abrir: () -> Unit,
    vestir: (Item) -> Unit,
    voltar: () -> Unit,
) = Box(Modifier.fillMaxSize()) {
    val tremor = LocalHapticFeedback.current
    val densidade = LocalDensity.current
    val tela = quintal.tela
    val u = quintal.u
    val soltas = patio.soltas
    val estrela = pintura(R.drawable.obj_estrela)
    val coracao = pintura(R.drawable.obj_coracao)
    // A caça muda a cada quadro. Aqui e nas partes, ou se tira dela o que muda pouco, ou se lê só na hora de desenhar.
    val etapa by remember { derivedStateOf { caca().etapa } }
    var relogio by remember { mutableFloatStateOf(0f) }
    var rabo by remember { mutableFloatStateOf(0f) }
    var bipeEm by remember { mutableFloatStateOf(0f) }
    /** Onde o dedo está cavando. */
    val dedo = remember { mutableStateOf<Offset?>(null) }
    val pegadas = remember { mutableStateListOf<Triple<Offset, Float, Boolean>>() }
    var terraEm by remember { mutableFloatStateOf(0f) }
    val montinho = pintura(R.drawable.obj_montinho)
    val buraquinho = pintura(R.drawable.obj_buraco)
    val coisas = remember { caca().montinhos.map { it.coisa } }.associateWith { pintura(it.figura) }

    Laco { dt ->
        relogio += dt
        val antes = caca()
        val novo = avancar(antes, dt)
        mudar(novo)
        val calor = novo.calor
        rabo += dt * (5 + 21 * calor)
        if (novo.etapa == EtapaDoTesouro.FAREJANDO) {
            bipeEm += dt
            // Como um detector: quanto mais perto, mais depressa e mais agudo.
            if (novo.andando && bipeEm > .75f - .6f * calor) {
                bipeEm = 0f
                Sons.tocar(Som.TOQUE, .8f + .8f * calor, .25f + .3f * calor)
                if (novo.temperatura != Temperatura.FRIO) tremor.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            val ultima = pegadas.lastOrNull()
            if (ultima == null || distancia(ultima.first, novo.ele) > .07f) {
                val rumo = if (ultima == null) 0f else atan2(novo.ele.y - ultima.first.y, novo.ele.x - ultima.first.x)
                pegadas += Triple(novo.ele, rumo, ultima?.third != true)
                if (pegadas.size > 18) pegadas.removeAt(0)
            }
        }
        novo.vendo?.let { monte ->
            val onde = quintal.chao(monte.onde)
            fun passou(ponto: Float) = antes.tempo < ponto && novo.tempo >= ponto
            terraEm += dt
            if (novo.tempo < SALTA_S && terraEm > .13f) {
                terraEm = 0f
                soltas.terra(onde, 3, .6f)
                Sons.tocar(Som.TERRA, 1.2f, .5f)
            }
            if (passou(SALTA_S)) {
                soltas.terra(onde, 8, .9f)
                Sons.tocar(Som.PULO, 1.2f)
                tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
            }
            if (passou(CAI_S)) {
                soltas.poeira(quintal.chao(monte.caiu), .7f)
                Sons.tocar(Som.QUIQUE)
            }
        }
        // O cheiro bom veio dali.
        if (antes.etapa == EtapaDoTesouro.MONTINHO && novo.etapa != antes.etapa) Sons.tocar(Som.AU)
        if (novo.etapa == EtapaDoTesouro.LATINDO && antes.etapa != novo.etapa) {
            Sons.tocar(Som.LATIDO)
            tremor.performHapticFeedback(HapticFeedbackType.Confirm)
            soltas.poeira(quintal.chao(novo.alvo), 1.2f)
        }
    }

    // ---- chão: pegadas, brilho e montinhos ----
    Spacer(
        Modifier.fillMaxSize().drawBehind {
            val c = caca()
            pegadas.forEachIndexed { i, (onde, rumo, esquerda) -> pegada(quintal.chao(onde), rumo, esquerda, u * .05f * encolhe(onde.y), .3f * (i + 1) / pegadas.size) }
            if (c.solto) {
                val pe = quintal.chao(c.ele)
                val quente = corDoCalor(c.calor)
                val bate = .5f + .5f * sin(rabo)
                val raio = u * (.2f + .12f * c.calor + .03f * bate) * encolhe(c.ele.y)
                scale(1f, .42f, pe) {
                    drawCircle(Brush.radialGradient(0f to quente.copy(alpha = .35f + .5f * c.calor), 1f to quente.copy(alpha = 0f), center = pe, radius = raio), raio, pe)
                }
                if (c.ajuda > 0) faiscas(estrela, quintal.chao(c.alvo), u * .1f, relogio, c.ajuda)
            }
            montinhos(c, quintal, montinho, buraquinho, coisas, relogio, naFrente = false)
        },
    )

    // ---- ele ----
    val animacao by remember {
        derivedStateOf {
            val c = caca()
            when (c.etapa) {
                EtapaDoTesouro.FAREJANDO -> if (c.andando || c.calor > .9f) Animacao.FAREJANDO else Animacao.EM_PE
                EtapaDoTesouro.MONTINHO -> if (c.tempo < SALTA_S) Animacao.FAREJANDO else Animacao.INCLINAR
                EtapaDoTesouro.LATINDO -> Animacao.LATIR
                EtapaDoTesouro.CAVANDO, EtapaDoTesouro.ABRINDO -> Animacao.PARADO
                EtapaDoTesouro.FECHADO, EtapaDoTesouro.ABERTO -> Animacao.FELIZ
            }
        }
    }
    val roupa = bau?.item?.let(contrato::item)?.takeIf { it.tipo == TipoDeItem.ROUPA }
    val veste = if (roupa?.lugar != null) vestindo + (roupa.lugar to roupa.id) else vestindo
    val lateral by animateFloatAsState(if (etapa == EtapaDoTesouro.ABERTO) 1f else 0f, spring(dampingRatio = .6f, stiffness = 220f), label = "de lado")
    val lado = u * .62f
    // Conforme a terra sobe ele dá uns passos para trás: senão ela tapa as patas.
    val camadas by remember { derivedStateOf { caca().camadas } }
    val recua by animateFloatAsState(camadas / CAMADAS_DE_TERRA.toFloat(), spring(stiffness = 300f), label = "recua")

    /** Onde ele pisa e de que tamanho está. */
    fun lugarDele(c: Caca): Pair<Offset, Float> {
        val longe = c.solto
        val noJardim = quintal.chao(if (longe) c.ele else c.alvo) - Offset(0f, if (longe) 0f else u * .1f)
        val sentado = lerp(noJardim, quintal.cova - Offset(0f, u * (.2f + .11f * recua)), c.perto)
        val e = encolhe(if (longe) c.ele.y else c.alvo.y) * .84f
        return lerp(sentado, Offset(tela.width * .22f, tela.height * .83f), lateral) to (e + (1 - e) * c.perto) * (1 - .24f * lateral)
    }
    val ele = @Composable {
        FilhoteAnimado(
            animacao,
            Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(Dp(lado / densidade.density)).graphicsLayer {
                val c = caca()
                val longe = c.solto
                val (pe, tamanho) = lugarDele(c)
                transformOrigin = TransformOrigin(.5f, CHAO)
                translationX = pe.x - size.width / 2
                translationY = pe.y - size.height * CHAO - abs(sin(lateral * PI.toFloat())) * u * .16f
                scaleX = if (longe && !c.paraDireita) -tamanho else tamanho
                scaleY = tamanho
            },
            veste,
            olhar = {
                val onde = dedo.value ?: quintal.cova
                if (caca().etapa == EtapaDoTesouro.CAVANDO) Offset((onde.x - quintal.cova.x) / (u * .4f), 1f) else Offset.Zero
            },
            rabo = { if (caca().solto) sin(rabo) * (8 + 20 * caca().calor) else 0f },
            chao = { abs(sin(lateral * PI.toFloat())) * .26f },
        )
    }
    if (etapa != EtapaDoTesouro.ABERTO) ele()
    Spacer(
        Modifier.fillMaxSize().drawBehind {
            val c = caca()
            montinhos(c, quintal, montinho, buraquinho, coisas, relogio, naFrente = true)
            if (c.solto && c.rastro > 0) cheiro(quintal.chao(c.cheiro), u * encolhe(c.cheiro.y), relogio, minOf(c.rastro, (RASTRO_S - c.rastro) * 3, 1f))
        },
    )

    // ---- a cova, o baú e a terra ----
    CamadaDe(patio.atras, Modifier.fillMaxSize())
    Cova(quintal, caca) { relogio }
    if (etapa == EtapaDoTesouro.ABERTO) ele()
    CamadaDe(soltas, Modifier.fillMaxSize())

    // ---- gestos ----
    when (etapa) {
        // Nas duas é o mesmo dedo: quem arrasta não precisa soltar porque ele parou num montinho.
        EtapaDoTesouro.FAREJANDO, EtapaDoTesouro.MONTINHO -> Farejar(quintal, caca, mudar, ensinar)
        EtapaDoTesouro.CAVANDO -> Cavar(quintal, caca, mudar, ensinar, aoAprender, soltas, dedo) { relogio }
        EtapaDoTesouro.FECHADO -> TocarNoBau(quintal, caca, abrir) { relogio }
        else -> {}
    }

    // ---- achou o lugar ----
    val alvo by remember { derivedStateOf { caca().alvo } }
    if (etapa == EtapaDoTesouro.LATINDO) Box(Modifier.apontando(quintal.chao(alvo) - Offset(0f, u * .1f + lado * .74f))) { Balao(CAVE_AQUI) }

    // ---- prêmio ----
    if (bau != null) PremioDoBau(bau, contrato.item(bau.item.orEmpty()), roupa, quintal, { vestir(it) }, voltar)
    LaunchedEffect(bau) {
        if (bau == null) return@LaunchedEffect
        patio.atras.explosao(quintal.cova - Offset(0f, u * .1f), u * .3f, coracao, estrela)
        // Com ossinhos quem toca é a festa, quando eles voam.
        if (bau.premio.ossinhos == 0) Sons.tocar(Som.PREMIO)
        delay(500)
        Sons.tocar(Som.LATIDO, volume = .6f)
    }
}

/** O X, que vira buraco conforme se cava, e o baú que sai dele. */
@Composable
private fun Cova(quintal: Quintal, caca: () -> Caca, relogio: () -> Float) {
    val u = quintal.u
    val xis = pintura(R.drawable.obj_xis)
    val buraco = pintura(R.drawable.obj_buraco)
    val fechado = pintura(R.drawable.obj_bau)
    val aberto = pintura(R.drawable.obj_bau_aberto)
    val estrela = pintura(R.drawable.obj_estrela)
    val etapa by remember { derivedStateOf { caca().etapa } }
    val camadas by remember { derivedStateOf { caca().camadas } }
    val fundo = remember { Animatable(0f) }
    LaunchedEffect(camadas) { if (camadas > 0) fundo.animateTo(.4f + .6f * camadas / CAMADAS_DE_TERRA, spring(dampingRatio = .5f, stiffness = 500f)) }
    val sobe = remember { Animatable(0f) }
    LaunchedEffect(etapa) {
        if (etapa == EtapaDoTesouro.FECHADO && sobe.value < 1f) sobe.animateTo(1f, spring(dampingRatio = .42f, stiffness = 180f))
    }
    val pedra = pintura(R.drawable.obj_pedra)
    val dura by remember { derivedStateOf { caca().pedra } }
    val surge by animateFloatAsState(if (dura > 0) 1f else 0f, spring(dampingRatio = .4f, stiffness = 420f), label = "pedra")
    val abalo = remember { Animatable(0f) }
    LaunchedEffect(dura) {
        if (dura !in 1..<PEDRA_DURA) return@LaunchedEffect
        abalo.snapTo(1f)
        abalo.animateTo(0f, tween(300))
    }
    val pulou = remember { Animatable(0f) }
    LaunchedEffect(etapa) { if (etapa == EtapaDoTesouro.ABERTO) pulou.animateTo(1f, spring(dampingRatio = .5f, stiffness = 260f)) }
    Spacer(
        Modifier.fillMaxSize().drawBehind {
            val c = caca()
            if (c.solto) return@drawBehind
            val meio = quintal.cova(c)
            val zoom = .42f + .58f * c.perto
            val aparece = if (c.etapa == EtapaDoTesouro.LATINDO) (c.tempo / .25f).coerceAtMost(1f) else 1f
            val marca = u * .5f * zoom * aparece
            val sumiu = (fundo.value / .5f).coerceIn(0f, 1f)
            if (sumiu < 1f) {
                sombra(meio + Offset(0f, marca * .08f), marca * .8f, .6f * (1 - sumiu))
                desenharFigura(xis, meio, marca, alfa = 1 - sumiu)
                if (c.etapa == EtapaDoTesouro.LATINDO) faiscas(estrela, meio, u * .16f, relogio(), aparece)
            }
            if (fundo.value > .02f) buracoComBau(c, meio, u * 1.1f * fundo.value, buraco, if (pulou.value > .02f) null else fechado, sobe.value, relogio(), u)
            if (c.pedra > 0) pedraPresa(pedra, boca(meio, u * 1.1f * fundo.value), u * .36f, surge, PEDRA_DURA - c.pedra, abalo.value)
            if (pulou.value > .02f) {
                // Fora do buraco, na frente dele. A figura aberta é mais alta, com a mesma largura de baú.
                val grande = u * (.57f + .11f * pulou.value) * 1.177f
                val pe = lerp(meio + Offset(0f, u * .02f), Offset(quintal.tela.width * .55f, quintal.tela.height * .8f), pulou.value)
                sombra(pe, grande * .84f)
                clarao(pe - Offset(0f, grande * .55f), u * .62f, relogio())
                desenharFigura(aberto, pe - Offset(0f, grande * .44f), grande)
            }
        },
    )
}

/** O focinho vai atrás do dedo. */
@Composable
private fun Farejar(quintal: Quintal, caca: () -> Caca, mudar: (Caca) -> Unit, ensinar: Boolean) {
    val parado by remember { derivedStateOf { caca().let { it.etapa == EtapaDoTesouro.FAREJANDO && it.destino == null && (it.tempo < 2f || it.paradoHa > 2.5f) } } }
    if (ensinar && parado) {
        DedoDaDica(1_800, de = { quintal.chao(caca().ele) - Offset(0f, quintal.u * .19f) }, ate = { Offset(width * .8f, height * .66f) })
    }
    val achou by remember { derivedStateOf { caca().vendo?.coisa } }
    // Quem não vê a coisa saltar ouve o que era.
    achou?.let { Spacer(Modifier.size(1.dp).semantics { contentDescription = "Achou ${it.nome}"; liveRegion = LiveRegionMode.Polite }) }
    Box(
        Modifier.fillMaxSize()
            .semantics {
                contentDescription = "Guiar o faro"
                // Quem não arrasta vai até lá em alguns toques.
                onClick("Farejar") { mudar(guiar(caca(), lerp(caca().ele, caca().alvo, .5f))); true }
            }
            .pointerInput(quintal) {
                awaitEachGesture {
                    val toque = awaitFirstDown()
                    mudar(guiar(caca(), quintal.lugar(toque.position)))
                    while (true) {
                        val agora = awaitPointerEvent().changes.firstOrNull { it.id == toque.id } ?: break
                        agora.consume()
                        if (!agora.pressed) break
                        mudar(guiar(caca(), quintal.lugar(agora.position)))
                    }
                }
            },
    )
}

/** Esfregar para qualquer lado tira terra. A pá vai junto com o [dedo], com a lâmina no chão. */
@Composable
private fun Cavar(
    quintal: Quintal, caca: () -> Caca, mudar: (Caca) -> Unit, ensinar: Boolean, aoAprender: () -> Unit, soltas: Particulas, dedo: MutableState<Offset?>,
    relogio: () -> Float,
) {
    val u = quintal.u
    val tremor = LocalHapticFeedback.current
    val aprendeu by rememberUpdatedState(aoAprender)
    val pazinha = pintura(R.drawable.obj_pazinha)
    val intacta by remember { derivedStateOf { caca().camadas == 0 } }
    if (ensinar && intacta) DedoDaDica(1_000, de = { quintal.cova - Offset(u * .24f, 0f) }, ate = { quintal.cova + Offset(u * .24f, 0f) })
    fun cavou(quanto: Float, onde: Offset) {
        val antes = caca()
        // O dedo ainda esfrega um instante depois de o baú aparecer.
        if (antes.etapa != EtapaDoTesouro.CAVANDO) return
        val novo = cavar(antes, quanto)
        mudar(novo)
        if (novo.camadas != antes.camadas) {
            tremor.performHapticFeedback(HapticFeedbackType.Confirm)
            soltas.terra(quintal.cova, 14, 1.3f)
            Sons.tocar(Som.TERRA, .8f)
            if (novo.pedra > 0) Sons.tocar(Som.TOQUE, .5f)
        } else soltas.terra(onde, 3, .8f)
        if (novo.etapa == EtapaDoTesouro.FECHADO) {
            dedo.value = null
            Sons.tocar(Som.CERTO)
            Sons.tocar(Som.AU, volume = .7f)
            aprendeu()
        }
    }
    val pedra by remember { derivedStateOf { caca().pedra } }
    val naPedra = quintal.cova - Offset(0f, u * .08f)
    fun bateu() {
        mudar(bater(caca()))
        val quebrou = caca().pedra == 0
        tremor.performHapticFeedback(if (quebrou) HapticFeedbackType.Confirm else HapticFeedbackType.ContextClick)
        soltas.cacos(naPedra, if (quebrou) 20 else 6, if (quebrou) 1.4f else .8f)
        Sons.tocar(Som.TOQUE, .5f)
        if (quebrou) {
            Sons.tocar(Som.TERRA, .7f)
            Sons.tocar(Som.AU, volume = .7f)
        }
    }
    Box(
        Modifier.fillMaxSize()
            .semantics {
                contentDescription = "Cavar"
                if (pedra > 0) stateDescription = "Tem uma pedra"
                onClick("Cavar") { if (caca().pedra > 0) repeat(PEDRA_DURA) { bateu() } else repeat(4) { cavou(.5f, quintal.cova) }; true }
            }
            .pointerInput(quintal) {
                awaitEachGesture {
                    val toque = awaitFirstDown()
                    var antes = toque.position
                    var junto = 0f
                    dedo.value = antes
                    if (caca().pedra > 0) bateu()
                    else {
                        // Só tocou: já sai um punhado.
                        cavou(.2f, antes)
                        Sons.tocar(Som.TERRA, 1.1f, .6f)
                    }
                    while (true) {
                        val agora = awaitPointerEvent().changes.firstOrNull { it.id == toque.id } ?: break
                        junto += (agora.position - antes).getDistance() / quintal.tela.width
                        antes = agora.position
                        dedo.value = antes
                        agora.consume()
                        if (!agora.pressed) break
                        if (junto > .16f && caca().pedra == 0) {
                            cavou(junto, antes)
                            junto = 0f
                            tremor.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            Sons.tocar(Som.TERRA, .9f + Random.nextFloat() * .4f, .5f)
                        }
                    }
                    dedo.value = null
                }
            },
    )
    Spacer(
        Modifier.fillMaxSize().drawBehind {
            val ponta = dedo.value ?: return@drawBehind
            val l = u * .42f
            desenharFigura(pazinha, ponta + Offset(l * .1f, -l * .42f), l, sin(ponta.x / u * 22) * 12)
        },
    )
    // Quem segue esfregando não vê a pedra ceder: a mão mostra que é tocando.
    var hesita by remember { mutableStateOf(false) }
    LaunchedEffect(pedra) {
        hesita = false
        if (pedra == 0) return@LaunchedEffect
        delay(1_100)
        hesita = true
    }
    if (hesita) MaoTocando(naPedra + Offset(u * .08f, 0f), relogio)
}

@Composable
private fun TocarNoBau(quintal: Quintal, caca: () -> Caca, abrir: () -> Unit, relogio: () -> Float) {
    val u = quintal.u
    val densidade = LocalDensity.current
    val tremor = LocalHapticFeedback.current
    Box(
        Modifier.wrapContentSize(Alignment.TopStart, unbounded = true)
            .offset { IntOffset((quintal.cova.x - u * .32f).toInt(), (quintal.cova.y - u * .45f).toInt()) }
            .size(with(densidade) { (u * .64f).toDp() }, with(densidade) { (u * .56f).toDp() })
            .semantics { contentDescription = "Baú" }
            .clickable(null, null, onClickLabel = "Abrir") {
                tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
                Sons.tocar(Som.QUIQUE)
                abrir()
            },
    )
    // Quem hesita ganha a mão, sabendo ou não.
    val hesita by remember { derivedStateOf { caca().tempo > 1.6f } }
    if (hesita) MaoTocando(quintal.cova + Offset(u * .1f, -u * .12f), relogio)
}

@Composable
private fun MaoTocando(onde: Offset, relogio: () -> Float) = Spacer(
    Modifier.fillMaxSize().drawBehind {
        val batida = abs(sin(relogio() * 3.4f))
        luva(onde + Offset(0f, 16.dp.toPx() * batida), apertando = batida < .3f)
    },
)

/** O que saiu, sobre raios, subindo do baú, e a saída. */
@Composable
private fun PremioDoBau(bau: BauAberto, item: Item?, roupa: Item?, quintal: Quintal, vestir: (Item) -> Unit, voltar: () -> Unit) = Box(Modifier.fillMaxSize()) {
    val sobe = remember { Animatable(0f) }
    val chegou by remember { derivedStateOf { sobe.value > .9f } }
    LaunchedEffect(Unit) { sobe.animateTo(1f, spring(dampingRatio = .55f, stiffness = 170f)) }
    val densidade = LocalDensity.current
    val lado = with(densidade) { (quintal.u * .34f).toDp() }
    Column(
        Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = with(densidade) { (quintal.tela.height * .15f).toDp() }).graphicsLayer {
            translationY = (1 - sobe.value) * quintal.tela.height * .28f
            alpha = (sobe.value * 3).coerceIn(0f, 1f)
            scaleX = .5f + .5f * sobe.value
            scaleY = scaleX
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Image(pintura(if (item != null) figura(item.figura) else R.drawable.obj_ossinho), null, Modifier.size(lado))
        Text(
            item?.nome ?: "+${bau.premio.ossinhos} ossinhos",
            Modifier.clip(CircleShape).background(Color.White).padding(horizontal = 22.dp, vertical = 8.dp),
            style = MaterialTheme.typography.headlineSmall, color = paleta.tinta, maxLines = 1,
        )
    }
    AnimatedVisibility(
        chegou, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp),
        enter = fadeIn() + scaleIn(spring(dampingRatio = .4f, stiffness = 400f), .97f),
    ) {
        if (roupa == null) BotaoGordo("Oba!", voltar, Modifier.widthIn(min = 220.dp), Mel)
        else Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            BotaoGordo("Depois", voltar, tom = Papel)
            BotaoGordo("Vestir", { vestir(roupa) }, Modifier.widthIn(min = 170.dp), Mel, figura(roupa.figura))
        }
    }
}

/** Quem chega depois vê o que era e quando tem outro. */
@Composable
private fun JaAchou(
    s: Sessao.Juntos,
    tesouro: Tesouro?,
    contrato: Contrato,
    vestindo: Map<Lugar, String>,
    quintal: Quintal,
    faltam: String,
    brincar: () -> Unit,
) = Box(Modifier.fillMaxSize()) {
    val densidade = LocalDensity.current
    val u = quintal.u
    val tela = quintal.tela
    val buraco = pintura(R.drawable.obj_buraco)
    val aberto = pintura(R.drawable.obj_bau_aberto)
    Spacer(
        Modifier.fillMaxSize().drawBehind {
            desenharFigura(buraco, Offset(tela.width * .72f, tela.height * .66f), u * .62f)
            val lado = u * .62f
            val pe = Offset(tela.width * .68f, tela.height * .8f)
            sombra(pe, lado * .84f)
            desenharFigura(aberto, pe - Offset(0f, lado * .44f), lado)
        },
    )
    val lado = u * .58f
    FilhoteAnimado(
        Animacao.FELIZ,
        Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(Dp(lado / densidade.density)).graphicsLayer {
            translationX = tela.width * .28f - size.width / 2
            translationY = tela.height * .82f - size.height * CHAO
        },
        vestindo,
        chao = NO_CHAO,
    )
    val cor = tesouro?.let { s.corDe(it.quem) } ?: paleta
    val baixa = tela.height / densidade.density < 720
    Cartao(
        Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = if (baixa) 72.dp else 92.dp, start = 18.dp, end = 18.dp).fillMaxWidth(),
        cor = Creme, quina = cor.macio, recuo = if (baixa) 12.dp else 18.dp,
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(if (baixa) 6.dp else 10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (tesouro != null) Rosto(s.nomeDe(tesouro.quem), cor, lado = 40.dp)
                val quem = when (tesouro?.quem) { null -> "Já acharam"; s.uid -> "Você já achou"; else -> "${s.nomeDe(tesouro.quem)} já achou" }
                Text("$quem o de hoje", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            }
            if (tesouro != null) {
                val item = tesouro.item?.let(contrato::item)
                Row(
                    Modifier.clip(CircleShape).background(Color.White).padding(start = 12.dp, end = 20.dp, top = 6.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(pintura(if (item != null) figura(item.figura) else R.drawable.obj_ossinho), null, Modifier.size(if (baixa) 44.dp else 56.dp))
                    Text(item?.nome ?: "${tesouro.ossinhos} ossinhos", style = MaterialTheme.typography.titleMedium, maxLines = 1)
                }
            }
            Etiqueta("Outro em $faltam", icone = R.drawable.obj_lua)
        }
    }
    BotaoGordo(
        "Esconde-esconde", brincar,
        Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp).widthIn(min = 220.dp),
        icone = R.drawable.obj_esconde,
    )
}

private val FRIO = Color(0xFF58B8FF)

private fun corDoCalor(calor: Float) =
    if (calor < .55f) misturar(FRIO, Mel.face, calor / .55f)
    else misturar(Mel.face, Coral.face, (calor - .55f) / .45f)

@Composable
private fun Termometro(t: Temperatura, modifier: Modifier) {
    val cor by animateColorAsState(
        when (t) { Temperatura.FRIO -> FRIO; Temperatura.MORNO -> Mel.face; Temperatura.QUENTE -> Coral.face }, tween(220), label = "calor",
    )
    val nome = when (t) { Temperatura.FRIO -> "Frio"; Temperatura.MORNO -> "Morno"; Temperatura.QUENTE -> "Quente!" }
    // Quem não vê a cor ouve cada mudança sem ter de voltar até aqui.
    Pilula(modifier.clearAndSetSemantics { contentDescription = "Faro"; stateDescription = nome; liveRegion = LiveRegionMode.Polite }) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(3) { i -> Box(Modifier.size(12.dp).clip(CircleShape).background(if (i <= t.ordinal) cor else paleta.macio)) }
        }
        Text(nome, style = MaterialTheme.typography.labelLarge, color = paleta.tinta, maxLines = 1)
    }
}

/** A boca de um buraco de [lado], com o meio em [meio]. */
private fun boca(meio: Offset, lado: Float) = Rect(meio + (BOCA_DO_BURACO.topLeft - Offset(.5f, .5f)) * lado, BOCA_DO_BURACO.size * lado)

/** O que sai de dentro: abaixo do meio do buraco, só se vê o que cabe na [boca] dele. */
private inline fun DrawScope.saindo(boca: Rect, desenho: DrawScope.() -> Unit) {
    val visivel = Path().apply {
        addRect(Rect(boca.left - boca.width, 0f, boca.right + boca.width, boca.center.y))
        addOval(boca)
    }
    clipPath(visivel) { desenho() }
}

private fun DrawScope.buracoComBau(c: Caca, meio: Offset, lado: Float, buraco: Painter, bau: Painter?, sobe: Float, relogio: Float, u: Float) {
    desenharFigura(buraco, meio, lado)
    if (bau == null || c.cavado < .7f) return
    val boca = boca(meio, lado)
    val l = u * .57f
    val treme = if (c.etapa == EtapaDoTesouro.ABRINDO) sin(relogio * 46) * 4 else sin(relogio * 2.6f) * 1.4f * sobe
    val espia = ((c.cavado - .7f) / .3f).coerceIn(0f, 1f) * .12f
    val centro = Offset(meio.x, boca.bottom + l * (.34f - espia - .5f * sobe))
    if (sobe > .3f) clarao(centro, u * .5f * sobe, relogio)
    saindo(boca) { desenharFigura(bau, centro, l, treme) }
}

/** Os riscos de cada batida, em frações da figura da pedra. */
private val RACHAS = listOf(
    listOf(Offset(.36f, .2f), Offset(.43f, .33f), Offset(.35f, .45f), Offset(.45f, .58f), Offset(.41f, .72f)),
    listOf(Offset(.43f, .33f), Offset(.57f, .36f), Offset(.63f, .5f), Offset(.77f, .55f)),
)

/** Presa na boca do buraco. Treme e racha a cada batida. */
private fun DrawScope.pedraPresa(pedra: Painter, boca: Rect, lado: Float, surge: Float, batidas: Int, abalo: Float) = saindo(boca) {
    val centro = Offset(boca.center.x, boca.bottom + lado * (.3f - .52f * surge + .05f * abalo))
    rotate(sin(abalo * 26) * 7 * abalo, centro) {
        desenharFigura(pedra, centro, lado)
        val canto = centro - Offset(lado / 2, lado / 2)
        val traco = Stroke(lado * .035f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        for (racha in RACHAS.take(batidas)) {
            val risco = Path()
            racha.forEachIndexed { i, ponto ->
                val p = canto + ponto * lado
                if (i == 0) risco.moveTo(p.x, p.y) else risco.lineTo(p.x, p.y)
            }
            // A luz na quina de baixo é o que faz o risco parecer fundo.
            translate(lado * .012f, lado * .012f) { drawPath(risco, Color.White.copy(alpha = .45f), style = traco) }
            drawPath(risco, Color(0xFF3E4156), style = traco)
        }
    }
}

/** Os montinhos e o que já saiu deles. O que está mais perto de quem olha passa na frente dele. */
private fun DrawScope.montinhos(
    c: Caca, quintal: Quintal, montinho: Painter, buraco: Painter, coisas: Map<Enterrado, Painter>, relogio: Float, naFrente: Boolean,
) {
    // Chegando perto para cavar, o resto do jardim sai de cena.
    val alfa = 1 - c.perto
    if (alfa <= 0f) return
    val u = quintal.u
    val vendo = c.vendo
    c.montinhos.forEachIndexed { i, p ->
        val tempo = if (p == vendo) c.tempo else MONTINHO_S
        val pe = quintal.chao(p.onde)
        if ((p.onde.y > c.ele.y) == naFrente) {
            val e = u * encolhe(p.onde.y)
            val aberto = if (p.achada) (tempo / SALTA_S).coerceAtMost(1f) else 0f
            if (aberto > 0f) desenharFigura(buraco, pe, e * .25f * aberto, alfa = alfa)
            if (aberto < 1f) {
                // De tempos em tempos a terra mexe: ali tem coisa.
                val mexe = (1 - abs((relogio + i * 1.3f) % 2.6f - .25f) / .25f).coerceAtLeast(0f)
                sombra(pe, e * .2f, .5f * alfa * (1 - aberto))
                desenharFigura(montinho, pe - Offset(0f, e * (.035f + .02f * mexe)), e * .22f * (1 - aberto), sin(relogio * 40) * 5 * mexe, alfa)
            }
        }
        if (!p.achada || tempo < SALTA_S) return@forEachIndexed
        val voo = ((tempo - SALTA_S) / (CAI_S - SALTA_S)).coerceAtMost(1f)
        if ((voo < 1 || p.caiu.y > c.ele.y) != naFrente) return@forEachIndexed
        val quica = ((tempo - CAI_S) / .24f).coerceIn(0f, 1f)
        val lado = u * .21f * encolhe(p.caiu.y) * (.3f + 4 * voo).coerceAtMost(1f)
        val alto = u * (1.7f * voo * (1 - voo) + .2f * quica * (1 - quica))
        val onde = lerp(pe, quintal.chao(p.caiu), voo)
        sombra(onde, lado * .8f, alfa * (1 - alto / (u * .6f)))
        desenharFigura(coisas.getValue(p.coisa), onde - Offset(0f, lado * p.coisa.pe + alto), lado, (voo - 1) * 300, alfa)
    }
}

/** Três fitas de cheiro bom, subindo de [pe]. */
private fun DrawScope.cheiro(pe: Offset, u: Float, relogio: Float, forca: Float) = (-1..1).forEach { i ->
    val alto = u * if (i == 0) .34f else .24f
    val fita = Path()
    for (k in 0..24) {
        val sobe = k / 24f
        val x = pe.x + u * (i * .085f + .02f * sin(sobe * 8 - relogio * 5 + i))
        if (k == 0) fita.moveTo(x, pe.y) else fita.lineTo(x, pe.y - alto * sobe)
    }
    fun some(cor: Color) = Brush.verticalGradient(
        0f to cor.copy(alpha = 0f), .35f to cor.copy(alpha = forca), .75f to cor.copy(alpha = forca), 1f to cor.copy(alpha = 0f),
        startY = pe.y - alto, endY = pe.y,
    )
    drawPath(fita, some(Color.White), style = Stroke(u * .05f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(fita, some(Mel.face), style = Stroke(u * .028f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Raios de luz girando devagar atrás do que é precioso. */
private fun DrawScope.clarao(onde: Offset, raio: Float, relogio: Float) = rotate(relogio * 14, onde) {
    val luz = Brush.radialGradient(0f to Color(0xFFFFF1B8).copy(alpha = .6f), 1f to Color(0x00FFF1B8), center = onde, radius = raio)
    drawPath(raios(onde, raio), luz)
    drawCircle(luz, raio, onde)
}

private fun DrawScope.faiscas(estrela: Painter, onde: Offset, raio: Float, relogio: Float, forca: Float) = repeat(4) { i ->
    val a = relogio * 1.3f + i * PI.toFloat() / 2
    val brilha = .5f + .5f * sin(relogio * 5 + i * 1.7f)
    desenharFigura(estrela, onde + Offset(cos(a) * raio, sin(a) * raio * .5f - raio * .3f), raio * (.24f + .2f * brilha), a * 40, forca * (.35f + .65f * brilha))
}

private fun DrawScope.pegada(onde: Offset, rumo: Float, esquerda: Boolean, tamanho: Float, forca: Float) = scale(1f, .55f, onde) {
    rotate(Math.toDegrees(rumo.toDouble()).toFloat() + 90, onde) {
        val cor = Color(0xFF1C6B38).copy(alpha = forca)
        val p = onde + Offset(if (esquerda) -tamanho * .7f else tamanho * .7f, 0f)
        drawOval(cor, p - Offset(tamanho * .42f, tamanho * .3f), Size(tamanho * .84f, tamanho * .72f))
        for (x in listOf(-.42f, 0f, .42f)) drawCircle(cor, tamanho * .19f, p + Offset(x * tamanho, -tamanho * (.62f - abs(x) * .4f)))
    }
}

private val TERRAS = listOf(Color(0xFF9A5630), Color(0xFFB46B3E), Color(0xFF7A4122))
private val PEDRAS = listOf(Color(0xFF8D90A8), Color(0xFFA9ACC2), Color(0xFF6C6F88))

private fun Particulas.terra(onde: Offset, quanta: Int, forca: Float) = jorrar(onde, quanta, forca) { i, p, raio, _, some ->
    drawCircle(TERRAS[i % TERRAS.size], raio, p, alpha = some)
    drawCircle(Color.White, raio * .3f, p - Offset(raio, raio) * .35f, alpha = .25f * some)
}

/** De quina: redondos, os cacos pareceriam bolhas. */
private fun Particulas.cacos(onde: Offset, quantos: Int, forca: Float) = jorrar(onde, quantos, forca) { i, p, raio, t, some ->
    val caco = Path().apply {
        moveTo(p.x - raio, p.y + raio * .8f)
        lineTo(p.x - raio * .3f, p.y - raio * (.9f + i % 3 * .3f))
        lineTo(p.x + raio * (.9f + i % 2 * .5f), p.y + raio * .4f)
        close()
    }
    rotate((if (i % 2 == 0) 420 else -420) * t + i * 50, p) { drawPath(caco, PEDRAS[i % PEDRAS.size], some) }
}

/** O que salta do chão em [onde] e cai para os lados. */
private fun Particulas.jorrar(onde: Offset, quanto: Int, forca: Float, desenho: DrawScope.(i: Int, p: Offset, raio: Float, t: Float, some: Float) -> Unit) =
    repeat(quanto) { i ->
        val rumo = Random.nextFloat() * 2 - 1
        val alto = (90 + Random.nextInt(90)) * forca
        val raio = 4 + Random.nextInt(7)
        soltar(620) { t ->
            val p = onde + Offset((rumo * 120 * forca * t).dp.toPx(), (-alto * 4 * t * (1 - t) * .7f + 60 * t * t).dp.toPx())
            desenho(i, p, raio.dp.toPx(), t, ((1 - t) * 4).coerceAtMost(1f))
        }
    }
