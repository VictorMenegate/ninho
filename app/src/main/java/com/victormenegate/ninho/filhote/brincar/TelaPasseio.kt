package com.victormenegate.ninho.filhote.brincar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.ComFilhote
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.CuidadorDaNuvem
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.casa.AlvoDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.Particulas
import com.victormenegate.ninho.filhote.casa.alvoDaFesta
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.filhote.casa.lembrarFesta
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Creme
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.Cartao
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.lembrarTarefa
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.sombra
import com.victormenegate.ninho.tela.pecas.tomSubindo
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun TelaPasseio(s: Sessao.Juntos, nav: Navegador) {
    val contexto = LocalContext.current
    var semente by remember { mutableIntStateOf(Random.nextInt()) }
    val camadas by produceState<Camadas?>(null) { value = withContext(Dispatchers.Default) { Camadas(contexto) } }
    val recorde = lembrarRecorde("passeio")
    val agora = lembrarAgora()
    ComFilhote(s) { ele, contrato ->
        val mundo = camadas ?: return@ComFilhote Spacer(Modifier.fillMaxSize().background(CEU))
        key(semente) {
            PasseioConteudo(
                ele, contrato, semente, mundo,
                cuidar = { CuidadorDaNuvem.cuidar(Acao.PASSEIO) },
                voltar = nav::voltar,
                outraVez = { semente = Random.nextInt() },
                recorde = recorde,
                rende = ele.sobram(Acao.PASSEIO, s.uid, contrato, s.diaEm(agora)) > 0,
            )
        }
    }
}

/** A cor do alto do céu, enquanto o resto não abre. */
private val CEU = Color(0xFF4FB2F7)

/** Onde a lama pega: barriga e pernas, nunca o rosto. */
private val RESPINGOS = listOf(Triple(.33f, .69f, .036f), Triple(.5f, .71f, .042f), Triple(.34f, .81f, .028f))

@Composable
internal fun PasseioConteudo(
    filhote: Filhote,
    contrato: Contrato,
    semente: Int,
    camadas: Camadas,
    cuidar: suspend () -> Premio,
    voltar: () -> Unit,
    outraVez: () -> Unit,
    recorde: Recorde = remember { Recorde(0) {} },
    /** Se este ainda dá prêmio: é um por dia. */
    rende: Boolean = true,
) = BoxWithConstraints(Modifier.fillMaxSize()) {
    // O prêmio deste mesmo passeio muda a conta antes de a resposta chegar.
    val rendia = remember(semente) { rende }
    val trilha = remember(semente) { gerarTrilha(semente) }
    var estado by remember { mutableStateOf(Caminhada()) }
    var saiu by remember { mutableStateOf(false) }
    var bateu by remember { mutableStateOf(false) }
    // Lidos pelo relógio do jogo, não pela tela.
    val dedo = remember { booleanArrayOf(false, false) }
    /** A que horas do passeio cada coisa aconteceu. */
    val quando = remember { HashMap<Int, Float>() }
    val soltas = remember { Particulas() }
    val efeito = lembrarEfeitos(soltas)
    val densidade = LocalDensity.current
    val lado = min(maxWidth * .56f, 230.dp)
    val meio = with(densidade) { (maxWidth * .27f).toPx() }
    val pe = constraints.maxHeight * PISTA

    LaunchedEffect(saiu) {
        if (!saiu) return@LaunchedEffect
        var antes = withFrameNanos { it }
        var sobra = 0f
        while (!estado.chegou) {
            val agora = withFrameNanos { it }
            // Voltando de uma ligação o jogo não dispara para recuperar o tempo.
            sobra = (sobra + (agora - antes) / 1e9f).coerceAtMost(.1f)
            antes = agora
            var c = estado
            while (sobra >= PASSO) {
                val novo = andar(c, trilha, apertou = dedo[0], segurando = dedo[1])
                dedo[0] = false
                sobra -= PASSO
                if (c.noChao && !novo.noChao) Sons.tocar(Som.PULO, volume = .6f)
                if (!c.noChao && novo.noChao) soltas.poeira(Offset(meio, pe), .7f)
                for (i in novo.feitas - c.feitas) {
                    quando[i] = novo.tempo
                    val coisa = trilha.coisas[i]
                    efeito(coisa.tipo, Offset(meio + (coisa.x - novo.x) * densidade.density, pe - coisa.h * densidade.density), Offset(meio, pe - novo.h * densidade.density), novo)
                }
                c = novo
            }
            estado = c
        }
        bateu = recorde.bater(estado.pontos(trilha))
    }
    val chegou by remember { derivedStateOf { estado.chegou } }

    Mundo(camadas, trilha, { estado }, quando, meio, lado)
    Box(
        Modifier.fillMaxSize()
            .semantics {
                contentDescription = "Pular"
                onClick { saiu = true; dedo[0] = true; true }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    dedo[0] = true
                    dedo[1] = true
                    saiu = true
                    waitForUpOrCancellation()
                    dedo[1] = false
                }
            },
    )
    val passada by remember { derivedStateOf { passada(estado.x / trilha.comprimento) } }
    if (passada == Passada.FESTA) key(chegou) { ConfeteNoFundo() }

    // ---- ele ----
    val fim by remember { derivedStateOf { if (estado.chegou) estado.pontos(trilha) else null } }
    val noFim = comemorando("passeio", fim, bateu)
    Box(
        Modifier
            .offset { IntOffset((meio - lado.toPx() / 2).toInt(), (pe - lado.toPx() * CHAO - estado.h * density).toInt()) }
            .size(lado),
    ) {
        FilhoteAnimado(
            when {
                chegou -> noFim
                saiu -> Animacao.CORRENDO
                else -> Animacao.PARADO
            },
            Modifier.fillMaxSize(), filhote.vestindo,
            chao = { estado.h.dp / lado },
        )
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                val forca = (estado.sujo / 1.5f).coerceIn(0f, 1f)
                if (forca > 0) for ((x, y, raio) in RESPINGOS) respingo(Offset(size.width * x, size.height * y), size.width * raio, forca)
            },
        )
    }
    val osso = pintura(R.drawable.obj_osso)
    Spacer(Modifier.fillMaxSize().drawBehind { ima(estado, Offset(meio, pe - estado.h * density), osso) })
    CamadaDe(soltas, Modifier.fillMaxSize())

    // ---- letreiros ----
    val aviso by remember {
        derivedStateOf {
            val p = passada(estado.x / trilha.comprimento)
            val falta = trilha.coisas.firstOrNull { it.tipo == Achado.ESTRELA && it.x > estado.x }?.let { it.x - estado.x }
            when {
                !saiu || estado.chegou -> null
                estado.ima > IMA_S - 1.3f -> "Osso mágico!"
                // Até pegar a primeira, a estrela diz como se alcança.
                falta != null && falta < 330 && estado.quantos(trilha, Achado.ESTRELA) == 0 -> "Segure o pulo!"
                p == Passada.PASSEANDO || estado.x - p.desde * trilha.comprimento > 260 -> null
                p == Passada.TROTANDO -> "Mais rápido!"
                p == Passada.CORRENDO -> "Corra!"
                else -> "Reta final!"
            }
        }
    }
    aviso?.let { key(it) { Box(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = if (maxHeight < 720.dp) 116.dp else 150.dp)) { Letreiro(it) } } }

    // ---- caminho ----
    Column(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            BotaoRedondo(R.drawable.ic_voltar, "Voltar", voltar)
            Caminho({ estado.x / trilha.comprimento }, Modifier.weight(1f))
        }
        AnimatedVisibility(saiu && !chegou, enter = fadeIn(), exit = fadeOut()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((tipo, figura) in listOf(Achado.BOLINHA to R.drawable.obj_bolinha, Achado.CORACAO to R.drawable.obj_coracao, Achado.ESTRELA to R.drawable.obj_estrela)) {
                    val quantos by remember { derivedStateOf { estado.quantos(trilha, tipo) } }
                    Contador(figura, quantos)
                }
            }
        }
    }

    AnimatedVisibility(!saiu, enter = fadeIn(), exit = fadeOut(tween(120))) { AntesDeSair(rendia) { saiu = true } }
    // Em tela baixa o cartão encolhe para não cobrir o filhote.
    Chegada(filhote, contrato, trilha, if (chegou) estado else null, bateu, recorde.valor, maxHeight < 720.dp, rendia, cuidar, voltar, outraVez)
}

/** O que cada achado faz na tela: [onde] ele está e em que ponto estão as patas do filhote. */
@Composable
private fun lembrarEfeitos(soltas: Particulas): (Achado, onde: Offset, dele: Offset, Caminhada) -> Unit {
    val estrela = pintura(R.drawable.obj_estrela)
    val medidor = rememberTextMeasurer()
    val letra = MaterialTheme.typography.headlineSmall
    val tinta = paleta.tinta
    val bolinha = pintura(R.drawable.obj_bolinha)
    val coracao = pintura(R.drawable.obj_coracao)
    val tremor = LocalHapticFeedback.current
    return { tipo, onde, dele, agora ->
        when (tipo) {
            Achado.BOLINHA, Achado.CORACAO -> {
                tremor.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                // Sem pisar em poça, cada uma soa mais alto que a de antes.
                Sons.tocar(Som.OSSINHO, tomSubindo((agora.seguidas - 1) % 10, 10), .5f)
                val figura = if (tipo == Achado.BOLINHA) bolinha else coracao
                if (agora.ima > 0) soltas.soltar(240) { t ->
                    desenharFigura(figura, onde + (dele - Offset(0f, 90.dp.toPx()) - onde) * (t * t), (38 - 12 * t).dp.toPx(), t * 200)
                } else soltas.soltar(380) { t -> desenharFigura(figura, onde - Offset(0f, t * 60.dp.toPx()), (40 + 26 * t).dp.toPx(), alfa = 1 - t) }
            }
            Achado.ESTRELA -> {
                tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                Sons.tocar(Som.ESTRELA, volume = .8f)
                soltas.explosao(onde, 8f, estrela)
                soltas.numero(onde, medidor.measure("+$ESTRELA_VALE", letra), tinta)
            }
            Achado.OSSO -> {
                tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                Sons.tocar(Som.MORDIDA)
                soltas.migalhas(onde)
            }
            Achado.POCA -> {
                tremor.performHapticFeedback(HapticFeedbackType.LongPress)
                Sons.tocar(Som.MERGULHO)
                val pingos = List(26) { Triple(Random.nextFloat() * 2 - 1, .4f + Random.nextFloat(), 4 + Random.nextInt(8)) }
                soltas.soltar(800) { t ->
                    for ((rumo, forca, raio) in pingos) drawCircle(
                        LAMA, raio.dp.toPx() * (1 - t * .4f),
                        dele + Offset(rumo * 110.dp.toPx() * t, -(forca * 190 * t - 210 * t * t).dp.toPx()),
                    )
                }
            }
            Achado.ESQUILO, Achado.FLOR -> {
                tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
                Sons.tocar(Som.AU, volume = .8f)
                soltas.soltar(1_400) { t ->
                    desenharFigura(coracao, onde - Offset(0f, (100 + 80 * t).dp.toPx()), 40.dp.toPx(), sin(t * 12) * 10, (1 - t) * 2)
                }
            }
            Achado.BORBOLETA -> {}
        }
    }
}

/** A rua rolando, com o que há no caminho e a casa no fim. */
@Composable
private fun Mundo(camadas: Camadas, trilha: Trilha, estado: () -> Caminhada, quando: Map<Int, Float>, meio: Float, lado: Dp) {
    val bolinha = pintura(R.drawable.obj_bolinha)
    val coracao = pintura(R.drawable.obj_coracao)
    val borboleta = pintura(R.drawable.obj_borboleta)
    val flor = pintura(R.drawable.obj_flor)
    val casinha = pintura(R.drawable.obj_casinha)
    val estrela = pintura(R.drawable.obj_estrela)
    val osso = pintura(R.drawable.obj_osso)
    val balao = pintura(R.drawable.obj_balao)
    Canvas(Modifier.fillMaxSize()) {
        val c = estado()
        val andou = c.x * density
        val pe = size.height * PISTA
        val sobra = 120.dp.toPx()
        fun naTela(x: Float) = meio + x * density - andou
        paisagem(camadas, andou)
        val casa = 330.dp.toPx()
        // Passa da borda da tela: é uma casa em que ele cabe, e não uma de boneca.
        val chegada = naTela(trilha.comprimento) + lado.toPx() * .36f + casa * .4f
        if (chegada < size.width + casa / 2) {
            sombra(Offset(chegada, pe - 2.dp.toPx()), casa * .8f)
            desenharFigura(casinha, Offset(chegada, pe - casa * .4f), casa)
        }
        bandeirinhas(::naTela, pe, trilha.comprimento, c.tempo, balao)
        trilha.coisas.forEachIndexed { i, coisa ->
            val x = naTela(coisa.x)
            val feita = i in c.feitas
            val desde = if (feita) c.tempo - quando.getValue(i) else 0f
            val fugindo = feita && coisa.tipo == Achado.ESQUILO && desde < FUGA_S + 1
            if (!fugindo && (x < -sobra || x > size.width + sobra)) return@forEachIndexed
            // Aparece quando o esquilo passa por ali.
            val surge = if (coisa.doEsquilo) ((c.x + ESQUILO_NA_FRENTE - coisa.x) / 36).coerceIn(0f, 1f) else 1f
            val balanca = sin(c.tempo * 4 + i)
            val alto = pe - coisa.h * density
            when (coisa.tipo) {
                Achado.BOLINHA, Achado.CORACAO -> if (!feita) desenharFigura(
                    if (coisa.tipo == Achado.BOLINHA) bolinha else coracao,
                    Offset(x, alto + balanca * 4.dp.toPx()), 38.dp.toPx() * surge, balanca * 8,
                )
                Achado.ESTRELA -> if (!feita) {
                    val onde = Offset(x, alto + balanca * 5.dp.toPx())
                    for (volta in 0..1) {
                        val abre = (c.tempo * .9f + volta * .5f) % 1f
                        drawCircle(Color.White.copy(alpha = .55f * (1 - abre)), (22 + 26 * abre).dp.toPx(), onde, style = Stroke(3.dp.toPx()))
                    }
                    desenharFigura(estrela, onde, 56.dp.toPx(), balanca * 10)
                }
                Achado.OSSO -> if (!feita) {
                    val onde = Offset(x, alto + balanca * 5.dp.toPx())
                    drawCircle(Color.White.copy(alpha = .5f), (32 + 3 * balanca).dp.toPx(), onde)
                    desenharFigura(osso, onde, 54.dp.toPx(), balanca * 12)
                }
                Achado.BORBOLETA -> desenharFigura(
                    borboleta,
                    // Espantada, ela sobe e some para a frente.
                    Offset(x + desde * 190.dp.toPx() + sin(c.tempo * 3) * 8.dp.toPx(), alto - desde * 240.dp.toPx() + balanca * 9.dp.toPx()),
                    46.dp.toPx(), sin(c.tempo * 14) * 12,
                )
                Achado.POCA -> poca(x, pe + 4.dp.toPx(), coisa.largura * density)
                Achado.ESQUILO -> if (!feita) esquilo(x + 20.dp.toPx(), pe - 26.dp.toPx(), 90.dp.toPx()) else if (fugindo) {
                    // Vira, foge aos pulos na frente dele e some para o alto, como quem sobe numa árvore.
                    val foge = (desde / .5f).coerceAtMost(1f)
                    val sobe = (desde - FUGA_S).coerceAtLeast(0f)
                    val onde = Offset(meio + (90 + (ESQUILO_NA_FRENTE - 90) * foge).dp.toPx(), pe - 14.dp.toPx() - (abs(sin(desde * 7)) * 52 + sobe * sobe * 900).dp.toPx())
                    scale(-1f, 1f, onde) { esquilo(onde.x, onde.y, 90.dp.toPx(), desde * 9) }
                }
                Achado.FLOR -> desenharFigura(flor, Offset(x + 20.dp.toPx(), pe - 58.dp.toPx()), 74.dp.toPx(), if (feita) sin(desde * 9) * 18 else balanca * 5)
            }
        }
        // Correndo de verdade, o ar passa riscando.
        val pressa = passada(c.x / trilha.comprimento)
        if (!c.chegou && pressa.velocidade > Passada.TROTANDO.velocidade) for (i in 0 until 6) {
            val onde = Offset(size.width * (1.2f - (c.tempo * (1.1f + i % 3 * .25f) + i * .37f) % 1.5f), pe - (24 + i * 37 % 170).dp.toPx())
            drawLine(Color.White.copy(alpha = .45f), onde, onde + Offset((46 + i * 9).dp.toPx(), 0f), 3.dp.toPx(), StrokeCap.Round)
        }
    }
}

/** A que distância do filhote o esquilo foge, e por quanto tempo. */
private const val ESQUILO_NA_FRENTE = 190f
private const val FUGA_S = 4.4f

private val CORES_DA_FESTA = listOf(Color(0xFFFF6B5E), Color(0xFFFFC247), Color(0xFF3B7BFF), Color(0xFF4CC38A), Color(0xFF9B5CFF))

/** Balões com bandeirinhas entre um e outro, da reta final até a casa. */
private fun DrawScope.bandeirinhas(naTela: (Float) -> Float, pe: Float, fim: Float, tempo: Float, balao: Painter) {
    val vao = 210f
    val primeiro = fim * Passada.FESTA.desde + 120
    fun no(i: Int) = Offset(naTela(primeiro + i * vao), pe - (300 + 10 * sin(tempo * 2 + i * 1.3f)).dp.toPx())
    for (i in 0..((fim - primeiro) / vao).toInt()) {
        val de = no(i)
        val ate = no(i + 1)
        if (ate.x < -60.dp.toPx() || de.x > size.width + 60.dp.toPx()) continue
        val barriga = 54.dp.toPx()
        fun em(t: Float) = de + (ate - de) * t + Offset(0f, 4 * barriga * t * (1 - t))
        val corda = Path().apply {
            moveTo(de.x, de.y)
            for (k in 1..12) em(k / 12f).let { lineTo(it.x, it.y) }
        }
        drawPath(corda, Color.White, style = Stroke(2.5.dp.toPx()))
        for (k in 0 until 7) {
            val a = em((k + .75f) / 8)
            val b = em((k + 1.35f) / 8)
            val ponta = (a + b) / 2f + Offset(0f, 24.dp.toPx())
            drawPath(Path().apply { moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(ponta.x, ponta.y); close() }, CORES_DA_FESTA[(i * 7 + k) % CORES_DA_FESTA.size])
        }
        desenharFigura(balao, de - Offset(0f, 30.dp.toPx()), 74.dp.toPx(), 6 * sin(tempo * 1.7f + i))
    }
}

/** O osso mágico em ação: anéis se fechando nele, e o tempo que resta em volta do osso. */
private fun DrawScope.ima(c: Caminhada, dele: Offset, osso: Painter) {
    if (c.ima <= 0 || c.chegou) return
    val some = (c.ima / .4f).coerceAtMost(1f)
    val meio = dele - Offset(0f, 78.dp.toPx())
    for (i in 0..2) {
        val fecha = 1 - (c.tempo * 1.3f + i / 3f) % 1f
        drawCircle(Mel.face.copy(alpha = .75f * (1 - fecha) * some), (52 + 86 * fecha).dp.toPx(), meio, style = Stroke(4.dp.toPx()))
    }
    val alto = dele - Offset(0f, 236.dp.toPx())
    val aro = 27.dp.toPx()
    drawCircle(Color.White.copy(alpha = .9f * some), aro, alto)
    drawArc(Mel.face.copy(alpha = some), -90f, 360 * c.ima / IMA_S, false, alto - Offset(aro, aro), Size(aro * 2, aro * 2), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
    desenharFigura(osso, alto, 38.dp.toPx(), 10 * sin(c.tempo * 8), some)
}

@Composable
private fun AntesDeSair(rende: Boolean, sair: () -> Unit) = Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.align(Alignment.Center).padding(bottom = 90.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            "Toque e pule",
            Modifier.clip(CircleShape).background(Color.White).padding(horizontal = 24.dp, vertical = 10.dp),
            style = MaterialTheme.typography.headlineSmall, color = paleta.tinta,
        )
        Etiqueta("Segure: mais alto", cor = Color.White, icone = R.drawable.obj_estrela)
        if (!rende) PremioAmanha()
    }
    BotaoGordo(
        "Vamos!", sair, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 14.dp).widthIn(min = 220.dp),
        icone = R.drawable.obj_pata,
    )
}

@Composable
private fun PremioAmanha() = Etiqueta("Prêmio amanhã", cor = Color.White, icone = R.drawable.obj_ossinho)

/** O que ele trouxe, o prêmio e o que fazer agora. [fim] é nulo enquanto ele anda. */
@Composable
private fun BoxScope.Chegada(
    filhote: Filhote, contrato: Contrato, trilha: Trilha, fim: Caminhada?, bateu: Boolean, recorde: Int, baixa: Boolean, rende: Boolean,
    cuidar: suspend () -> Premio, voltar: () -> Unit, outraVez: () -> Unit,
) {
    val festa = lembrarFesta()
    val tarefa = lembrarTarefa()
    var premio by remember { mutableStateOf<Premio?>(null) }
    // Só é lido na hora de comemorar.
    val saida = remember { arrayOf(Offset.Unspecified) }
    val nivel by rememberUpdatedState(filhote.nivel(contrato))
    fun receber() = tarefa.fazer {
        // O de agora, e não o da saída: o outro pode ter subido o nível no meio do passeio.
        val nivelAntes = nivel
        val p = cuidar()
        premio = p
        festa.comemorar(p, nivelAntes, saida[0])
    }
    LaunchedEffect(fim != null) {
        if (fim != null) {
            Sons.tocar(Som.CERTO)
            receber()
        }
    }

    AnimatedVisibility(
        fim != null,
        Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = if (baixa) 68.dp else 76.dp, start = 18.dp, end = 18.dp),
        enter = fadeIn(tween(200)) + scaleIn(spring(dampingRatio = .55f, stiffness = 400f), .97f),
    ) {
        if (fim != null) Cartao(
            Modifier.fillMaxWidth().onGloballyPositioned { saida[0] = it.boundsInRoot().center },
            cor = Creme, quina = paleta.macio, recuo = if (baixa) 12.dp else 18.dp,
        ) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (baixa) 6.dp else 10.dp),
            ) {
                val pontos = fim.pontos(trilha)
                val ganhas = METAS.getValue("passeio").estrelas(pontos)
                var acesas by remember { mutableIntStateOf(0) }
                LaunchedEffect(Unit) {
                    while (acesas < ganhas) {
                        delay(300)
                        Sons.tocar(Som.ESTRELA, tomSubindo(acesas, 3), .6f)
                        acesas++
                    }
                }
                val placar = @Composable {
                    Estrelas(acesas, 3, if (baixa) 30.dp else 46.dp)
                    Text(if (bateu) "Recorde! $pontos" else pontosPor(pontos), style = MaterialTheme.typography.headlineSmall, maxLines = 1)
                }
                if (baixa) Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { placar() } else placar()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val tile = Modifier.weight(1f)
                    @Composable
                    fun Trouxe(tipo: Achado, nome: String, figura: Int) =
                        Trouxe(fim.quantos(trilha, tipo), nome, tile, baixa) { Image(pintura(figura), null, Modifier.size(42.dp)) }
                    Trouxe(Achado.BOLINHA, "Bolinhas", R.drawable.obj_bolinha)
                    Trouxe(Achado.CORACAO, "Amor", R.drawable.obj_coracao)
                    Trouxe(Achado.ESTRELA, "Estrelas", R.drawable.obj_estrela)
                    if (trilha.coisas.any { it.tipo == Achado.ESQUILO }) Trouxe(1, "Esquilo", tile, baixa) {
                        Canvas(Modifier.size(42.dp)) { esquilo(size.width * .44f, size.height, size.height) }
                    } else Trouxe(Achado.FLOR, "Flor", R.drawable.obj_flor)
                }
                val p = premio
                // Com a letra do aparelho grande, o recorde desce uma linha em vez de perder o número.
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    when {
                        // Quem sabe se hoje já rendeu é o servidor. E quem já ganhou não precisa saber que faltou internet.
                        p != null && p.ossinhos == 0 || !rende -> PremioAmanha()
                        p != null -> {
                            Etiqueta("+${p.ossinhos}", Modifier.alvoDaFesta(festa, AlvoDaFesta.OSSINHOS), Color.White, icone = R.drawable.obj_ossinho)
                            Etiqueta("+${p.xp}", Modifier.alvoDaFesta(festa, AlvoDaFesta.NIVEL), Color.White, icone = R.drawable.obj_estrela)
                        }
                        tarefa.erro != null -> BotaoTexto("Pegar prêmio", ::receber)
                        else -> CircularProgressIndicator(Modifier.size(24.dp))
                    }
                    if (!bateu && recorde > 0) Etiqueta("Recorde: $recorde", cor = Color.White, icone = R.drawable.obj_estrela.takeUnless { baixa })
                }
                if (baixa) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    BotaoTexto("Outra vez", outraVez)
                    BotaoGordo("Pra casa", voltar, Modifier.weight(1f))
                } else {
                    BotaoGordo("Pra casa", voltar, Modifier.fillMaxWidth())
                    BotaoTexto("Outra vez", outraVez)
                }
            }
        }
    }
    CamadaDaFesta(festa, Modifier.fillMaxSize(), filhote.vestindo)
}

/** A barra até a casinha, com a patinha andando. */
@Composable
private fun Caminho(quanto: () -> Float, modifier: Modifier) {
    val pata = pintura(R.drawable.obj_pata)
    val casinha = pintura(R.drawable.obj_casinha)
    val trilho = paleta.macio
    val cor = paleta.forte.face
    Spacer(
        modifier.height(52.dp).clip(CircleShape).background(Color.White).drawBehind {
            val de = 24.dp.toPx()
            val ate = size.width - 54.dp.toPx()
            val grosso = 12.dp.toPx()
            val topo = size.height / 2 - grosso / 2
            val x = de + (ate - de) * quanto().coerceIn(0f, 1f)
            drawRoundRect(trilho, Offset(de, topo), Size(ate - de, grosso), CornerRadius(grosso / 2))
            drawRoundRect(cor, Offset(de, topo), Size(x - de, grosso), CornerRadius(grosso / 2))
            desenharFigura(casinha, Offset(size.width - 31.dp.toPx(), size.height / 2), 44.dp.toPx())
            desenharFigura(pata, Offset(x, size.height / 2), 34.dp.toPx())
        },
    )
}

@Composable
private fun Contador(figura: Int, quantos: Int) = Row(
    Modifier.clip(CircleShape).background(Color.White).padding(horizontal = 12.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Image(pintura(figura), null, Modifier.size(28.dp))
    Text("$quantos", style = MaterialTheme.typography.titleMedium, color = paleta.tinta)
}

@Composable
private fun Trouxe(quantos: Int, nome: String, modifier: Modifier, baixa: Boolean, figura: @Composable () -> Unit) = Column(
    modifier.clip(MaterialTheme.shapes.medium).background(Color.White).padding(vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    figura()
    Text("$quantos", style = MaterialTheme.typography.headlineSmall)
    if (!baixa) Text(nome, style = MaterialTheme.typography.labelMedium, color = paleta.tintaFraca, maxLines = 1)
}
