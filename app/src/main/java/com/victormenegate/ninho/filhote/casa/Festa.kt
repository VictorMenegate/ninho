package com.victormenegate.ninho.filhote.casa

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Creme
import com.victormenegate.ninho.tela.Folha
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.RelogioClaro
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.tomSubindo
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Para onde voa cada prêmio. Sem o alvo na tela, o prêmio sobe e some. */
enum class AlvoDaFesta(@DrawableRes internal val figura: Int, internal val som: Som) {
    OSSINHOS(R.drawable.obj_ossinho, Som.OSSINHO),
    NIVEL(R.drawable.obj_estrela, Som.ESTRELA),
}

/**
 * Comemora um cuidado em qualquer tela: ossinhos e estrelas voam para os contadores marcados com
 * [alvoDaFesta], e subir de nível abre a festa. Ponha [CamadaDaFesta] por cima de tudo.
 */
@Stable
class Festa internal constructor(private val figuras: Map<AlvoDaFesta, Painter>, private val densidade: Density) {
    internal val particulas = Particulas()
    internal val alvos = mutableMapOf<AlvoDaFesta, Offset>()
    internal val chegadas = AlvoDaFesta.entries.associateWith { mutableIntStateOf(0) }
    internal var camada = Offset.Zero
    internal var subiuPara by mutableStateOf<Int?>(null)

    /**
     * [nivelAntes] é o nível de antes de chamar o servidor. [de] é o ponto de partida, em
     * coordenadas da raiz (`positionInRoot`); sem ele, sai do meio da camada. [calada] é para o prêmio que
     * veio do que a outra pessoa fez.
     */
    fun comemorar(premio: Premio, nivelAntes: Int, de: Offset = Offset.Unspecified, calada: Boolean = false) {
        val comOssinhos = premio.ossinhos > 0
        if (comOssinhos && !calada) Sons.tocar(Som.PREMIO)
        // Chegando juntos, só os ossinhos tilintam.
        if (premio.xp > 0) voar(AlvoDaFesta.NIVEL, (premio.xp / 2).coerceIn(1, 5), de, calada || comOssinhos)
        voar(AlvoDaFesta.OSSINHOS, premio.ossinhos.coerceAtMost(12), de, calada)
        // A festa espera as estrelas encherem a barra.
        if (premio.subiu) particulas.soltar(VOO_MS + 350, aoAcabar = {
            subiuPara = nivelAntes + 1
            Sons.tocar(Som.NIVEL)
        }) {}
    }

    private fun voar(alvo: AlvoDaFesta, quantos: Int, de: Offset, calada: Boolean) = repeat(quantos) { i ->
        val angulo = (i + Random.nextFloat()) / quantos * 2 * PI.toFloat()
        val raio = with(densidade) { Random.nextInt(44, 92).dp.toPx() }
        val giro = Random.nextInt(-40, 40).toFloat()
        particulas.soltar(VOO_MS, i * 70L, aoAcabar = {
            chegadas.getValue(alvo).intValue++
            // Um sim, um não: colados, dez viram um chiado. E a música do nível toca sozinha.
            if (!calada && subiuPara == null) Sons.tocar(alvo.som, tomSubindo(i, quantos), .45f, espera = 130)
        }) { t ->
            val origem = if (de.isSpecified) de - camada else center
            val espalhado = origem + Offset(cos(angulo), sin(angulo)) * raio
            val grande = 38.dp.toPx()
            if (t < ABRE) {
                val abre = FastOutSlowInEasing.transform(t / ABRE)
                desenharFigura(figuras.getValue(alvo), lerp(origem, espalhado, abre), grande * (.5f + .5f * abre), giro * abre)
                return@soltar
            }
            val vai = FastOutLinearInEasing.transform((t - ABRE) / (1 - ABRE))
            val destino = alvos[alvo]?.minus(camada)
            if (destino == null) {
                desenharFigura(figuras.getValue(alvo), espalhado - Offset(0f, vai * 130.dp.toPx()), grande, giro, 1 - vai)
            } else {
                // Curva para fora: em linha reta todas as figuras andariam coladas.
                val meio = lerp(espalhado, destino, .4f) + Offset(cos(angulo) * 70.dp.toPx(), 0f)
                val ponto = lerp(lerp(espalhado, meio, vai), lerp(meio, destino, vai), vai)
                desenharFigura(figuras.getValue(alvo), ponto, grande * (1 - .4f * vai), giro * (1 - vai))
            }
        }
    }

    private companion object {
        const val VOO_MS = 950L
        const val ABRE = .36f
    }
}

@Composable
fun lembrarFesta(): Festa {
    val densidade = LocalDensity.current
    val figuras = AlvoDaFesta.entries.associateWith { painterResource(it.figura) }
    return remember(densidade) { Festa(figuras, densidade) }
}

/** Marca o contador que recebe o prêmio; ele pula a cada figura que chega. */
@Composable
fun Modifier.alvoDaFesta(festa: Festa, alvo: AlvoDaFesta): Modifier {
    val pulo = remember { Animatable(1f) }
    val chegadas = festa.chegadas.getValue(alvo).intValue
    LaunchedEffect(chegadas) {
        if (chegadas > 0) {
            pulo.snapTo(1.22f)
            pulo.animateTo(1f, spring(dampingRatio = .4f, stiffness = 500f))
        }
    }
    return onGloballyPositioned { festa.alvos[alvo] = it.boundsInRoot().center }
        .graphicsLayer { scaleX = pulo.value; scaleY = pulo.value }
}

@Composable
fun CamadaDaFesta(festa: Festa, modifier: Modifier = Modifier, vestindo: Map<Lugar, String> = emptyMap()) =
    Box(modifier.fillMaxSize().onGloballyPositioned { festa.camada = it.positionInRoot() }) {
        CamadaDe(festa.particulas, Modifier.fillMaxSize())
        AnimatedContent(
            festa.subiuPara,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(160)) },
            label = "festa",
        ) { nivel -> if (nivel != null) SubiuDeNivel(nivel, vestindo) { festa.subiuPara = null } }
    }

@Composable
fun SubiuDeNivel(nivel: Int, vestindo: Map<Lugar, String>, aoFechar: () -> Unit) {
    val contexto = LocalContext.current
    RelogioClaro()
    val truque = remember(nivel) { Contrato.de(contexto).truques.firstOrNull { it.nivel == nivel } }
    val giro by rememberInfiniteTransition(label = "raios")
        .animateFloat(0f, 360f, infiniteRepeatable(tween(48_000, easing = LinearEasing)), label = "giro")
    val entrada = remember { Animatable(.9f) }
    LaunchedEffect(Unit) { entrada.animateTo(1f, spring(dampingRatio = .45f, stiffness = 320f)) }
    BackHandler(onBack = aoFechar)

    val cor = paleta
    Box(
        Modifier.fillMaxSize()
            .background(cor.forte.face)
            // Segura os toques: a tela de baixo não pode reagir durante a festa.
            .pointerInput(Unit) { detectTapGestures {} },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(24.dp).graphicsLayer { scaleX = entrada.value; scaleY = entrada.value },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            var vez by remember { mutableIntStateOf(0) }
            FilhoteAnimado(
                Animacao.PULO,
                Modifier.size(320.dp).drawBehind { rotate(giro, center) { raios(Color.White.copy(alpha = .13f)) } },
                vestindo, vez,
            ) { vez++ }
            Text("Nível $nivel!", style = MaterialTheme.typography.displayLarge, color = Color.White, textAlign = TextAlign.Center)
            if (truque != null) Etiqueta("Novo truque: ${truque.nome}", cor = Color.White, corDoTexto = cor.tinta, icone = R.drawable.obj_estrela)
            BotaoGordo("Oba!", aoFechar, Modifier.padding(top = 22.dp).widthIn(min = 200.dp), Mel)
        }
        Confete(Modifier.fillMaxSize())
    }
}

private fun DrawScope.raios(cor: Color) {
    // Passa das bordas da tela: os raios saem dele, não do quadro dele.
    val longe = size.maxDimension * 4
    val fatia = 2 * PI.toFloat() / 16
    repeat(8) { i ->
        val a = i * 2 * fatia
        val caminho = Path().apply {
            moveTo(center.x, center.y)
            lineTo(center.x + cos(a) * longe, center.y + sin(a) * longe)
            lineTo(center.x + cos(a + fatia) * longe, center.y + sin(a + fatia) * longe)
            close()
        }
        drawPath(caminho, cor)
    }
}

private val CORES_DO_CONFETE = listOf(Mel.face, Coral.face, Folha.face, Paleta.AZUL.macio, Paleta.ROXO.macio, Creme)

/** Papel picado caindo sem parar. */
@Composable
fun Confete(modifier: Modifier = Modifier, quantos: Int = 46) {
    class Papelzinho(val x: Float, val y: Float, val voltas: Int, val cor: Color, val fase: Float, val lado: Float)

    val papeis = remember(quantos) {
        val sorte = Random(quantos)
        List(quantos) {
            Papelzinho(
                sorte.nextFloat(), sorte.nextFloat(),
                // Voltas inteiras, para o laço da animação fechar sem salto.
                1 + sorte.nextInt(2), CORES_DO_CONFETE[it % CORES_DO_CONFETE.size], sorte.nextFloat(), .7f + sorte.nextFloat() * .6f,
            )
        }
    }
    val tempo by rememberInfiniteTransition(label = "confete").animateFloat(
        0f, 1f, infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "queda",
    )
    Spacer(
        modifier.drawBehind {
            val sobra = 24.dp.toPx()
            for (p in papeis) {
                val angulo = (tempo * 3 + p.fase) * 2 * PI.toFloat()
                val y = (p.y + tempo * p.voltas) % 1f * (size.height + 2 * sobra) - sobra
                val x = p.x * size.width + sin(angulo) * 14.dp.toPx()
                val lado = 11.dp.toPx() * p.lado
                // A altura encolhe com o ângulo: o papel parece virar no ar.
                val alto = lado * (.25f + .75f * abs(cos(angulo)))
                rotate(p.fase * 360 + tempo * 360 * p.voltas, Offset(x, y)) {
                    drawRect(p.cor, Offset(x - lado / 2, y - alto / 2), Size(lado, alto))
                }
            }
        },
    )
}
