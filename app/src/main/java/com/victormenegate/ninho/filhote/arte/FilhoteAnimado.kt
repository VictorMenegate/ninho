package com.victormenegate.ninho.filhote.arte

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.Rect
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import androidx.core.graphics.withTranslation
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
    CHAMAR("chamar"), CARETA("careta"), DANCAR("dancar"), PASSO_E("passo-e"), PASSO_D("passo-d"), PASSO_ALTO("passo-alto"),
    FESTA("festa"), VITORIA("vitoria"), DESFILAR("desfilar"), BEIJO("beijo"), CHEGADA("chegada"),
    REVERENCIA("reverencia"), TOCA("toca"), BAILAR("bailar"), PASSARELA("passarela"),
}

/** Numa tela de 120 quadros por segundo ele se mexe a 60, que já é liso e gasta metade da bateria. */
private const val PASSO_NS = 10_000_000L

/** Em quantos segundos a pose antiga vira a nova quando a animação muda. Sem isso a cabeça pularia de lugar. */
internal const val PASSAGEM = .24f

/** Do carinho ele volta devagar: a mão foi embora, mas ainda está bom. */
private const val PASSAGEM_DO_CARINHO = .55f

/** Os olhos mudam sempre depressa, senão a pálpebra fica a meio caminho e ele parece bravo. */
private const val PISCADA = .16f

/** O que fica de um quadro para o outro. Nasce uma vez só: a cada quadro nada é criado. */
private class NaTela(contexto: Context) {
    val bonecos = Array(Corpo.entries.size) { Boneco.de(contexto, Corpo.entries[it]) }

    /** A pose que a encenação pede, e ela com o balanço das molas por cima, que é a que se vê. */
    val puras = Array(bonecos.size) { bonecos[it].novaPose() }
    val vistas = Array(bonecos.size) { bonecos[it].novaPose() }
    val molas = Molas()

    /** O corpo que está na tela e o que ele faz. */
    var corpo: Corpo? = null
    var fazendo: Animacao? = null

    /** Em que ponto de parado ele estava. Entre uma coisa e outra ele retoma dali, em vez de repetir sempre o mesmo começo. */
    var parado = 0f
}

/** Como ele estava quando a animação mudou: é daí que a nova sai. Se ela é de outro corpo, ele [vira]. */
private class Saida(val corpo: Corpo, val pose: Pose, val vira: Boolean, fazia: Animacao?) {
    val dura = if (vira) VIRA_ANTES + VIRA_DEPOIS else if (fazia == Animacao.CARINHO) PASSAGEM_DO_CARINHO else PASSAGEM
}

/** Onde ele pisa, em fração da altura do quadro, que é quadrado. */
const val CHAO = .92f

/** Com as patas no lugar, sem ninguém o erguer. */
val NO_CHAO: () -> Float = { 0f }

/** Meio da boca, em fração do quadro, com ele sentado de frente. */
val BOCA = Offset(.521f, .505f)

/** A que altura ficam o alto e o meio da cabeça dele sentado de frente, em fração do quadro. */
const val ALTO_DELE = .222f
const val CABECA_DELE = .406f

/** O que ele está fazendo, para os testes saberem o que a tela mostra. */
val Fazendo = SemanticsPropertyKey<Animacao>("Fazendo")

/** Acompanha a boca enquanto ele se mexe: passe um destes ao [FilhoteAnimado] e leia [onde] ao desenhar. */
class PontoDaBoca {
    var onde by mutableStateOf(BOCA)
        internal set
}

/**
 * O golden, em qualquer tamanho, desenhado na hora. [aoAcabar] só vale para as animações que não se
 * repetem; mude [vez] para tocar a mesma de novo. [olhar] diz para onde ele olha, de -1 a 1 em cada
 * eixo, [rabo] quantos graus somar ao rabo e [atencao], de 0 a 1, o quanto ele percebeu alguém: os três são lidos a cada
 * quadro. [segurando] é o objeto que ele carrega na boca ("bolinha", "corda"). Com [trecho] ele fica indo e vindo só
 * naquele pedaço da animação, sem acabar: é como segura uma pose. Com [tempo] quem diz o ponto da volta, de 0 a 1, é quem
 * chama: é como dança no passo de uma música. Com [chao] ele pisa em algum lugar e faz sombra: use [NO_CHAO] ou, se quem
 * chama o ergue do chão, diga quanto, em fração do quadro.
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
    atencao: () -> Float = { 0f },
    trecho: ClosedFloatingPointRange<Float>? = null,
    tempo: (() -> Float)? = null,
    chao: (() -> Float)? = null,
    aoAcabar: () -> Unit = {},
) {
    val contexto = LocalContext.current
    val cena = encenar(animacao)
    val naTela = remember { NaTela(contexto) }
    val comeca = remember(animacao, vez, trecho) {
        if (animacao == Animacao.PARADO) naTela.parado
        else if (trecho == null && !ValueAnimator.areAnimatorsEnabled()) cena.parada
        else trecho.em(0f)
    }
    var t by remember(animacao, vez) { mutableFloatStateOf(comeca) }
    val acabou by rememberUpdatedState(aoAcabar)
    val compasso by rememberUpdatedState(tempo)
    val saida = remember(animacao, vez) {
        naTela.corpo?.takeIf { ValueAnimator.areAnimatorsEnabled() && !cena.deFora }?.let {
            val como = naTela.bonecos[it.ordinal].novaPose().apply { copiar(naTela.puras[it.ordinal]) }
            Saida(it, como, vira = it != cena.corpo(comeca), naTela.fazendo)
        }.also { naTela.fazendo = animacao }
    }
    var passou by remember(animacao, vez) { mutableFloatStateOf(0f) }

    /** Põe a pose de agora e diz de que corpo ela é. Quando a nova é de outro corpo, ainda é o antigo que começa a virar. */
    fun posar(): Corpo {
        val entra = cena.corpo(t)
        val nova = naTela.puras[entra.ordinal]
        nova.montar(cena, t, olhar())
        nova["rabo"].graus += rabo()
        nova.atentar(atencao())
        naTela.corpo = entra
        if (saida == null || passou >= saida.dura) return entra
        if (!saida.vira && saida.corpo == entra) nova.vir(saida.pose, rampa(passou, 0f, saida.dura), rampa(passou, 0f, PISCADA))
        // Quando a troca de corpo é da própria animação, é ela que vira.
        if (!saida.vira || saida.corpo == entra) return entra
        val s = passou - VIRA_ANTES
        if (s >= 0) {
            nova.encontrar(saida.pose, encontro(s))
            nova.virar(entra, saida.corpo, s)
            return entra
        }
        with(naTela.puras[saida.corpo.ordinal]) {
            copiar(saida.pose)
            encontrar(nova, encontro(s))
            virar(saida.corpo, entra, s)
        }
        naTela.corpo = saida.corpo
        return saida.corpo
    }

    /** A pose de agora com o balanço das molas por cima. */
    fun vista(corpo: Corpo) = naTela.vistas[corpo.ordinal].apply {
        copiar(naTela.puras[corpo.ordinal])
        naTela.molas.balancar(this)
    }
    fun acharBoca(corpo: Corpo) {
        // De costas não há rosto: a boca fica do outro lado da cabeça.
        val osso = if (corpo == Corpo.COSTAS) "cabeca" else "rosto"
        if (boca != null) boca.onde = naTela.bonecos[corpo.ordinal].ponto(vista(corpo), osso, meioDaBoca(corpo), ALTURA_DA_BOCA)
    }
    var quadro by remember { mutableLongStateOf(0L) }
    fun balancar(agora: Long) {
        val corpo = posar()
        naTela.molas.seguir(naTela.bonecos[corpo.ordinal], naTela.puras[corpo.ordinal], corpo, agora)
        acharBoca(corpo)
        quadro = agora
    }
    LaunchedEffect(animacao, vez, boca, trecho) {
        if (!ValueAnimator.areAnimatorsEnabled()) {
            // Quem desligou as animações do celular vê a pose parada, mas a brincadeira segue no mesmo tempo.
            acharBoca(posar())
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
            t = compasso?.invoke()?.mod(1f) ?: if (trecho == null) cena.ponto(comeca + voltas) else trecho.em(voltas)
            if (animacao == Animacao.PARADO) naTela.parado = t
            if (saida != null && passou < saida.dura) passou = (agora - inicio) / 1e9f
            balancar(agora)
        }
        t = 1f
        acabou()
        // Ninguém pediu outra: ele fica como está, mas a orelha ainda acaba de balançar.
        do balancar(withFrameNanos { it }) while (!naTela.molas.quietas)
    }
    val roupas = remember(vestindo, segurando) { Corpo.entries.associateWith { roupasDe(contexto, it, vestindo, segurando) } }

    Spacer(
        modifier.semantics { this[Fazendo] = animacao }.aspectRatio(1f).drawBehind {
            // As molas não são estado do Compose: é o quadro que manda desenhar de novo.
            quadro
            val corpo = posar()
            drawIntoCanvas {
                naTela.bonecos[corpo.ordinal].desenhar(it.nativeCanvas, size.width, vista(corpo), roupas.getValue(corpo), chao = chao?.invoke())
            }
        },
    )
}

/** Parte do meio, vai até uma ponta, volta e passa à outra. */
private fun ClosedFloatingPointRange<Float>?.em(voltas: Float): Float =
    if (this == null) 0f else (start + endInclusive) / 2 + (endInclusive - start) / 2 * sin(voltas * 2 * PI).toFloat()

/**
 * Um quadro dele direto em [tela], num quadrado de [lado] a partir do canto, com ou sem [sombra]. O chapéu e o pulo podem
 * passar do quadrado.
 */
fun desenharFilhote(
    contexto: Context,
    tela: Canvas,
    animacao: Animacao,
    vestindo: Map<Lugar, String>,
    lado: Float,
    t: Float = 0f,
    segurando: String? = null,
    sombra: Boolean = false,
) {
    val cena = encenar(animacao)
    val corpo = cena.corpo(t)
    val boneco = Boneco.de(contexto, corpo)
    val pose = boneco.novaPose().apply { montar(cena, t, Offset.Zero) }
    boneco.desenhar(tela, lado, pose, roupasDe(contexto, corpo, vestindo, segurando), chao = if (sombra) 0f else null)
}

/** Um quadro parado, para widget e aviso. */
fun retratoDoFilhote(
    contexto: Context,
    animacao: Animacao,
    vestindo: Map<Lugar, String>,
    lado: Int,
    t: Float = 0f,
    segurando: String? = null,
    sombra: Boolean = false,
): Bitmap = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888).also {
    val tela = Canvas(it)
    // Com chapéu ele fica um pouco menor, com os pés no mesmo lugar, para o alto caber no quadro.
    if (vestindo[Lugar.CABECA] in ALTOS) tela.scale(.86f, .86f, lado / 2f, lado * CHAO)
    desenharFilhote(contexto, tela, animacao, vestindo, lado.toFloat(), t, segurando, sombra)
}

/**
 * Só o desenho dele, com [lado] sendo o do quadro inteiro. Deitado ele ocupa um terço do quadro; de pé ou pulando, a orelha e o
 * rabo passam dele, e aqui não são cortados.
 */
fun recorteDoFilhote(
    contexto: Context, animacao: Animacao, vestindo: Map<Lugar, String>, lado: Int, t: Float = 0f, segurando: String? = null,
): Bitmap {
    val folga = lado / 4
    val inteiro = Bitmap.createBitmap(lado + 2 * folga, lado + 2 * folga, Bitmap.Config.ARGB_8888)
    Canvas(inteiro).withTranslation(folga.toFloat(), folga.toFloat()) { desenharFilhote(contexto, this, animacao, vestindo, lado.toFloat(), t, segurando) }
    val linha = IntArray(inteiro.width)
    val area = Rect()
    for (y in 0 until inteiro.height) {
        inteiro.getPixels(linha, 0, linha.size, 0, y, linha.size, 1)
        val esquerda = linha.indexOfFirst { it ushr 24 > 16 }
        if (esquerda >= 0) area.union(esquerda, y, linha.indexOfLast { it ushr 24 > 16 } + 1, y + 1)
    }
    return Bitmap.createBitmap(inteiro, area.left, area.top, area.width(), area.height())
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

/** Entre os dentes, na cabeça em pé: de lado o focinho sai para a direita. */
private const val ALTURA_DA_BOCA = 274f
private fun meioDaBoca(corpo: Corpo) = if (corpo == Corpo.PERFIL || corpo == Corpo.RASTRO) 384f else MEIO_DA_CABECA

private val NA_BOCA_LARGURA = mapOf("envelope" to 172f, "corda" to 230f, "pipoca" to 186f, "pizza" to 196f, "tenis" to 210f, "estrela" to 170f)

/** Medidas na cabeça em pé; servem para todos os corpos. De costas é a mesma cabeça, com o lado trocado. */
private val NA_CABECA = mapOf(
    "flor" to Caimento(286f, 92f, 96f, -14f),
    "laco" to Caimento(430f, 84f, 132f, 14f),
    "festa" to Caimento(361f, 14f, 156f),
    "gorro" to Caimento(361f, 34f, 262f),
    "coroa" to Caimento(361f, 40f, 170f),
    "bone" to Caimento(361f, 46f, 280f),
    "palha" to Caimento(361f, 44f, 340f),
    "coroa-flores" to Caimento(361f, 82f, 272f),
    "orelhinhas" to Caimento(361f, 10f, 240f),
    "pirata" to Caimento(361f, 50f, 326f),
    "cartola" to Caimento(361f, 32f, 278f, 4f),
    "aureola" to Caimento(361f, 10f, 240f),
    "coroa-real" to Caimento(361f, 8f, 236f),
    "oculos" to Caimento(361f, 172f, 200f),
    "oculos-coracao" to Caimento(361f, 172f, 230f),
    "oculos-estrela" to Caimento(361f, 172f, 236f),
)

private val ALTOS = setOf("festa", "gorro", "coroa", "bone", "palha", "coroa-flores", "orelhinhas", "pirata", "cartola", "aureola", "coroa-real")

/** O que só se vê de frente: a volta da gravata some no pelo da nuca. */
private val SO_DE_FRENTE = setOf("oculos", "oculos-coracao", "oculos-estrela", "gravata")
private const val MEIO_DA_CABECA = 361f

/** Onde o [retratoDoFilhote] começa, em fração do quadro: com chapéu alto ele o ocupa inteiro. */
fun altoDele(vestindo: Map<Lugar, String>) = if (vestindo[Lugar.CABECA] in ALTOS) 0f else ALTO_DELE

private val NO_PESCOCO = mapOf(
    Corpo.FRENTE to Caimento(347f, 396f, 290f),
    Corpo.PERFIL to Caimento(536f, 428f, 240f, -10f),
    Corpo.DEITADO to Caimento(350f, 578f, 290f),
    Corpo.COSTAS to Caimento(335f, 409f, 268f),
    Corpo.VINDO to Caimento(347f, 354f, 290f),
    Corpo.RASTRO to Caimento(414f, 446f, 226f, 104f),
    Corpo.BARRIGA to Caimento(432f, 506f, 236f, 98f),
)

/** A volta do lenço fica mais perto da beira da imagem que a do cachecol, e aqui a cabeça a cobriria. */
private val LENCO_NO_RASTRO = Caimento(384f, 446f, 226f, 104f)

/**
 * De costas ou farejando só se vê a volta do pescoço: a ponta do lenço, o sino e a medalha caem no peito. Até que altura da
 * imagem vai a volta, nos lados e no meio.
 */
private val VOLTA = mapOf(
    "bandana-azul" to (.22f to .345f), "bandana-roxa" to (.22f to .345f), "cachecol" to (.45f to .53f),
    "sininho" to (.33f to .42f), "medalha" to (.3f to .42f),
)

/** O que pende do pescoço: deitado, passaria do chão. */
private val PENDURADOS = setOf("cachecol", "sininho", "medalha")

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
    val semPeito = deCostas || corpo == Corpo.RASTRO
    for ((lugar, item) in vestindo) {
        if (deCostas && item in SO_DE_FRENTE) continue
        val imagem = imagemDe(contexto, item)
        if (lugar == Lugar.PESCOCO) {
            val c = if (corpo == Corpo.RASTRO && item.startsWith("bandana")) LENCO_NO_RASTRO else NO_PESCOCO.getValue(corpo)
            val sobe = if (corpo == Corpo.DEITADO && item in PENDURADOS) 44 else 0
            with(c) { add(RoupaPosta(imagem, "tronco", x, y - sobe, largura, graus, if (semPeito) soAVolta(item, imagem) else null)) }
            continue
        }
        val c = NA_CABECA[item] ?: Caimento(366f, 70f, 180f)
        // Os óculos seguem os olhos, que andam no rosto.
        val osso = if (lugar == Lugar.ROSTO) "rosto" else "cabeca"
        add(RoupaPosta(imagem, osso, if (deCostas) 2 * MEIO_DA_CABECA - c.x else c.x, c.y, c.largura, if (deCostas) -c.graus else c.graus))
    }
    if (segurando != null && !deCostas) add(RoupaPosta(imagemDe(contexto, segurando), "rosto", meioDaBoca(corpo), ALTURA_DA_BOCA, NA_BOCA_LARGURA[segurando] ?: 116f, 0f))
}
