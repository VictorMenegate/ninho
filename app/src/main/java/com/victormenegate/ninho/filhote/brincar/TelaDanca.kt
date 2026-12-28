package com.victormenegate.ninho.filhote.brincar

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToDown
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
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.filhote.casa.luva
import com.victormenegate.ninho.filhote.casa.raios
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Creme
import com.victormenegate.ninho.tela.Folha
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoFigura
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.Faixa
import com.victormenegate.ninho.tela.pecas.Musica
import com.victormenegate.ninho.tela.pecas.MusicaDaqui
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.sombra
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

@Composable
fun TelaDanca(s: Sessao.Juntos, nav: Navegador) {
    val recordes = Jeito.entries.associateWith { lembrarRecorde(it.id) }
    TelaDeBrincar(s, "danca", Acao.DANCA) { filhote, contrato, agora, cuidar, ensinar, aoAprender ->
        DancaConteudo(s, filhote, contrato, agora, nav::voltar, cuidar, recordes = recordes, ensinar = ensinar, aoAprender = aoAprender)
    }
}

private const val PE_Y = .585f

/** Fora da dança não há pistas embaixo, e ele desce para o meio da tela. */
private const val PE_PARADO_Y = .77f
private const val BOTOES_Y = .845f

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

@get:DrawableRes
private val Jeito.figura: Int
    get() = if (this == Jeito.CALMA) R.drawable.obj_lua else R.drawable.obj_fogo

/**
 * Quem vem dançar dos lados, a partir do compasso [entra]. [lado] e [fundo] contam em quadros dele, a partir do pé;
 * negativo é à esquerda e mais para trás.
 */
private class Convidado(@param:DrawableRes val figura: Int, val entra: Int, val lado: Float, val fundo: Float, val voa: Boolean = false)

private val CONVIDADOS = listOf(
    Convidado(R.drawable.obj_bolinha, 2, -.52f, .01f),
    Convidado(R.drawable.obj_passarinho, 4, .52f, .01f),
    Convidado(R.drawable.obj_borboleta, 6, -.5f, -.5f, voa = true),
    Convidado(R.drawable.obj_balao, 8, .5f, -.5f, voa = true),
    Convidado(R.drawable.obj_flor, 10, -.42f, .19f),
    Convidado(R.drawable.obj_osso, 12, .42f, .19f),
)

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
    recordes: Map<Jeito, Recorde> = remember { Jeito.entries.associateWith { Recorde(0) {} } },
    /** Em que ponto a música está, em ms. */
    onde: () -> Int? = Musica::onde,
    sorte: Random = Random,
    ensinar: Boolean = false,
    aoAprender: () -> Unit = {},
) {
    /** `null` até alguém escolher um jeito. Muda a cada quadro: a composição só lê o que se deriva dela. */
    var danca by remember { mutableStateOf<Danca?>(null) }
    var bateu by remember { mutableStateOf(false) }
    val jeito by remember { derivedStateOf { danca?.jeito } }
    val dancando by remember { derivedStateOf { danca?.acabou == false } }
    val fim by remember { derivedStateOf { danca?.takeIf { it.acabou } } }
    val aceso by remember { derivedStateOf { danca?.let { it.aceso || it.acabou } == true } }
    MusicaDaqui(if (dancando) Faixa.DANCA else null)
    // Quem sai do app no meio volta para o começo: a música também parou.
    LifecycleResumeEffect(Unit) {
        onPauseOrDispose { if (danca?.acabou == false) danca = null }
    }

    Patio(
        s, filhote, contrato, agora, Acao.DANCA, voltar, cuidar, modifier, R.drawable.cenario_estrelas, premioEm = .2f,
        placar = { patio ->
            val pontos by remember { derivedStateOf { danca?.pontos ?: 0 } }
            PontosNoTempo(patio, R.drawable.obj_nota, pontos, parado = { danca?.aceso == true }) { 1 - (danca?.tempo ?: 0f) / DANCA_S }
        },
    ) { patio ->
        val tremor = LocalHapticFeedback.current
        val densidade = LocalDensity.current
        val tela = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val trilho = remember(constraints) { Trilho(tela) }
        val cao = minOf(tela.width * .8f, tela.height * .36f)
        // Em tela baixa os dois botões da escolha chegam aos pés dele.
        val botoes = WindowInsets.navigationBars.getBottom(densidade) + 176 * densidade.density
        val pisaEm = if (dancando) PE_Y else if (jeito == null) minOf(PE_PARADO_Y, 1 - botoes / tela.height) else PE_PARADO_Y
        val desceu by animateFloatAsState(pisaEm, spring(dampingRatio = .7f, stiffness = 180f), label = "palco")
        fun pe() = tela.ponto(.5f, desceu)
        val luz by animateFloatAsState(if (aceso) 1f else 0f, tween(300), label = "luz")
        val estrela = pintura(R.drawable.obj_estrela)
        val nota = pintura(R.drawable.obj_nota)
        val convidados = CONVIDADOS.map { pintura(it.figura) }
        val medidor = rememberTextMeasurer()
        val letra = MaterialTheme.typography.labelLarge
        val tinta = paleta.tinta
        val relogio = remember(dancando) { RelogioDaDanca() }
        val anuncios = remember { Anuncios() }
        /** O que ele faz por cima do gingado, e quantas já foram: é o que faz a mesma tocar de novo. */
        var faz by remember { mutableStateOf<Animacao?>(null) }
        var feitas by remember { mutableIntStateOf(0) }
        fun fazer(nova: Animacao) {
            faz = nova
            feitas++
        }
        /** Segundos desde que a música acabou: as luzes não param com ela. */
        var depois by remember { mutableFloatStateOf(0f) }
        val tempo = { (danca?.tempo ?: 0f) + depois }

        Laco { dt ->
            val antes = danca ?: return@Laco
            if (antes.acabou) {
                depois += dt
                return@Laco
            }
            val novo = antes.seguir(relogio.andar(dt, onde()))
            danca = novo
            if (antes.aceso && !novo.aceso) fazer(Animacao.CARETA)
            if (novo.acabou) {
                bateu = recordes.getValue(novo.jeito).bater(novo.pontos)
                fazer(Animacao.PASSO_E)
                anuncios.calar()
                Sons.tocar(Som.LATIDO, volume = .8f)
                tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                patio.atras.explosao(pe() - Offset(0f, cao * (CHAO - CABECA_DELE)), cao * .2f, estrela, nota)
                patio.premiar()
            }
        }
        val posando = fim != null && faz != null
        LaunchedEffect(posando) {
            if (!posando) return@LaunchedEffect
            delay(POSE_MS)
            faz = null
        }

        // ---- palco ----
        val temPalco = jeito != null
        if (temPalco) Spacer(
            Modifier.fillMaxSize().drawBehind {
                val t = tempo()
                luzes(t, pe(), cao, luz)
                lampadas(t, danca?.let { if (it.acabou) ACENDE else it.seguidas } ?: 0, pe(), cao)
            },
        )
        if (fim != null) ConfeteNoFundo()
        CamadaDe(patio.atras, Modifier.fillMaxSize())
        if (temPalco) Spacer(Modifier.fillMaxSize().drawBehind { convidados(convidados, tempo(), luz, pe(), cao) })

        // ---- ele ----
        val agoraFaz = faz
        val noFim = comemorando(fim?.jeito?.id ?: "danca", fim?.pontos.takeIf { !posando }, bateu)
        FilhoteAnimado(
            when {
                jeito == null -> Animacao.PARADO
                agoraFaz != null -> agoraFaz
                dancando -> Animacao.DANCAR
                else -> noFim
            },
            // A pose é o alto de um passo: sem descer, ele ficaria parado no ar.
            Modifier.pisando(with(densidade) { cao.toDp() }, ::pe) { if (posando) translationY += size.height * ALTO_DO_PASSO },
            filhote.vestindo,
            feitas,
            trecho = if (posando) POSE else null,
            tempo = if (dancando && agoraFaz == null) ({ tempo() / COMPASSO_S }) else null,
            chao = { if (posando) -ALTO_DO_PASSO else 0f },
            aoAcabar = { faz = null },
        )

        // ---- as três pistas ----
        val aprendeu by rememberUpdatedState(aoAprender)
        fun tocar(lado: Lado) {
            val antes = danca?.takeIf { !it.acabou } ?: return
            val (novo, acerto) = antes.tocar(lado)
            danca = novo
            val certa = novo.ultima
            if (acerto == null || certa == null) return
            aprendeu()
            val perfeito = acerto == Acerto.PERFEITO
            val deOuro = certa.numero == novo.ouro
            val emPar = certa.dupla && novo.feitas.keys.any { it != certa.numero && novo.jeito.notas[it].em == certa.em }
            fazer(if (emPar) Animacao.PASSO_ALTO else lado.passo)
            Sons.tocar(Som.ESTRELA, tomDaMelodia(certa.em), if (perfeito) .5f else .3f)
            tremor.performHapticFeedback(if (perfeito) HapticFeedbackType.ContextClick else HapticFeedbackType.TextHandleMove)
            val alvo = trilho.onde(lado, 1f)
            patio.soltas.anel(alvo, trilho.botao, if (deOuro) Mel.face else lado.tom.face, forte = perfeito)
            val quanto = novo.pontos - antes.pontos
            val diz = if (deOuro || novo.aceso) "+$quanto" else if (perfeito) "Perfeito!" else "Boa!"
            // As do meio descem em linha reta: o número vai para o lado, para não tapar a próxima.
            val desvio = if (lado == Lado.PULO) trilho.botao * 1.2f else 0f
            patio.soltas.numero(alvo + Offset(desvio, -trilho.botao * 1.5f), medidor.measure(diz, letra), tinta)
            if (deOuro) {
                Sons.tocar(Som.CERTO, volume = .6f)
                anuncios.dizer("Estrela cadente!")
                patio.atras.cadente(estrela)
            } else if (novo.aceso && !antes.aceso) {
                Sons.tocar(Som.AU, volume = .6f)
                anuncios.dizer("Tudo em dobro!")
                patio.atras.explosao(pe() - Offset(0f, cao * (CHAO - CABECA_DELE)), cao * .2f, estrela, nota)
            }
            // As três do fim soltam um canhão de cada lado.
            if (certa.em >= BATIDAS_S) for (x in listOf(-.5f, .5f)) patio.atras.explosao(pe() + Offset(cao * x, 0f), cao * .06f, estrela, nota)
        }
        if (dancando) {
            Spacer(Modifier.fillMaxSize().drawBehind { pistas(trilho) })
            Row(Modifier.fillMaxWidth().fillMaxHeight(1 - PE_Y - .04f).align(Alignment.BottomCenter)) {
                for (lado in Lado.entries) Pista(lado, Modifier.weight(1f), trilho, tela) { tocar(lado) }
            }
            Spacer(
                Modifier.fillMaxSize().drawBehind {
                    val d = danca ?: return@drawBehind
                    notas(d, trilho, estrela)
                    if (ensinar) dedoNoTempo(d, trilho)
                },
            )
        }
        CamadaDe(patio.soltas, Modifier.fillMaxSize())

        // ---- contagem, seguidas e fim ----
        val conta by remember {
            derivedStateOf {
                val t = danca?.tempo ?: return@derivedStateOf null
                if (t < .2f || t >= 2 * COMPASSO_S) null else if (t < COMPASSO_S) "Siga as setas!" else listOf("3", "2", "1", "Já!")[((t - COMPASSO_S) / TEMPO_S).toInt()]
            }
        }
        // Em cima do botão do meio: é para lá que se vai olhar, e em tela baixa não sobra lugar acima da cabeça.
        conta?.let { key(it) { Box(Modifier.apontando(trilho.onde(Lado.PULO, 1f) - Offset(0f, trilho.botao + 14 * densidade.density))) { Letreiro(it) } } }
        val placarAte = WindowInsets.statusBars.getTop(densidade) + 118 * densidade.density
        fun cabeca(em: Float) = tela.ponto(.5f, em).let {
            Offset(it.x, (it.y - cao * (if (Lugar.CABECA in filhote.vestindo) .98f else CHAO - ALTO_DELE) - 16 * densidade.density).coerceAtLeast(placarAte))
        }
        val seguidas by remember { derivedStateOf { danca?.seguidas ?: 0 } }
        if (dancando) Anunciando(anuncios, cabeca(PE_Y)) { if (seguidas >= 5) Seguidos("$seguidas seguidas") }

        fim?.let { Resultado(it.jeito.id, it.pontos, bateu, recordes.getValue(it.jeito).valor, Modifier.apontando(cabeca(PE_PARADO_Y))) }
        Correndo(patio, dancando)
        fun dancar(qual: Jeito) {
            danca = novaDanca(qual, sorte)
            bateu = false
            depois = 0f
            faz = null
        }
        var mostra by remember { mutableStateOf(false) }
        LaunchedEffect(fim != null) {
            if (fim != null) delay(900)
            mostra = fim != null
        }
        if (jeito == null) Escolher(recordes, ::dancar)
        DeNovo(mostra, R.drawable.obj_nota) { jeito?.let(::dancar) }
        Trocar(mostra, jeito) { danca = null }
    }
}

private const val POSE_MS = 2_400L

/** O pedaço do passo da esquerda em que a pata está lá no alto. */
private val POSE = .36f..0.56f

/** Quanto ele sai do chão no alto de um passo, em fração do quadro. */
private const val ALTO_DO_PASSO = .028f

/** Os dois jeitos, cada um com o recorde dele. */
@Composable
private fun BoxScope.Escolher(recordes: Map<Jeito, Recorde>, aoEscolher: (Jeito) -> Unit) = Row(
    Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 20.dp).widthIn(max = 380.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
) {
    for (jeito in Jeito.entries) {
        val recorde = recordes.getValue(jeito).valor
        BotaoFigura(
            jeito.figura, jeito.nome, { aoEscolher(jeito) }, Modifier.weight(1f), figuraDp = 48.dp,
            estado = if (recorde > 0) "Recorde: $recorde" else null,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Estrelas(if (recorde > 0) METAS.getValue(jeito.id).estrelas(recorde) else 0, 3, 18.dp)
                if (recorde > 0) Text("$recorde", style = MaterialTheme.typography.labelMedium, color = paleta.tinta, maxLines = 1)
            }
        }
    }
}

/** Ao lado do "De novo", a figura do outro jeito leva de volta à escolha. */
@Composable
private fun BoxScope.Trocar(mostra: Boolean, jeito: Jeito?, aoTocar: () -> Unit) = AnimatedVisibility(
    mostra, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 30.dp).offset(x = 146.dp),
    enter = fadeIn(), exit = fadeOut(),
) { BotaoRedondo((if (jeito == Jeito.CALMA) Jeito.AGITADA else Jeito.CALMA).figura, "Trocar de ritmo", aoTocar) }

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
            // No toque, e não ao soltar: a nota é agora. Dois dedos se revezando na mesma pista valem os dois.
            awaitPointerEventScope {
                while (true) {
                    val dedos = awaitPointerEvent().changes
                    for (dedo in dedos) if (dedo.changedToDown()) {
                        dedo.consume()
                        tocar()
                    }
                    apertado = dedos.any { it.pressed }
                }
            }
        }.drawBehind {
            val fora = tela.height - size.height
            val centro = Offset(trilho.onde(lado, 1f).x - lado.ordinal * size.width, trilho.onde(lado, 1f).y - fora)
            alvo(centro, trilho.botao, lado, desce)
        },
    )
}

/** As que estão a caminho, as de longe primeiro: a que está chegando passa por cima. */
private fun DrawScope.notas(d: Danca, trilho: Trilho, estrela: Painter) {
    for (n in d.jeito.notas.asReversed()) {
        val p = 1 - (n.em - d.tempo) / d.jeito.vem
        if (p !in 0f..1.35f || n.numero in d.feitas) continue
        val alfa = (if (p < .12f) p / .12f else if (d.perdida(n)) (1.35f - p) / .3f else 1f).coerceIn(0f, 1f)
        val onde = trilho.onde(n.lado, p)
        val raio = trilho.raio(p)
        // A da direita é a primeira do par a ser desenhada: a fita que as une fica por baixo das duas.
        if (n.dupla && n.lado == Lado.DIREITA && n.numero - 1 !in d.feitas)
            drawLine(Color.White, trilho.onde(Lado.ESQUERDA, p), onde, raio * .55f, StrokeCap.Round, alpha = .85f * alfa)
        if (n.numero == d.ouro) notaDeOuro(onde, raio, d.tempo, estrela, alfa) else nota(onde, raio, n.lado, alfa)
    }
}

/** Uma estrela acesa, girando: não se parece com nenhuma das três. */
private fun DrawScope.notaDeOuro(centro: Offset, raio: Float, t: Float, estrela: Painter, alfa: Float) {
    val brilho = raio * (2.2f + .2f * sin(t * 12))
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = .9f), Mel.face.copy(alpha = .5f), Mel.face.copy(alpha = 0f)), centro, brilho), brilho, centro, alfa)
    desenharFigura(estrela, centro, raio * 2.7f, 14 * sin(t * 6), alfa)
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
private fun DrawScope.dedoNoTempo(d: Danca, trilho: Trilho) {
    val n = d.jeito.notas.firstOrNull { it.em > d.tempo - .15f } ?: return
    if (n.em - d.tempo > d.jeito.vem) return
    val aperta = n.em - d.tempo < .08f
    luva(trilho.onde(n.lado, 1f) + Offset(0f, if (aperta) 0f else 18.dp.toPx()), aperta)
}

/** A onda que sai do botão quando a nota encaixa. */
private fun Particulas.anel(onde: Offset, raio: Float, cor: Color, forte: Boolean) = soltar(420) { t ->
    val saiu = 1 - (1 - t) * (1 - t)
    drawCircle(Color.White, raio * (1 + (if (forte) 1.1f else .5f) * saiu), onde, .8f * (1 - t), Stroke(9.dp.toPx() * (1 - t)))
    drawCircle(cor, raio * (1 + (if (forte) .8f else .3f) * saiu), onde, .7f * (1 - t), Stroke(12.dp.toPx() * (1 - t)))
}

/** A estrela que atravessa o céu quando a nota de ouro é acertada. */
private fun Particulas.cadente(estrela: Painter) = soltar(1_300) { t ->
    val de = Offset(size.width * -.1f, size.height * .1f)
    val rumo = Offset(size.width * 1.25f, size.height * .2f)
    val cabeca = de + rumo * t
    val cauda = cabeca - rumo * (.34f * (1 - t * .5f))
    drawLine(Brush.linearGradient(listOf(Mel.face.copy(alpha = 0f), Color.White), cauda, cabeca), cauda, cabeca, 9.dp.toPx(), StrokeCap.Round)
    desenharFigura(estrela, cabeca, 52.dp.toPx(), 360 * t)
}

/**
 * Dois holofotes, um da cor de cada um dos dois, e a roda de luz no chão que pulsa no tempo. Com o palco [aceso], de 0 a
 * 1, entram mais dois, a roda fica dourada e feixes giram atrás dele.
 */
private fun DrawScope.luzes(tempo: Float, pe: Offset, cao: Float, aceso: Float) {
    val batida = 1 - (tempo / TEMPO_S).mod(1f)
    val cores = listOf(Paleta.AZUL.forte.face, Paleta.ROXO.forte.face)
    if (aceso > 0) {
        val meio = pe - Offset(0f, cao * .5f)
        val longe = cao * 1.5f
        val brilho = Brush.radialGradient(listOf(Mel.face.copy(alpha = (.4f + .15f * batida) * aceso), Mel.face.copy(alpha = 0f)), meio, longe)
        rotate(tempo * 30, meio) { drawPath(raios(meio, longe), brilho) }
    }
    fun holofote(deX: Float, cor: Color, fase: Float, forca: Float) {
        val de = Offset(size.width * deX, -size.height * .04f)
        val ate = pe + Offset(cao * .2f * sin(tempo * PI.toFloat() / 2 + fase), 0f)
        val meia = cao * .42f
        val cone = Path().apply {
            moveTo(de.x, de.y)
            lineTo(ate.x - meia, ate.y)
            quadraticTo(ate.x, ate.y + cao * .12f, ate.x + meia, ate.y)
            close()
        }
        drawPath(cone, Brush.linearGradient(listOf(cor.copy(alpha = .75f * forca), cor.copy(alpha = .16f * forca)), de, ate), blendMode = BlendMode.Screen)
    }
    holofote(-.1f, cores[0], 0f, 1f)
    holofote(1.1f, cores[1], 2.4f, 1f)
    if (aceso > 0) {
        holofote(.22f, Coral.face, 3.6f, .6f * aceso)
        holofote(.78f, Mel.face, 1.2f, .6f * aceso)
    }
    val roda = cores[(tempo / TEMPO_S).toInt().mod(2)]
    val largura = cao * (.98f + .1f * batida)
    val canto = pe - Offset(largura / 2, largura * .13f)
    val chao = Size(largura, largura * .26f)
    drawOval(roda.copy(alpha = .3f + .35f * batida), canto, chao, blendMode = BlendMode.Screen)
    if (aceso > 0) drawOval(Brush.radialGradient(listOf(Creme, Mel.face), pe, largura / 2), canto, chao, (.6f + .25f * batida) * aceso)
}

/** Na beira do palco, uma lâmpada para cada acerto em seguida. Com todas, elas se revezam no tempo. */
private fun DrawScope.lampadas(tempo: Float, seguidas: Int, pe: Offset, cao: Float) = repeat(ACENDE) { i ->
    val a = PI.toFloat() * (.04f + .92f * (i + .5f) / ACENDE)
    val onde = pe + Offset(-cos(a) * cao * .56f, sin(a) * cao * .15f)
    val raio = cao * .02f
    val vez = seguidas < ACENDE || (i + (tempo / TEMPO_S).toInt()) % 2 == 0
    if (i < seguidas) for (halo in 1..3) drawCircle(Mel.face, raio * (1.2f + (if (vez) .75f else .35f) * halo), onde, .22f)
    drawCircle(Color.White.copy(alpha = if (i < seguidas) 1f else .35f), raio * 1.25f, onde)
    drawCircle(if (i >= seguidas) Paleta.ROXO.tinta else if (vez) Creme else Mel.face, raio * .9f, onde)
}

/** Os de fora pulam no compasso: os da esquerda no 1 e no 3, os da direita nas palmas. Com o palco aceso, mais alto. */
private fun DrawScope.convidados(figuras: List<Painter>, tempo: Float, aceso: Float, pe: Offset, cao: Float) {
    for ((c, figura) in CONVIDADOS.zip(figuras)) {
        val chegou = ((tempo - c.entra * COMPASSO_S) / .7f).coerceIn(0f, 1f)
        if (chegou == 0f) continue
        val lado = cao * .18f
        val vem = (1 - chegou) * (1 - chegou) * size.width * .3f * if (c.lado < 0) -1 else 1
        val x = (pe.x + cao * c.lado).coerceIn(lado * .55f, size.width - lado * .55f) + vem
        val chao = pe.y + cao * c.fundo
        val volta = (tempo / (2 * TEMPO_S) + if (c.lado < 0) 0f else .5f).mod(1f)
        if (c.voa) {
            val onda = sin(volta * 2 * PI.toFloat())
            desenharFigura(figura, Offset(x, chao - lado * (.3f + .3f * aceso) * onda), lado, 12 * onda)
            continue
        }
        val pula = sin((volta / .6f).coerceAtMost(1f) * PI.toFloat())
        val pisa = if (volta > .6f) sin((volta - .6f) / .4f * PI.toFloat()) else 0f
        sombra(Offset(x, chao), lado * (.8f - .25f * pula), .8f)
        withTransform({
            translate(0f, -lado * (.4f + .45f * aceso) * pula)
            scale(1 + .12f * pisa, 1 - .14f * pisa, Offset(x, chao))
        }) { desenharFigura(figura, Offset(x, chao - lado / 2), lado, 10 * pula * if (c.lado < 0) -1 else 1) }
    }
}
