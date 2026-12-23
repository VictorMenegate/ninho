package com.victormenegate.ninho.filhote.brincar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.arte.PontoDaBoca
import com.victormenegate.ninho.filhote.casa.AlvoDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.Confete
import com.victormenegate.ninho.filhote.casa.alvoDaFesta
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Creme
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.Rosto
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sin
import kotlinx.coroutines.launch

@Composable
fun TelaCabo(s: Sessao.Juntos, nav: Navegador) =
    TelaDeBrincar(s, "cabo", Acao.CABO) { filhote, contrato, agora, cuidar, ensinar, aoAprender ->
        CaboConteudo(s, filhote, contrato, agora, nav::voltar, cuidar, ensinar = ensinar, aoAprender = aoAprender)
    }

private const val CAO = .72f
private const val PE_Y = .76f
/** Quanto a disputa arrasta os dois, em larguras de tela. */
private const val DESLIZA = .11f
private const val VOLTA_S = 2.6f
private const val CONFETE_S = 2.4f

@Composable
fun CaboConteudo(
    s: Sessao.Juntos,
    filhote: Filhote,
    contrato: Contrato,
    agora: Long,
    voltar: () -> Unit,
    cuidar: suspend () -> Premio,
    modifier: Modifier = Modifier,
    ensinar: Boolean = false,
    aoAprender: () -> Unit = {},
) {
    var cabo by remember { mutableStateOf(Cabo()) }
    var rodada by remember { mutableStateOf(0) }

    Patio(
        s, filhote, contrato, agora, Acao.CABO, voltar, cuidar, modifier,
        placar = {
            BarraDeForca(
                s, { cabo.posicao },
                Modifier.weight(1f).alvoDaFesta(it.festa, AlvoDaFesta.NIVEL).graphicsLayer {
                    // Nos últimos segundos ela pulsa: vai acabar.
                    val pulso = if (cabo.acabando) .06f * abs(sin(cabo.tempo * 9f)) else 0f
                    scaleX = 1 + pulso
                    scaleY = 1 + pulso * 2
                },
            )
        },
    ) { patio ->
        val tremor = LocalHapticFeedback.current
        val densidade = LocalDensity.current
        val escopo = rememberCoroutineScope()
        val tela = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val corda = painterResource(R.drawable.obj_corda)
        val coracao = painterResource(R.drawable.obj_coracao)
        val estrela = painterResource(R.drawable.obj_estrela)
        /** O tranco que a mão acompanha quando o dedo puxa. */
        val tranco = remember { Animatable(0f) }
        var relogio by remember { mutableStateOf(0f) }
        var vibrouEm by remember { mutableStateOf(0f) }
        val boca = remember { PontoDaBoca() }

        // A volta da vitória: sai pela direita e reaparece pela esquerda.
        fun voltaDaVitoria(): Float? {
            if (cabo.vencedor != Vencedor.ELE || cabo.desdeOFim >= VOLTA_S) return null
            val t = cabo.desdeOFim / VOLTA_S
            return if (t < .45f) .34f + t / .45f * 1.2f else -.5f + (t - .45f) / .55f * 1f
        }

        /** Onde ele pisa. */
        fun peDele(): Offset {
            val venceu = cabo.vencedor
            val volta = voltaDaVitoria()
            val x = volta ?: when (venceu) {
                null -> .34f + cabo.posicao * DESLIZA
                Vencedor.PESSOA -> .46f
                Vencedor.ELE -> .5f
            }
            val rosna = if (cabo.rosnando) sin(relogio * 90f) * .008f else 0f
            return tela.ponto(x + rosna, PE_Y)
        }

        fun bocaDele() = peDele() + Offset((boca.onde.x - .5f) * tela.width * CAO, (boca.onde.y - CHAO) * tela.width * CAO)

        Laco { dt ->
            relogio += dt
            val antes = cabo
            val novo = avancar(antes, dt)
            cabo = novo
            if (novo.rosnando && !antes.rosnando) Sons.tocar(Som.ROSNADO)
            if (novo.rosnando) {
                vibrouEm += dt
                if (!antes.rosnando || vibrouEm > .12f) {
                    vibrouEm = 0f
                    tremor.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    patio.soltas.poeira(peDele() - Offset(tela.width * .12f, 0f), .7f)
                }
            }
            if (antes.vencedor == null && novo.vencedor != null) {
                tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                patio.premiar()
                val dele = novo.vencedor == Vencedor.ELE
                Sons.tocar(if (dele) Som.LATIDO else Som.CERTO, volume = .8f)
                if (!dele) patio.soltas.poeira(tela.ponto(.46f, PE_Y), 1.6f)
                repeat(10) { i ->
                    patio.soltas.soltar(1_100, i * 110L) { t ->
                        val x = size.width * (.2f + .6f * (i * 37 % 10) / 10f)
                        desenharFigura(
                            if (dele) estrela else coracao,
                            Offset(x, size.height * (.56f - .24f * t)), 34.dp.toPx(), sin(t * 6 + i) * 20, (1 - t) * 2,
                        )
                    }
                }
            }
        }

        // ---- sombra ----
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                val pe = peDele()
                val largura = size.width * CAO * .72f
                drawOval(Color.Black.copy(alpha = .18f), pe - Offset(largura / 2, largura * .09f), Size(largura, largura * .18f))
            },
        )

        // ---- ele ----
        val animacao by remember {
            derivedStateOf {
                when (cabo.vencedor) {
                    null -> Animacao.PUXAR
                    Vencedor.PESSOA -> if (cabo.desdeOFim < 1.5f) Animacao.SENTAR else Animacao.FELIZ
                    Vencedor.ELE -> if (cabo.desdeOFim < VOLTA_S) Animacao.CORRENDO else Animacao.FELIZ
                }
            }
        }
        val lado = with(densidade) { (tela.width * CAO).toDp() }
        FilhoteAnimado(
            animacao,
            Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(lado).graphicsLayer {
                val pe = peDele()
                transformOrigin = TransformOrigin(.5f, CHAO)
                translationX = pe.x - size.width / 2
                translationY = pe.y - size.height * CHAO
                if (voltaDaVitoria() != null) translationY -= abs(sin(cabo.desdeOFim * 13f)) * size.height * .06f
                // Cai sentado: achata e volta.
                val tombo = if (cabo.vencedor == Vencedor.PESSOA) (1 - cabo.desdeOFim / .35f).coerceAtLeast(0f) else 0f
                scaleX = 1 + .16f * tombo
                scaleY = 1 - .22f * tombo
                rotationZ = if (cabo.vencedor == null && cabo.comecou) -cabo.posicao * 4f else 0f
            },
            filhote.vestindo,
            rodada,
            boca = boca,
        )

        // ---- corda e mão ----
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                val venceu = cabo.vencedor
                val focinho = bocaDele()
                val altura = tela.height * PE_Y + (boca.onde.y - CHAO) * size.width * CAO
                val recuo = (tranco.value + if (venceu == null) cabo.posicao * DESLIZA else 0f) * size.width
                val mao = Offset(size.width * .8f + recuo, altura + size.height * .025f)
                when (venceu) {
                    null -> {
                        val barriga = if (cabo.comecou) 6.dp.toPx() else 22.dp.toPx()
                        corda(focinho, mao, barriga)
                        // O nó acompanha a corda e balança a cada puxão. A figura já nasce uns 8 graus caída.
                        val rumo = mao - focinho
                        val graus = Math.toDegrees(atan2(rumo.y, rumo.x).toDouble()).toFloat()
                        desenharFigura(corda, (focinho + mao) / 2f + Offset(0f, barriga), 62.dp.toPx(), graus - 8 - tranco.value * 200)
                        mao(mao, s)
                    }
                    Vencedor.PESSOA -> {
                        val sobe = Offset(size.width * .82f, size.height * .6f)
                        corda(sobe + Offset(-size.width * .16f, size.height * .12f), sobe, 30.dp.toPx())
                        desenharFigura(corda, sobe + Offset(-size.width * .16f, size.height * .12f), 62.dp.toPx())
                        mao(sobe, s)
                    }
                    Vencedor.ELE -> {
                        // Ele leva o brinquedo com o rabo da corda arrastando.
                        corda(focinho - Offset(size.width * .2f, -40.dp.toPx()), focinho, 24.dp.toPx())
                        desenharFigura(corda, focinho, 62.dp.toPx())
                    }
                }
            },
        )
        CamadaDe(patio.soltas, Modifier.fillMaxSize())

        val rosnando by remember { derivedStateOf { cabo.rosnando } }
        val vencedor by remember { derivedStateOf { cabo.vencedor } }
        val fala = when {
            vencedor == Vencedor.PESSOA -> "Você ganhou!"
            vencedor == Vencedor.ELE -> "Ganhei!"
            rosnando -> "Grrr!"
            else -> null
        }
        if (fala != null) Box(Modifier.fillMaxWidth().offset(y = maxHeight * PE_Y - maxWidth * CAO - 20.dp), Alignment.Center) {
            Balao(fala)
        }

        val festejando by remember { derivedStateOf { cabo.vencedor == Vencedor.PESSOA && cabo.desdeOFim < CONFETE_S } }
        AnimatedVisibility(festejando, enter = fadeIn(), exit = fadeOut()) { Confete(Modifier.fillMaxSize()) }

        // ---- dica ----
        if (ensinar && vencedor == null) DedoDaDica(1_200, de = { ponto(.42f, .86f) }, ate = { ponto(.86f, .86f) })

        // ---- dedo: a tela inteira vale ----
        val aprendeu by rememberUpdatedState(aoAprender)
        fun puxar(quanto: Float) {
            cabo = cabo.puxar(quanto)
            escopo.launch {
                tranco.snapTo((tranco.value + quanto * .4f).coerceAtMost(.09f))
                tranco.animateTo(0f, spring(dampingRatio = .4f, stiffness = 300f))
            }
        }
        if (vencedor == null) Box(
            Modifier.fillMaxSize()
                .semantics {
                    contentDescription = "Puxar a corda"
                    onClick("Puxar") { puxar(.3f); aprendeu(); Sons.tocar(Som.PUXAO); true }
                }
                .pointerInput(tela) {
                    awaitEachGesture {
                        val dedo = awaitFirstDown()
                        var antes = dedo.position
                        var andou = 0f
                        var acumulado = 0f
                        while (true) {
                            val toque = awaitPointerEvent().changes.firstOrNull { it.id == dedo.id } ?: break
                            val passo = toque.position - antes
                            antes = toque.position
                            andou += passo.getDistance()
                            toque.consume()
                            // Para trás é para a direita ou para baixo; a volta do dedo não atrapalha.
                            val puxou = (passo.x.coerceAtLeast(0f) + passo.y.coerceAtLeast(0f)) / tela.width
                            if (puxou > 0) {
                                puxar(puxou)
                                aprendeu()
                                acumulado += puxou
                                if (acumulado > .2f) {
                                    acumulado = 0f
                                    tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
                                    Sons.tocar(Som.PUXAO)
                                    patio.soltas.poeira(peDele(), .6f)
                                }
                            }
                            if (!toque.pressed) break
                        }
                        // Só tocou: vale um puxãozinho.
                        if (andou < viewConfiguration.touchSlop) {
                            puxar(.1f)
                            Sons.tocar(Som.PUXAO, volume = .7f)
                        }
                    }
                },
        )

        val acabou by remember { derivedStateOf { cabo.vencedor != null && cabo.desdeOFim > 1.2f } }
        if (acabou) {
            val entra = remember { Animatable(.97f) }
            LaunchedEffect(Unit) { entra.animateTo(1f, spring(dampingRatio = .4f, stiffness = 400f)) }
            BotaoGordo(
                "De novo",
                { cabo = Cabo(); rodada++ },
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 36.dp).widthIn(min = 220.dp)
                    .graphicsLayer { scaleX = entra.value; scaleY = entra.value },
                Mel, R.drawable.obj_corda,
            )
        }
    }
}

/** Do meio para quem está ganhando: a pata dele de um lado, você do outro. */
@Composable
private fun BarraDeForca(s: Sessao.Juntos, posicao: () -> Float, modifier: Modifier) = Pilula(
    modifier.semantics { contentDescription = "Força" },
) {
    Image(painterResource(R.drawable.obj_pata), null, Modifier.size(28.dp))
    val trilho = paleta.fundo
    val minha = paleta.forte.face
    val tinta = paleta.tinta
    Spacer(
        Modifier.weight(1f).height(18.dp).drawBehind {
            val canto = CornerRadius(size.height / 2)
            drawRoundRect(trilho, cornerRadius = canto)
            val p = posicao()
            val meio = size.width / 2
            val ponta = meio + p * (meio - size.height / 2)
            drawRoundRect(
                if (p >= 0) minha else Mel.face,
                Offset(minOf(meio, ponta), 0f), Size(abs(ponta - meio), size.height),
            )
            drawLine(tinta.copy(alpha = .35f), Offset(meio, -3.dp.toPx()), Offset(meio, size.height + 3.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
            drawCircle(Color.White, size.height * .72f, Offset(ponta, size.height / 2))
            drawCircle(if (p >= 0) minha else Mel.quina, size.height * .5f, Offset(ponta, size.height / 2))
        },
    )
    Rosto(s.meuNome, s.minhaCor, lado = 30.dp)
}

/** Corda trançada de [de] até [ate], com [barriga] de folga. */
private fun DrawScope.corda(de: Offset, ate: Offset, barriga: Float) {
    val meio = (de + ate) / 2f + Offset(0f, barriga * 2)
    val caminho = Path().apply {
        moveTo(de.x, de.y)
        quadraticTo(meio.x, meio.y, ate.x, ate.y)
    }
    val traco = 8.dp.toPx()
    drawPath(caminho, Coral.quina, style = Stroke(16.dp.toPx(), cap = StrokeCap.Round))
    drawPath(caminho, Coral.face, style = Stroke(12.dp.toPx(), cap = StrokeCap.Round))
    drawPath(caminho, Creme, style = Stroke(12.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(traco, traco * 1.4f))))
}

/** A mão da pessoa, com a manga na cor dela, saindo pela direita. */
private fun DrawScope.mao(onde: Offset, s: Sessao.Juntos) {
    val u = 1.dp.toPx()
    val pele = Color(0xFFF2B98B)
    val sombra = Color(0xFFD4946A)
    rotate(12f, onde) {
        drawRoundRect(s.minhaCor.forte.quina, onde + Offset(30 * u, -28 * u), Size(size.width, 66 * u), CornerRadius(30 * u))
        drawRoundRect(s.minhaCor.forte.face, onde + Offset(30 * u, -28 * u), Size(size.width, 58 * u), CornerRadius(28 * u))
        drawRoundRect(sombra, onde + Offset(-28 * u, -30 * u), Size(70 * u, 66 * u), CornerRadius(28 * u))
        drawRoundRect(pele, onde + Offset(-28 * u, -30 * u), Size(70 * u, 60 * u), CornerRadius(26 * u))
        // Dedos fechados em volta da corda.
        repeat(3) { i ->
            drawRoundRect(sombra, onde + Offset((-26 + i * 17) * u, -4 * u), Size(17 * u, 36 * u), CornerRadius(9 * u), style = Stroke(2.5f * u))
        }
        drawRoundRect(pele, onde + Offset(-12 * u, -40 * u), Size(40 * u, 24 * u), CornerRadius(12 * u))
        drawRoundRect(sombra, onde + Offset(-12 * u, -40 * u), Size(40 * u, 24 * u), CornerRadius(12 * u), style = Stroke(2.5f * u))
    }
}
