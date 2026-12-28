package com.victormenegate.ninho.filhote.arte

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Path
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.tela.pecas.figuraDe
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay

enum class Animacao(val id: String) {
    PARADO("parado"), FELIZ("feliz"), TRISTE("triste"), DORMINDO("dormindo"), COMENDO("comendo"),
    CARINHO("carinho"), CORRENDO("correndo"), PULO("pulo"), SACUDIR("sacudir"), SENTAR("sentar"),
    PATA("pata"), DEITAR("deitar"), ROLAR("rolar"), LATIR("latir"), PUXAR("puxar"), EM_PE("em-pe"), SENTAR_DE_PE("sentar-de-pe"),
    FAREJANDO("farejando"), INDO("indo"), VINDO("vindo"),
    ESPIAR("espiar"), INCLINAR("inclinar"), BOCEJAR("bocejar"), COCAR("cocar"), LAMBER("lamber"), LINGUINHA("linguinha"),
    FUNGAR("fungar"), ESPREGUICAR("espreguicar"), ESPIRRAR("espirrar"), RODAR("rodar"), ORELHA("orelha"),
    DESCANSAR("descansar"), OFEGAR("ofegar"), SAPATEAR("sapatear"),
    CARETA("careta"), DANCAR("dancar"), PASSO_E("passo-e"), PASSO_D("passo-d"), PASSO_ALTO("passo-alto"),
}

/** Numa tela de 120 quadros por segundo ele se mexe a 60, que já é liso e gasta metade da bateria. */
private const val PASSO_NS = 10_000_000L

/** Em quantos segundos a pose antiga vira a nova quando a animação muda. Sem isso a cabeça pularia de lugar. */
private const val PASSAGEM = .2f

/** Onde ele pisa, em fração da altura do quadro, que é quadrado. */
const val CHAO = .92f

/** Meio da boca, em fração do quadro, com ele sentado de frente. */
val BOCA = Offset(.556f, .434f)

/** A que altura ficam o alto e o meio da cabeça dele sentado de frente, em fração do quadro. */
const val ALTO_DELE = .16f
const val CABECA_DELE = .35f

/** Acompanha a boca enquanto ele se mexe: passe um destes ao [FilhoteAnimado] e leia [onde] ao desenhar. */
class PontoDaBoca {
    var onde by mutableStateOf(BOCA)
        internal set
}

/**
 * O golden, em qualquer tamanho, desenhado na hora. [aoAcabar] só vale para as animações que não se
 * repetem; mude [vez] para tocar a mesma de novo. [olhar] diz para onde ele olha, de -1 a 1 em cada
 * eixo, e [rabo] quantos graus somar ao rabo: os dois são lidos a cada quadro. [segurando] é o objeto que ele
 * carrega na boca ("bolinha", "corda"). Com [trecho] ele fica indo e vindo só naquele pedaço da animação, sem
 * acabar: é como segura uma pose. Com [tempo] quem diz o ponto da volta, de 0 a 1, é quem chama: é como dança no passo
 * de uma música.
 */
@Composable
fun FilhoteAnimado(
    animacao: Animacao,
    modifier: Modifier = Modifier,
    vestindo: Map<Lugar, String> = emptyMap(),
    vez: Int = 0,
    olhar: () -> Offset = { Offset.Zero },
    segurando: String? = null,
    boca: PontoDaBoca? = null,
    rabo: () -> Float = { 0f },
    trecho: ClosedFloatingPointRange<Float>? = null,
    tempo: (() -> Float)? = null,
    aoAcabar: () -> Unit = {},
) {
    val contexto = LocalContext.current
    val cena = encenar(animacao)
    var t by remember(animacao, vez) { mutableFloatStateOf(trecho.em(0f)) }
    val acabou by rememberUpdatedState(aoAcabar)
    val compasso by rememberUpdatedState(tempo)
    val poses = remember { Corpo.entries.associateWith { Boneco.de(contexto, it).novaPose() } }
    // O corpo que está na tela, e como ele estava quando a animação mudou: é daí que a nova sai.
    val naTela = remember { arrayOfNulls<Corpo>(1) }
    val saida = remember(animacao, vez) {
        naTela[0]?.takeIf { ValueAnimator.areAnimatorsEnabled() }
            ?.let { it to Boneco.de(contexto, it).novaPose().apply { copiar(poses.getValue(it)) } }
    }
    var passou by remember(animacao, vez) { mutableFloatStateOf(if (saida == null) PASSAGEM else 0f) }
    fun posar(corpo: Corpo) = poses.getValue(corpo).apply {
        montar(cena, t, olhar())
        this["rabo"].graus += rabo()
        if (saida != null && passou < PASSAGEM) {
            if (saida.first == corpo) vir(saida.second, passou / PASSAGEM)
            // De um corpo para outro ele se encolhe e cresce de volta.
            else if (corpo == Corpo.FRENTE || corpo == Corpo.DEITADO) esmagar(.16f * (1 - passou / PASSAGEM))
        }
        naTela[0] = corpo
    }
    fun acharBoca() {
        if (boca == null) return
        val corpo = cena.corpo(t)
        boca.onde = Boneco.de(contexto, corpo).ponto(posar(corpo), "rosto", NA_BOCA.x, NA_BOCA.y)
    }
    LaunchedEffect(animacao, vez, boca, trecho) {
        if (!ValueAnimator.areAnimatorsEnabled()) {
            // Quem desligou as animações do celular vê a pose parada, mas a brincadeira segue no mesmo tempo.
            acharBoca()
            if (cena.volta || trecho != null) return@LaunchedEffect
            delay((cena.segundos * 1000).toLong())
            acabou()
            return@LaunchedEffect
        }
        val inicio = withFrameNanos { it }
        var ultimo = inicio
        while (true) {
            val agora = withFrameNanos { it }
            if (agora - ultimo < PASSO_NS) continue
            ultimo = agora
            val voltas = (agora - inicio) / 1e9f / cena.segundos
            if (trecho == null && !cena.volta && voltas >= 1f) break
            t = compasso?.invoke()?.mod(1f) ?: if (trecho == null) voltas % 1f else trecho.em(voltas)
            if (passou < PASSAGEM) passou = (agora - inicio) / 1e9f
            acharBoca()
        }
        t = 0f
        acabou()
    }
    val roupas = remember(vestindo, segurando) { Corpo.entries.associateWith { roupasDe(contexto, it, vestindo, segurando) } }

    Spacer(
        modifier.aspectRatio(1f).drawBehind {
            val corpo = cena.corpo(t)
            val pose = posar(corpo)
            drawIntoCanvas { Boneco.de(contexto, corpo).desenhar(it.nativeCanvas, size.width, pose, roupas.getValue(corpo)) }
        },
    )
}

/** Parte do meio, vai até uma ponta, volta e passa à outra. */
private fun ClosedFloatingPointRange<Float>?.em(voltas: Float): Float =
    if (this == null) 0f else (start + endInclusive) / 2 + (endInclusive - start) / 2 * sin(voltas * 2 * PI).toFloat()

/** Um quadro dele direto em [tela], num quadrado de [lado] a partir do canto. O chapéu e o pulo podem passar do quadrado. */
fun desenharFilhote(
    contexto: Context,
    tela: Canvas,
    animacao: Animacao,
    vestindo: Map<Lugar, String>,
    lado: Float,
    t: Float = 0f,
    segurando: String? = null,
) {
    val cena = encenar(animacao)
    val corpo = cena.corpo(t)
    val boneco = Boneco.de(contexto, corpo)
    val pose = boneco.novaPose().apply { montar(cena, t, Offset.Zero) }
    boneco.desenhar(tela, lado, pose, roupasDe(contexto, corpo, vestindo, segurando))
}

/** Um quadro parado, para widget e aviso. */
fun retratoDoFilhote(
    contexto: Context,
    animacao: Animacao,
    vestindo: Map<Lugar, String>,
    lado: Int,
    t: Float = 0f,
    segurando: String? = null,
): Bitmap = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888).also {
    val tela = Canvas(it)
    // Com chapéu ele fica um pouco menor, com os pés no mesmo lugar, para o alto caber no quadro.
    if (vestindo[Lugar.CABECA] in ALTOS) tela.scale(.86f, .86f, lado / 2f, lado * CHAO)
    desenharFilhote(contexto, tela, animacao, vestindo, lado.toFloat(), t, segurando)
}

private fun Pose.montar(cena: Encenacao, t: Float, olhar: Offset) {
    repousar()
    cena.posar(this, t)
    val x = olhar.x.coerceIn(-1f, 1f)
    val y = olhar.y.coerceIn(-1f, 1f)
    for (pupila in PUPILAS) {
        this[pupila].x += 6 * x
        this[pupila].y += 6 * y
    }
    this["rosto"].x += 5 * x
    this["rosto"].y += 4 * y
    this["cabeca"].graus += 4 * x
    // De costas não há olhos: quem mostra o rumo é a cabeça toda.
    this["nuca"].x += 24 * x
    this["nuca"].y += 36 * y
}

internal val PUPILAS = arrayOf("pupila_e", "pupila_d")

private class Caimento(val x: Float, val y: Float, val largura: Float, val graus: Float = 0f)

/** Entre os dentes, na cabeça em pé. */
private val NA_BOCA = Offset(384f, 274f)
private val NA_BOCA_LARGURA = mapOf("envelope" to 172f, "corda" to 230f)

/** Medidas na cabeça em pé; servem para todos os corpos. De costas é a mesma cabeça, com o lado trocado. */
private val NA_CABECA = mapOf(
    "flor" to Caimento(286f, 92f, 96f, -14f),
    "laco" to Caimento(430f, 84f, 132f, 14f),
    "festa" to Caimento(372f, 14f, 156f, 3f),
    "gorro" to Caimento(364f, 34f, 262f),
    "coroa" to Caimento(366f, 40f, 170f),
    "oculos" to Caimento(362f, 172f, 200f),
)

private val ALTOS = setOf("festa", "gorro", "coroa")

/** O que só se vê de frente: a volta da gravata some no pelo da nuca. */
private val SO_DE_FRENTE = setOf("oculos", "gravata")
private const val MEIO_DA_CABECA = 361f

/** Onde o [retratoDoFilhote] começa, em fração do quadro: com chapéu alto ele o ocupa inteiro. */
fun altoDele(vestindo: Map<Lugar, String>) = if (vestindo[Lugar.CABECA] in ALTOS) 0f else ALTO_DELE

private val NO_PESCOCO = mapOf(
    Corpo.FRENTE to Caimento(342f, 350f, 290f),
    Corpo.PERFIL to Caimento(536f, 428f, 240f, -10f),
    Corpo.DEITADO to Caimento(388f, 592f, 290f),
    Corpo.COSTAS to Caimento(335f, 419f, 250f),
    Corpo.VINDO to Caimento(335f, 420f, 262f),
)

/**
 * De costas só se vê a volta do pescoço: a ponta do lenço e a do cachecol caem no peito. Até que altura da imagem vai
 * a volta, nos lados e no meio.
 */
private val VOLTA = mapOf("bandana-azul" to (.22f to .345f), "bandana-roxa" to (.22f to .345f), "cachecol" to (.45f to .53f))

private fun soAVolta(item: String, imagem: Bitmap): Path? {
    val (lados, meio) = VOLTA[item] ?: return null
    val largura = imagem.width.toFloat()
    val altura = imagem.height
    return Path().apply {
        lineTo(largura, 0f)
        lineTo(largura, altura * lados)
        quadTo(largura / 2, altura * (2 * meio - lados), 0f, altura * lados)
        close()
    }
}

private val imagens = HashMap<String, Bitmap>()

private fun imagemDe(contexto: Context, item: String) = synchronized(imagens) {
    imagens.getOrPut(item) {
        BitmapFactory.decodeResource(
            contexto.resources,
            figuraDe(contexto, "obj_" + item.replace('-', '_')),
            BitmapFactory.Options().apply { inScaled = false },
            // Sem densidade, o Canvas de um widget não estica a roupa por conta própria.
        ).apply { density = Bitmap.DENSITY_NONE }
    }
}

private fun roupasDe(contexto: Context, corpo: Corpo, vestindo: Map<Lugar, String>, segurando: String?): List<RoupaPosta> = buildList {
    val deCostas = corpo == Corpo.COSTAS
    for ((lugar, item) in vestindo) {
        if (deCostas && item in SO_DE_FRENTE) continue
        val imagem = imagemDe(contexto, item)
        if (lugar == Lugar.PESCOCO) {
            NO_PESCOCO.getValue(corpo).run { add(RoupaPosta(imagem, "tronco", x, y, largura, graus, if (deCostas) soAVolta(item, imagem) else null)) }
            continue
        }
        val c = NA_CABECA[item] ?: Caimento(366f, 70f, 180f)
        add(RoupaPosta(imagem, "cabeca", if (deCostas) 2 * MEIO_DA_CABECA - c.x else c.x, c.y, c.largura, if (deCostas) -c.graus else c.graus))
    }
    if (segurando != null && !deCostas) add(RoupaPosta(imagemDe(contexto, segurando), "rosto", NA_BOCA.x, NA_BOCA.y, NA_BOCA_LARGURA[segurando] ?: 116f, 0f))
}
