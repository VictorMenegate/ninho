package com.victormenegate.ninho.filhote.brincar

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.victormenegate.ninho.filhote.arte.CABECA_DELE
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.casa.AlvoDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.alvoDaFesta
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.sombra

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
            Box(Modifier.weight(1f), Alignment.Center) {
                Pilula(Modifier.alvoDaFesta(patio.festa, AlvoDaFesta.NIVEL)) { Estrelas(acesas, BUSCAS_DA_RODADA, 32.dp) }
            }
        },
    ) { patio ->
        val tremor = LocalHapticFeedback.current
        val densidade = LocalDensity.current
        val tela = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val bola = pintura(R.drawable.obj_bolinha)
        val estrela = pintura(R.drawable.obj_estrela)
        val coracao = pintura(R.drawable.obj_coracao)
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
                    Sons.tocar(Som.QUIQUE, volume = forcaDoQuique(novo.bola))
                }
                Lance.PEGOU -> {
                    tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
                    Sons.tocar(Som.MORDIDA, volume = .7f)
                }
                Lance.ENTREGOU -> {
                    tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                    val rodada = novo.buscas % BUSCAS_DA_RODADA == 0
                    Sons.tocar(if (rodada) Som.CERTO else Som.AU, volume = .7f)
                    val cabeca = tela.projetar(novo.caoX, novo.caoZ, CAO * (CHAO - CABECA_DELE))
                    patio.atras.explosao(cabeca, tela.width * CAO * escalaEm(novo.caoZ) * .2f, *if (rodada) arrayOf(estrela, coracao) else arrayOf(coracao))
                    if (rodada) patio.premiar()
                }
            }
        }

        // ---- sombras ----
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                sombra(size.projetar(jogo.caoX, jogo.caoZ, .006f), size.width * CAO * .56f * escalaEm(jogo.caoZ))
                if (jogo.fase != Fase.VOLTANDO) {
                    val b = jogo.bola
                    val onde = if (jogo.podeLancar) Offset(naMao().x, size.projetar(0f, 0f).y) else size.projetar(b.x, b.z)
                    sombra(onde, size.width * BOLA * .8f * escalaEm(if (jogo.podeLancar) 0f else b.z) * (1 - b.h * .5f).coerceAtLeast(.4f))
                }
            },
        )

        // ---- a bola: por trás dele quando está mais longe, e quando ele está de costas para nós ----
        fun DrawScope.desenharBola() {
            val b = jogo.bola
            val e = if (jogo.podeLancar) 1f else escalaEm(b.z)
            val chao = if (jogo.podeLancar) naMao() else size.projetar(b.x, b.z, b.h)
            val (sx, sy) = if (jogo.podeLancar) 1f to 1f else deformacao(b)
            val l = size.width * BOLA * e
            // Encosta no chão pela base, para o amasso não flutuar.
            val centro = chao - Offset(0f, l * sy / 2)
            drawContext.canvas.save()
            drawContext.transform.scale(sx, sy, centro)
            desenharFigura(bola, centro, l, if (jogo.podeLancar) 0f else (b.z + b.x) * 900)
            drawContext.canvas.restore()
        }
        fun longe() = jogo.fase == Fase.BUSCANDO && (jogo.bola.z > jogo.caoZ || jogo.vista == Vista.COSTAS)
        Spacer(Modifier.fillMaxSize().drawBehind { if (longe()) desenharBola() })

        // ---- ele ----
        CamadaDe(patio.atras, Modifier.fillMaxSize())
        val animacao by remember {
            derivedStateOf {
                when (jogo.fase) {
                    Fase.NA_MAO -> Animacao.FELIZ
                    Fase.FESTEJANDO -> Animacao.PULO
                    Fase.BUSCANDO, Fase.VOLTANDO -> when (jogo.aparencia.vista) {
                        null -> Animacao.PARADO
                        Vista.COSTAS -> Animacao.INDO
                        Vista.LADO -> Animacao.CORRENDO
                        Vista.FRENTE -> Animacao.VINDO
                    }
                }
            }
        }
        val lado = with(densidade) { (tela.width * CAO).toDp() }
        val buscas by remember { derivedStateOf { jogo.buscas } }
        val naBoca by remember { derivedStateOf { jogo.fase == Fase.VOLTANDO } }
        FilhoteAnimado(
            animacao,
            Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(lado).graphicsLayer {
                val pe = tela.projetar(jogo.caoX, jogo.caoZ)
                val e = escalaEm(jogo.caoZ)
                val (vista, largura) = jogo.aparencia
                transformOrigin = TransformOrigin(.5f, CHAO)
                translationX = pe.x - size.width / 2
                // Na meia-volta ele dá um pulinho.
                translationY = pe.y - size.height * CHAO - (1 - largura) * size.height * .16f * e
                scaleX = if (vista == Vista.LADO && !jogo.paraDireita) -e * largura else e * largura
                scaleY = e
                if (vista == Vista.COSTAS || vista == Vista.FRENTE) rotationZ = 7 * jogo.rumo
            },
            filhote.vestindo,
            buscas,
            // Correndo ele olha para onde vai, e abaixa a cabeça para morder a bola.
            olhar = { Offset(jogo.rumo * 1.4f, if (jogo.mordendo) 1f else 0f) },
            segurando = if (naBoca) "bolinha" else null,
        )

        // Na volta quem leva a bola é ele, na boca.
        Spacer(Modifier.fillMaxSize().drawBehind { if (!longe() && jogo.fase != Fase.VOLTANDO) desenharBola() })
        CamadaDe(patio.soltas, Modifier.fillMaxSize())

        val parado by remember { derivedStateOf { jogo.podeLancar } }
        Correndo(patio, !parado)

        // ---- dica ----
        if (ensinar) DedoDaDica(
            1_700,
            de = { projetar(0f, 0f) - Offset(0f, width * BOLA / 2) },
            ate = { projetar(0f, 0f) + Offset(width * .08f, -width * BOLA / 2 - height * .24f) },
        )

        // ---- dedo: a tela inteira vale ----
        val aprendeu by rememberUpdatedState(aoAprender)
        fun jogar(b: Bola) {
            jogo = jogo.lancar(b)
            arrasto = Offset.Zero
            tremor.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
            Sons.tocar(Som.PULO, volume = .5f)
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
