package com.victormenegate.ninho.filhote.brincar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.ComFilhote
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.CuidadorDaNuvem
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Necessidade
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.casa.CamadaDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.Ideia
import com.victormenegate.ninho.filhote.casa.Particulas
import com.victormenegate.ninho.filhote.casa.lembrarFesta
import com.victormenegate.ninho.filhote.casa.minutos
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Folha
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.SomEnquanto
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.lembrarTarefa
import com.victormenegate.ninho.tela.pecas.pintura
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun TelaBanho(s: Sessao.Juntos, nav: Navegador) {
    val agora = lembrarAgora()
    val licao = lembrarPrimeiraVez("banho")
    ComFilhote(s) { ele, contrato ->
        BanhoConteudo(
            ele, contrato, agora, s.ossinhos,
            cuidar = { CuidadorDaNuvem.cuidar(Acao.BANHO) }, aoVoltar = nav::voltar,
            ensinar = licao.ensinar, aoAprender = licao::aprendeu,
        )
    }
}

private enum class Passo(val figura: Int, val nome: String) {
    ENSABOAR(R.drawable.obj_esponja, "Ensaboar"),
    ENXAGUAR(R.drawable.obj_chuveiro, "Enxaguar"),
    SACUDIR(R.drawable.obj_estrela, "Sacudir"),
    PRONTO(R.drawable.obj_estrela, "Pronto"),
}

private val AGUA = Color(0xFF52B7F2)
private val BORDA_DA_BOLHA = Color(0xFF8CC8EE)
private val CHEIROSO = Ideia(R.drawable.obj_flor, "Cheiroso")

@Composable
fun BanhoConteudo(
    filhote: Filhote,
    contrato: Contrato,
    agora: Long,
    ossinhos: Int,
    cuidar: suspend () -> Premio,
    aoVoltar: () -> Unit,
    ensinar: Boolean = false,
    aoAprender: () -> Unit = {},
) = Box(Modifier.fillMaxSize()) {
    val densidade = LocalDensity.current
    val tremor = LocalHapticFeedback.current
    val festa = lembrarFesta()
    val tarefa = lembrarTarefa()
    val soltas = remember { Particulas() }
    val sacudida = remember { Animatable(0f) }

    var passo by remember { mutableStateOf(Passo.ENSABOAR) }
    var espuma by remember { mutableStateOf(emptySet<Int>()) }
    var mao by remember { mutableStateOf<Offset?>(null) }
    // O dedo muda [mao] a cada quadro: a tela só se refaz quando ele encosta e quando sai.
    val segurando by remember { derivedStateOf { mao != null } }
    var premiado by remember { mutableStateOf(false) }
    /** O servidor recusou porque ele já está limpo: o outro deu banho antes, ou a resposta do nosso se perdeu. */
    var jaDado by remember { mutableStateOf(false) }
    var ferramentaEm by remember { mutableStateOf(Offset.Zero) }
    // Só servem entre um toque e outro.
    val antes = remember { arrayOf<Offset?>(null) }
    val andado = remember { floatArrayOf(0f) }

    val nivel = filhote.nivel(contrato)
    val falta = filhote.esperaMs(Acao.BANHO, contrato, agora)
    val jaCheiroso = when (passo) {
        Passo.ENSABOAR -> espuma.isEmpty() && falta > 0
        Passo.PRONTO -> !premiado && (jaDado || falta > 0)
        else -> false
    }
    val pronto = passo == Passo.PRONTO && !tarefa.ocupada || jaCheiroso
    val limpeza = if (premiado) 100 else filhote.quanto(Necessidade.BANHO, contrato, agora)

    fun secar(palco: Palco) = tarefa.fazer({ jaDado = it == "muito-cedo"; null }) {
        passo = Passo.SACUDIR
        mao = null
        try {
            coroutineScope {
                val pedido = async { withTimeoutOrNull(15_000) { cuidar() } }
                espirrar(soltas, palco)
                // Duas voltas duram as três sacudidas.
                Sons.tocar(Som.SACODE, volume = .8f, voltas = 1)
                repeat(3) {
                    tremor.performHapticFeedback(HapticFeedbackType.LongPress)
                    sacudida.snapTo(0f)
                    sacudida.animateTo(1f, tween(480, easing = LinearEasing))
                }
                val premio = pedido.await() ?: error("sem resposta")
                premiado = true
                passo = Passo.PRONTO
                festa.comemorar(premio, nivel, palco.naTela(.5f, .55f))
            }
        } finally {
            passo = Passo.PRONTO
        }
    }

    fun mudouAEspuma(nova: Set<Int>, palco: Palco) {
        if (nova == espuma) return
        val saiu = espuma - nova
        val entrou = nova - espuma
        espuma = nova
        if (entrou.isNotEmpty()) Sons.tocar(Som.BOLHA, volume = .6f)
        for (i in entrou.take(2)) subirBolha(soltas, palco.naTela(CORPO[i].x, CORPO[i].y))
        for (i in saiu.take(3)) escorrer(soltas, palco.naTela(CORPO[i].x, CORPO[i].y))
        if (passo == Passo.ENSABOAR && ensaboado(nova)) {
            espuma = CORPO.indices.toSet()
            passo = Passo.ENXAGUAR
            mao = null
            antes[0] = null
            tremor.performHapticFeedback(HapticFeedbackType.LongPress)
            Sons.tocar(Som.CERTO, volume = .7f)
        } else if (passo == Passo.ENXAGUAR && enxaguado(nova)) {
            for (i in nova) escorrer(soltas, palco.naTela(CORPO[i].x, CORPO[i].y))
            espuma = emptySet()
            secar(palco)
        }
    }

    fun passar(dedo: Offset, palco: Palco) {
        if (passo != Passo.ENSABOAR && passo != Passo.ENXAGUAR || jaCheiroso) return
        mao = dedo
        aoAprender()
        // A água sai do chuveiro, que fica acima do dedo.
        val ponto = palco.noQuadro(dedo)
        val de = antes[0] ?: ponto
        antes[0] = ponto
        andado[0] += (ponto - de).getDistance()
        if (andado[0] > .12f) {
            andado[0] = 0f
            tremor.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        var nova = espuma
        for (p in trilha(de, ponto)) nova = if (passo == Passo.ENSABOAR) esfregar(nova, p) else enxaguar(nova, p)
        mudouAEspuma(nova, palco)
    }

    fun largar() {
        mao = null
        antes[0] = null
    }

    fun bocado(palco: Palco) {
        if (passo == Passo.ENSABOAR || passo == Passo.ENXAGUAR) {
            tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
            if (passo == Passo.ENXAGUAR) Sons.tocar(Som.MERGULHO, volume = .6f)
            mudouAEspuma(umBocado(espuma, passo == Passo.ENSABOAR), palco)
        }
    }

    SomEnquanto(segurando && passo == Passo.ENXAGUAR, Som.AGUA, .7f)

    PalcoDoCuidado(
        filhote, contrato,
        topo = { TopoDoCuidado(R.drawable.obj_esponja, "Limpeza", limpeza, nivel, ossinhos, festa, aoVoltar) },
        embaixo = { palco ->
            Column(
                // Altura fixa: o chão, e ele junto, não podem pular entre um passo e outro.
                Modifier.fillMaxWidth().navigationBarsPadding().heightIn(min = 226.dp).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.Bottom),
            ) {
                if (pronto) {
                    if (jaCheiroso && falta > 0) Etiqueta("Outro banho em ${minutos(falta)}", cor = Color.White, icone = R.drawable.obj_esponja)
                    if (!premiado && !jaCheiroso) {
                        Etiqueta(tarefa.erro ?: "Sem internet", cor = Color.White)
                        BotaoGordo("De novo", { secar(palco) }, Modifier.widthIn(min = 220.dp), Mel)
                    } else BotaoGordo(if (premiado) "Oba!" else "Voltar", aoVoltar, Modifier.widthIn(min = 220.dp))
                } else {
                    Box(
                        Modifier.size(104.dp).onGloballyPositioned { ferramentaEm = it.boundsInRoot().center }.semantics {
                            contentDescription = if (passo == Passo.ENXAGUAR) "Chuveiro" else "Esponja"
                            role = Role.Button
                            onClick { bocado(palco); true }
                        }.arrastavel(
                            "ferramenta", aoTocar = { bocado(palco) }, aoArrastar = { passar(it, palco) }, aoSoltar = { largar() },
                        ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!segurando && passo != Passo.SACUDIR) Ferramenta(passo)
                    }
                    Passos(passo, if (passo == Passo.ENSABOAR) quantoEnsaboou(espuma) else quantoEnxaguou(espuma))
                }
            }
        },
        meio = { palco ->
            FilhoteNoPalco(
                palco,
                when {
                    passo == Passo.SACUDIR -> Animacao.SACUDIR
                    pronto -> Animacao.FELIZ
                    segurando && passo == Passo.ENSABOAR -> Animacao.CARINHO
                    else -> Animacao.PARADO
                },
                filhote.nome, filhote.vestindo,
                Modifier.graphicsLayer {
                    val t = sacudida.value
                    transformOrigin = TransformOrigin(.5f, CHAO)
                    if (passo == Passo.SACUDIR) {
                        rotationZ = 10f * sin(t * 6 * PI.toFloat())
                        scaleX = 1 + .05f * sin(t * 12 * PI.toFloat())
                    }
                },
            )
            Espuma(espuma, palco)
            // Encosta nele e já vale: não precisa pegar a ferramenta antes.
            val lado = with(densidade) { palco.lado.toDp() }
            Spacer(
                Modifier.offset { IntOffset(palco.canto.x.roundToInt(), palco.canto.y.roundToInt()) }.size(lado)
                    .arrastavel("corpo", aoBaixar = { passar(it, palco) }, aoArrastar = { passar(it, palco) }, aoSoltar = { largar() }),
            )
            val erro = tarefa.erro.takeIf { !pronto }
            if (erro != null) AvisoNoPalco(palco, erro)
            else if (pronto && (premiado || jaCheiroso)) IdeiaNoPalco(palco, CHEIROSO)
        },
        frente = { palco ->
            CamadaDe(soltas, Modifier.fillMaxSize())
            if (pronto && (premiado || jaCheiroso)) Brilhos(palco)
            if (segurando) {
                val chuveiro = passo == Passo.ENXAGUAR
                if (chuveiro) Chuva { mao }
                Image(
                    pintura(passo.figura), null,
                    Modifier.offset {
                        val dedo = mao ?: Offset.Zero
                        val meio = 48.dp.toPx()
                        val sobe = if (chuveiro) 70.dp.toPx() else 0f
                        IntOffset((dedo.x - meio).roundToInt(), (dedo.y - meio - sobe).roundToInt())
                    }.size(96.dp),
                )
            }
            if (ensinar && passo == Passo.ENSABOAR && !segurando && !jaCheiroso) {
                DedoDaDica(2_000, de = { ferramentaEm }, ate = { palco.naTela(.45f, .6f) })
            }
            CamadaDaFesta(festa, vestindo = filhote.vestindo)
        },
    )
}

/** A ferramenta parada, num prato branco que pulsa para chamar o dedo. */
@Composable
private fun Ferramenta(passo: Passo) {
    val pulso by rememberInfiniteTransition(label = "chama").animateFloat(
        0f, 1f, infiniteRepeatable(tween(750), RepeatMode.Reverse), label = "pulso",
    )
    Box(
        Modifier.size(100.dp).graphicsLayer { scaleX = .97f + .06f * pulso; scaleY = scaleX }
            .clip(CircleShape).background(Color.White),
        contentAlignment = Alignment.Center,
    ) { Image(pintura(passo.figura), null, Modifier.size(76.dp)) }
}

/** Os três passos em bolinhas: a da vez enche em volta, as feitas ficam verdes. */
@Composable
private fun Passos(atual: Passo, quanto: Float) = Row(
    Modifier.clip(CircleShape).background(Color.White).padding(horizontal = 12.dp, vertical = 8.dp).semantics {
        contentDescription = atual.nome
        stateDescription = "Passo ${atual.ordinal + 1} de 3"
    },
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    val cheio by animateFloatAsState(quanto, spring(dampingRatio = .7f, stiffness = 300f), label = "passo")
    val cor = paleta.forte.face
    val trilho = paleta.fundo
    for (p in listOf(Passo.ENSABOAR, Passo.ENXAGUAR, Passo.SACUDIR)) {
        if (p != Passo.ENSABOAR) Spacer(
            Modifier.size(width = 18.dp, height = 6.dp).clip(CircleShape).background(if (atual >= p) Folha.face else trilho),
        )
        val feito = atual > p
        val daVez = atual == p
        Box(
            Modifier.size(if (daVez) 60.dp else 48.dp).clip(CircleShape).background(if (feito) Folha.face else trilho).drawBehind {
                if (!daVez) return@drawBehind
                val grosso = 6.dp.toPx()
                drawCircle(cor.copy(alpha = .22f), size.minDimension / 2 - grosso / 2, style = Stroke(grosso))
                drawArc(
                    cor, -90f, 360 * cheio.coerceIn(.02f, 1f), false, Offset(grosso / 2, grosso / 2),
                    androidx.compose.ui.geometry.Size(size.width - grosso, size.height - grosso), style = Stroke(grosso, cap = StrokeCap.Round),
                )
            },
            contentAlignment = Alignment.Center,
        ) {
            if (feito) Image(pintura(R.drawable.ic_certo), null, Modifier.size(28.dp))
            else Image(pintura(p.figura), null, Modifier.size(if (daVez) 38.dp else 28.dp))
        }
    }
}

/** Centro e raio, em frações do quadro. */
private class Bolha(val x: Float, val y: Float, val raio: Float) {
    /** Em cima de olhos, focinho ou boca. */
    val noRosto get() = hypot((x - .52f) / .16f, (y - .385f) / .14f) < 1
}

/** Um topete no alto da cabeça e uma barbicha embaixo da boca. */
private val ENFEITES = listOf(
    Bolha(.38f, .22f, .042f), Bolha(.56f, .19f, .042f), Bolha(.43f, .18f, .05f), Bolha(.5f, .165f, .05f), Bolha(.46f, .115f, .045f), Bolha(.49f, .065f, .03f),
    Bolha(.51f, .54f, .04f), Bolha(.65f, .52f, .04f), Bolha(.58f, .555f, .048f), Bolha(.55f, .615f, .036f), Bolha(.61f, .61f, .036f), Bolha(.58f, .66f, .03f),
)

/** As bolhas de cada quadradinho, sempre nos mesmos lugares. O rosto fica de fora: a graça é ver a cara dele. */
private val BOLHAS: List<List<Bolha>> = Random(3).let { sorte ->
    val doCorpo = CORPO.map { c ->
        MutableList(3) {
            Bolha(c.x + (sorte.nextFloat() - .5f) * .08f, c.y + (sorte.nextFloat() - .5f) * .08f, .022f + sorte.nextFloat() * .022f)
        }.apply { removeAll { it.noRosto } }
    }
    // Presos ao quadradinho mais perto, chegam e saem com ele.
    for (b in ENFEITES) doCorpo[CORPO.indices.minBy { (CORPO[it] - Offset(b.x, b.y)).getDistance() }] += b
    doCorpo
}

@Composable
private fun Espuma(espuma: Set<Int>, palco: Palco) = Spacer(
    Modifier.fillMaxSize().drawBehind {
        val borda = Stroke(1.5.dp.toPx())
        for (i in espuma) for (b in BOLHAS[i]) bolha(palco.naTela(b.x, b.y), b.raio * palco.lado, borda, 1f)
    },
)

private fun DrawScope.bolha(onde: Offset, raio: Float, borda: Stroke, alfa: Float) {
    drawCircle(Color.White, raio, onde, alpha = .95f * alfa)
    drawCircle(BORDA_DA_BOLHA, raio, onde, alpha = .7f * alfa, style = borda)
    drawCircle(BORDA_DA_BOLHA, raio * .2f, onde + Offset(-raio * .34f, -raio * .34f), alpha = .45f * alfa)
}

private fun subirBolha(particulas: Particulas, de: Offset) {
    val rumo = Random.nextFloat() * 2 - 1
    val raio = 6 + Random.nextFloat() * 8
    particulas.soltar(900) { t ->
        val onde = de + Offset(rumo * 46.dp.toPx() * t + sin(t * 9) * 5.dp.toPx(), -130.dp.toPx() * t)
        bolha(onde, raio.dp.toPx() * (.6f + .4f * t), Stroke(1.5.dp.toPx()), 1 - t * t)
    }
}

private fun escorrer(particulas: Particulas, de: Offset) {
    val raio = 8 + Random.nextFloat() * 7
    particulas.soltar(650) { t ->
        bolha(de + Offset(0f, 150.dp.toPx() * t * t), raio.dp.toPx() * (1 - .5f * t), Stroke(1.5.dp.toPx()), 1 - t)
    }
}

/** Gotas do chuveiro, todas tiradas do mesmo relógio. */
@Composable
private fun Chuva(onde: () -> Offset?) {
    var relogio by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) withFrameMillis { relogio = it } }
    Spacer(
        Modifier.fillMaxSize().drawBehind {
            val dedo = onde() ?: return@drawBehind
            val queda = 190.dp.toPx()
            for (i in 0 until 18) {
                val t = (relogio % 520 / 520f + i * .381f) % 1f
                val coluna = (i % 6 - 2.5f) * 13.dp.toPx()
                val ponta = dedo + Offset(coluna * (1 + t * .5f), -40.dp.toPx() + queda * t)
                drawLine(AGUA, ponta, ponta + Offset(0f, 11.dp.toPx()), 5.dp.toPx(), StrokeCap.Round, alpha = 1 - t * .7f)
            }
        },
    )
}

/** A sacudida joga água na tela toda; algumas gotas grudam um instante no vidro. */
private fun espirrar(particulas: Particulas, palco: Palco) {
    val rumos = FloatArray(40) { Random.nextFloat() * 2 * PI.toFloat() }
    val forcas = FloatArray(40) { .45f + Random.nextFloat() }
    val centro = palco.naTela(.5f, .55f)
    repeat(3) { vez ->
        particulas.soltar(1_100, vez * 420L) { t ->
            val voo = (t * 1.6f).coerceAtMost(1f)
            val some = ((1 - t) * 2.2f).coerceAtMost(1f)
            for (i in vez until 40 step 2) {
                val longe = palco.lado * (.25f + forcas[i] * .55f * (1 - (1 - voo) * (1 - voo)))
                val onde = centro + Offset(cos(rumos[i]) * longe, sin(rumos[i]) * longe + 40.dp.toPx() * t * t)
                val raio = (3 + 8 * forcas[i] * voo).dp.toPx()
                drawCircle(AGUA, raio, onde, alpha = .8f * some)
                drawCircle(Color.White, raio * .32f, onde + Offset(-raio * .3f, -raio * .3f), alpha = some)
            }
        }
    }
}

private val ESTRELINHA = Path().apply {
    moveTo(0f, -1f)
    quadraticTo(.14f, -.14f, 1f, 0f)
    quadraticTo(.14f, .14f, 0f, 1f)
    quadraticTo(-.14f, .14f, -1f, 0f)
    quadraticTo(-.14f, -.14f, 0f, -1f)
    close()
}

private val ONDE_BRILHA = listOf(.12f to .34f, .87f to .42f, .22f to .72f, .8f to .76f, .5f to .14f, .93f to .66f, .07f to .55f)

@Composable
private fun Brilhos(palco: Palco) {
    val tempo by rememberInfiniteTransition(label = "brilhos").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1_800, easing = LinearEasing)), label = "brilho",
    )
    Spacer(
        Modifier.fillMaxSize().drawBehind {
            ONDE_BRILHA.forEachIndexed { i, (x, y) ->
                val forca = .35f + .65f * sin(((tempo + i * .29f) % 1f) * PI.toFloat())
                val onde = palco.naTela(x, y)
                val raio = (if (i % 2 == 0) 17 else 12).dp.toPx() * forca
                translate(onde.x, onde.y) {
                    scale(raio, Offset.Zero) { drawPath(ESTRELINHA, Color.White) }
                    scale(raio * .55f, Offset.Zero) { drawPath(ESTRELINHA, Mel.face) }
                }
            }
        },
    )
}
