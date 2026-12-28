package com.victormenegate.ninho.filhote.brincar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.CABECA_DELE
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.arte.NO_CHAO
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.Particulas
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.filhote.casa.luva
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.sombra
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.launch

@Composable
fun TelaBolhas(s: Sessao.Juntos, nav: Navegador) {
    val recorde = lembrarRecorde("bolhas")
    TelaDeBrincar(s, "bolhas", Acao.BOLHAS) { filhote, contrato, agora, cuidar, ensinar, aoAprender ->
        BolhasConteudo(s, filhote, contrato, agora, nav::voltar, cuidar, recorde = recorde, ensinar = ensinar, aoAprender = aoAprender)
    }
}

private const val CAO = .54f
private const val PE_Y = .84f

/** Do galope, o pedaço em que ele está todo esticado: é a pose do salto. */
private val NO_SALTO = 0.18f..0.26f

@Composable
internal fun BolhasConteudo(
    s: Sessao.Juntos,
    filhote: Filhote,
    contrato: Contrato,
    agora: Long,
    voltar: () -> Unit,
    cuidar: suspend () -> Premio,
    modifier: Modifier = Modifier,
    semente: Int = remember { Random.nextInt(100_000) },
    recorde: Recorde = remember { Recorde(0) {} },
    ensinar: Boolean = false,
    aoAprender: () -> Unit = {},
    inicio: Bolhas = remember { Bolhas(semente, alto = 1.8f) },
) {
    var jogo by remember { mutableStateOf(inicio) }
    var bateu by remember { mutableStateOf(false) }

    Patio(
        s, filhote, contrato, agora, Acao.BOLHAS, voltar, cuidar, modifier, R.drawable.cenario_praia,
        placar = { patio ->
            val pontos by remember { derivedStateOf { jogo.pontos } }
            PontosNoTempo(patio, R.drawable.obj_bolha, pontos) { jogo.resta }
        },
    ) { patio ->
        val tremor = LocalHapticFeedback.current
        val densidade = LocalDensity.current
        val escopo = rememberCoroutineScope()
        val tela = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        // Em tela larga o jogo fica numa faixa no meio: ele não cresce até bater no placar.
        val campo = minOf(tela.width, tela.height * .6f)
        val margem = (tela.width - campo) / 2
        val bolha = pintura(R.drawable.obj_bolha)
        val biscoito = pintura(R.drawable.obj_biscoito)
        val passarinho = pintura(R.drawable.obj_passarinho)
        val estrela = pintura(R.drawable.obj_estrela)
        val medidor = rememberTextMeasurer()
        val letra = MaterialTheme.typography.headlineSmall
        val letrona = MaterialTheme.typography.displaySmall
        val tinta = paleta.tinta
        val mira = paleta.forte.face
        val anuncios = remember { Anuncios() }
        /** A cambalhota de quem quica na gigante, em voltas. */
        val cambalhota = remember { Animatable(0f) }
        var latidos by remember { mutableIntStateOf(0) }
        var relogio by remember { mutableFloatStateOf(0f) }
        var rastroEm by remember { mutableFloatStateOf(0f) }

        val alto = tela.height * PE_Y / campo
        LaunchedEffect(alto) { jogo = jogo.copy(alto = alto) }
        fun naTela(x: Float, h: Float) = Offset(margem + campo * x, tela.height * PE_Y - campo * h)

        fun estourou(e: Estouro, latindo: Boolean) {
            val b = e.bolha
            val onde = naTela(b.ondeX, b.h)
            val raio = campo * b.raio
            patio.soltas.numero(onde - Offset(0f, raio), medidor.measure("+${e.pontos}", if (e.pontos > MAIOR_SALTO) letrona else letra), tinta)
            tremor.performHapticFeedback(if (b.tipo == Recheio.COMUM) HapticFeedbackType.ContextClick else HapticFeedbackType.Confirm)
            // Sobe um tom a cada bolha sem pousar.
            Sons.tocar(Som.BOLHA, (if (b.tipo == Recheio.GIGANTE) .6f else .85f) + .1f * e.noAr.coerceAtMost(10), espera = 0)
            if (e.inteira) {
                Sons.tocar(Som.QUIQUE, .7f + .15f * (3 - b.vidas))
                patio.soltas.gotas(onde, raio, 6)
                return
            }
            patio.soltas.gotas(onde, raio, if (b.tipo == Recheio.GIGANTE) 22 else 10)
            if (e.noAr == MAIOR_SALTO && !latindo) Sons.tocar(Som.ESTRELA, volume = .7f)
            when (b.tipo) {
                Recheio.PETISCO -> {
                    patio.soltas.migalhas(onde)
                    Sons.tocar(Som.MORDIDA)
                }
                Recheio.PASSARINHO -> {
                    patio.soltas.voarEmbora(onde, passarinho, raio * 1.5f)
                    patio.soltas.explosao(onde, raio * .6f, estrela)
                    Sons.tocar(Som.PREMIO, volume = .8f)
                }
                Recheio.ARCO_IRIS -> {
                    patio.soltas.ondaColorida(onde, raio, campo * .75f)
                    anuncios.dizer("Arco-íris!")
                    Sons.tocar(Som.ESTRELA)
                }
                Recheio.GIGANTE -> Sons.tocar(Som.AGUA, 1.3f, .6f)
                Recheio.COMUM -> {}
            }
        }

        Laco { dt ->
            relogio += dt
            val antes = jogo
            val passo = avancar(antes, dt)
            jogo = passo.jogo
            passo.estouros.forEach { estourou(it, antes.latindo) }
            if (passo.estouros.any { it.bolha.tipo == Recheio.GIGANTE }) escopo.launch {
                cambalhota.snapTo(0f)
                cambalhota.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
                cambalhota.snapTo(0f)
            }
            if (passo.pousou) {
                patio.soltas.poeira(naTela(jogo.x, 0f))
                Sons.tocar(Som.QUIQUE, .7f, .4f)
            }
            if (jogo.noAr >= MAIOR_SALTO && jogo.voando) {
                rastroEm += dt
                if (rastroEm > .035f) {
                    rastroEm = 0f
                    patio.atras.rastro(naTela(jogo.x, jogo.h + .22f), campo)
                }
            }
            if (vento(jogo.tempo) != 0f && vento(antes.tempo) == 0f) {
                anuncios.dizer("Vento!")
                Sons.tocar(Som.MERGULHO, .6f, .5f)
                patio.atras.rajada(if (vento(jogo.tempo) > 0) 1 else -1)
            }
            if (jogo.noFinal && !antes.noFinal) {
                anuncios.dizer("Estoure tudo!")
                Sons.tocar(Som.AU)
            }
            if (recorde.valor in 1..<jogo.pontos && antes.pontos <= recorde.valor) {
                anuncios.dizer("Recorde!")
                Sons.tocar(Som.CERTO)
            }
            tiqueDoFim(antes.resta * BOLHAS_S, jogo.resta * BOLHAS_S)
            if (jogo.latindo && !antes.latindo) {
                latidos++
                Sons.tocar(Som.LATIDO, volume = .8f)
            }
            if (jogo.acabou && !antes.acabou) {
                bateu = recorde.bater(jogo.pontos)
                anuncios.calar()
                Sons.tocar(if (bateu) Som.NIVEL else Som.CERTO)
                tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                patio.premiar()
            }
        }

        val fim by remember { derivedStateOf { jogo.pontos.takeIf { jogo.acabou } } }
        val acabou = fim != null
        if (acabou && bateu) ConfeteNoFundo()

        // ---- ele: por trás das bolhas, que são o que o dedo procura ----
        CamadaDe(patio.atras, Modifier.fillMaxSize())
        val voando by remember { derivedStateOf { jogo.voando } }
        // No ar ele gira, e a sombra fica no chão.
        if (voando) Spacer(
            Modifier.fillMaxSize().drawBehind {
                val perto = (1 - jogo.h * .55f).coerceIn(.35f, 1f)
                sombra(naTela(jogo.x, .022f * CAO), campo * CAO * .62f * perto, perto)
            },
        )
        val latindo by remember { derivedStateOf { jogo.latindo } }
        val noFim = comemorando("bolhas", fim, bateu)
        FilhoteAnimado(
            if (acabou) noFim else if (voando) Animacao.CORRENDO else if (latindo) Animacao.LATIR else Animacao.PARADO,
            Modifier.pisando(with(densidade) { (campo * CAO).toDp() }, { naTela(jogo.x, jogo.h) }) {
                if (!voando) return@pisando
                val lado = if (jogo.paraDireita) 1 else -1
                transformOrigin = TransformOrigin(.5f, .6f)
                scaleX = lado.toFloat()
                // Focinho para onde ele vai: para cima na subida, para baixo na queda.
                rotationZ = -lado * ((jogo.vh * 13).coerceIn(-26f, 40f) + 360 * cambalhota.value)
            },
            filhote.vestindo,
            latidos,
            olhar = {
                val b = jogo.maisPerto
                if (b == null || voando) Offset.Zero
                else (naTela(b.ondeX, b.h) - naTela(jogo.x, (CHAO - CABECA_DELE) * CAO)).let { it / it.getDistance().coerceAtLeast(campo * .3f) }
            },
            trecho = if (voando && !acabou) NO_SALTO else null,
            chao = NO_CHAO.takeIf { !voando },
            aoAcabar = { if (jogo.latindo) latidos++ },
        )

        Spacer(
            Modifier.fillMaxSize().drawBehind {
                for (b in jogo.bolhas) {
                    // Respira como sabão: ora mais larga, ora mais alta. Quem levou uma batida treme mais.
                    val r = .035f * sin(b.idade * 4 + b.fase) + .17f * sin(b.desdeABatida * 27) * exp(-4.5f * b.desdeABatida)
                    val centro = naTela(b.ondeX, b.h)
                    val raio = campo * b.raio
                    when (b.tipo) {
                        Recheio.PETISCO -> desenharFigura(biscoito, centro, raio * 1.15f, 14 * sin(b.idade * 1.3f + b.fase))
                        Recheio.PASSARINHO -> desenharFigura(passarinho, centro + Offset(0f, raio * .08f * sin(b.idade * 9)), raio * 1.35f, 7 * sin(b.idade * 5))
                        Recheio.GIGANTE -> for (i in 0..<DENTRO_DA_GIGANTE) {
                            val a = i * 2 * PI.toFloat() / DENTRO_DA_GIGANTE + b.idade * .8f
                            desenharFigura(bolha, centro + Offset(cos(a), sin(a)) * (raio * (.46f + .06f * sin(b.idade * 3 + i))), raio * (.5f + .08f * (i % 3)))
                        }
                        else -> {}
                    }
                    withTransform({ scale(1 + r, 1 - r, centro) }) {
                        desenharFigura(bolha, centro, raio * 2.3f)
                        if (b.tipo == Recheio.ARCO_IRIS) arcoIris(centro, raio, relogio)
                        if (b.tipo == Recheio.GIGANTE) for (i in 0..<b.vidas) {
                            drawArc(Color.White, -90f + 120 * i + 14, 92f, false, centro - Offset(raio, raio) * 1.02f, Size(raio, raio) * 2.04f, .9f, Stroke(raio * .075f, cap = StrokeCap.Round))
                        }
                    }
                    // As que o dedo já escolheu.
                    if (b.numero == jogo.alvo || b.numero in jogo.fila) drawCircle(mira, raio * 1.14f, centro, .85f, Stroke(3.5.dp.toPx()))
                }
            },
        )
        CamadaDe(patio.soltas, Modifier.fillMaxSize())

        // ---- letreiro e dica ----
        val comecou by remember { derivedStateOf { jogo.comecou } }
        val noAr by remember { derivedStateOf { if (jogo.noAr < MAIOR_SALTO || jogo.resta == 0f) 0 else jogo.noAr } }
        Correndo(patio, comecou && !acabou)
        if (!comecou) Box(Modifier.apontando(tela.ponto(.5f, .3f))) { Letreiro("Estoure!") }
        if (ensinar && !comecou) Spacer(
            Modifier.fillMaxSize().drawBehind {
                val b = jogo.maisPerto ?: return@drawBehind
                val batida = abs(sin(relogio * 3.4f))
                val alvo = naTela(b.ondeX, b.h)
                drawCircle(Color.White.copy(alpha = .5f * (1 - batida)), (14 + 26 * (1 - batida)).dp.toPx(), alvo)
                luva(alvo + Offset(0f, 16.dp.toPx() * batida), apertando = batida < .3f)
            },
        )
        Anunciando(anuncios, tela.ponto(.5f, .27f)) { if (noAr > 0) Seguidos("$noAr sem pousar") }
        fim?.let { Resultado("bolhas", it, bateu, recorde.valor, Modifier.apontando(naTela(jogo.x, CAO))) }

        // ---- dedo ----
        val aprendeu by rememberUpdatedState(aoAprender)
        fun mirar(b: Voadora) {
            if (jogo.resta == 0f) return
            if (jogo.h == 0f && jogo.alvo == null) {
                Sons.tocar(Som.PULO, volume = .6f)
                patio.soltas.poeira(naTela(jogo.x, 0f), .8f)
            }
            jogo = pular(jogo, b)
            aprendeu()
        }
        if (!acabou) Box(
            Modifier.fillMaxSize()
                .semantics {
                    contentDescription = "Estourar bolhas"
                    onClick("Pular na mais perto") { jogo.maisPerto?.let(::mirar); true }
                }
                .pointerInput(tela) {
                    // Cada dedo que desce vale, ainda que outro esteja na tela.
                    awaitPointerEventScope {
                        while (true) for (dedo in awaitPointerEvent().changes) {
                            if (!dedo.changedToDown()) continue
                            dedo.consume()
                            val b = bolhaEm(jogo, (dedo.position.x - margem) / campo, (tela.height * PE_Y - dedo.position.y) / campo)
                            if (b != null) mirar(b) else patio.soltas.toqueNoVazio(dedo.position)
                        }
                    }
                },
        )

        val mostra by remember { derivedStateOf { jogo.acabou && jogo.desdeOFim > .9f } }
        DeNovo(mostra, R.drawable.obj_bolha) {
            jogo = Bolhas(Random.nextInt(100_000), alto)
            bateu = false
        }
    }
}

/** O sabão se rasga num anel e em gotas. */
private fun Particulas.gotas(onde: Offset, raio: Float, quantas: Int) = soltar(if (quantas > 10) 560 else 380) { t ->
    val saiu = 1 - (1 - t) * (1 - t)
    val alfa = 1 - t
    if (quantas >= 10) drawCircle(Color.White.copy(alpha = .8f * alfa), raio * (1 + .35f * saiu), onde, style = Stroke(5.dp.toPx() * alfa))
    for (i in 0..<quantas) {
        val rumo = (i / quantas.toFloat() * 2 * PI).toFloat()
        val p = onde + Offset(cos(rumo), sin(rumo)) * (raio * (1 + (.8f + .3f * (i % 3)) * saiu)) + Offset(0f, 26.dp.toPx() * t * t)
        drawCircle(if (i % 2 == 0) Color.White else GOTA, (if (i % 2 == 0) 5 else 4).dp.toPx() * alfa, p, alfa)
    }
}

private val GOTA = Color(0xFFBDEBFF)
private val ARCO = listOf(Color(0xFFFF5A5A), Color(0xFFFFB03A), Color(0xFFFFF05A), Color(0xFF5BE07A), Color(0xFF4AB4FF), Color(0xFFB06BFF), Color(0xFFFF5A5A))

/** A película colorida que gira por cima da bolha. */
private fun DrawScope.arcoIris(centro: Offset, raio: Float, relogio: Float) = rotate(relogio * 80, centro) {
    val cores = Brush.sweepGradient(ARCO, centro)
    drawCircle(cores, raio * .96f, centro, .28f)
    drawCircle(cores, raio * .9f, centro, .95f, Stroke(raio * .2f))
}

/** A onda que leva as vizinhas junto. */
private fun Particulas.ondaColorida(onde: Offset, raio: Float, ate: Float) = soltar(700) { t ->
    val saiu = 1 - (1 - t) * (1 - t)
    val r = raio + (ate - raio) * saiu
    drawCircle(Brush.sweepGradient(ARCO, onde), r, onde, .9f * (1 - t), Stroke(26.dp.toPx() * (1 - t) + 2))
}

/** Solto, ele sobe batendo as asas e sai por cima. */
private fun Particulas.voarEmbora(onde: Offset, passarinho: Painter, lado: Float) = soltar(1_700) { t ->
    val p = onde + Offset(size.width * .22f * sin(t * 5), -(onde.y + lado) * t * t - 30.dp.toPx() * sin(t * PI.toFloat()))
    withTransform({ scale(1f, 1 - .3f * abs(sin(t * 38)), p) }) { desenharFigura(passarinho, p, lado, 12 * sin(t * 5)) }
}

/** Bolhinhas que ele deixa para trás quando está há muito tempo no ar. */
private fun Particulas.rastro(onde: Offset, campo: Float) {
    val desvio = Offset(Random.nextFloat() - .5f, Random.nextFloat() - .5f) * (campo * .16f)
    val raio = campo * (.012f + .016f * Random.nextFloat())
    soltar(520) { t ->
        drawCircle(Color.White, raio * (1 + t), onde + desvio, .75f * (1 - t))
        drawCircle(GOTA, raio * (1 + t), onde + desvio, 1 - t, Stroke(2.dp.toPx()))
    }
}

/** Riscos de vento que cruzam a tela, para a direita (1) ou a esquerda (-1), e terminam num caracol. */
private fun Particulas.rajada(lado: Int) = repeat(11) { i ->
    val y = .1f + .62f * ((i * 5) % 11) / 11 + .04f * Random.nextFloat()
    soltar(1_000, i * 170L) { t ->
        val largo = size.width * .3f
        val frente = size.width * (if (lado > 0) -.1f + 1.5f * t else 1.1f - 1.5f * t)
        val alto = size.height * y
        val volta = 13.dp.toPx()
        val risco = Path().apply {
            moveTo(frente - lado * largo, alto)
            quadraticTo(frente - lado * largo * .5f, alto - 8.dp.toPx(), frente, alto)
            cubicTo(frente + lado * volta * 1.6f, alto + 2, frente + lado * volta * 1.4f, alto - volta * 1.8f, frente, alto - volta * 1.3f)
        }
        drawPath(risco, Color.White, .75f * sin(t * PI.toFloat()), Stroke(4.dp.toPx(), cap = StrokeCap.Round))
    }
}

/** Aqui não tinha bolha: só uma ondinha, para o dedo saber que foi visto. */
private fun Particulas.toqueNoVazio(onde: Offset) = soltar(300) { t ->
    drawCircle(Color.White, (10 + 18 * t).dp.toPx(), onde, .7f * (1 - t), Stroke(3.dp.toPx()))
}
