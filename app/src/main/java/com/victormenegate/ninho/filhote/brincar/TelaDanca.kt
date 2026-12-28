package com.victormenegate.ninho.filhote.brincar

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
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
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.Particulas
import com.victormenegate.ninho.filhote.casa.luva
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Folha
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.Faixa
import com.victormenegate.ninho.tela.pecas.Musica
import com.victormenegate.ninho.tela.pecas.MusicaDaqui
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.sombra
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay

@Composable
fun TelaDanca(s: Sessao.Juntos, nav: Navegador) {
    val recorde = lembrarRecorde("danca")
    TelaDeBrincar(s, "danca", Acao.DANCA) { filhote, contrato, agora, cuidar, ensinar, aoAprender ->
        DancaConteudo(s, filhote, contrato, agora, nav::voltar, cuidar, recorde = recorde, ensinar = ensinar, aoAprender = aoAprender)
    }
}

private const val PE_Y = .585f

/** Fora da dança não há pistas embaixo, e ele desce para o meio da tela. */
private const val PE_PARADO_Y = .77f
private const val BOTOES_Y = .845f

/** Quanto a nota leva do pé dele até o botão. */
private const val VEM_S = 1.7f
private const val TEMPO_S = COMPASSO_S / 4

private val Lado.tom: Tom
    get() = when (this) {
        Lado.ESQUERDA -> Coral
        Lado.PULO -> Mel
        Lado.DIREITA -> Folha
    }

private val Lado.passo: Animacao
    get() = when (this) {
        Lado.ESQUERDA -> Animacao.PASSO_E
        Lado.PULO -> Animacao.PASSO_ALTO
        Lado.DIREITA -> Animacao.PASSO_D
    }

/** O caminho das notas: nasce estreito aos pés dele e se abre para quem joga, como estrada. */
private class Trilho(private val tela: Size) {
    val botao = minOf(tela.width * .125f, tela.height * .06f)

    /** De 0, onde nasce, a 1, no botão. Passa de 1 quem ninguém tocou. */
    private fun fundo(p: Float) = p / (1 + 1.1f * (1 - p))
    fun onde(lado: Lado, p: Float): Offset {
        val f = fundo(p)
        return tela.ponto(.5f + (lado.ordinal - 1) * (.075f + .215f * f), PE_Y + .03f + (BOTOES_Y - PE_Y - .03f) * f)
    }
    fun raio(p: Float) = botao * (.3f + .62f * fundo(p)).coerceAtLeast(0f)
}

@Composable
internal fun DancaConteudo(
    s: Sessao.Juntos,
    filhote: Filhote,
    contrato: Contrato,
    agora: Long,
    voltar: () -> Unit,
    cuidar: suspend () -> Premio,
    modifier: Modifier = Modifier,
    recorde: Recorde = remember { Recorde(0) {} },
    /** Em que ponto a música está, em ms. */
    onde: () -> Int? = Musica::onde,
    ensinar: Boolean = false,
    aoAprender: () -> Unit = {},
) {
    /** `null` até alguém pedir a dança. */
    var danca by remember { mutableStateOf<Danca?>(null) }
    var bateu by remember { mutableStateOf(false) }
    val dancando by remember { derivedStateOf { danca?.acabou == false } }
    MusicaDaqui(if (dancando) Faixa.DANCA else null)
    // Quem sai do app no meio volta para o começo: a música também parou.
    LifecycleResumeEffect(Unit) {
        onPauseOrDispose { if (danca?.acabou == false) danca = null }
    }

    Patio(
        s, filhote, contrato, agora, Acao.DANCA, voltar, cuidar, modifier, R.drawable.cenario_estrelas, premioEm = .2f,
        placar = { patio ->
            val pontos by remember { derivedStateOf { danca?.pontos ?: 0 } }
            PontosNoTempo(patio, R.drawable.obj_nota, pontos) { 1 - (danca?.tempo ?: 0f) / DANCA_S }
        },
    ) { patio ->
        val tremor = LocalHapticFeedback.current
        val densidade = LocalDensity.current
        val tela = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val trilho = remember(constraints) { Trilho(tela) }
        val cao = minOf(tela.width * .8f, tela.height * .4f)
        val desceu by animateFloatAsState(if (dancando) PE_Y else PE_PARADO_Y, spring(dampingRatio = .7f, stiffness = 180f), label = "palco")
        fun pe() = tela.ponto(.5f, desceu)
        val estrela = pintura(R.drawable.obj_estrela)
        val nota = pintura(R.drawable.obj_nota)
        val medidor = rememberTextMeasurer()
        val letra = MaterialTheme.typography.labelLarge
        val tinta = paleta.tinta
        val relogio = remember(dancando) { RelogioDaDanca() }
        /** O último passo que pediram, e quantos já foram: é o que faz o mesmo passo tocar de novo. */
        var passo by remember { mutableStateOf<Lado?>(null) }
        var passos by remember { mutableIntStateOf(0) }

        Laco { dt ->
            val antes = danca ?: return@Laco
            if (antes.acabou) return@Laco
            val novo = antes.seguir(relogio.andar(dt, onde()))
            danca = novo
            if (novo.acabou) {
                bateu = recorde.bater(novo.pontos)
                passo = null
                Sons.tocar(Som.LATIDO, volume = .8f)
                tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                patio.atras.explosao(pe() - Offset(0f, cao * (CHAO - CABECA_DELE)), cao * .2f, estrela, nota)
                patio.premiar()
            }
        }

        // ---- luzes e sombra ----
        val tempo = { danca?.tempo ?: 0f }
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                if (dancando) luzes(tempo(), pe(), cao)
                sombra(pe() - Offset(0f, cao * .01f), cao * .62f)
            },
        )
        if (danca?.acabou == true) ConfeteNoFundo()

        // ---- ele ----
        CamadaDe(patio.atras, Modifier.fillMaxSize())
        val agoraFaz = passo
        FilhoteAnimado(
            when {
                danca == null -> Animacao.PARADO
                !dancando -> Animacao.FELIZ
                agoraFaz != null -> agoraFaz.passo
                else -> Animacao.DANCAR
            },
            Modifier.pisando(with(densidade) { cao.toDp() }, ::pe),
            filhote.vestindo,
            passos,
            tempo = if (dancando && agoraFaz == null) ({ tempo() / COMPASSO_S }) else null,
            aoAcabar = { passo = null },
        )

        // ---- as três pistas ----
        val aprendeu by rememberUpdatedState(aoAprender)
        fun tocar(lado: Lado) {
            val antes = danca?.takeIf { !it.acabou } ?: return
            val (novo, acerto) = antes.tocar(lado)
            danca = novo
            if (acerto == null) return
            passo = lado
            passos++
            aprendeu()
            tremor.performHapticFeedback(if (acerto == Acerto.PERFEITO) HapticFeedbackType.ContextClick else HapticFeedbackType.TextHandleMove)
            patio.soltas.anel(trilho.onde(lado, 1f), trilho.botao, lado.tom.face, forte = acerto == Acerto.PERFEITO)
            patio.soltas.numero(trilho.onde(lado, 1f) - Offset(0f, trilho.botao * 1.5f), medidor.measure(if (acerto == Acerto.PERFEITO) "Perfeito!" else "Boa!", letra), tinta)
        }
        if (dancando) {
            Spacer(Modifier.fillMaxSize().drawBehind { pistas(trilho) })
            Row(Modifier.fillMaxWidth().fillMaxHeight(1 - PE_Y - .04f).align(Alignment.BottomCenter)) {
                for (lado in Lado.entries) Pista(lado, Modifier.weight(1f), trilho, tela) { tocar(lado) }
            }
            Spacer(
                Modifier.fillMaxSize().drawBehind {
                    val t = tempo()
                    // As de longe primeiro: a que está chegando passa por cima.
                    for (n in NOTAS.asReversed()) {
                        val p = 1 - (n.em - t) / VEM_S
                        if (p !in 0f..1.35f || danca?.feitas?.containsKey(n.numero) == true) continue
                        val alfa = if (p < .12f) p / .12f else if (danca?.perdida(n) == true) (1.35f - p) / .3f else 1f
                        nota(trilho.onde(n.lado, p), trilho.raio(p), n.lado, alfa.coerceIn(0f, 1f))
                    }
                    if (ensinar) dedoNoTempo(t, trilho)
                },
            )
        }
        CamadaDe(patio.soltas, Modifier.fillMaxSize())

        // ---- contagem, seguidas e fim ----
        val conta by remember { derivedStateOf { danca?.takeIf { it.tempo in COMPASSO_S..<2 * COMPASSO_S }?.let { ((it.tempo - COMPASSO_S) / TEMPO_S).toInt() } } }
        fun cabeca(em: Float) = tela.ponto(.5f, em) - Offset(0f, cao * (if (Lugar.CABECA in filhote.vestindo) .98f else CHAO - ALTO_DELE) + 16 * densidade.density)
        conta?.let { n -> key(n) { Box(Modifier.apontando(cabeca(PE_Y))) { Letreiro(if (n == 3) "Já!" else "${3 - n}") } } }
        val seguidas by remember { derivedStateOf { danca?.seguidas ?: 0 } }
        if (dancando && seguidas >= 5) Box(Modifier.apontando(cabeca(PE_Y))) { Etiqueta("$seguidas seguidas", cor = Color.White, icone = R.drawable.obj_estrela) }

        val fim = danca?.takeIf { it.acabou }
        if (fim != null) Column(Modifier.apontando(cabeca(PE_PARADO_Y)), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
            Pilula { Estrelas(fim.estrelas, 3, 36.dp) }
            Resultado(fim.pontos, bateu, recorde.valor)
        }
        fun dancar() {
            danca = Danca()
            bateu = false
        }
        if (danca == null) Comecar(::dancar)
        var mostra by remember { mutableStateOf(false) }
        LaunchedEffect(fim != null) {
            if (fim != null) delay(900)
            mostra = fim != null
        }
        DeNovo(mostra, R.drawable.obj_nota, ::dancar)
    }
}

@Composable
private fun BoxScope.Comecar(aoTocar: () -> Unit) = BotaoGordo(
    "Dançar", aoTocar,
    Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 24.dp).widthIn(min = 220.dp), Mel, R.drawable.obj_nota,
)

/** O botão no fim da pista. A coluna inteira vale: na dança ninguém olha para o dedo. */
@Composable
private fun Pista(lado: Lado, modifier: Modifier, trilho: Trilho, tela: Size, aoTocar: () -> Unit) {
    val tocar by rememberUpdatedState(aoTocar)
    var apertado by remember { mutableStateOf(false) }
    val desce by animateFloatAsState(if (apertado) 1f else 0f, spring(dampingRatio = .6f, stiffness = 2_400f), label = "botão")
    Box(
        modifier.fillMaxHeight().semantics {
            contentDescription = lado.nome
            role = Role.Button
            onClick { tocar(); true }
        }.pointerInput(lado) {
            awaitEachGesture {
                awaitFirstDown().consume()
                apertado = true
                // No toque, e não ao soltar: a nota é agora.
                tocar()
                waitForUpOrCancellation()
                apertado = false
            }
        }.drawBehind {
            val fora = tela.height - size.height
            val centro = Offset(trilho.onde(lado, 1f).x - lado.ordinal * size.width, trilho.onde(lado, 1f).y - fora)
            alvo(centro, trilho.botao, lado, desce)
        },
    )
}

private fun DrawScope.pistas(trilho: Trilho) {
    for (lado in Lado.entries) {
        val de = trilho.onde(lado, 0f)
        val ate = trilho.onde(lado, 1f)
        val pista = Path().apply {
            moveTo(de.x - trilho.raio(0f), de.y)
            lineTo(de.x + trilho.raio(0f), de.y)
            lineTo(ate.x + trilho.raio(1f), ate.y)
            lineTo(ate.x - trilho.raio(1f), ate.y)
            close()
        }
        drawPath(pista, Brush.verticalGradient(listOf(lado.tom.face.copy(alpha = 0f), lado.tom.face.copy(alpha = .42f)), de.y, ate.y))
    }
}

/** Onde a nota tem de estar na hora do toque: a mesma forma, vazada, sobre um botão que afunda. */
private fun DrawScope.alvo(centro: Offset, raio: Float, lado: Lado, desce: Float) {
    val fundo = raio * .2f
    drawCircle(lado.tom.quina, raio, centro + Offset(0f, fundo))
    drawCircle(Color.White, raio, centro + Offset(0f, fundo * desce))
    drawCircle(lado.tom.face.copy(alpha = .25f + .75f * desce), raio * .84f, centro + Offset(0f, fundo * desce))
    seta(centro + Offset(0f, fundo * desce), raio * .44f, lado, if (desce > .4f) Color.White else lado.tom.quina, 1f)
}

private fun DrawScope.nota(centro: Offset, raio: Float, lado: Lado, alfa: Float) {
    drawCircle(lado.tom.quina, raio, centro + Offset(0f, raio * .18f), alfa)
    drawCircle(Color.White, raio, centro, alfa)
    drawCircle(lado.tom.face, raio * .88f, centro, alfa)
    drawArc(
        Color.White, 200f, 70f, false, centro - Offset(raio, raio) * .66f, Size(raio, raio) * 1.32f, .55f * alfa,
        Stroke(raio * .13f, cap = StrokeCap.Round),
    )
    seta(centro, raio * .44f, lado, Color.White, alfa)
}

private fun DrawScope.seta(centro: Offset, raio: Float, lado: Lado, cor: Color, alfa: Float) = rotate((lado.ordinal - 1) * 90f, centro) {
    val traco = Stroke(raio * .5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawPath(
        Path().apply {
            moveTo(centro.x, centro.y + raio)
            lineTo(centro.x, centro.y - raio)
            moveTo(centro.x - raio * .85f, centro.y - raio * .1f)
            lineTo(centro.x, centro.y - raio)
            lineTo(centro.x + raio * .85f, centro.y - raio * .1f)
        },
        cor, alfa, traco,
    )
}

/** A mão da primeira vez espera em cima do botão da próxima nota e aperta quando ela chega. */
private fun DrawScope.dedoNoTempo(t: Float, trilho: Trilho) {
    val n = NOTAS.firstOrNull { it.em > t - .15f } ?: return
    if (n.em - t > VEM_S) return
    val aperta = n.em - t < .08f
    luva(trilho.onde(n.lado, 1f) + Offset(0f, if (aperta) 0f else 18.dp.toPx()), aperta)
}

/** A onda que sai do botão quando a nota encaixa. */
private fun Particulas.anel(onde: Offset, raio: Float, cor: Color, forte: Boolean) = soltar(420) { t ->
    val saiu = 1 - (1 - t) * (1 - t)
    drawCircle(Color.White, raio * (1 + (if (forte) 1.1f else .5f) * saiu), onde, .8f * (1 - t), Stroke(9.dp.toPx() * (1 - t)))
    drawCircle(cor, raio * (1 + (if (forte) .8f else .3f) * saiu), onde, .7f * (1 - t), Stroke(12.dp.toPx() * (1 - t)))
}

/** Dois holofotes, um da cor de cada um dos dois, e a roda de luz no chão que pulsa no tempo. */
private fun DrawScope.luzes(tempo: Float, pe: Offset, cao: Float) {
    val batida = 1 - (tempo / TEMPO_S).mod(1f)
    val cores = listOf(Paleta.AZUL.forte.face, Paleta.ROXO.forte.face)
    for ((i, cor) in cores.withIndex()) {
        val lado = i * 2 - 1
        val de = Offset(size.width * (.5f + .6f * lado), -size.height * .04f)
        val ate = pe + Offset(size.width * .16f * sin(tempo * PI.toFloat() / 2 + i * 2.4f), 0f)
        val meia = cao * .42f
        val cone = Path().apply {
            moveTo(de.x, de.y)
            lineTo(ate.x - meia, ate.y)
            quadraticTo(ate.x, ate.y + cao * .12f, ate.x + meia, ate.y)
            close()
        }
        drawPath(cone, Brush.linearGradient(listOf(cor.copy(alpha = .75f), cor.copy(alpha = .16f)), de, ate), blendMode = BlendMode.Screen)
    }
    val roda = cores[(tempo / TEMPO_S).toInt().mod(2)]
    val largura = cao * (.98f + .1f * batida)
    drawOval(roda.copy(alpha = .3f + .35f * batida), pe - Offset(largura / 2, largura * .13f), Size(largura, largura * .26f), blendMode = BlendMode.Screen)
}
