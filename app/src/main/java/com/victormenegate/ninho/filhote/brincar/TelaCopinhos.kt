package com.victormenegate.ninho.filhote.brincar

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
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
import com.victormenegate.ninho.tela.Creme
import com.victormenegate.ninho.tela.paleta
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
fun TelaCopinhos(s: Sessao.Juntos, nav: Navegador) {
    val recorde = lembrarRecorde("copinhos")
    TelaDeBrincar(s, "copinhos", Acao.COPINHOS) { filhote, contrato, agora, cuidar, ensinar, aoAprender ->
        CopinhosConteudo(s, filhote, contrato, agora, nav::voltar, cuidar, recorde = recorde, ensinar = ensinar, aoAprender = aoAprender)
    }
}

private const val PE_DELE = .655f
/** No fim os copos saem, e ele vem para a frente. */
private const val PE_NO_FIM = .77f
private const val PE_DOS_COPOS = .815f

/** Com três e com quatro copos na mesa. */
private const val ENTRE_TRES = .29f
private const val ENTRE_QUATRO = .235f

/** O petisco acertado sai do chão, voa até a boca e some nela. */
private const val PETISCO_SAI_S = .35f
private const val PETISCO_CHEGA_S = .85f

/** A surpresa espera o copo sair de cima dela. */
private const val SURPRESA_S = .2f
/** Quando o espirro sai, e leva a flor. */
private const val ESPIRRO_S = 1.2f

private val NOMES = mapOf(
    3 to listOf("Copo da esquerda", "Copo do meio", "Copo da direita"),
    4 to listOf("Copo da esquerda", "Segundo copo", "Terceiro copo", "Copo da direita"),
)

@Composable
internal fun CopinhosConteudo(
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
    inicio: Copinhos = remember { Copinhos(semente) },
) {
    var jogo by remember { mutableStateOf(inicio) }
    var bateu by remember { mutableStateOf(false) }

    Patio(
        s, filhote, contrato, agora, Acao.COPINHOS, voltar, cuidar, modifier, R.drawable.cenario_sala,
        placar = { patio ->
            // O biscoito acende quando ele come, e não antes de o copo subir.
            val visto by remember {
                derivedStateOf {
                    val cedo = jogo.vez == VezDosCopos.ABRINDO && jogo.tempo < PETISCO_CHEGA_S
                    if (cedo) jogo.placar.dropLast(1) to jogo.pontos - jogo.ganhou else jogo.placar to jogo.pontos
                }
            }
            Comidos(patio, visto.first, visto.second)
        },
    ) { patio ->
        val tremor = LocalHapticFeedback.current
        val densidade = LocalDensity.current
        val tela = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        // Em tela baixa ele encolhe, para a cabeça não bater no placar; em tela larga os copos não se espalham.
        val cao = minOf(tela.width * .84f, tela.height * .42f)
        val mesa = minOf(tela.width, tela.height * .56f)
        val copo = minOf(mesa * .29f, tela.height * .15f)
        val petisco = pintura(R.drawable.obj_biscoito)
        val osso = pintura(R.drawable.obj_osso)
        val coracao = pintura(R.drawable.obj_coracao)
        val estrela = pintura(R.drawable.obj_estrela)
        val surpresas = mapOf(
            Surpresa.LIMAO to pintura(R.drawable.obj_limao), Surpresa.FLOR to pintura(R.drawable.obj_flor), Surpresa.BORBOLETA to pintura(R.drawable.obj_borboleta),
            Surpresa.BOLINHA to pintura(R.drawable.obj_bolinha), Surpresa.PASSARINHO to pintura(R.drawable.obj_passarinho),
        )
        val medidor = rememberTextMeasurer()
        val letrona = MaterialTheme.typography.displaySmall
        val tinta = paleta.tinta
        val boca = remember { PontoDaBoca() }
        val anuncios = remember { Anuncios() }
        var relogio by remember { mutableFloatStateOf(0f) }

        val vez by remember { derivedStateOf { jogo.vez } }
        val copos by remember { derivedStateOf { jogo.copos } }
        val deOuro by remember { derivedStateOf { jogo.deOuro } }
        // O quarto copo entra deslizando pela direita enquanto os outros se apertam.
        val quarto by animateFloatAsState(if (copos == 4) 1f else 0f, tween(450), label = "quarto copo")
        fun entre() = ENTRE_TRES + (ENTRE_QUATRO - ENTRE_TRES) * quarto
        fun lado() = copo * entre() / ENTRE_TRES
        val fim by remember { derivedStateOf { jogo.pontos.takeIf { jogo.vez == VezDosCopos.FIM } } }
        val saem by animateFloatAsState(if (fim != null) 1f else 0f, spring(dampingRatio = .75f, stiffness = 160f), label = "fim")
        /** Em tela baixa ele ainda encolhe um pouco no fim, para as estrelas caberem em cima. */
        val menor = (tela.height * .36f / cao).coerceAtMost(1f)
        fun pe() = tela.ponto(.5f, PE_DELE + (PE_NO_FIM - PE_DELE) * saem)
        val cabeca = tela.ponto(.5f, PE_DELE) - Offset(0f, cao * (CHAO - CABECA_DELE))
        fun bocaDele() = pe() + Offset((boca.onde.x - .5f) * cao, (boca.onde.y - CHAO) * cao)
        fun chaoDo(lugar: Float, frente: Float = 0f) = Offset(tela.width / 2 + mesa * (lugar - (2 + quarto) / 2) * entre(), tela.height * (PE_DOS_COPOS + .032f * frente))

        Laco { dt ->
            relogio += dt
            val antes = jogo
            val novo = avancar(antes, dt)
            jogo = novo
            if (novo.vez == VezDosCopos.MISTURANDO && (novo.feitas != antes.feitas || antes.vez != novo.vez)) {
                Sons.tocar(Som.PULO, .8f + .1f * (novo.feitas % 3) + .06f * novo.rodada, .45f)
                tremor.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            if (novo.rodada != antes.rodada) {
                if (novo.deOuro) {
                    anuncios.dizer("Rodada de ouro!")
                    Sons.tocar(Som.NIVEL, volume = .7f)
                } else if (novo.copos > antes.copos) {
                    anuncios.dizer("Mais um copo!")
                    Sons.tocar(Som.QUIQUE)
                }
            }
            if (novo.ajudando && !antes.ajudando) Sons.tocar(Som.AU, volume = .6f)
            if (novo.vez == VezDosCopos.ABRINDO) {
                fun passou(em: Float) = antes.tempo < em && novo.tempo >= em
                if (novo.acertou && passou(PETISCO_CHEGA_S)) {
                    Sons.tocar(Som.MORDIDA)
                    // Cada acerto da partida soa mais alto que o de antes.
                    Sons.tocar(Som.CERTO, .9f + .07f * novo.acertos, .7f)
                    tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                    patio.soltas.migalhas(bocaDele())
                    patio.atras.explosao(cabeca, cao * .2f, coracao, estrela)
                    patio.soltas.numero(cabeca + Offset(cao * .4f, cao * .05f), medidor.measure("+${novo.ganhou}", letrona), tinta)
                    if (novo.foiRapido) anuncios.dizer("Rápido!")
                }
                if (!novo.acertou) {
                    if (passou(SURPRESA_S)) Sons.tocar(if (novo.surpresa == Surpresa.PASSARINHO || novo.surpresa == Surpresa.BORBOLETA) Som.PULO else Som.QUIQUE, 1.3f)
                    if (passou(SURPRESA_S + .1f) && novo.surpresa == Surpresa.LIMAO) Sons.tocar(Som.NAO)
                    if (passou(ESPIRRO_S) && novo.surpresa == Surpresa.FLOR) Sons.tocar(Som.ESPIRRO)
                    if (novo.surpresa == Surpresa.BOLINHA) for (i in 1..3) if (passou(SURPRESA_S + i * QUIQUE_S)) Sons.tocar(Som.QUIQUE, 1.2f, .8f - .2f * i)
                    if (passou(REVELA_S)) Sons.tocar(Som.TOQUE)
                }
            }
            if (novo.vez == VezDosCopos.FIM && antes.vez != VezDosCopos.FIM) {
                bateu = recorde.bater(novo.pontos)
                anuncios.calar()
                Sons.tocar(if (bateu) Som.NIVEL else Som.CERTO)
                patio.premiar()
            }
        }

        // ---- ele, atrás dos copos ----
        if (fim != null && bateu) ConfeteNoFundo()
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                if (deOuro) feixes(cabeca, relogio * 20, .3f, Creme)
                sombra(pe() - Offset(0f, cao * .01f), cao * .62f)
            },
        )
        CamadaDe(patio.atras, Modifier.fillMaxSize())
        val animacao by remember {
            derivedStateOf {
                when (jogo.vez) {
                    VezDosCopos.FIM -> Animacao.FELIZ
                    VezDosCopos.ABRINDO -> when {
                        jogo.acertou -> if (jogo.tempo < PETISCO_CHEGA_S) Animacao.PARADO else Animacao.COMENDO
                        jogo.tempo < SURPRESA_S -> Animacao.PARADO
                        jogo.surpresa == Surpresa.LIMAO && jogo.tempo < REVELA_S -> Animacao.CARETA
                        jogo.surpresa == Surpresa.FLOR -> Animacao.ESPIRRAR
                        jogo.tempo < REVELA_S + .5f -> Animacao.PARADO
                        else -> Animacao.INCLINAR
                    }
                    else -> Animacao.PARADO
                }
            }
        }
        /** O que ele segue com os olhos, na tela. */
        fun interesse(): Offset {
            val j = jogo
            val voando = j.vez == VezDosCopos.ABRINDO && !j.acertou && j.tempo in SURPRESA_S..REVELA_S
            if (voando) return onde(j.surpresa, j.tempo - SURPRESA_S, chaoDo(j.onde(j.escolhido ?: 0).lugar), copo, tela).first
            return chaoDo(j.palpite)
        }
        val noFim = comemorando("copinhos", fim, bateu)
        FilhoteAnimado(
            if (fim != null) noFim else animacao,
            Modifier.pisando(with(densidade) { cao.toDp() }, ::pe) {
                scaleX = 1 - (1 - menor) * saem
                scaleY = scaleX
            },
            filhote.vestindo,
            // Focinho baixo, acompanhando o copo em que ele acha que está.
            olhar = {
                if (animacao != Animacao.PARADO) Offset.Zero
                else (interesse() - cabeca).let { Offset(it.x / (mesa * .3f), it.y / (cao * .45f)) }
            },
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
        // Numa caixa só deles, para a ordem dos copos não passar por cima do placar.
        Box(Modifier.fillMaxSize().graphicsLayer { translationY = tela.height * .3f * saem; alpha = (1 - saem).coerceIn(0f, 1f) }) {
            for (qual in 0..<copos) key(qual) {
                val camada by remember { derivedStateOf { jogo.onde(qual).frente.sign } }
                Box(Modifier.zIndex(camada).fillMaxSize()) {
                    Spacer(
                        Modifier.fillMaxSize().drawBehind {
                            val j = jogo
                            if (qual !in j.ordem) return@drawBehind
                            val onde = j.onde(qual)
                            val chao = chaoDo(onde.lugar, onde.frente)
                            val levantado = j.levantado(qual)
                            sombra(chao - Offset(0f, lado() * .03f), lado() * .9f, 1 - .45f * levantado)
                            if (levantado == 0f) return@drawBehind
                            if (qual == j.certo) {
                                val voo = if (j.vez == VezDosCopos.ABRINDO && j.acertou) ((j.tempo - PETISCO_SAI_S) / (PETISCO_CHEGA_S - PETISCO_SAI_S)).coerceIn(0f, 1f) else 0f
                                val de = chao - Offset(0f, lado() * .27f)
                                val centro = de + (bocaDele() - de) * voo - Offset(0f, copo * 1.1f * sin(voo * PI).toFloat())
                                if (voo < 1f) premioDaMesa(if (j.deOuro) osso else petisco, centro, lado() * .5f * (1 - .25f * voo), 200 * voo, j.deOuro)
                            } else if (j.vez == VezDosCopos.ABRINDO) surpresa(surpresas.getValue(j.surpresa), j.surpresa, j.tempo - SURPRESA_S, chao, lado(), tela)
                        },
                    )
                    val escolhendo = vez == VezDosCopos.ESCOLHENDO
                    Image(
                        pintura(R.drawable.obj_copo), null,
                        Modifier.offset {
                            val onde = jogo.onde(qual)
                            val chao = chaoDo(onde.lugar, onde.frente)
                            IntOffset((chao.x - copo / 2).roundToInt(), (chao.y - copo * PE_DO_COPO).roundToInt())
                        }.requiredSize(with(densidade) { copo.toDp() }).graphicsLayer {
                            val onde = jogo.onde(qual)
                            val sobe = jogo.levantado(qual)
                            transformOrigin = TransformOrigin(.5f, PE_DO_COPO)
                            scaleX = lado() / copo * (1 + .09f * onde.frente)
                            scaleY = scaleX
                            translationY = -size.height * .72f * sobe
                            // Tomba para dentro: para fora, o da ponta sairia da tela.
                            rotationZ = 16 * sobe * (if (onde.lugar > (jogo.copos - 1) / 2f) -1 else 1)
                            // Na hora de escolher eles pulam um pouquinho, um depois do outro.
                            if (jogo.vez == VezDosCopos.ESCOLHENDO) translationY -= size.height * .07f * abs(sin((relogio * 2.2f + onde.lugar * .35f) * PI)).toFloat()
                        }.semantics { contentDescription = NOMES[copos]?.getOrNull(jogo.ordem.indexOf(qual)).orEmpty() }
                            .clickable(null, null, enabled = escolhendo, onClickLabel = "Levantar") { escolheu(qual) },
                        colorFilter = if (deOuro) OURO else null,
                    )
                }
            }
        }
        CamadaDe(patio.soltas, Modifier.fillMaxSize())

        // ---- letreiro e dica ----
        fun altoDele(pe: Float, lado: Float) = tela.ponto(.5f, pe) - Offset(0f, lado * (if (Lugar.CABECA in filhote.vestindo) .98f else CHAO - ALTO_DELE) + 12 * densidade.density)
        Correndo(patio, fim == null)
        Anunciando(anuncios, altoDele(PE_DELE, cao)) { if (vez == VezDosCopos.ESCOLHENDO) Letreiro("Cadê?") }
        fim?.let { Resultado("copinhos", it, bateu, recorde.valor, Modifier.apontando(altoDele(PE_NO_FIM, cao * menor))) }
        if (ensinar && vez == VezDosCopos.ESCOLHENDO) Spacer(
            Modifier.fillMaxSize().drawBehind {
                val batida = abs(sin(relogio * 3.4f))
                val alvo = chaoDo(jogo.onde(jogo.certo).lugar) - Offset(0f, copo * .45f)
                drawCircle(Color.White.copy(alpha = .5f * (1 - batida)), (14 + 26 * (1 - batida)).dp.toPx(), alvo)
                luva(alvo + Offset(0f, 16.dp.toPx() * batida), apertando = batida < .3f)
            },
        )

        val mostra by remember { derivedStateOf { jogo.vez == VezDosCopos.FIM && jogo.tempo > .9f } }
        DeNovo(mostra, R.drawable.obj_copo) {
            jogo = Copinhos(Random.nextInt(100_000))
            bateu = false
        }
    }
}

/** Onde a borda do copo encosta no chão, em fração da figura. */
private const val PE_DO_COPO = .93f

/** Um biscoito por rodada, aceso o que ele comeu, e os pontos. */
@Composable
private fun RowScope.Comidos(patio: Patio, placar: List<Boolean>, pontos: Int) = Box(Modifier.weight(1f), Alignment.Center) {
    val acertos = placar.count { it }
    Pilula(Modifier.alvoDaFesta(patio.festa, AlvoDaFesta.NIVEL).clearAndSetSemantics { contentDescription = "$acertos de $RODADAS_DOS_COPINHOS, ${pontosPor(pontos)}" }) {
        val vago = paleta.macio
        Row {
            repeat(RODADAS_DOS_COPINHOS) { i ->
                val comeu = placar.getOrNull(i) == true
                val cresce by animateFloatAsState(if (comeu) 1f else .4f, spring(dampingRatio = .4f, stiffness = 400f), label = "biscoito")
                Box(Modifier.size(22.dp).drawBehind { drawCircle(vago, size.width * .3f) }) {
                    if (comeu) Image(pintura(R.drawable.obj_biscoito), null, Modifier.fillMaxSize().graphicsLayer { scaleX = cresce; scaleY = cresce })
                }
            }
        }
        Text("$pontos", style = MaterialTheme.typography.titleMedium, color = paleta.tinta, maxLines = 1)
    }
}

private fun DrawScope.premioDaMesa(figura: Painter, centro: Offset, lado: Float, graus: Float, ouro: Boolean) = withTransform({
    translate(centro.x - lado / 2, centro.y - lado / 2)
    rotate(graus, Offset(lado / 2, lado / 2))
}) { with(figura) { draw(Size(lado, lado), 1f, if (ouro) OURO else null) } }

/** De quanto em quanto a bolinha bate no chão. */
private const val QUIQUE_S = .42f

/** Onde a surpresa está [t] segundos depois de aparecer, e quanto girou. Quem voa sobe e some; a bolinha foge quicando. */
private fun onde(qual: Surpresa, t: Float, chao: Offset, copo: Float, tela: Size): Pair<Offset, Float> {
    val base = chao - Offset(0f, copo * .27f)
    val dentro = if (chao.x < tela.width / 2) 1 else -1
    return when (qual) {
        Surpresa.LIMAO -> base + Offset(copo * .03f * sin(t * 40) * (1 - t).coerceAtLeast(0f), 0f) to 8 * sin(t * 40) * (1 - t).coerceAtLeast(0f)
        Surpresa.FLOR -> {
            // O espirro a leva embora.
            val foi = (t + SURPRESA_S - ESPIRRO_S).coerceAtLeast(0f)
            base + Offset(-dentro * tela.width * 1.3f * foi, copo * (1.2f * foi - .06f * abs(sin(t * 6)))) to 6 * sin(t * 6) + 900 * foi
        }
        Surpresa.BORBOLETA, Surpresa.PASSARINHO ->
            base + Offset(dentro * copo * (1.1f * t + .5f * sin(t * 6)), -tela.height * (.26f * t + .26f * t * t)) to 10 * sin(t * 6)
        Surpresa.BOLINHA -> {
            val pulo = (t / QUIQUE_S) % 1
            base + Offset(-dentro * tela.width * .3f * t, -copo * 1.3f / (1 + (t / QUIQUE_S).toInt()) * 4 * pulo * (1 - pulo)) to -dentro * 300 * t
        }
    }
}

private fun DrawScope.surpresa(figura: Painter, qual: Surpresa, t: Float, chao: Offset, copo: Float, tela: Size) {
    val (centro, graus) = onde(qual, t.coerceAtLeast(0f), chao, copo, tela)
    val voa = qual == Surpresa.BORBOLETA || qual == Surpresa.PASSARINHO
    val lado = copo * if (voa) .62f else .54f
    // Bater de asas: a borboleta se fecha para os lados, o passarinho para cima e para baixo.
    val bate = if (voa && t > 0) 1 - .45f * abs(sin(t * 17)) else 1f
    withTransform({ if (qual == Surpresa.BORBOLETA) scale(bate, 1f, centro) else scale(1f, bate, centro) }) { desenharFigura(figura, centro, lado, graus) }
}
