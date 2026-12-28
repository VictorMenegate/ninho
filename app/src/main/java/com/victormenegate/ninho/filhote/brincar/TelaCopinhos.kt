package com.victormenegate.ninho.filhote.brincar

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.arte.ALTO_DELE
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.CABECA_DELE
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.arte.PontoDaBoca
import com.victormenegate.ninho.filhote.casa.AlvoDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.alvoDaFesta
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.filhote.casa.luva
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.sombra
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun TelaCopinhos(s: Sessao.Juntos, nav: Navegador) =
    TelaDeBrincar(s, "copinhos", Acao.COPINHOS) { filhote, contrato, agora, cuidar, ensinar, aoAprender ->
        CopinhosConteudo(s, filhote, contrato, agora, nav::voltar, cuidar, ensinar = ensinar, aoAprender = aoAprender)
    }

private const val PE_DELE = .665f
private const val PE_DOS_COPOS = .815f
private const val ENTRE_COPOS = .29f

/** O petisco acertado sai do chão, voa até a boca e some nela. */
private const val PETISCO_SAI_S = .35f
private const val PETISCO_CHEGA_S = .85f

private val NOMES = listOf("Copo da esquerda", "Copo do meio", "Copo da direita")

@Composable
fun CopinhosConteudo(
    s: Sessao.Juntos,
    filhote: Filhote,
    contrato: Contrato,
    agora: Long,
    voltar: () -> Unit,
    cuidar: suspend () -> Premio,
    modifier: Modifier = Modifier,
    semente: Int = remember { Random.nextInt(100_000) },
    ensinar: Boolean = false,
    aoAprender: () -> Unit = {},
) {
    var jogo by remember { mutableStateOf(Copinhos(semente)) }

    Patio(
        s, filhote, contrato, agora, Acao.COPINHOS, voltar, cuidar, modifier, R.drawable.cenario_jardim,
        placar = { patio ->
            // A estrela acende quando ele come, e não antes de o copo subir.
            val acertos by remember { derivedStateOf { jogo.acertos - if (jogo.vez == VezDosCopos.ABRINDO && jogo.acertou && jogo.tempo < PETISCO_CHEGA_S) 1 else 0 } }
            Box(Modifier.weight(1f), Alignment.Center) {
                Pilula(Modifier.alvoDaFesta(patio.festa, AlvoDaFesta.NIVEL)) { Estrelas(acertos, RODADAS_DOS_COPINHOS, 27.dp) }
            }
        },
    ) { patio ->
        val tremor = LocalHapticFeedback.current
        val densidade = LocalDensity.current
        val tela = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        // Em tela baixa ele encolhe, para a cabeça não bater no placar.
        val cao = minOf(tela.width * .84f, tela.height * .42f)
        val copo = minOf(tela.width * .29f, tela.height * .15f)
        val petisco = pintura(R.drawable.obj_biscoito)
        val coracao = pintura(R.drawable.obj_coracao)
        val estrela = pintura(R.drawable.obj_estrela)
        val boca = remember { PontoDaBoca() }
        var relogio by remember { mutableFloatStateOf(0f) }

        val vez by remember { derivedStateOf { jogo.vez } }
        val pe = tela.ponto(.5f, PE_DELE)
        fun bocaDele() = pe + Offset((boca.onde.x - .5f) * cao, (boca.onde.y - CHAO) * cao)
        fun chaoDo(lugar: Float, frente: Float = 0f) = tela.ponto(.5f + (lugar - 1) * ENTRE_COPOS, PE_DOS_COPOS + .032f * frente)

        Laco { dt ->
            relogio += dt
            val antes = jogo
            val novo = avancar(antes, dt)
            jogo = novo
            if (novo.vez == VezDosCopos.MISTURANDO && (novo.feitas != antes.feitas || antes.vez != novo.vez)) {
                Sons.tocar(Som.PULO, .8f + .1f * (novo.feitas % 3), .45f)
                tremor.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            if (novo.vez == VezDosCopos.ABRINDO) {
                fun passou(em: Float) = antes.tempo < em && novo.tempo >= em
                if (novo.acertou && passou(PETISCO_CHEGA_S)) {
                    Sons.tocar(Som.MORDIDA)
                    Sons.tocar(Som.CERTO, volume = .7f)
                    tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                    patio.soltas.migalhas(bocaDele())
                    patio.atras.explosao(pe - Offset(0f, cao * (CHAO - CABECA_DELE)), cao * .2f, coracao, estrela)
                }
                if (!novo.acertou && passou(REVELA_S)) Sons.tocar(Som.TOQUE)
            }
            if (novo.vez == VezDosCopos.FIM && antes.vez != VezDosCopos.FIM) {
                Sons.tocar(if (novo.acertos == RODADAS_DOS_COPINHOS) Som.NIVEL else Som.LATIDO, volume = .8f)
                patio.premiar()
            }
        }

        // ---- ele, atrás dos copos ----
        val fim = vez == VezDosCopos.FIM
        if (fim && jogo.acertos == RODADAS_DOS_COPINHOS) ConfeteNoFundo()
        Spacer(Modifier.fillMaxSize().drawBehind { sombra(pe - Offset(0f, cao * .01f), cao * .62f) })
        CamadaDe(patio.atras, Modifier.fillMaxSize())
        val animacao by remember {
            derivedStateOf {
                when (jogo.vez) {
                    VezDosCopos.FIM -> Animacao.FELIZ
                    VezDosCopos.ABRINDO -> if (jogo.acertou) (if (jogo.tempo < PETISCO_CHEGA_S) Animacao.PARADO else Animacao.COMENDO)
                    else if (jogo.tempo < REVELA_S) Animacao.PARADO else Animacao.INCLINAR
                    else -> Animacao.PARADO
                }
            }
        }
        FilhoteAnimado(
            animacao, Modifier.pisando(with(densidade) { cao.toDp() }, { pe }), filhote.vestindo,
            // Focinho baixo, acompanhando o copo em que ele acha que está.
            olhar = { if (animacao == Animacao.PARADO) Offset((jogo.palpite - 1) * .95f, .95f) else Offset.Zero },
            boca = boca,
        )

        // ---- copos: quem passa pela frente é desenhado por cima ----
        val aprendeu by rememberUpdatedState(aoAprender)
        fun escolheu(qual: Int) {
            val novo = escolher(jogo, qual)
            if (novo == jogo) return
            jogo = novo
            aprendeu()
            Sons.tocar(if (novo.acertou) Som.PULO else Som.NAO, volume = .7f)
            tremor.performHapticFeedback(if (novo.acertou) HapticFeedbackType.ContextClick else HapticFeedbackType.Reject)
        }
        val ladoDoCopo = with(densidade) { copo.toDp() }
        // Numa caixa só deles, para a ordem dos copos não passar por cima do placar.
        Box(Modifier.fillMaxSize()) {
            for (qual in 0..<COPOS) key(qual) {
                val camada by remember { derivedStateOf { jogo.onde(qual).frente.sign } }
                Box(Modifier.zIndex(camada).fillMaxSize()) {
                    Spacer(
                        Modifier.fillMaxSize().drawBehind {
                            val onde = jogo.onde(qual)
                            val chao = chaoDo(onde.lugar, onde.frente)
                            val levantado = jogo.levantado(qual)
                            sombra(chao - Offset(0f, copo * .03f), copo * .9f, 1 - .45f * levantado)
                            if (qual == jogo.certo && levantado > 0) {
                                val voo = if (jogo.vez == VezDosCopos.ABRINDO && jogo.acertou) ((jogo.tempo - PETISCO_SAI_S) / (PETISCO_CHEGA_S - PETISCO_SAI_S)).coerceIn(0f, 1f) else 0f
                                val de = chao - Offset(0f, copo * .27f)
                                val centro = de + (bocaDele() - de) * voo - Offset(0f, copo * 1.1f * sin(voo * PI).toFloat())
                                if (voo < 1f) desenharFigura(petisco, centro, copo * .5f * (1 - .25f * voo), 200 * voo)
                            }
                        },
                    )
                    val escolhendo = vez == VezDosCopos.ESCOLHENDO
                    Image(
                        pintura(R.drawable.obj_copo), null,
                        Modifier.offset {
                            val onde = jogo.onde(qual)
                            val chao = chaoDo(onde.lugar, onde.frente)
                            IntOffset((chao.x - copo / 2).roundToInt(), (chao.y - copo * PE_DO_COPO).roundToInt())
                        }.size(ladoDoCopo).graphicsLayer {
                            val onde = jogo.onde(qual)
                            val sobe = jogo.levantado(qual)
                            transformOrigin = TransformOrigin(.5f, PE_DO_COPO)
                            scaleX = 1 + .09f * onde.frente
                            scaleY = scaleX
                            translationY = -size.height * .72f * sobe
                            rotationZ = 16 * sobe * (if (onde.lugar > 1.5f) 1 else -1)
                            // Na hora de escolher eles pulam um pouquinho, um depois do outro.
                            if (jogo.vez == VezDosCopos.ESCOLHENDO) translationY -= size.height * .07f * abs(sin((relogio * 2.2f + onde.lugar * .35f) * PI)).toFloat()
                        }.semantics { contentDescription = NOMES[jogo.ordem.indexOf(qual)] }
                            .clickable(null, null, enabled = escolhendo, onClickLabel = "Levantar") { escolheu(qual) },
                    )
                }
            }
        }
        CamadaDe(patio.soltas, Modifier.fillMaxSize())

        // ---- letreiro e dica ----
        val cabeca = pe - Offset(0f, cao * (if (Lugar.CABECA in filhote.vestindo) .98f else CHAO - ALTO_DELE) + 12 * densidade.density)
        Correndo(patio, !fim)
        if (vez == VezDosCopos.ESCOLHENDO) Box(Modifier.apontando(cabeca)) { Letreiro("Cadê?") }
        if (fim) Box(Modifier.apontando(cabeca)) {
            Letreiro(if (jogo.acertos == RODADAS_DOS_COPINHOS) "Todas!" else "${jogo.acertos} de $RODADAS_DOS_COPINHOS!")
        }
        if (ensinar && vez == VezDosCopos.ESCOLHENDO) Spacer(
            Modifier.fillMaxSize().drawBehind {
                val batida = abs(sin(relogio * 3.4f))
                val alvo = chaoDo(jogo.onde(jogo.certo).lugar) - Offset(0f, copo * .45f)
                drawCircle(Color.White.copy(alpha = .5f * (1 - batida)), (14 + 26 * (1 - batida)).dp.toPx(), alvo)
                luva(alvo + Offset(0f, 16.dp.toPx() * batida), apertando = batida < .3f)
            },
        )

        val mostra by remember { derivedStateOf { jogo.vez == VezDosCopos.FIM && jogo.tempo > .9f } }
        DeNovo(mostra, R.drawable.obj_copo) { jogo = Copinhos(Random.nextInt(100_000)) }
    }
}

/** Onde a borda do copo encosta no chão, em fração da figura. */
private const val PE_DO_COPO = .93f
