package com.victormenegate.ninho.filhote.brincar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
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
import com.victormenegate.ninho.filhote.arte.PontoDaBoca
import com.victormenegate.ninho.filhote.casa.AlvoDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.alvoDaFesta
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Creme
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.Rosto
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.pintura
import kotlin.math.abs
import kotlin.math.roundToInt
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
        val coracao = pintura(R.drawable.obj_coracao)
        val estrela = pintura(R.drawable.obj_estrela)
        /** O tranco que a mão acompanha quando o dedo puxa. */
        val tranco = remember { Animatable(0f) }
        var relogio by remember { mutableStateOf(0f) }
        var vibrouEm by remember { mutableStateOf(0f) }
        val boca = remember { PontoDaBoca() }
        val vencedor by remember { derivedStateOf { cabo.vencedor } }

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
                patio.atras.explosao(peDele() - Offset(0f, tela.width * CAO * (CHAO - CABECA_DELE)), tela.width * CAO * .2f, if (dele) estrela else coracao)
            }
        }

        // ---- sombra ----
        if (vencedor == Vencedor.PESSOA) ConfeteNoFundo()
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                val pe = peDele()
                val largura = size.width * CAO * .72f
                drawOval(Color.Black.copy(alpha = .18f), pe - Offset(largura / 2, largura * .09f), Size(largura, largura * .18f))
            },
        )

        // ---- ele ----
        CamadaDe(patio.atras, Modifier.fillMaxSize())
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
                        // Mordida: a corda some dentro da boca, com nó e tudo.
                        drawCircle(DENTRO_DA_BOCA, 13.dp.toPx(), focinho)
                        corda(focinho, mao, if (cabo.comecou) 6.dp.toPx() else 22.dp.toPx())
                        mao(mao, s)
                    }
                    // Sobrou na mão, balançando.
                    Vencedor.PESSOA -> {
                        val sobe = Offset(size.width * .82f, size.height * .6f)
                        val balanca = sin(cabo.desdeOFim * 5f) / (1 + cabo.desdeOFim) * 40.dp.toPx()
                        corda(sobe + Offset(-size.width * .1f + balanca, size.width * .3f), sobe, 12.dp.toPx(), noDe = true)
                        mao(sobe, s)
                    }
                    // Ele leva o brinquedo atravessado na boca.
                    Vencedor.ELE -> {
                        val cai = Offset(0f, size.width * .05f)
                        corda(focinho + cai - Offset(size.width * .17f, 0f), focinho + cai + Offset(size.width * .17f, 0f), -cai.y, noDe = true, noAte = true)
                    }
                }
            },
        )
        CamadaDe(patio.soltas, Modifier.fillMaxSize())

        val rosnando by remember { derivedStateOf { cabo.rosnando } }
        val fala = when {
            vencedor == Vencedor.PESSOA -> "Você ganhou!"
            vencedor == Vencedor.ELE -> "Ganhei!"
            rosnando -> "Grrr!"
            else -> null
        }
        if (fala != null) Box(Modifier.fillMaxWidth().offset(y = maxHeight * PE_Y - maxWidth * CAO - 20.dp), Alignment.Center) {
            Balao(fala)
        }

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
private fun BarraDeForca(s: Sessao.Juntos, posicao: () -> Float, modifier: Modifier) {
    val quem by remember { derivedStateOf { naFrente(posicao()) } }
    Pilula(modifier.semantics { contentDescription = "Força"; stateDescription = quem; liveRegion = LiveRegionMode.Polite }) { Forca(s, posicao) }
}

/** Quem está ganhando, para o leitor de tela. No meio é empate: senão ele falaria a cada tranco. */
internal fun naFrente(posicao: Float) = if (posicao > .15f) "Você na frente" else if (posicao < -.15f) "Ele na frente" else "Empatados"

@Composable
private fun RowScope.Forca(s: Sessao.Juntos, posicao: () -> Float) {
    Image(pintura(R.drawable.obj_pata), null, Modifier.size(28.dp))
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

private val AZUL_DA_CORDA = Tom(Color(0xFF6CC3F5), Color(0xFF3D93CB))
private val DENTRO_DA_BOCA = Color(0xFF4A1A1C)
private val FIOS = listOf(Coral.face, Creme, AZUL_DA_CORDA.face, Creme)

/** O brinquedo: fios trançados de [de] até [ate], com [barriga] de folga e um nó nas pontas soltas. */
private fun DrawScope.corda(de: Offset, ate: Offset, barriga: Float, noDe: Boolean = false, noAte: Boolean = false) {
    val puxa = (de + ate) / 2f + Offset(0f, barriga * 2)
    val passo = 8.dp.toPx()
    val voltas = ((ate - de).getDistance() * 1.08f / passo).roundToInt().coerceAtLeast(2)
    fun onde(t: Float) = de * ((1 - t) * (1 - t)) + puxa * (2 * t * (1 - t)) + ate * (t * t)
    fun rumo(t: Float) = ((puxa - de) * (1 - t) + (ate - puxa) * t).let { it / it.getDistance().coerceAtLeast(1f) }
    val caminho = Path().apply {
        moveTo(de.x, de.y)
        quadraticTo(puxa.x, puxa.y, ate.x, ate.y)
    }
    drawPath(caminho, Coral.quina, style = Stroke(20.dp.toPx(), cap = StrokeCap.Round))
    for (i in 0..voltas) {
        val t = i / voltas.toFloat()
        val r = rumo(t)
        // Cada fio cruza a corda inclinado: é o que faz a trança.
        val cruza = (Offset(-r.y, r.x) - r) * 4.5.dp.toPx()
        drawLine(FIOS[i % FIOS.size], onde(t) - cruza, onde(t) + cruza, passo * 1.05f, StrokeCap.Round)
    }
    translate(0f, 5.dp.toPx()) { drawPath(caminho, Color.Black, alpha = .12f, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round)) }
    translate(0f, -4.dp.toPx()) { drawPath(caminho, Color.White, alpha = .3f, style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round)) }
    if (noDe) no(de, -rumo(0f))
    if (noAte) no(ate, rumo(1f))
}

/** O nó da ponta, com os fios desfiados saindo para [fora]. */
private fun DrawScope.no(onde: Offset, fora: Offset) {
    val u = 1.dp.toPx()
    val lado = Offset(-fora.y, fora.x)
    for (i in -1..1) drawLine(if (i == 0) Creme else Coral.face, onde + lado * (i * 4 * u), onde + fora * (20 * u) + lado * (i * 9 * u), 7 * u, StrokeCap.Round)
    for (volta in 0..1) {
        val meio = onde + fora * ((volta * 9 - 4) * u)
        drawLine(AZUL_DA_CORDA.quina, meio - lado * (8 * u), meio + lado * (8 * u), 12 * u, StrokeCap.Round)
        drawLine(AZUL_DA_CORDA.face, meio - lado * (8 * u), meio + lado * (6.5f * u), 9.5f * u, StrokeCap.Round)
        drawLine(Color.White, meio - lado * (7 * u), meio - lado * (3 * u), 3 * u, StrokeCap.Round, alpha = .55f)
    }
}

private val LUVA = Tom(Color.White, Color(0xFFB9C7E4))

/** A mão da pessoa fechada na corda: a luva branca que ensina os gestos, com a manga na cor dela. */
private fun DrawScope.mao(onde: Offset, s: Sessao.Juntos) {
    val u = 1.dp.toPx()
    fun bloco(x: Float, y: Float, w: Float, h: Float, raio: Float, claro: Color, escuro: Color) = drawRoundRect(
        Brush.verticalGradient(0f to claro, .45f to claro, 1f to escuro, startY = onde.y + y * u, endY = onde.y + (y + h) * u),
        onde + Offset(x, y) * u, Size(w, h) * u, CornerRadius(raio * u),
    )
    rotate(10f, onde) {
        bloco(44f, -30f, 400f, 62f, 24f, s.minhaCor.forte.face, s.minhaCor.forte.quina)
        bloco(52f, -23f, 400f, 9f, 4.5f, Color.White.copy(alpha = .28f), Color.White.copy(alpha = .28f))
        bloco(-24f, -33f, 72f, 66f, 28f, LUVA.face, LUVA.quina)
        bloco(33f, -37f, 22f, 74f, 11f, LUVA.face, LUVA.quina)
        // Quatro dedos por cima da corda, cada um com a sombra que faz no vizinho.
        for (i in 3 downTo 0) {
            val x = -33f + i * 15f
            val desce = if (i == 0 || i == 3) 0f else 3f
            bloco(x + 2.5f, -17f, 18f, 48f + desce, 9f, LUVA.quina, LUVA.quina)
            bloco(x, -18f, 17f, 46f + desce, 8.5f, LUVA.face, Color(0xFFDCE4F4))
        }
        // O polegar fecha por cima.
        bloco(-22f, -34f, 50f, 24f, 12f, LUVA.quina, LUVA.quina)
        bloco(-23f, -37f, 50f, 24f, 12f, LUVA.face, Color(0xFFDCE4F4))
    }
}
