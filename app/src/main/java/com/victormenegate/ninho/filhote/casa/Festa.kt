package com.victormenegate.ninho.filhote.casa

import android.animation.ValueAnimator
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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Abre
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.abreNo
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FESTA_CAI
import com.victormenegate.ninho.filhote.arte.FESTA_SALTA
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.arte.NO_CHAO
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
import com.victormenegate.ninho.tela.pecas.figura
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.tomSubindo
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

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

    /** O que veio com o nível novo, enquanto a festa dele não fecha. */
    internal var subiu by mutableStateOf<Subida?>(null)

    /** Quantas festas já fecharam: em casa ele ainda comemora um pouco depois de cada uma. */
    var fechadas by mutableIntStateOf(0)
        private set

    internal fun fechar() {
        subiu = null
        fechadas++
    }

    /** Enquanto uma partida corre o nível novo espera o fim dela: a festa por cima esconderia o jogo sem pará-lo. */
    internal var segura by mutableStateOf(false)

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
        if (premio.subiu) particulas.soltar(VOO_MS + 350, aoAcabar = { subiu = Subida(maxOf(premio.nivel, nivelAntes + 1), premio.doNivel) }) {}
    }

    private fun voar(alvo: AlvoDaFesta, quantos: Int, de: Offset, calada: Boolean) = repeat(quantos) { i ->
        val angulo = (i + Random.nextFloat()) / quantos * 2 * PI.toFloat()
        val raio = with(densidade) { Random.nextInt(44, 92).dp.toPx() }
        val giro = Random.nextInt(-40, 40).toFloat()
        particulas.soltar(VOO_MS, i * 70L, aoAcabar = {
            chegadas.getValue(alvo).intValue++
            // Um sim, um não: colados, dez viram um chiado. E a música do nível toca sozinha.
            if (!calada && subiu == null) Sons.tocar(alvo.som, tomSubindo(i, quantos), .45f, espera = 130)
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
    val figuras = AlvoDaFesta.entries.associateWith { pintura(it.figura) }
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
        val subiu = festa.subiu.takeIf { !festa.segura }
        LaunchedEffect(subiu) {
            if (subiu == null) return@LaunchedEffect
            delay(MUSICA_MS)
            Sons.tocar(Som.NIVEL)
        }
        AnimatedContent(
            subiu,
            // Sem ocupar a tela desde já, o cartão cresceria do canto enquanto aparece.
            Modifier.fillMaxSize(),
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(160)) },
            label = "festa",
        ) { nova -> if (nova != null) SubiuDeNivel(nova, vestindo, festa::fechar) }
    }

/** O acorde forte da música vem [ACORDE] segundos depois das três notas que o anunciam: é nele que ele salta. */
private const val ACORDE = .32f
private const val MUSICA_MS = ((FESTA_SALTA - ACORDE) * 1_000).toLong()

/** O [nivel] a que ele chegou e os [ossinhos] que cada um ganha por isso. */
data class Subida(val nivel: Int, val ossinhos: Int)

@Composable
fun SubiuDeNivel(subida: Subida, vestindo: Map<Lugar, String>, aoFechar: () -> Unit) {
    val contexto = LocalContext.current
    val abre = remember(subida.nivel) { Contrato.de(contexto).abreNo(subida.nivel) }
    CenaDeFesta(Animacao.FESTA, vestindo, aoFechar, estouroMs = (FESTA_CAI * 1_000).toLong()) {
        Text("Nível ${subida.nivel}!", style = MaterialTheme.typography.displayLarge, color = Color.White, textAlign = TextAlign.Center)
        if (subida.ossinhos > 0) Etiqueta("+${subida.ossinhos} para cada", cor = Color.White, icone = R.drawable.obj_ossinho)
        for (a in abre) when (a) {
            is Abre.UmTruque -> Etiqueta("Novo truque: ${a.truque.nome}", cor = Color.White, icone = R.drawable.obj_estrela)
            is Abre.UmLugar -> Etiqueta("Novo lugar: ${a.lugar.nome}", cor = Color.White, icone = R.drawable.obj_casinha)
            is Abre.UmPresente -> Etiqueta("Presente: ${a.item.nome}", cor = Color.White, icone = figura(a.item.figura))
            is Abre.NaLoja -> Etiqueta("Na loja: ${a.item.nome}", cor = Color.White, icone = figura(a.item.figura))
        }
    }
}

/**
 * A tela inteira na cor da pessoa, com ele grande sobre raios repetindo [animacao], o que se festeja e a saída. Com
 * [estouroMs] o confete espera até lá, e estoura dos pés dele junto com estrelas: é a hora em que ele cai no chão.
 */
@Composable
internal fun CenaDeFesta(
    animacao: Animacao,
    vestindo: Map<Lugar, String>,
    aoFechar: () -> Unit,
    /** Respiro entre uma vez e outra da animação. */
    pausaMs: Long = 0,
    estouroMs: Long = 0,
    dizendo: @Composable ColumnScope.() -> Unit,
) {
    RelogioClaro()
    val giro by rememberInfiniteTransition(label = "raios")
        .animateFloat(0f, 360f, infiniteRepeatable(tween(48_000, easing = LinearEasing)), label = "giro")
    val entrada = remember { Animatable(.9f) }
    LaunchedEffect(Unit) { entrada.animateTo(1f, spring(dampingRatio = .45f, stiffness = 320f)) }
    BackHandler(onBack = aoFechar)
    val soltas = remember { Particulas() }
    val estrela = pintura(R.drawable.obj_estrela)
    var caiu by remember { mutableStateOf(estouroMs == 0L) }
    val baque = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (caiu) return@LaunchedEffect
        delay(estouroMs)
        caiu = true
        if (!ValueAnimator.areAnimatorsEnabled()) return@LaunchedEffect
        soltas.estouro(estrela)
        baque.snapTo(1f)
        baque.animateTo(0f, spring(dampingRatio = .35f, stiffness = 380f))
    }

    Box(
        Modifier.fillMaxSize()
            .background(paleta.forte.face)
            // Segura os toques: a tela de baixo não pode reagir durante a festa.
            .pointerInput(Unit) { detectTapGestures {} },
        contentAlignment = Alignment.Center,
    ) {
        if (caiu) Confete(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxWidth().systemBarsPadding().padding(24.dp).graphicsLayer { scaleX = entrada.value; scaleY = entrada.value },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            var vez by remember { mutableIntStateOf(0) }
            var acabou by remember { mutableIntStateOf(0) }
            LaunchedEffect(acabou) {
                delay(pausaMs)
                vez = acabou
            }
            Box(
                // Quem encolhe em tela baixa é ele: o botão precisa caber inteiro.
                Modifier.weight(1f, fill = false).widthIn(max = 320.dp).aspectRatio(1f).drawWithCache {
                    // Passa das bordas da tela: os raios saem dele, não do quadro dele.
                    val raios = raios(size.center, size.maxDimension * 4)
                    onDrawBehind { rotate(giro) { drawPath(raios, Color.White, alpha = (.13f + .16f * baque.value).coerceIn(0f, 1f)) } }
                },
            ) {
                CamadaDe(soltas, Modifier.matchParentSize())
                FilhoteAnimado(animacao, Modifier.matchParentSize(), vestindo, vez, chao = NO_CHAO) { acabou++ }
            }
            Column(
                // O que se festeja leva o baque da queda dele.
                Modifier.graphicsLayer { scaleX = 1 + .16f * baque.value; scaleY = scaleX },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                content = dizendo,
            )
            BotaoGordo("Oba!", aoFechar, Modifier.padding(top = 22.dp).widthIn(min = 200.dp), Mel)
        }
    }
}

/** Estrelas e papel picado que espirram [de] um ponto, em leque, sobem e caem. Sem ele, saem dos pés do filhote. */
internal fun Particulas.estouro(estrela: Painter, forca: Float = 1f, de: DrawScope.() -> Offset = { Offset(size.width / 2, size.height * (CHAO - .04f)) }) = repeat(34) { i ->
    val rumo = ((i + Random.nextFloat()) / 34 - .5f) * 2.7f
    val pulo = forca * (520 + Random.nextInt(360))
    val lado = 13 + Random.nextInt(9)
    val giro = Random.nextInt(-360, 360).toFloat()
    val cor = CORES_DO_CONFETE[i % CORES_DO_CONFETE.size]
    val vida = 1_100L + Random.nextInt(500)
    soltar(vida) { t ->
        val s = t * vida / 1_000
        val p = de() + Offset(sin(rumo) * pulo * s * (1 - .3f * t), -cos(rumo) * pulo * s + 640 * s * s) * density
        val alfa = ((1 - t) * 3).coerceAtMost(1f)
        if (i % 3 == 0) desenharFigura(estrela, p, lado * 2.2f * density * (.5f + 4 * t).coerceAtMost(1f), giro * t, alfa)
        else rotate(giro * t, p) {
            val alto = lado * density * (.3f + .7f * abs(cos(t * 9 + i)))
            drawRect(cor, Offset(p.x - lado * density / 2, p.y - alto / 2), Size(lado * density, alto), alfa)
        }
    }
}

/** Oito fatias de luz saindo do [meio]. */
internal fun raios(meio: Offset, longe: Float) = Path().apply {
    val fatia = PI.toFloat() / 8
    repeat(8) { i ->
        val a = i * 2 * fatia
        moveTo(meio.x, meio.y)
        lineTo(meio.x + cos(a) * longe, meio.y + sin(a) * longe)
        lineTo(meio.x + cos(a + fatia) * longe, meio.y + sin(a + fatia) * longe)
        close()
    }
}

private val CORES_DO_CONFETE = listOf(Mel.face, Coral.face, Folha.face, Paleta.AZUL.macio, Paleta.ROXO.macio, Creme)
private const val QUEDA_MS = 3_400

/**
 * Papel picado: cai uma vez e some. Fica atrás dos irmãos, em qualquer ordem que seja chamado, para nunca tapar o que
 * se lê e se toca; por isso o fundo da tela tem de ser do pai, e não de um irmão.
 */
@Composable
fun Confete(modifier: Modifier = Modifier, quantos: Int = 60) {
    class Papelzinho(val x: Float, val sai: Float, val dura: Float, val cor: Color, val fase: Float, val lado: Float)

    val papeis = remember(quantos) {
        val sorte = Random(quantos)
        List(quantos) {
            Papelzinho(
                sorte.nextFloat(), sorte.nextFloat() * .42f, .44f + sorte.nextFloat() * .14f,
                CORES_DO_CONFETE[it % CORES_DO_CONFETE.size], sorte.nextFloat(), .7f + sorte.nextFloat() * .6f,
            )
        }
    }
    val tempo = remember { Animatable(0f) }
    LaunchedEffect(Unit) { tempo.animateTo(1f, tween(QUEDA_MS, easing = LinearEasing)) }
    Spacer(
        modifier.zIndex(-1f).drawBehind {
            val sobra = 24.dp.toPx()
            for (p in papeis) {
                val caiu = (tempo.value - p.sai) / p.dura
                if (caiu <= 0f || caiu >= 1f) continue
                val angulo = (caiu * 2 + p.fase) * 2 * PI.toFloat()
                val y = caiu * (size.height + 2 * sobra) - sobra
                val x = p.x * size.width + sin(angulo) * 14.dp.toPx()
                val lado = 11.dp.toPx() * p.lado
                // A altura encolhe com o ângulo: o papel parece virar no ar.
                val alto = lado * (.25f + .75f * abs(cos(angulo)))
                rotate((p.fase + caiu) * 360, Offset(x, y)) {
                    drawRect(p.cor, Offset(x - lado / 2, y - alto / 2), Size(lado, alto))
                }
            }
        },
    )
}
