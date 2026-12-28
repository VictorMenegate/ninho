package com.victormenegate.ninho.filhote.casa

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.BEIJO_LAMBE
import com.victormenegate.ninho.filhote.arte.BOCA
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.CHEGADA_FREIA
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.arte.HORA_DO_ESPIRRO
import com.victormenegate.ninho.filhote.arte.Manias
import com.victormenegate.ninho.filhote.arte.Olhar
import com.victormenegate.ninho.filhote.arte.donoDoOlhar
import com.victormenegate.ninho.filhote.arte.encenar
import com.victormenegate.ninho.filhote.arte.lembrarMania
import com.victormenegate.ninho.filhote.arte.lembrarOlhar
import com.victormenegate.ninho.filhote.arte.longeNaChegada
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.sombra
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

val Noite = Color(0xFF111A45)

private val REACOES = listOf(Animacao.LATIR, Animacao.PULO, Animacao.RODAR, Animacao.PATA, Animacao.INCLINAR, Animacao.SAPATEAR)

/**
 * O filhote da casa: sombra, carinho com o dedo, reação ao toque, recado na boca, sono e, sem ninguém mexendo com ele,
 * uma das [manias] de vez em quando.
 * O modificador dá o tamanho do quadro, que é quadrado.
 */
@Composable
fun FilhoteVivo(
    animacao: Animacao,
    descricao: String,
    modifier: Modifier = Modifier,
    vestindo: Map<Lugar, String> = emptyMap(),
    manias: Map<Animacao, Int> = emptyMap(),
    dormindo: Boolean = false,
    comRecado: Boolean = false,
    /** Mostra um dedo de mentira passando nele. */
    ensinando: Boolean = false,
    /** De 0 a 1, o quanto a noite caiu. Lida só no desenho. */
    noite: () -> Float = { 0f },
    olhar: Olhar = lembrarOlhar(),
    /** Cada vez que sobe, ele comemora mais um pouco: é o que sobra da festa do nível depois que ela fecha. */
    festejos: Int = 0,
    /** Ele ainda está fora da tela: entra correndo, freia e senta. [aoChegar] avisa que já começou, para não repetir. */
    chegando: Boolean = false,
    aoChegar: () -> Unit = {},
    /** No lugar da reação dele ao toque curto. */
    aoTocar: (() -> Unit)? = null,
    aoFazerCarinho: () -> Unit = {},
) = BoxWithConstraints(modifier) {
    val tremor = LocalHapticFeedback.current
    val coracao = pintura(R.drawable.obj_coracao)
    val letras = rememberTextMeasurer()
    val letraDoSono = MaterialTheme.typography.displaySmall
    val soltas = remember { Particulas() }

    var encostou by remember { mutableStateOf(false) }
    var acariciando by remember { mutableStateOf(false) }
    var mimado by remember { mutableStateOf(false) }
    var reacao by remember { mutableStateOf<Animacao?>(null) }
    var vez by remember { mutableIntStateOf(0) }

    var beijando by remember { mutableStateOf(false) }
    LaunchedEffect(acariciando) {
        if (acariciando) {
            mimado = true
            beijando = false
        } else if (mimado) {
            // Um carinho rápido também merece ser visto.
            delay(800)
            mimado = false
        }
    }
    var festejando by remember { mutableStateOf(false) }
    LaunchedEffect(festejos) {
        if (festejos == 0) return@LaunchedEffect
        festejando = true
        delay(FESTEJA_MS)
        festejando = false
    }
    // Percebe o dedo antes de saber se é toque ou carinho, se entrega ao carinho e, quando a mão vai embora, ainda a procura.
    val atencao = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        snapshotFlow { encostou to mimado }.drop(1).collectLatest { (dedo, mimo) ->
            when {
                mimo -> atencao.animateTo(0f, tween(300))
                dedo -> atencao.animateTo(1f, spring(.5f, Spring.StiffnessMedium))
                else -> {
                    atencao.animateTo(.8f, spring(.7f, Spring.StiffnessMediumLow))
                    delay(700)
                    atencao.animateTo(0f, tween(600))
                }
            }
        }
    }
    LaunchedEffect(vez) {
        // Folga para o caso de a animação não avisar que acabou.
        delay(4_000)
        reacao = null
    }

    fun soltarCoracao(onde: Offset) {
        val rumo = Random.nextInt(-26, 26).dp
        val sobe = Random.nextInt(90, 150).dp
        val tamanho = Random.nextInt(24, 40).dp
        soltas.soltar(1_150) { t ->
            val cresce = (t / .18f).coerceAtMost(1f)
            val x = rumo.toPx() * t + sin(t * 2 * PI.toFloat()) * 7.dp.toPx()
            val y = -sobe.toPx() * LinearOutSlowInEasing.transform(t)
            desenharFigura(coracao, onde + Offset(x, y), tamanho.toPx() * (.55f + .45f * cresce), rumo.value * t, (1 - t) * 2.2f)
        }
    }

    // ---- beijo ----
    LaunchedEffect(beijando) {
        if (!beijando) return@LaunchedEffect
        delay((BEIJO_LAMBE * 1_000).toLong())
        tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
        Sons.tocar(Som.BOLHA, volume = .5f)
        // Nasce na língua, grande, e sobe pelo lado: por cima do rosto taparia o olho dele.
        soltas.soltar(1_500) { t ->
            val abre = 1 - (1 - t * 5).coerceAtLeast(0f).let { it * it }
            val vai = LinearOutSlowInEasing.transform(t)
            val x = size.width * (BOCA.x + .12f + .2f * vai) + sin(t * 2 * PI.toFloat()) * 8.dp.toPx()
            val y = size.height * (BOCA.y - .5f * vai * vai)
            desenharFigura(coracao, Offset(x, y), 60.dp.toPx() * (.4f + .6f * abre + .16f * sin(abre * PI.toFloat())), 10 * sin(t * 9), (1 - t) * 3)
        }
        delay(((encenar(Animacao.BEIJO).segundos - BEIJO_LAMBE) * 1_000).toLong())
        beijando = false
    }

    // ---- chegada ----
    var correndo by remember { mutableStateOf(chegando) }
    val vinda = remember { Animatable(0f) }
    LaunchedEffect(chegando) {
        if (!chegando) return@LaunchedEffect
        vinda.snapTo(0f)
        correndo = true
        aoChegar()
    }
    LaunchedEffect(correndo) {
        if (!correndo) return@LaunchedEffect
        launch {
            delay((encenar(Animacao.CHEGADA).segundos * CHEGADA_FREIA * 1_000).toLong())
            repeat(3) {
                soltas.poeirinha { Offset(size.width * (.72f + longeNaChegada(vinda.value)), size.height * CHAO) }
                delay(90)
            }
        }
        vinda.animateTo(1f, tween((encenar(Animacao.CHEGADA).segundos * 1_000).toInt(), easing = LinearEasing))
        correndo = false
    }
    val entra = (chegando || correndo) && !dormindo
    // Em tela larga o canto fica longe: o que faltar para ele nascer fora dela, ele corre a mais.
    val canto = LocalWindowInfo.current.containerSize.width / 2f + constraints.maxWidth * (.5f + longeNaChegada(0f))
    fun longe() = if (!entra) 0f else constraints.maxWidth * longeNaChegada(vinda.value) + aMais(canto, vinda.value)

    // ---- recado: pulinhos ----
    val pulo = remember { Animatable(0f) }
    LaunchedEffect(comRecado, dormindo) {
        if (!comRecado || dormindo) {
            pulo.animateTo(0f)
            return@LaunchedEffect
        }
        while (true) {
            repeat(2) {
                pulo.animateTo(1f, tween(210, easing = LinearOutSlowInEasing))
                pulo.animateTo(0f, tween(190, easing = FastOutLinearInEasing))
            }
            delay(1_100)
        }
    }

    // ---- sono ----
    LaunchedEffect(dormindo) {
        while (dormindo) {
            val letra = letras.measure("z", letraDoSono)
            val rumo = Random.nextInt(30, 70)
            soltas.soltar(2_400) { t ->
                val x = size.width * .66f + rumo.dp.toPx() * t + sin(t * 2 * PI.toFloat()) * 8.dp.toPx()
                val y = size.height * (.46f - .5f * t)
                scale(.6f + t * .8f, Offset(x, y)) {
                    drawText(letra, Color.White, Offset(x, y), alpha = (sin(t * PI.toFloat()) * 1.4f).coerceIn(0f, 1f))
                }
            }
            delay(750)
        }
    }
    LaunchedEffect(dormindo) {
        if (dormindo) delay(700)
        while (dormindo) {
            Sons.tocar(Som.RONCO)
            delay(2_400)
        }
    }

    // ---- lição de carinho ----
    val licao = remember { Animatable(0f) }
    LaunchedEffect(ensinando) {
        licao.snapTo(0f)
        if (ensinando) licao.animateTo(1f, tween(LICAO_MS))
    }
    fun dedoDaLicao(tamanho: Size) = Offset(
        tamanho.width * (.5f + .17f * sin(licao.value * 6 * PI.toFloat())),
        tamanho.height * .3f,
    )
    LaunchedEffect(ensinando) {
        while (ensinando) {
            delay(330)
            soltarCoracao(dedoDaLicao(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())))
        }
    }

    // ---- à toa ----
    val mania by lembrarMania(
        manias, livre = !dormindo && !comRecado && !ensinando && !mimado && !festejando && !beijando && !entra && reacao == null,
        aoChegar = Animacao.SAPATEAR.takeIf { it in manias }, atento = { olhar.dedo != null },
    )
    LaunchedEffect(mania) {
        val (som, quando) = BARULHOS[mania ?: return@LaunchedEffect] ?: return@LaunchedEffect
        delay(quando)
        // Quem deixou o app aberto na mesa não leva susto.
        if (Sons.teveDedo) Sons.tocar(som, volume = .45f)
    }

    // ---- desenho ----
    Spacer(
        Modifier.fillMaxSize().drawBehind {
            sombra(Offset(size.width / 2 + longe(), size.height * (CHAO - .008f)), size.width * .62f * (1 - .28f * pulo.value))
        },
    )

    val mostra = when {
        dormindo -> Animacao.DORMINDO
        entra -> Animacao.CHEGADA
        beijando -> Animacao.BEIJO
        mimado || ensinando -> Animacao.CARINHO
        festejando -> Animacao.DANCAR
        comRecado -> Animacao.PARADO
        else -> reacao ?: mania ?: animacao
    }
    Box(
        Modifier.fillMaxSize()
            .graphicsLayer {
                translationY = -pulo.value * size.height * .11f
                if (entra) translationX = aMais(canto, vinda.value)
                compositingStrategy = if (noite() > 0) CompositingStrategy.Offscreen else CompositingStrategy.Auto
            }
            .drawWithContent {
                drawContent()
                if (noite() > 0) drawRect(Noite.copy(alpha = .38f * noite()), blendMode = BlendMode.SrcAtop)
            },
    ) {
        FilhoteAnimado(
            mostra, Modifier.fillMaxSize().donoDoOlhar(olhar), vestindo, vez, { olhar.onde },
            segurando = if (comRecado && !dormindo) "envelope" else null,
            // Dormindo, é só a orelha que sente.
            atencao = { if (dormindo) .5f * atencao.value else atencao.value },
            tempo = if (entra) ({ if (correndo) vinda.value.coerceAtMost(.999f) else 0f }) else null,
        ) { if (!entra) reacao = null }
    }

    // ---- dedo ----
    val tocou by rememberUpdatedState {
        if (aoTocar != null) {
            Sons.tocar(Som.TOQUE)
            aoTocar()
        } else {
            val esta = REACOES[vez % REACOES.size]
            Sons.tocar(if (esta == Animacao.LATIR) Som.LATIDO else Som.AU, volume = .8f)
            reacao = esta
            beijando = false
            // Tocado enquanto corre, ele acaba de chegar e então responde.
            if (!entra) vez++
        }
        tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
    }
    val fezCarinho by rememberUpdatedState(aoFazerCarinho)
    val podeBeijar by rememberUpdatedState(!dormindo && !comRecado && !ensinando)
    // Menor que o quadro, para as pontas vazias não roubarem o toque do que está em volta.
    Box(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth(LARGURA_DO_CORPO).fillMaxHeight(ALTURA_DO_CORPO)
            .semantics {
                contentDescription = descricao
                onClick("Fazer carinho") { fezCarinho(); true }
            }
            .pointerInput(Unit) {
                val passo = 24.dp.toPx()
                awaitEachGesture {
                    val dedo = awaitFirstDown()
                    encostou = true
                    val canto = Offset(size.width * (1 / LARGURA_DO_CORPO - 1) / 2, size.height * (1 / ALTURA_DO_CORPO - 1))
                    var onde = dedo.position
                    var andou = 0f
                    var desdeOUltimo = 0f
                    var mimos = 0
                    var ate = dedo.uptimeMillis

                    fun mimar() {
                        // De vez em quando ele responde, e nunca logo que a mão encosta.
                        if (++mimos > 4) Sons.tocar(Som.AU, volume = .4f, espera = 9_000)
                        tremor.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        soltarCoracao(onde + canto)
                    }

                    while (true) {
                        val evento = if (acariciando) awaitPointerEvent()
                        else withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) { awaitPointerEvent() }
                        // Dedo parado em cima dele também é carinho.
                        if (evento == null) {
                            acariciando = true
                            mimar()
                            continue
                        }
                        val agora = evento.changes.firstOrNull { it.id == dedo.id } ?: break
                        val passou = (agora.position - onde).getDistance()
                        onde = agora.position
                        ate = agora.uptimeMillis
                        andou += passou
                        desdeOUltimo += passou
                        if (!agora.pressed) {
                            if (!acariciando) tocou()
                            break
                        }
                        if (andou > viewConfiguration.touchSlop) acariciando = true
                        if (acariciando) agora.consume()
                        if (acariciando && desdeOUltimo > passo) {
                            desdeOUltimo = 0f
                            mimar()
                        }
                    }
                    encostou = false
                    if (acariciando) {
                        acariciando = false
                        fezCarinho()
                        if (podeBeijar && mereceBeijo(ate - dedo.uptimeMillis, ultimoBeijo?.let { ate - it })) {
                            ultimoBeijo = ate
                            beijando = true
                        }
                    }
                }
            },
    )

    CamadaDe(soltas, Modifier.fillMaxSize())
    if (ensinando) Spacer(
        Modifier.fillMaxSize().drawBehind { luva(dedoDaLicao(size)) },
    )
}

/** O barulho de cada mania e quantos ms depois do começo dela. */
private val BARULHOS = mapOf(
    Animacao.BOCEJAR to (Som.BOCEJO to 420L),
    Animacao.ESPIRRAR to (Som.ESPIRRO to (Manias.duracaoMs(Animacao.ESPIRRAR) * HORA_DO_ESPIRRO).toLong()),
    Animacao.SACUDIR to (Som.SACODE to 100L),
)

private const val LARGURA_DO_CORPO = .72f
private const val ALTURA_DO_CORPO = .86f
const val LICAO_MS = 3_400

/** Um compasso inteiro da dança. */
private const val FESTEJA_MS = 2_000L

/** Carinho de menos que isto é um agrado; daqui em diante ele se derrete. */
private const val CARINHO_COMPRIDO_MS = 2_500L

/** Beijo toda hora deixa de ser surpresa. */
private const val ENTRE_BEIJOS_MS = 90_000L

/** Se depois de um carinho de [duracaoMs] ele lambe a tela. [desdeOUltimoMs] é nulo se ele ainda não beijou ninguém. */
internal fun mereceBeijo(duracaoMs: Long, desdeOUltimoMs: Long?) =
    duracaoMs >= CARINHO_COMPRIDO_MS && (desdeOUltimoMs == null || desdeOUltimoMs >= ENTRE_BEIJOS_MS)

/** No relógio dos toques. Fica fora da tela, para sair da casa e voltar não render outro. */
internal var ultimoBeijo: Long? = null

/** O que ele corre além da conta da cena para nascer fora de uma tela larga. [canto] é o que falta, em pixels. */
private fun aMais(canto: Float, t: Float) = -canto.coerceAtLeast(0f) * (1 - t / CHEGADA_FREIA).coerceAtLeast(0f)

/** O pó que as patas levantam na freada. */
private fun Particulas.poeirinha(onde: DrawScope.() -> Offset) = repeat(3) { i ->
    val rumo = Random.nextFloat() * .5f + i * .28f
    var sai: Offset? = null
    soltar(420) { t ->
        val chao = sai ?: onde().also { sai = it }
        val p = chao + Offset(rumo * 60.dp.toPx() * t, -(10 + 26 * rumo).dp.toPx() * t)
        drawCircle(Color.White.copy(alpha = .55f * (1 - t)), (4 + 9 * t).dp.toPx(), p)
    }
}
