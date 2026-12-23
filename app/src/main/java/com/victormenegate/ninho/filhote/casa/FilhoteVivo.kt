package com.victormenegate.ninho.filhote.casa

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.arte.Ancora
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.arte.Pelicula
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

val Noite = Color(0xFF111A45)

private val REACOES = listOf(Animacao.LATIR, Animacao.PULO, Animacao.PATA)

/**
 * O filhote da casa: sombra, carinho com o dedo, reação ao toque, recado na boca e sono.
 * O modificador dá o tamanho do quadro, que é quadrado.
 */
@Composable
fun FilhoteVivo(
    animacao: Animacao,
    descricao: String,
    modifier: Modifier = Modifier,
    vestindo: Map<Lugar, String> = emptyMap(),
    dormindo: Boolean = false,
    comRecado: Boolean = false,
    /** Mostra um dedo de mentira passando nele. */
    ensinando: Boolean = false,
    /** De 0 a 1, o quanto a noite caiu. Lida só no desenho. */
    noite: () -> Float = { 0f },
    /** No lugar da reação dele ao toque curto. */
    aoTocar: (() -> Unit)? = null,
    aoFazerCarinho: () -> Unit = {},
) = BoxWithConstraints(modifier) {
    val lado = maxWidth
    val tremor = LocalHapticFeedback.current
    val coracao = painterResource(R.drawable.obj_coracao)
    val letras = rememberTextMeasurer()
    val letraDoSono = MaterialTheme.typography.displaySmall
    val soltas = remember { Particulas() }

    var acariciando by remember { mutableStateOf(false) }
    var mimado by remember { mutableStateOf(false) }
    var reacao by remember { mutableStateOf<Animacao?>(null) }
    var vez by remember { mutableIntStateOf(0) }

    LaunchedEffect(acariciando) {
        if (acariciando) mimado = true
        else if (mimado) {
            // Um carinho rápido também merece ser visto.
            delay(800)
            mimado = false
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
                val x = size.width * .64f + rumo.dp.toPx() * t + sin(t * 2 * PI.toFloat()) * 8.dp.toPx()
                val y = size.height * (.5f - .5f * t)
                scale(.6f + t * .8f, Offset(x, y)) {
                    drawText(letra, Color.White, Offset(x, y), alpha = (sin(t * PI.toFloat()) * 1.4f).coerceIn(0f, 1f))
                }
            }
            delay(750)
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
        tamanho.height * .38f,
    )
    LaunchedEffect(ensinando) {
        while (ensinando) {
            delay(330)
            soltarCoracao(dedoDaLicao(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())))
        }
    }

    // ---- desenho ----
    Spacer(
        Modifier.fillMaxSize().drawBehind {
            val aperto = 1 - .28f * pulo.value
            val sombra = Size(size.width * .82f * aperto, size.width * .13f * aperto)
            val meio = Offset(size.width / 2, size.height * (CHAO - .008f))
            scale(1f, sombra.height / sombra.width, meio) {
                drawCircle(
                    Brush.radialGradient(
                        0f to Color.Black.copy(alpha = .4f), .65f to Color.Black.copy(alpha = .24f), 1f to Color.Transparent,
                        center = meio, radius = sombra.width / 2,
                    ),
                    sombra.width / 2, meio,
                )
            }
        },
    )

    val mostra = when {
        dormindo -> Animacao.DORMINDO
        mimado || ensinando -> Animacao.CARINHO
        comRecado -> Animacao.PARADO
        else -> reacao ?: animacao
    }
    Box(
        Modifier.fillMaxSize()
            .graphicsLayer {
                translationY = -pulo.value * size.height * .11f
                compositingStrategy = if (noite() > 0) CompositingStrategy.Offscreen else CompositingStrategy.Auto
            }
            .drawWithContent {
                drawContent()
                if (noite() > 0) drawRect(Noite.copy(alpha = .38f * noite()), blendMode = BlendMode.SrcAtop)
            },
    ) {
        FilhoteAnimado(mostra, Modifier.fillMaxSize(), vestindo, vez) { reacao = null }
        if (comRecado && !dormindo) {
            val contexto = LocalContext.current
            val boca = remember(mostra) {
                (Pelicula.de(contexto.assets, mostra) ?: Pelicula.de(contexto.assets, Animacao.PARADO))?.boca(0) ?: Ancora(.5f, .62f, 0f, .2f)
            }
            val largura = lado * .3f
            Image(
                painterResource(R.drawable.obj_envelope), null,
                Modifier.offset(lado * boca.x - largura / 2, lado * boca.y - largura * .32f)
                    .size(largura)
                    .graphicsLayer { rotationZ = -7f + 9f * pulo.value },
            )
        }
    }

    // ---- dedo ----
    val tocou by rememberUpdatedState {
        if (aoTocar != null) aoTocar()
        else {
            reacao = REACOES[vez % REACOES.size]
            vez++
        }
        tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
    }
    val fezCarinho by rememberUpdatedState(aoFazerCarinho)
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
                    val canto = Offset(size.width * (1 / LARGURA_DO_CORPO - 1) / 2, size.height * (1 / ALTURA_DO_CORPO - 1))
                    var onde = dedo.position
                    var andou = 0f
                    var desdeOUltimo = 0f

                    fun mimar() {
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
                    if (acariciando) {
                        acariciando = false
                        fezCarinho()
                    }
                }
            },
    )

    CamadaDe(soltas, Modifier.fillMaxSize())
    if (ensinando) Spacer(
        Modifier.fillMaxSize().drawBehind {
            val dedo = dedoDaLicao(size)
            drawCircle(Color.White.copy(alpha = .55f), 24.dp.toPx(), dedo)
            drawCircle(Color.White, 24.dp.toPx(), dedo, style = Stroke(4.dp.toPx()))
        },
    )
}

private const val LARGURA_DO_CORPO = .72f
private const val ALTURA_DO_CORPO = .86f
const val LICAO_MS = 3_400
