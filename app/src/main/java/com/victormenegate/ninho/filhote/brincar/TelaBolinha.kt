package com.victormenegate.ninho.filhote.brincar

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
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
import com.victormenegate.ninho.filhote.arte.BOCA
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.casa.AlvoDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.alvoDaFesta
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.paleta
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun TelaBolinha(s: Sessao.Juntos, nav: Navegador) =
    TelaDeBrincar(s, "bolinha", Acao.BOLINHA) { filhote, contrato, agora, cuidar, ensinar, aoAprender ->
        BolinhaConteudo(s, filhote, contrato, agora, nav::voltar, cuidar, ensinar = ensinar, aoAprender = aoAprender)
    }

private const val BOLA = .17f
private const val CAO = .82f
private const val MAO_Y = .87f

/** Do chão do jogo para a tela. O ponto é onde a coisa encosta no chão, menos a altura. */
private fun Size.projetar(x: Float, z: Float, h: Float = 0f): Offset {
    val e = escalaEm(z)
    return Offset(width / 2 + x * width * e, height * (HORIZONTE_DO_JOGO + (MAO_Y - HORIZONTE_DO_JOGO) * e) - h * width * e)
}

@Composable
fun BolinhaConteudo(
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
    var jogo by remember { mutableStateOf(Busca()) }
    /** Quanto o dedo tirou a bola do lugar. */
    var arrasto by remember { mutableStateOf(Offset.Zero) }

    Patio(
        s, filhote, contrato, agora, Acao.BOLINHA, voltar, cuidar, modifier,
        placar = { patio ->
            // Na rodada recém-fechada as três ficam acesas até o próximo lançamento.
            val acesas by remember {
                derivedStateOf {
                    val resto = jogo.buscas % BUSCAS_DA_RODADA
                    if (resto == 0 && jogo.buscas > 0 && jogo.podeLancar) BUSCAS_DA_RODADA else resto
                }
            }
            val total by remember { derivedStateOf { jogo.buscas } }
            Box(Modifier.weight(1f), Alignment.Center) {
                Pilula(Modifier.alvoDaFesta(patio.festa, AlvoDaFesta.NIVEL).semantics { contentDescription = "$total buscas" }) {
                    repeat(BUSCAS_DA_RODADA) { i ->
                        Image(
                            painterResource(R.drawable.obj_estrela), null,
                            Modifier.requiredSize(30.dp).alpha(if (i < acesas) 1f else .22f),
                        )
                    }
                    if (total > 0) Text("$total", style = MaterialTheme.typography.labelLarge, color = paleta.tinta)
                }
            }
        },
    ) { patio ->
        val tremor = LocalHapticFeedback.current
        val densidade = LocalDensity.current
        val tela = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val bola = painterResource(R.drawable.obj_bolinha)
        val estrela = painterResource(R.drawable.obj_estrela)
        val coracao = painterResource(R.drawable.obj_coracao)
        var poeiraEm by remember { mutableStateOf(0f) }

        fun naMao() = tela.projetar(0f, 0f) + arrasto

        Laco { dt ->
            val (novo, lances) = avancar(jogo, dt)
            jogo = novo
            if (novo.fase == Fase.VOLTANDO || (novo.fase == Fase.BUSCANDO && novo.tempo > .2f)) {
                poeiraEm += dt
                if (poeiraEm > .14f) {
                    poeiraEm = 0f
                    patio.soltas.poeira(tela.projetar(novo.caoX, novo.caoZ), escalaEm(novo.caoZ) * .7f)
                }
            }
            for (lance in lances) when (lance) {
                Lance.QUICOU -> {
                    patio.soltas.poeira(tela.projetar(novo.bola.x, novo.bola.z), escalaEm(novo.bola.z))
                    tremor.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                Lance.PEGOU -> tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
                Lance.ENTREGOU -> {
                    tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                    val rodada = novo.buscas % BUSCAS_DA_RODADA == 0
                    val cabeca = tela.projetar(novo.caoX, novo.caoZ, CAO * .6f)
                    repeat(if (rodada) 14 else 6) { i ->
                        val rumo = (i / (if (rodada) 13f else 5f) - .5f) * 2.4f
                        patio.soltas.soltar(900, i * 25L) { t ->
                            val longe = 150.dp.toPx() * (1 - (1 - t) * (1 - t))
                            desenharFigura(
                                if (i % 2 == 0) estrela else coracao,
                                cabeca + Offset(sin(rumo) * longe, -kotlin.math.cos(rumo) * longe + 90.dp.toPx() * t * t),
                                30.dp.toPx(), rumo * 60 * t, (1 - t) * 2,
                            )
                        }
                    }
                    if (rodada) patio.premiar()
                }
            }
        }

        // ---- sombras ----
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                fun sombra(centro: Offset, largura: Float, forca: Float) =
                    drawOval(Color.Black.copy(alpha = forca), centro - Offset(largura / 2, largura * .11f), Size(largura, largura * .22f))
                sombra(size.projetar(jogo.caoX, jogo.caoZ), size.width * CAO * .62f * escalaEm(jogo.caoZ), .18f)
                if (jogo.fase != Fase.VOLTANDO) {
                    val b = jogo.bola
                    val onde = if (jogo.podeLancar) Offset(naMao().x, size.projetar(0f, 0f).y) else size.projetar(b.x, b.z)
                    sombra(onde, size.width * BOLA * escalaEm(if (jogo.podeLancar) 0f else b.z) * (1 - b.h * .5f).coerceAtLeast(.4f), .24f)
                }
            },
        )

        // ---- ele ----
        val animacao by remember {
            derivedStateOf {
                when (jogo.fase) {
                    Fase.NA_MAO -> Animacao.FELIZ
                    Fase.FESTEJANDO -> Animacao.PULO
                    Fase.BUSCANDO -> if (jogo.tempo < .2f) Animacao.PARADO else Animacao.CORRENDO
                    Fase.VOLTANDO -> Animacao.CORRENDO
                }
            }
        }
        val lado = with(densidade) { (tela.width * CAO).toDp() }
        val buscas by remember { derivedStateOf { jogo.buscas } }
        FilhoteAnimado(
            animacao,
            Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(lado).graphicsLayer {
                val pe = tela.projetar(jogo.caoX, jogo.caoZ)
                val e = escalaEm(jogo.caoZ)
                transformOrigin = TransformOrigin(.5f, CHAO)
                translationX = pe.x - size.width / 2
                translationY = pe.y - size.height * CHAO
                // Galope em quadros parados não anima: o sacolejo vem daqui.
                if (animacao == Animacao.CORRENDO) translationY -= abs(sin(jogo.tempo * 13f)) * size.height * .05f * e
                scaleX = if (animacao == Animacao.CORRENDO && !jogo.paraDireita) -e else e
                scaleY = e
            },
            filhote.vestindo,
            buscas,
        )

        // ---- bola ----
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                val b = jogo.bola
                val raio = size.width * BOLA / 2
                if (jogo.fase == Fase.VOLTANDO) {
                    val e = escalaEm(jogo.caoZ)
                    val pe = size.projetar(jogo.caoX, jogo.caoZ)
                    val quadro = size.width * CAO * e
                    val x = if (jogo.paraDireita) BOCA.x else 1 - BOCA.x
                    val pulo = abs(sin(jogo.tempo * 13f)) * quadro * .05f
                    desenharFigura(bola, pe + Offset((x - .5f) * quadro, (BOCA.y - CHAO) * quadro - pulo), raio * 1.8f * e)
                    return@drawBehind
                }
                val e = if (jogo.podeLancar) 1f else escalaEm(b.z)
                val chao = if (jogo.podeLancar) naMao() else size.projetar(b.x, b.z, b.h)
                val (sx, sy) = if (jogo.podeLancar) 1f to 1f else deformacao(b)
                val l = raio * 2 * e
                // Encosta no chão pela base, para o amasso não flutuar.
                val centro = chao - Offset(0f, l * sy / 2)
                drawContext.canvas.save()
                drawContext.transform.scale(sx, sy, centro)
                desenharFigura(bola, centro, l, if (jogo.podeLancar) 0f else (b.z + b.x) * 900)
                drawContext.canvas.restore()
            },
        )
        CamadaDe(patio.soltas, Modifier.fillMaxSize())

        // ---- dica ----
        if (ensinar) {
            val t by rememberInfiniteTransition(label = "dica").animateFloat(
                0f, 1f, infiniteRepeatable(tween(1_700, easing = LinearEasing)), label = "dedo",
            )
            Spacer(
                Modifier.fillMaxSize().drawBehind {
                    val de = size.projetar(0f, 0f) - Offset(0f, size.width * BOLA / 2)
                    dedoDaDica(de, de - Offset(-size.width * .08f, size.height * .24f), t)
                },
            )
        }

        // ---- dedo: a tela inteira vale ----
        val aprendeu by rememberUpdatedState(aoAprender)
        fun jogar(b: Bola) {
            jogo = jogo.lancar(b)
            arrasto = Offset.Zero
            tremor.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
            aprendeu()
        }
        Box(
            Modifier.fillMaxSize()
                .semantics {
                    contentDescription = "Lançar a bolinha"
                    onClick("Lançar") {
                        if (jogo.podeLancar) jogar(lancamento(0f, 0f, 0f, -tela.width * 4, tela.width))
                        true
                    }
                }
                .pointerInput(tela) {
                    awaitEachGesture {
                        val dedo = awaitFirstDown()
                        if (!jogo.podeLancar) return@awaitEachGesture
                        val rastro = VelocityTracker().apply { addPosition(dedo.uptimeMillis, dedo.position) }
                        var total = Offset.Zero
                        while (true) {
                            val toque = awaitPointerEvent().changes.firstOrNull { it.id == dedo.id } ?: break
                            rastro.addPosition(toque.uptimeMillis, toque.position)
                            total = toque.position - dedo.position
                            toque.consume()
                            if (!toque.pressed) break
                            arrasto = Offset(
                                total.x.coerceIn(-tela.width * .38f, tela.width * .38f),
                                total.y.coerceIn(-tela.height * .25f, tela.height * .08f),
                            )
                        }
                        val v = rastro.calculateVelocity()
                        jogar(lancamento(arrasto.x, arrasto.y, v.x, v.y, tela.width))
                    }
                },
        )
    }
}
