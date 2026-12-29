package com.victormenegate.ninho.filhote.brincar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.arte.ALTO_DELE
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.arte.NO_CHAO
import com.victormenegate.ninho.filhote.arte.PontoDaBoca
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.Particulas
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.nuvem.FalhaDeRegra
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Creme
import com.victormenegate.ninho.tela.Folha
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.figura
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.tomSubindo
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

/** No fim ele fica nesta altura, e a plateia na frente dele. */
private const val PE_NO_FIM = .77f

/** Do pé da tela ao meio da plateia: por cima do botão de jogar de novo. */
private val PLATEIA_NO_FIM = 122.dp

/** Abaixo da barra de cima, com lugar para as cabeças de quem segura os cartões. */
private val ALTO_DOS_CARTOES = 102.dp

/** O maior cartão em tela baixa, e quantas vezes ele é mais alto do que largo. */
private val CARTAO_BAIXO = 84.dp
private const val PROPORCAO = 1.18f

/** Quem pede: cada um segura um cartão. */
private val PLATEIA = listOf(
    R.drawable.obj_urso, R.drawable.obj_passarinho, R.drawable.obj_fantasma, R.drawable.obj_sol, R.drawable.obj_morcego, R.drawable.obj_lua,
)

/** Os truques que ele tem para mostrar. */
internal fun Filhote.sabidos(contrato: Contrato): List<String> = contrato.truques.filter { sabe(it.id, contrato) }.map { it.id }

/** Uma partida do show. [filhote] tem de saber ao menos dois truques. */
@Composable
internal fun ShowConteudo(
    s: Sessao.Juntos,
    filhote: Filhote,
    contrato: Contrato,
    agora: Long,
    voltar: () -> Unit,
    cuidar: suspend (String) -> Premio,
    modifier: Modifier = Modifier,
    recorde: Recorde = remember { Recorde(0) {} },
    poses: Map<String, ImageBitmap> = lembrarPoses(filhote, contrato),
    inicio: Show = remember { Show(Random.nextInt(100_000), filhote.sabidos(contrato)) },
) {
    var jogo by remember { mutableStateOf(inicio) }
    var bateu by remember { mutableStateOf(false) }

    Patio(
        s, filhote, contrato, agora, Acao.TRUQUE, voltar,
        cuidar = {
            try {
                // Sempre o mesmo truque: é por ele que o servidor reconhece o pedido repetido.
                cuidar(inicio.sabidos.first())
            } catch (e: FalhaDeRegra) {
                // Na espera a partida vale por ela mesma, e ninguém contava com o prêmio.
                if (e.motivo == "muito-cedo") Premio(0, 0, subiu = false, aprendeu = false) else throw e
            }
        },
        modifier, figura("cenario_" + filhote.cenario),
        placar = { patio ->
            val pontos by remember { derivedStateOf { jogo.pontos } }
            PontosNoTempo(patio, R.drawable.obj_estrela, pontos, parado = { jogo.vez == VezDoShow.TROCANDO }) { jogo.resta / SHOW_S }
        },
    ) { patio ->
        val densidade = LocalDensity.current
        val tremor = LocalHapticFeedback.current
        val tela = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val cao = minOf(tela.width * .92f, tela.height * .5f)
        // Em tela baixa ele desce, para o chapéu não encostar nos cartões.
        val peDele = if (maxHeight < 700.dp) .84f else .77f
        val palco = remember(tela) { Palco(tela.ponto(.5f, peDele) - Offset(cao / 2, cao * CHAO), cao) }
        val petisco = pintura(R.drawable.obj_biscoito)
        val coracao = pintura(R.drawable.obj_coracao)
        val flor = pintura(R.drawable.obj_flor)
        val estrela = pintura(R.drawable.obj_estrela)
        val medidor = rememberTextMeasurer()
        val letrona = MaterialTheme.typography.displaySmall
        val tinta = paleta.tinta
        val boca = remember { PontoDaBoca() }
        val anuncios = remember { Anuncios() }
        var relogio by remember { mutableFloatStateOf(0f) }
        var tocando by remember { mutableStateOf(false) }
        // O que ele mostra agora. A [vezDele] muda a cada gesto: o próximo truque entra por cima do que ainda não acabou.
        var faz by remember { mutableStateOf(Animacao.PARADO) }
        var vezDele by remember { mutableIntStateOf(0) }

        val fim by remember { derivedStateOf { jogo.pontos.takeIf { jogo.vez == VezDoShow.FIM } } }
        val saem by animateFloatAsState(if (fim != null) 1f else 0f, spring(dampingRatio = .75f, stiffness = 160f), label = "fim")
        /** Em tela baixa ele ainda encolhe um pouco no fim, para as estrelas caberem em cima. */
        val menor = (tela.height * .36f / cao).coerceAtMost(1f)
        fun peAgora() = tela.ponto(.5f, peDele + (PE_NO_FIM - peDele) * saem)
        fun altoDele(pe: Float, lado: Float) = tela.ponto(.5f, pe) - Offset(0f, lado * (if (Lugar.CABECA in filhote.vestindo) .98f else CHAO - ALTO_DELE) + 12 * densidade.density)
        /** Com chapéu alto em tela baixa, o letreiro cobre a ponta do chapéu, e não os cartões. */
        val letreiro = altoDele(peDele, cao).let { alto ->
            val livre = with(densidade) { (ALTO_DOS_CARTOES + CARTAO_BAIXO * PROPORCAO + 56.dp).toPx() } + WindowInsets.statusBars.getTop(densidade)
            alto.copy(y = maxOf(alto.y, livre))
        }
        val cabeca = palco.naTela(.5f, .4f)

        fun atuar(animacao: Animacao) {
            faz = animacao
            vezDele++
        }

        Laco { dt ->
            relogio += dt
            val antes = jogo
            val novo = avancar(antes, dt)
            jogo = novo
            if (novo.vez == VezDoShow.PEDINDO) tiqueDoFim(antes.resta, novo.resta)
            if (novo.rodada != antes.rodada) {
                Sons.tocar(Som.PULO, volume = .5f)
                if (novo.rodada == DE_MEMORIA) anuncios.dizer("Decore!")
            }
            if (novo.virou && !antes.virou) Sons.tocar(Som.TOQUE)
            if (novo.vez == VezDoShow.FIM && antes.vez != VezDoShow.FIM) {
                bateu = recorde.bater(novo.pontos)
                // O truque que o fim cortou não volta na partida seguinte.
                faz = Animacao.PARADO
                anuncios.calar()
                Sons.tocar(if (bateu) Som.NIVEL else Som.CERTO)
                patio.atras.chuva(tela, petisco, coracao, flor)
                patio.premiar()
            }
        }

        fun fez(id: String?) {
            // Rabisco que não é gesto nenhum não é erro.
            val antes = jogo
            val novo = mostrar(antes, id ?: return)
            if (novo == antes) return
            jogo = novo
            if (novo.tropecos > antes.tropecos) {
                atuar(Animacao.INCLINAR)
                anuncios.dizer("Quase!")
                Sons.tocar(Som.NAO, volume = .6f)
                tremor.performHapticFeedback(HapticFeedbackType.Reject)
                return
            }
            atuar(animacaoDo(id, dePe = false))
            anuncios.calar()
            if (id == "latir") Sons.tocar(Som.LATIDO, volume = .8f) else Sons.tocar(Som.CERTO, tomSubindo(novo.feitos - 1, novo.pedido.size), .7f)
            tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
            if (novo.vez != VezDoShow.TROCANDO) return
            Sons.tocar(Som.ESTRELA, tomSubindo(novo.limpas, MAIOR_BONUS + 1), .6f)
            tremor.performHapticFeedback(HapticFeedbackType.Confirm)
            patio.atras.explosao(cabeca, cao * .22f, coracao, estrela)
            patio.soltas.numero(palco.naTela(.84f, .3f), medidor.measure("+${novo.ganhou}", letrona), tinta)
        }

        // ---- o palco e ele ----
        Spacer(Modifier.fillMaxSize().drawBehind { holofote(peAgora(), cao * .48f) })
        if (fim != null && bateu) ConfeteNoFundo()
        CamadaDe(patio.atras, Modifier.fillMaxSize())
        val noFim = comemorando("show", fim, bateu)
        FilhoteAnimado(
            if (fim != null) noFim else faz,
            Modifier.pisando(with(densidade) { cao.toDp() }, ::peAgora) {
                scaleX = 1 - (1 - menor) * saem
                scaleY = scaleX
            },
            filhote.vestindo,
            vez = vezDele,
            // Esperando, ele também olha para os cartões.
            olhar = { if (faz == Animacao.PARADO && jogo.vez == VezDoShow.PEDINDO) Offset((jogo.feitos + .5f) / jogo.pedido.size - .5f, -.8f) else Offset.Zero },
            boca = boca,
            chao = NO_CHAO,
            aoAcabar = { faz = Animacao.PARADO },
        )
        val fas = PLATEIA.map { pintura(it) }
        val naFrente = tela.height - with(densidade) { PLATEIA_NO_FIM.toPx() } - WindowInsets.navigationBars.getBottom(densidade)
        Spacer(Modifier.fillMaxSize().drawBehind { if (saem > .01f) plateia(fas.take(5), naFrente, relogio, saem) })

        // ---- os gestos e os cartões ----
        val truques = remember { contrato.truques.filter { it.id in inicio.sabidos } }
        CamadaDoGesto(palco, filhote.nome, null, { tocando = it }, if (fim == null) truques else emptyList(), { boca.onde }, ::fez)
        val pedido by remember { derivedStateOf { jogo.pedido } }
        val rodada by remember { derivedStateOf { jogo.rodada } }
        val folga = if (pedido.size > 4) 6.dp else 8.dp
        val largura = minOf(if (maxHeight < 700.dp) CARTAO_BAIXO else 100.dp, (maxWidth - 20.dp - folga * (pedido.size - 1)) / pedido.size)
        val sumiram by remember { derivedStateOf { saem > .98f } }
        if (!sumiram) Row(
            Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = ALTO_DOS_CARTOES).graphicsLayer {
                // Saem quando a sequência acaba, para a próxima entrar, e de vez no fim.
                val troca = if (jogo.vez == VezDoShow.TROCANDO) ((jogo.tempo - TROCA_S + SOME_S) / SOME_S).coerceIn(0f, 1f) else 0f
                val some = maxOf(troca, saem)
                translationY = -40.dp.toPx() * some
                alpha = 1 - some.coerceIn(0f, 1f)
            }.semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = "Pedido: " + pedido.joinToString { id -> truques.first { it.id == id }.nome }
            },
            Arrangement.spacedBy(folga),
        ) {
            key(rodada) {
                pedido.forEachIndexed { i, id ->
                    val aberto by remember { derivedStateOf { jogo.aberto(i) } }
                    val feito by remember { derivedStateOf { i < jogo.feitos } }
                    val daVez by remember { derivedStateOf { i == jogo.feitos } }
                    val erros by remember { derivedStateOf { if (i == jogo.feitos) jogo.tropecos else 0 } }
                    CartaoDoPedido(truques.first { it.id == id }.nome, id, poses.getValue(id), fas[i], i, aberto, feito, daVez, erros, largura)
                }
            }
        }
        CamadaDe(patio.soltas, Modifier.fillMaxSize())

        // ---- letreiro, ajuda e resultado ----
        Correndo(patio, fim == null)
        val limpas by remember { derivedStateOf { jogo.limpas } }
        Anunciando(anuncios, letreiro) { if (limpas > 1 && fim == null) Seguidos("$limpas seguidas") }
        fim?.let { Resultado("show", it, bateu, recorde.valor, Modifier.apontando(altoDele(PE_NO_FIM, cao * menor))) }
        val ajuda by remember { derivedStateOf { jogo.ajuda } }
        if (!tocando) ajuda?.let { Licao(it, palco) }

        val mostra by remember { derivedStateOf { jogo.vez == VezDoShow.FIM && jogo.tempo > .9f } }
        DeNovo(mostra, R.drawable.obj_estrela) {
            jogo = Show(Random.nextInt(100_000), inicio.sabidos)
            bateu = false
        }
    }
}

/** Em quanto tempo os cartões feitos dão lugar aos próximos. */
private const val SOME_S = .2f

/** Cada truque com a sua cor: de memória, ela ajuda a lembrar. */
private fun corDo(truque: String) = when (truque) {
    "sentar" -> Color(0xFFCDE2FF)
    "pata" -> Color(0xFFFFE2A0)
    "latir" -> Color(0xFFFFCDC6)
    "deitar" -> Color(0xFFE2D3FF)
    else -> Color(0xFFC6EDD2)
}

/**
 * O que alguém da plateia pede, com quem o segura espiando por cima. Feito, ele pula; de costas, só mostra a patinha; a cada
 * um dos [erros], balança para dizer que é este.
 */
@Composable
private fun CartaoDoPedido(
    nome: String, truque: String, pose: ImageBitmap, quem: Painter, i: Int, aberto: Boolean, feito: Boolean, daVez: Boolean, erros: Int, largura: Dp,
) {
    val entra = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(i * 50L)
        entra.animateTo(1f, spring(dampingRatio = .6f, stiffness = 420f))
    }
    val giro by animateFloatAsState(if (aberto) 0f else 180f, tween(260, delayMillis = if (aberto) 0 else i * 50), label = "vira")
    val cresce by animateFloatAsState(if (daVez) 1f else .92f, spring(dampingRatio = .5f, stiffness = 500f), label = "da vez")
    val pulo = remember { Animatable(0f) }
    LaunchedEffect(feito) {
        if (!feito) return@LaunchedEffect
        pulo.animateTo(1f, tween(110))
        pulo.animateTo(0f, spring(dampingRatio = .35f, stiffness = 420f))
    }
    val chama = remember { Animatable(1f) }
    LaunchedEffect(erros) {
        if (erros == 0) return@LaunchedEffect
        chama.snapTo(0f)
        chama.animateTo(1f, tween(500, easing = LinearEasing))
    }
    Box(
        Modifier.size(largura, (largura * PROPORCAO).coerceAtLeast(70.dp)).graphicsLayer {
            rotationZ = 8 * sin(chama.value * 6 * PI).toFloat() * (1 - chama.value)
            translationY = -24.dp.toPx() * (1 - entra.value) - 12.dp.toPx() * pulo.value
            alpha = entra.value.coerceIn(0f, 1f)
            scaleX = cresce
            scaleY = cresce
        }.semantics(mergeDescendants = true) {
            contentDescription = nome
            stateDescription = if (feito) "Feito" else if (daVez) "Agora" else if (aberto) "Depois" else "Virado"
        },
    ) {
        val cabeca = minOf(64.dp, largura + 4.dp)
        Image(quem, null, Modifier.align(Alignment.TopCenter).offset(y = -cabeca * .56f - 8.dp * pulo.value).requiredSize(cabeca))
        val forma = RoundedCornerShape(16.dp)
        // De costas o cartão já é da cor da pessoa: a borda dela sumiria.
        val tom = if (!daVez || feito) Papel else if (giro < 90) paleta.forte else Mel
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                rotationY = giro
                cameraDistance = 12f
            }.clip(forma).background(tom.quina).padding(bottom = 4.dp).clip(forma).background(tom.face).padding(4.dp),
        ) {
            val dentro = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
            if (giro < 90) Box(dentro.background(corDo(truque)), Alignment.Center) {
                Image(pose, null, Modifier.padding(4.dp).fillMaxSize())
                // Sentado e latindo são quase a mesma pose. No cartão estreito as ondas encolhem, para não cobrir a cara dele.
                if (truque == "latir") Latido(Papel.texto, Modifier.align(Alignment.TopEnd).padding(2.dp).graphicsLayer {
                    scaleX = (largura / 90.dp).coerceIn(.5f, 1f)
                    scaleY = scaleX
                    transformOrigin = TransformOrigin(1f, 0f)
                })
            } else Box(dentro.background(paleta.forte.quina), Alignment.Center) { Image(pintura(R.drawable.obj_pata), null, Modifier.fillMaxSize(.7f)) }
        }
        if (feito) Box(
            Modifier.align(Alignment.BottomEnd).offset(5.dp, 3.dp).size(24.dp).clip(CircleShape).background(Color.White).padding(2.dp).background(Folha.face, CircleShape),
            Alignment.Center,
        ) { Image(pintura(R.drawable.ic_certo), null, Modifier.size(16.dp), colorFilter = ColorFilter.tint(Color.White)) }
    }
}

/** A luz do palco: desce do alto e abre uma roda no chão, em volta de onde ele pisa, em [pe]. */
private fun DrawScope.holofote(pe: Offset, raio: Float) {
    val roda = Rect(pe - Offset(raio, raio * .26f), Size(raio * 2, raio * .52f))
    val facho = Path().apply {
        moveTo(pe.x - raio * .25f, 0f)
        lineTo(roda.left, pe.y)
        // Pela borda de baixo da roda: emendadas no meio dela, as duas luzes deixariam um risco.
        arcTo(roda, 180f, -180f, false)
        lineTo(pe.x + raio * .25f, 0f)
        close()
    }
    drawPath(facho, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = .3f)), 0f, pe.y))
    drawOval(Creme.copy(alpha = .4f), roda.topLeft, roda.size)
}

/** Quem assistiu vem para a frente e pula, cada um no seu tempo. [entra] vai de 0 a 1. */
private fun DrawScope.plateia(quem: List<Painter>, altura: Float, relogio: Float, entra: Float) = quem.forEachIndexed { i, fa ->
    val vai = relogio * 5 + i * 1.3f
    val centro = Offset(size.width * (i + .5f) / quem.size, altura + 130.dp.toPx() * (1 - entra) - 16.dp.toPx() * abs(sin(vai)))
    desenharFigura(fa, centro, 58.dp.toPx(), 7 * sin(vai * .5f), entra)
}

/** O que a plateia joga: cai espalhado pela tela toda, atrás dele. */
private fun Particulas.chuva(tela: Size, vararg figuras: Painter) = repeat(30) { i ->
    val x = tela.width * (i * .382f + Random.nextFloat() * .1f).mod(1f)
    val lado = 26 + Random.nextInt(16)
    val giro = Random.nextInt(-200, 200)
    soltar(2_000L + Random.nextInt(700), i * 70L) { t ->
        val balanco = 18.dp.toPx() * sin(t * 7 + i)
        desenharFigura(figuras[i % figuras.size], Offset(x + balanco, tela.height * (-.05f + .85f * t)), lado.dp.toPx(), giro * t, (1 - t) * 5)
    }
}
