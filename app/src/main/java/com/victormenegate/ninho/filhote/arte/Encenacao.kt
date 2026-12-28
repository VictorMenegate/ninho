package com.victormenegate.ninho.filhote.arte

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Que corpo ele mostra em cada trecho da volta: [primeiro] e, dali em diante, o de cada uma das [trocas] (quando, quem).
 * [emenda] é falso quando a própria encenação cuida da passagem de um para o outro.
 */
class Corpos(private val primeiro: Corpo, private vararg val trocas: Pair<Float, Corpo>, private val emenda: Boolean = true) {
    operator fun invoke(t: Float): Corpo {
        var agora = primeiro
        for (troca in trocas) if (t >= troca.first) agora = troca.second
        return agora
    }

    /** Em volta de cada troca, vira um corpo no outro. */
    internal fun virar(pose: Pose, t: Float, segundos: Float) {
        if (emenda) for (i in trocas.indices) {
            val (quando, depois) = trocas[i]
            val antes = if (i == 0) primeiro else trocas[i - 1].second
            val fim = if (i == trocas.size - 1) 1f else trocas[i + 1].first
            if (t < quando) return pose.virar(antes, depois, (t - quando) * segundos)
            if (t < fim) pose.virar(depois, antes, (t - quando) * segundos, min(VIRA_DEPOIS, (fim - quando) * segundos))
        }
    }
}

/**
 * O que ele faz ao longo do tempo. [segundos] é uma volta inteira; [volta] diz se ela se repete.
 * As que não voltam começam e terminam na pose de [Animacao.PARADO]; só [Animacao.SENTAR_DE_PE] começa em [Animacao.EM_PE]
 * e [Animacao.CHEGADA], de fora da tela. [encena] recebe o ponto da volta, de 0 a 1.
 */
class Encenacao(
    val segundos: Float,
    val volta: Boolean,
    val corpo: Corpos = Corpos(Corpo.FRENTE),
    /** De onde a que se repete recomeça: antes daqui é a entrada, que passa uma vez só. */
    private val refrao: Float = 0f,
    /** O ponto que a resume, para quem desligou as animações do celular. */
    val parada: Float = 0f,
    /** Começa fora da tela: ele não sai da pose em que estava, já aparece lá. */
    val deFora: Boolean = false,
    private val encena: Pose.(t: Float) -> Unit,
) {
    /** O ponto da volta depois de tantas [voltas]. */
    fun ponto(voltas: Float) = if (voltas < 1) voltas else refrao + (voltas - refrao).mod(1 - refrao)

    /** Leva [pose], que está em repouso, ao ponto [t] da volta. Só depende de [t]: é também o retrato do widget e do álbum. */
    fun posar(pose: Pose, t: Float) {
        pose.encena(t)
        corpo.virar(pose, t, segundos)
    }
}

internal fun onda(t: Float, vezes: Int = 1, atraso: Float = 0f) = sin((t * vezes - atraso) * 2 * PI).toFloat()

/** Sobe de 0 a 1 entre [de] e [ate], suave nas pontas. */
internal fun rampa(t: Float, de: Float, ate: Float): Float {
    val k = ((t - de) / (ate - de)).coerceIn(0f, 1f)
    return k * k * (3 - 2 * k)
}

/** Sobe, fica e desce: 0 fora de [de]..[ate], 1 no miolo. */
internal fun janela(t: Float, de: Float, ate: Float, borda: Float) = rampa(t, de, de + borda) * (1 - rampa(t, ate - borda, ate))

/** Um vaivém que vai depressa e se demora nas pontas, de -1 a 1. */
internal fun embalo(t: Float, vezes: Int = 1, atraso: Float = 0f) = tanh(1.7f * onda(t, vezes, atraso)) / .935f

/** Montinho de 0 a 1 e de volta a 0, como o arco de um pulo. */
internal fun arco(t: Float, de: Float, ate: Float): Float {
    val k = ((t - de) / (ate - de)).coerceIn(0f, 1f)
    return 4 * k * (1 - k)
}

/** [vezes] idas e voltas entre [de] e [ate], que nascem e morrem devagar. Fora daí, quieto. */
internal fun vaivem(t: Float, de: Float, ate: Float, vezes: Int, borda: Float = (ate - de) * .3f) =
    if (t <= de || t >= ate) 0f else onda((t - de) / (ate - de), vezes) * janela(t, de, ate, borda)

/**
 * Pares (quando, quanto), com passagem suave de um para o outro: para onde o valor muda de rumo, e passa direto pelos que
 * ficam no meio do caminho. Antes do primeiro e depois do último, fica parado; com [volta], de 0 a 1, um emenda no outro.
 */
internal class Trilha(private vararg val pares: Float, volta: Boolean = false) {
    /** Com que pressa passa em cada par. */
    private val pressa = FloatArray(pares.size / 2) { i ->
        val fim = pares.size / 2 - 1
        if ((i == 0 || i == fim) && !volta) 0f
        else {
            val antes = inclinacao(if (i == 0) fim - 1 else i - 1)
            val depois = inclinacao(if (i == fim) 0 else i)
            // A média que nunca passa do ponto: zero quando ele volta, mais perto da mais lenta quando segue.
            if (antes * depois <= 0) 0f else 2 * antes * depois / (antes + depois)
        }
    }

    private fun inclinacao(i: Int) = (pares[2 * i + 3] - pares[2 * i + 1]) / (pares[2 * i + 2] - pares[2 * i])

    fun em(t: Float): Float {
        if (t <= pares[0]) return pares[1]
        for (i in 0..<pressa.size - 1) {
            val fim = pares[2 * i + 2]
            if (t >= fim) continue
            val dura = fim - pares[2 * i]
            val k = (t - pares[2 * i]) / dura
            val de = pares[2 * i + 1]
            val falta = pares[2 * i + 3] - de
            val sai = pressa[i] * dura
            val chega = pressa[i + 1] * dura
            return de + k * (sai + k * (3 * falta - 2 * sai - chega + k * (sai + chega - 2 * falta)))
        }
        return pares.last()
    }
}

/** Um lado dele no desenho: [s] diz para onde vai, -1 é a esquerda. Os nomes vêm prontos porque isto roda a cada quadro. */
internal class Lado(val s: Int, l: String) {
    val braco = "braco_$l"
    val pata = "pata_$l"
    val sola = "sola_$l"
    val perna = "perna_$l"
    val coxa = "coxa_$l"
    val pe = "pe_$l"
    val mao = "mao_$l"
    val patinha = "patinha_$l"
    val tras = "tras_$l"
    val orelha = "orelha_$l"
    val aberto = "aberto_$l"
    val pupila = "pupila_$l"
    val palpebra = "palpebra_$l"
    val testa = "testa_$l"

    /** A patinha apontada para baixo, onde está a pata do braço: é dali que ela sobe, e é ali que ela some. */
    val pataNoChao = Junta(x = -22f * s, graus = 82f * s, sx = .94f, sy = .94f, alfa = 0f)
}

internal val ESQUERDA = Lado(-1, "e")
internal val DIREITA = Lado(1, "d")
internal val LADOS = arrayOf(ESQUERDA, DIREITA)

private val DESENHOS_DE_OLHO = arrayOf("aberto", "contente", "fechado", "coracao")
internal val OLHOS_E = Array(DESENHOS_DE_OLHO.size) { "${DESENHOS_DE_OLHO[it]}_e" }
internal val OLHOS_D = Array(DESENHOS_DE_OLHO.size) { "${DESENHOS_DE_OLHO[it]}_d" }

internal fun Pose.olhos(qual: String) {
    for (i in DESENHOS_DE_OLHO.indices) {
        val alfa = if (DESENHOS_DE_OLHO[i] == qual) 1f else 0f
        this[OLHOS_E[i]].alfa = alfa
        this[OLHOS_D[i]].alfa = alfa
    }
}

/** Do olho aberto (0) ao [qual] (1), com a pálpebra a meio caminho: de uma vez, pareceria figurinha trocada. */
internal fun Pose.olhos(qual: String, quanto: Float) {
    if (quanto <= 0) return
    if (quanto > .5f) olhos(qual)
    apertar(OLHOS_E, quanto)
    apertar(OLHOS_D, quanto)
}

/** [quanto] de 0 (aberto) a 1 (fechado). */
internal fun Pose.piscar(quanto: Float) {
    if (quanto <= 0) return
    if (quanto > .8f) return olhos("fechado")
    this["aberto_e"].sy *= 1 - quanto
    this["aberto_d"].sy *= 1 - quanto
}

/** Fecha depressa e abre mais devagar em volta de cada um dos instantes. */
internal fun Pose.piscarEm(t: Float, vararg quando: Float, dura: Float = .035f) {
    var fecha = 0f
    for (q in quando) fecha = max(fecha, if (t < q) 1 - (q - t) / (dura * .7f) else 1 - (t - q) / (dura * 1.3f))
    piscar(fecha)
}

/** De 0 (boca de fábrica, aberta) a 1 (fechada). */
internal fun Pose.fecharBoca(quanto: Float) {
    this["queixo"].y -= 34 * quanto
    this["queixo"].sy *= 1 - .45f * quanto
    if (quanto > .6f) this["lingua"].alfa = 0f
}

/** O ar entra depressa, sai devagar e descansa antes de entrar de novo: de 0 a 1 e de volta a 0. */
internal fun folego(k: Float): Float = k.mod(1f).let { rampa(it, 0f, .4f) * (1 - rampa(it, .42f, .92f)) }

/** O peito enche e leva a cabeça, que não incha com ele. */
internal fun Pose.encher(ar: Float) {
    with(this["tronco"]) {
        sx *= 1 + .026f * ar
        sy *= 1 + .017f * ar
    }
    with(this["cabeca"]) {
        sx *= 1 - .026f * ar
        sy *= 1 - .017f * ar
        y -= 3 * ar
    }
}

internal fun Pose.respirar(t: Float, vezes: Int = 1, forca: Float = 1f) = encher(folego(t * vezes) * forca)

internal fun Pose.orelhas(graus: Float) {
    this["orelha_e"].graus += graus
    this["orelha_d"].graus -= graus
}

/** Percebeu alguma coisa: levanta as orelhas, a testa e a cabeça. */
internal fun Pose.atentar(quanto: Float) {
    if (quanto == 0f) return
    orelhas(11 * quanto)
    this["cabeca"].y -= 7 * quanto
    for (l in LADOS) {
        this[l.testa].y -= 5 * quanto
        this[l.aberto].sx *= 1 + .06f * quanto
        this[l.aberto].sy *= 1 + .08f * quanto
    }
}

/** Esmaga (positivo) ou estica (negativo) sem mudar o volume. A cabeça mal acompanha: achatada junto, ele perde a cara. */
internal fun Pose.esmagar(quanto: Float) {
    val sx = 1 + quanto * .7f
    val sy = 1 - quanto
    this["tudo"].sx *= sx
    this["tudo"].sy *= sy
    this["cabeca"].sx *= 1 + (1 / sx - 1) * .75f
    this["cabeca"].sy *= 1 + (1 / sy - 1) * .75f
}

private val paradoPeso = Trilha(.05f, 0f, .16f, 1f, .37f, .8f, .50f, -.9f, .80f, -.7f, .95f, 0f)
private val paradoCabeca = Trilha(.03f, 0f, .12f, 5f, .22f, 3.5f, .34f, 3f, .46f, -5f, .60f, -3f, .70f, -3.5f, .78f, 2.5f, .87f, 1.5f, .97f, 0f)
private val paradoRosto = Trilha(.03f, 0f, .11f, 5f, .34f, 4f, .45f, -6f, .68f, -5f, .76f, 3f, .95f, 0f)
private val paradoOrelha = Trilha(.640f, 0f, .647f, 14f, .659f, -3f, .667f, 9f, .688f, 0f)

/** Dez segundos sem nada que se repita no mesmo passo: o fôlego, o peso, a cabeça e o rabo têm cada um a sua hora. */
private val parado = Encenacao(10f, true) { t ->
    respirar(t, 4, 1.35f)
    // O peso vai de um lado para o outro e fica lá um tempo. A cabeça vai antes, para ver.
    val peso = paradoPeso.em(t)
    this["tronco"].graus = 1.9f * peso
    this["cabeca"].graus = paradoCabeca.em(t) - 1.4f * peso
    this["rosto"].x = paradoRosto.em(t)
    this["rabo"].graus = 2.5f * folego(t * 4) + 13 * vaivem(t, .02f, .25f, 4) + 15 * vaivem(t, .41f, .56f, 3) + 7 * vaivem(t, .80f, .91f, 2)
    this["orelha_d"].graus = -paradoOrelha.em(t)
    this["lingua"].sy = 1 + .08f * folego(t * 4)
    // Engole, fica um pouco de boca fechada e volta a sorrir.
    fecharBoca(janela(t, .53f, .735f, .018f))
    piscarEm(t, .125f, .455f, .485f, .75f, dura = .011f)
}

/** Um pulinho: agacha, empurra, estica, cai mole. */
private val pulinho = Trilha(0f, .055f, .11f, .075f, .26f, -.05f, .50f, -.012f, .74f, -.045f, .89f, .06f, 1f, .055f, volta = true)

/** Dois pulinhos por volta, um para cada lado, e a cabeça chega sempre depois. */
private val feliz = Encenacao(1.2f, true) { t ->
    val p = (t * 2).mod(1f)
    val alto = arco(p, .22f, .80f)
    val lado = embalo(t, 1, .13f)
    with(this["tudo"]) {
        x = 7 * lado
        y = -25 * alto
    }
    esmagar(pulinho.em(p))
    this["tronco"].graus = 2.6f * lado
    this["cabeca"].graus = 6.5f * embalo(t, 1, .2f)
    // Quando as patas batem no chão, a cabeça ainda desce.
    this["cabeca"].y = -4 * alto + 9 * janela((p + .18f).mod(1f), 0f, .44f, .2f)
    for (l in LADOS) with(this[l.braco]) {
        y = -11 * alto
        graus = -7f * l.s * alto
    }
    for (l in LADOS) this[l.coxa].y = -5 * alto
    this["rabo"].graus = 25 * onda(t, 4)
    this["queixo"].sy = 1 + .1f * alto
    orelhas(4f)
    olhos("contente")
}

/** Com o recado na boca: dois pulinhos para chamar, e depois ele espera abanando o rabo, a cabeça de um lado para o outro. */
private val chamar = Encenacao(2.6f, true) { t ->
    val pula = janela(t, 0f, .5f, .04f)
    val p = (t * 4).mod(1f)
    val alto = arco(p, .22f, .80f) * pula
    this["tudo"].y = -44 * alto
    esmagar(1.3f * pulinho.em(p) * pula)
    this["cabeca"].y = -5 * alto + 9 * janela((p + .18f).mod(1f), 0f, .44f, .2f) * pula
    for (l in LADOS) with(this[l.braco]) {
        y = -16 * alto
        graus = -13f * l.s * alto
    }
    for (l in LADOS) this[l.coxa].y = -8 * alto
    this["tronco"].graus = 2.2f * vaivem(t, .5f, 1f, 3)
    this["cabeca"].graus = 7 * vaivem(t, .5f, 1f, 1)
    this["rabo"].graus = 27 * onda(t, 9)
    orelhas(5 * janela(t, 0f, .98f, .06f))
}

private val tristeOlho = Trilha(.08f, 0f, .15f, -5f, .33f, -5f, .42f, 4f, .60f, 4f, .72f, 0f)

/** Um suspiro que levanta os ombros e o deixa mais murcho do que antes. O rabo tenta uma vez e desiste. */
private val triste = Encenacao(6f, true) { t ->
    val suspiro = rampa(t, .05f, .23f) * (1 - rampa(t, .26f, .42f))
    val murcho = rampa(t, .26f, .44f) * (1 - rampa(t, .74f, .98f))
    encher(2.1f * suspiro + .9f * folego((t - .5f) * 2) * rampa(t, .5f, .52f))
    this["tronco"].graus = -.8f * murcho
    this["cabeca"].graus = 12 - 2 * suspiro + 3 * murcho
    this["cabeca"].y += 26 - 6 * suspiro + 7 * murcho
    this["rosto"].x = .7f * tristeOlho.em(t - .02f)
    this["queixo"].alfa = 0f
    this["sorriso"].alfa = 0f
    this["boca_triste"].alfa = 1f
    val pisca = max(0f, 1 - abs(t - .47f) / .028f)
    // Pede com os olhos: olha para um lado, para o outro, e para cima.
    val pede = janela(t, .52f, .80f, .06f)
    for (l in LADOS) {
        this[l.palpebra].sy = .38f + .5f * pisca - .06f * pede
        this[l.palpebra].graus = 18f * l.s
        this[l.testa].graus = (22f + 5 * pede) * l.s
        this[l.testa].y = -5f - 3 * pede
        this[l.pupila].x = tristeOlho.em(t)
        this[l.pupila].y = 3f - 5 * pede
    }
    if (pisca > .8f) {
        olhos("fechado")
        for (l in LADOS) this[l.palpebra].sy = 0f
    }
    this["orelha_e"].graus = -9f - 3 * murcho + 2 * pede
    this["orelha_d"].graus = 11f + 3 * murcho - 2 * pede
    this["rabo"].graus = -7 + 10 * vaivem(t, .56f, .80f, 2)
}

/** Dorme fundo: um fôlego a cada 4,8 segundos, no passo do ronco. Uma vez a orelha espanta o nada, outra ele corre no sonho. */
private val dormindo = Encenacao(14.4f, true, Corpos(Corpo.DEITADO)) { t ->
    val ar = folego(t * 3 - .146f)
    val depois = folego(t * 3 - .19f)
    this["tronco"].sy = 1 + .08f * ar
    this["tronco"].sx = 1 + .022f * ar
    olhos("fechado")
    fecharBoca(1f)
    val sonho = janela(t, .715f, .80f, .02f)
    this["cabeca"].y = 32 - 10 * depois
    this["cabeca"].graus = -5 + 2 * depois + .5f * onda(t, 70) * sonho
    this["rosto"].y = 1.6f * max(0f, onda(t, 52)) * sonho
    orelhas(-2.5f * depois)
    this["orelha_d"].graus -= 15 * (arco(t, .400f, .409f) + .7f * arco(t, .414f, .424f))
    for (l in LADOS) {
        this[l.braco].x = 3.2f * onda(t, 70, if (l.s < 0) 0f else .5f) * sonho
        this[l.braco].y = -3 * max(0f, onda(t, 70, if (l.s < 0) 0f else .5f)) * sonho
    }
    this["rabo"].graus = 2.5f * depois - 7 * abs(vaivem(t, .745f, .81f, 2))
}

/** 1 é a boca fechada: três mordidas, mastiga miúdo e engole. */
private val comendoBoca = Trilha(
    0f, .5f, .07f, .05f, .165f, 1f, .24f, .1f, .335f, 1f, .41f, .15f, .5f, 1f,
    .55f, .62f, .60f, 1f, .65f, .66f, .70f, 1f, .75f, .7f, .80f, 1f, .93f, .98f, 1f, .5f, volta = true,
)
private val comendoAlto = Trilha(
    0f, 26f, .07f, 24f, .165f, 44f, .24f, 27f, .335f, 45f, .41f, 28f, .5f, 43f, .60f, 36f, .70f, 38f, .80f, 34f, .87f, 16f, .92f, 27f, 1f, 26f,
)

/** Morde três vezes, mastiga de um lado e do outro, e engole levantando a cabeça. */
private val comendo = Encenacao(1.68f, true) { t ->
    val mastiga = janela(t, .48f, .84f, .07f)
    val engole = janela(t, .80f, .97f, .06f)
    val roda = onda((t - .5f) / .3f, 3)
    this["cabeca"].y = comendoAlto.em(t)
    this["cabeca"].graus = 13 + 2.5f * onda(t, 3, .1f) * (1 - mastiga) * (1 - engole) + 2.2f * roda * mastiga - 4 * engole
    this["rosto"].x = 3 * roda * mastiga
    fecharBoca(comendoBoca.em(t))
    this["queixo"].x = 4 * onda((t - .5f) / .3f, 3, .25f) * mastiga
    this["tronco"].graus = 1.2f * onda(t)
    encher(.7f * engole)
    olhos("contente")
    this["rabo"].graus = 18 * onda(t, 5)
}

private val carinhoAlto = Trilha(0f, 4f, .15f, -17f, .32f, -13f, .5f, 4f, .66f, -15f, .82f, -12f, 1f, 4f)

/** Empurra a cabeça na mão, escorrega para o outro lado e empurra de novo; a perna treme sozinha quando acertam o lugar. */
private val carinho = Encenacao(3.2f, true) { t ->
    val lado = embalo(t, 1, .02f)
    val alto = carinhoAlto.em(t)
    val gosto = -alto / 17
    respirar(t, 2)
    olhos("contente")
    for (l in LADOS) this[if (l.s < 0) "contente_e" else "contente_d"].sy = 1 - .22f * max(0f, gosto)
    fecharBoca(.92f - .12f * max(0f, gosto))
    this["tronco"].graus = 1.8f * lado
    this["cabeca"].graus = 4 + 10 * embalo(t, 1, .05f)
    this["cabeca"].x = 5 * lado
    this["cabeca"].y = alto
    this["cabeca"].sy = 1 + .012f * gosto
    this["rosto"].x = 4 * lado
    this["rosto"].y = -3 * gosto
    orelhas(-7 - 4 * gosto)
    this["rabo"].graus = 18 * onda(t, 5)
    val coceira = janela(t, .10f, .42f, .06f) + .7f * janela(t, .60f, .90f, .06f)
    val treme = max(0f, onda(t, 22))
    this["coxa_e"].y = -5 * treme * coceira
    this["coxa_e"].graus = 2.5f * treme * coceira
    this["braco_d"].y = -4 * max(0f, onda(t, 22, .3f)) * coceira
}

/** As pernas do galope, contadas de quando a pata pousa: o chão a leva para trás, ela dobra e volta esticando. Negativo é para a frente. */
private val frenteVai = Trilha(0f, -52f, .36f, 28f, .48f, 27f, .88f, -66f, 1f, -52f, volta = true)
private val frenteDobra = Trilha(0f, 6f, .30f, 2f, .44f, 24f, .64f, 72f, .90f, 8f, 1f, 6f, volta = true)
private val trasVai = Trilha(0f, -34f, .40f, 54f, .50f, 50f, .90f, -42f, 1f, -34f, volta = true)
private val trasDobra = Trilha(0f, 2f, .38f, 10f, .52f, 42f, .72f, 52f, .93f, 6f, 1f, 2f, volta = true)

internal fun Pose.galopar(t: Float) {
    val ar = onda(t, 1, .1f)
    // Esticado no voo, encolhido quando as patas se juntam embaixo dele.
    val estica = onda(t, 1, -.03f)
    this["tudo"].y = -22 - 17 * ar
    with(this["tronco"]) {
        graus = -3 + 5 * onda(t, 1, .3f)
        sx = 1 + .035f * estica
        sy = 1 - .025f * estica
    }
    this["frente"].graus = frenteVai.em((t - .30f).mod(1f))
    this["frente_canela"].graus = frenteDobra.em((t - .30f).mod(1f))
    this["frente_longe"].graus = frenteVai.em((t - .42f).mod(1f))
    this["frente_longe_canela"].graus = frenteDobra.em((t - .42f).mod(1f))
    this["tras"].graus = trasVai.em((t - .78f).mod(1f))
    this["tras_canela"].graus = trasDobra.em((t - .78f).mod(1f))
    this["tras_longe"].graus = trasVai.em((t - .89f).mod(1f))
    this["tras_longe_canela"].graus = trasDobra.em((t - .89f).mod(1f))
    this["rabo"].graus = -16 + 11 * onda(t, 1, .4f)
    // A cabeça quase não sobe e desce: ele não tira o olho de onde vai.
    with(this["cabeca"]) {
        graus = 5 - 5 * onda(t, 1, .35f)
        y = 6 * ar
        x = 3 * estica
        sx = 1 - .035f * estica
        sy = 1 + .025f * estica
    }
    this["queixo"].sy = 1 + .05f * ar
    this["orelha_e"].graus = 26 + 11 * onda(t, 1, .5f)
    this["orelha_d"].graus = 10 + 7 * onda(t, 1, .5f)
}

private val correndo = Encenacao(.52f, true, Corpos(Corpo.PERFIL)) { t -> galopar(t) }

/** Em que ponto do galope está a perna de um [lado], de 0 (pousou) a 1. As duas não batem juntas: a direita vem logo atrás. */
private fun daPerna(t: Float, lado: Int, atraso: Float = 0f) = (t - atraso - if (lado > 0) .24f else 0f).mod(1f)

/** De costas, a perna que deixa o chão mostra a sola até dobrar e sumir debaixo dele. */
private const val DEIXA_O_CHAO = .34f
private const val SOLA_SOME = .74f
private val solaSobe = Trilha(DEIXA_O_CHAO, 4f, .52f, -92f, SOLA_SOME, -128f)
private val solaAltura = Trilha(DEIXA_O_CHAO, .5f, .48f, 1.06f, .62f, .9f, SOLA_SOME, .5f)
private val pernaSobe = Trilha(0f, -14f, DEIXA_O_CHAO, 14f, SOLA_SOME, -84f, 1f, -14f, volta = true)
private val pernaAltura = Trilha(0f, .92f, DEIXA_O_CHAO, 1.04f, SOLA_SOME, .6f, 1f, .92f, volta = true)
private val coxaSobe = Trilha(0f, 2f, DEIXA_O_CHAO, 0f, .54f, -14f, .8f, -6f, 1f, 2f, volta = true)
private val maoSobe = Trilha(0f, -8f, .36f, 10f, .6f, -70f, .85f, -60f, 1f, -8f, volta = true)

/** Correndo para longe, visto de trás. */
private val indo = Encenacao(.52f, true, Corpos(Corpo.COSTAS)) { t ->
    val garupa = onda(t, 1, .1f)
    val baque = onda(t, 1, .55f)
    this["tudo"].y = -20 - 24 * onda(t, 1, .3f)
    this["garupa"].graus = 4 * garupa
    this["garupa"].y = -6 * baque
    this["tronco"].graus = -2 * garupa
    this["tronco"].y = 8 * baque
    this["cabeca"].graus = -4 * garupa
    this["cabeca"].y = 12 * baque
    // O resto do bater das orelhas vem das molas.
    this["orelha_e"].graus = 10 + 15 * onda(t, 1, .62f)
    this["orelha_d"].graus = -10 - 15 * onda(t, 1, .66f)
    this["rabo"].graus = -46 + 46 * onda(t, 2)
    for (l in LADOS) {
        val p = daPerna(t, l.s)
        val chuta = p > DEIXA_O_CHAO && p < SOLA_SOME
        with(this[l.sola]) {
            alfa = if (chuta) 1f else 0f
            y = solaSobe.em(p)
            sy = solaAltura.em(p)
            sx = .8f + .25f * sy
            graus = -6f * l.s
        }
        with(this[l.perna]) {
            alfa = if (chuta) 0f else 1f
            y = pernaSobe.em(p)
            sy = pernaAltura.em(p)
        }
        this[l.coxa].y = coxaSobe.em(p)
        this[l.mao].y = maoSobe.em(daPerna(t, l.s, .5f))
    }
}

/** De frente, a perna pousa perto, o chão a leva para trás, ela dobra no ar e estica de novo. */
private val bracoAltura = Trilha(0f, 1.08f, .36f, .95f, .56f, .6f, .72f, .66f, 1f, 1.08f, volta = true)
private val bracoDesce = Trilha(0f, 6f, .36f, -4f, .6f, -8f, 1f, 6f, volta = true)
private val bracoAbre = Trilha(0f, 0f, .36f, 2f, .6f, -9f, 1f, 0f, volta = true)
private val pataAltura = Trilha(0f, 1.08f, .36f, .96f, .56f, .82f, .78f, 1.1f, 1f, 1.08f, volta = true)
private val pataLargura = Trilha(0f, 1.12f, .36f, .97f, .6f, .94f, .84f, 1.12f, 1f, 1.12f, volta = true)
private val trasDesce = Trilha(0f, 8f, .36f, -12f, .6f, -70f, .85f, -50f, 1f, 8f, volta = true)

/** Correndo para cá. */
private val vindo = Encenacao(.52f, true, Corpos(Corpo.VINDO)) { t ->
    this["tudo"].y = -18 - 22 * onda(t, 1, .3f)
    this["tronco"].graus = 3 * onda(t, 1, .1f)
    this["tronco"].y = 6 * onda(t, 1, .55f)
    this["cabeca"].graus = 4 * onda(t, 1, .16f)
    this["cabeca"].y = 8 * onda(t, 1, .62f)
    this["orelha_e"].graus = 17 + 10 * onda(t, 1, .62f)
    this["orelha_d"].graus = -15 - 9 * onda(t, 1, .66f)
    this["rabo"].graus = 54 * onda(t, 2)
    for (l in LADOS) {
        val p = daPerna(t, l.s)
        val estica = bracoAltura.em(p)
        with(this[l.braco]) {
            sy = estica
            y = bracoDesce.em(p)
            graus = l.s * bracoAbre.em(p)
        }
        // A pata não encolhe com a perna.
        with(this[l.pata]) {
            sy = pataAltura.em(p) / estica
            sx = pataLargura.em(p)
        }
        this[l.tras].y = trasDesce.em(daPerna(t, l.s, .5f))
    }
}

/** Agacha e segura, com o traseiro inquieto; estica, voa, cai e ainda afunda um pouco. */
private val puloEsmaga = Trilha(0f, 0f, .15f, .15f, .30f, .17f, .39f, -.11f, .51f, -.02f, .76f, -.05f, .85f, .15f, .94f, -.025f, 1f, 0f)
private val puloCabeca = Trilha(0f, 0f, .17f, 15f, .30f, 16f, .40f, -9f, .58f, -4f, .76f, -7f, .87f, 17f, .95f, -3f, 1f, 0f)

private val pulo = Encenacao(1.1f, false) { t ->
    val voo = arco(t, .37f, .80f)
    val abre = janela(t, .36f, .82f, .1f)
    this["tudo"].y = -92 * voo
    esmagar(puloEsmaga.em(t))
    this["tronco"].graus = 1.6f * vaivem(t, .08f, .33f, 2, .08f)
    this["cabeca"].y = puloCabeca.em(t)
    this["cabeca"].graus = 4 * janela(t, .08f, .38f, .1f) - 5 * abre
    for (l in LADOS) with(this[l.braco]) {
        graus = -24f * l.s * abre
        y = -16 * abre
    }
    for (l in LADOS) this[l.coxa].y = -9 * abre
    this["rabo"].graus = 14 * vaivem(t, .03f, .36f, 3, .08f) + 30 * abre
    this["queixo"].sy = 1 + .1f * abre
    for (l in LADOS) this[l.pupila].y = -4 * janela(t, .06f, .38f, .08f)
    olhos("contente", janela(t, .36f, .95f, .07f))
}

/** Uma sacudida que começa no focinho e acaba na ponta do rabo. */
private fun sacode(t: Float, atraso: Float) = onda((t - .15f) / .62f, 7, atraso) * janela(t, .15f + atraso * .05f, .77f + atraso * .05f, .11f)

private val sacudir = Encenacao(1.5f, false, Corpos(Corpo.FRENTE, .1f to Corpo.PERFIL, .8f to Corpo.FRENTE)) { t ->
    val forca = janela(t, .12f, .80f, .08f)
    // Baixa a cabeça e finca as patas antes de começar.
    this["tronco"].graus = 3 * forca + 6 * sacode(t, .25f)
    this["tronco"].sx = 1 + .025f * sacode(t, .5f)
    this["cabeca"].y = 16 * forca
    this["cabeca"].x = 5 * sacode(t, .1f)
    this["cabeca"].graus = 19 * sacode(t, 0f)
    this["rosto"].x = 7 * sacode(t, .1f)
    this["orelha_e"].graus = 22 * forca + 22 * sacode(t, .3f)
    this["orelha_d"].graus = -20 * forca + 22 * sacode(t, .3f)
    this["rabo"].graus = 34 * sacode(t, .55f)
    olhos("fechado", janela(t, .09f, .86f, .05f))
    fecharBoca(.8f * janela(t, .08f, .84f, .06f))
}

private val emPePeso = Trilha(.04f, 0f, .2f, 1f, .44f, .8f, .6f, -1f, .82f, -.8f, .97f, 0f)

/** De pé à espera da ordem: não tira o olho de quem manda, mas o rabo não se aguenta. */
private val emPe = Encenacao(4.8f, true, Corpos(Corpo.PERFIL)) { t ->
    val ar = folego(t * 2)
    val peso = emPePeso.em(t)
    this["tronco"].y = -1.8f * ar
    this["tronco"].x = 4 * peso
    this["tronco"].graus = .8f * peso
    // As patas ficam onde estão: o corpo é que anda por cima delas.
    for (perna in PERNAS) {
        this[perna].graus = 1.4f * peso - .8f * peso
        this[perna].sy = 1 + .012f * ar
    }
    this["cabeca"].y = -2.5f * folego(t * 2 - .06f)
    this["cabeca"].graus = 3.5f * embalo(t, 1, .14f)
    this["rosto"].x = 3 * embalo(t, 1, .1f)
    this["rabo"].graus = 17 * (vaivem(t, .02f, .46f, 5, .08f) + vaivem(t, .58f, .96f, 5, .06f))
    orelhas(5 * janela(t, .5f, .8f, .06f))
    this["queixo"].sy = 1 - .06f * janela(t, .5f, .8f, .06f)
    piscarEm(t, .17f, .52f, .86f, dura = .024f)
}

internal val PERNAS = arrayOf("frente", "frente_longe", "tras", "tras_longe")

/** Quanto ele abaixa, de lado, até a barriga encostar no chão. */
internal const val AGACHADO = 95f

/** As pernas de lado, nas medidas do desenho: a da frente inteira, e a coxa e a canela de trás. */
private const val PERNA_DA_FRENTE = 178f
private const val COXA = 102f
private const val CANELA = 90f

/** De lado, abaixa o corpo com as patas no chão: as da frente vão adiante e as de trás dobram debaixo dele. */
internal fun Pose.agachar(quanto: Float) {
    if (quanto <= 0) return
    this["tronco"].y += quanto
    val frente = -acos(1 - quanto / PERNA_DA_FRENTE) * GRAUS
    val h = COXA + CANELA - quanto
    val coxa = acos(((COXA * COXA + h * h - CANELA * CANELA) / (2 * COXA * h)).coerceAtMost(1f))
    val canela = asin((COXA * sin(coxa) / CANELA).coerceAtMost(1f))
    for (perna in PERNAS) {
        if (perna.startsWith("frente")) this[perna].graus += frente else this[perna].graus -= coxa * GRAUS
    }
    this["tras_canela"].graus += (coxa + canela) * GRAUS
    this["tras_longe_canela"].graus += (coxa + canela) * GRAUS
}

private const val GRAUS = 180 / PI.toFloat()

private val sentaEsmaga = Trilha(.5f, 0f, .60f, .10f, .74f, -.035f, .86f, .01f, .95f, 0f)
private val sentaCabeca = Trilha(.5f, 0f, .63f, 13f, .77f, -5f, .90f, 0f)

/** Primeiro desce o traseiro, depois o resto; sentado, ele abana e espera o elogio. Quem já está sentado se levanta antes. */
private fun sentando(corpos: Corpos) = Encenacao(1.2f, false, corpos) { t ->
    val desce = janela(t, .30f, .62f, .16f)
    if (corpos(t) == Corpo.PERFIL) {
        this["tronco"].graus = -9 * desce
        this["tronco"].y = 12 * desce
        for (perna in PERNAS) this[perna].graus = 9 * desce
        this["cabeca"].graus = 7 * desce
    }
    esmagar(sentaEsmaga.em(t))
    this["cabeca"].y = sentaCabeca.em(t)
    this["rabo"].graus = 21 * vaivem(t, .56f, 1f, 3, .1f)
    olhos("contente", janela(t, .60f, .98f, .08f))
}

private val sentar = sentando(Corpos(Corpo.FRENTE, .13f to Corpo.PERFIL, .5f to Corpo.FRENTE))
private val sentarDePe = sentando(Corpos(Corpo.PERFIL, .5f to Corpo.FRENTE))

/** Com a pata erguida até aqui, o braço dá lugar à patinha. */
internal const val VIRA_PATINHA = .35f

/** Uma pata de sola para cá, com [graus] a mais para fora. Só girada, a perna sumiria atrás da coxa. */
internal fun Pose.erguerPata(l: Lado, quanto: Float, graus: Float) {
    // O braço encolhe na nossa direção até caber na patinha, e só aí um dá lugar ao outro.
    this[l.braco].sy *= 1 - 1.1f * quanto.coerceIn(0f, VIRA_PATINHA)
    this[l.braco].graus -= 34 * l.s * quanto.coerceIn(0f, VIRA_PATINHA)
    if (quanto > VIRA_PATINHA) {
        this[l.braco].alfa = 0f
        this[l.patinha].alfa = 1f
    }
    with(this[l.patinha]) {
        sx = max(1f, quanto)
        sy = sx
        this.graus = -graus * l.s
        ir(l.pataNoChao, 1 - rampa(quanto, VIRA_PATINHA - .1f, .95f))
    }
}

/** Com a perna de trás erguida até aqui, a coxa dá lugar a ela. */
private const val VIRA_PERNA = .3f

/** A perna de trás dobrada debaixo dele, com o pé onde está o da coxa: é dali que ela sobe, e é ali que ela some. */
private val PERNA_DOBRADA = Junta(x = -16f, y = -14f, graus = 24f, sx = .84f, sy = .84f, alfa = 0f)
private val PE_DOBRADO = Junta(graus = -30f, sy = -.72f)

/** A perna de trás da direita sobe por fora do corpo: em 0 o pé está no chão, em 1 na orelha. */
internal fun Pose.erguerPerna(quanto: Float) {
    this["coxa_d"].y -= 90 * quanto.coerceIn(0f, .6f)
    if (quanto > VIRA_PERNA) {
        this["coxa_d"].alfa = 0f
        this["perna_erguida"].alfa = 1f
    }
    val dobra = 1 - rampa(quanto, VIRA_PERNA, 1f)
    this["perna_erguida"].ir(PERNA_DOBRADA, dobra)
    this["pe_erguido"].ir(PE_DOBRADO, dobra)
}

/**
 * Uma perna que, no ar, é outro desenho: os [ossos] dele, do de cima para o de baixo, e como estão quando ele se parece com
 * a do chão, que é onde um dá lugar ao outro.
 */
internal class Erguida(val noChao: String, val ossos: Array<String>, val dobrada: Array<Junta>)

internal val ERGUIDAS = arrayOf(
    Erguida(ESQUERDA.braco, arrayOf(ESQUERDA.patinha), arrayOf(ESQUERDA.pataNoChao)),
    Erguida(DIREITA.braco, arrayOf(DIREITA.patinha), arrayOf(DIREITA.pataNoChao)),
    Erguida("coxa_d", arrayOf("perna_erguida", "pe_erguido"), arrayOf(PERNA_DOBRADA, PE_DOBRADO)),
)

private val pataErgue = Trilha(.06f, 0f, .12f, -.03f, .24f, 1.1f, .32f, .97f, .40f, 1f, .80f, 1f, .84f, 1.05f, .96f, 0f)

/** Passa o peso para o outro lado, ergue a pata e acena com o punho, que vai atrás do braço. */
private val pata = Encenacao(2f, false) { t ->
    val ergue = pataErgue.em(t)
    val acena = janela(t, .34f, .80f, .1f)
    val braco = onda((t - .34f) / .46f, 3)
    val punho = onda((t - .34f) / .46f, 3, .2f)
    respirar(t, 1)
    erguerPata(ESQUERDA, ergue.coerceIn(0f, 1.1f), -24 * (1 - ergue) + 15 * punho * acena)
    with(this["patinha_e"]) {
        x += 8 * braco * acena
        y = -11 * braco * acena
        // Na ponta do aceno a sola vira um pouco para baixo.
        sy *= 1 - .1f * (.5f + .5f * punho) * acena
        sx *= 1 + .04f * (.5f + .5f * punho) * acena
    }
    this["braco_e"].y = -14 * max(0f, ergue)
    val peso = janela(t, .02f, .95f, .14f)
    this["tronco"].graus = 2.6f * peso + .4f * braco * acena
    this["cabeca"].graus = 10 * janela(t, .08f, .96f, .16f) + 1.5f * onda((t - .34f) / .46f, 3, .4f) * acena
    this["cabeca"].y = -4 * ergue
    this["rosto"].x = -5 * peso
    this["rabo"].graus = 20 * vaivem(t, .12f, 1f, 5, .12f)
    olhos("contente", janela(t, .55f, .93f, .05f))
    piscarEm(t, .2f, dura = .045f)
}

/** Deita de vez, abana o rabo no chão, olha para um lado e para o outro e se levanta. */
private val deitar = Encenacao(2.6f, false, Corpos(Corpo.FRENTE, .1f to Corpo.DEITADO, .82f to Corpo.FRENTE)) { t ->
    if (t in .1f..<.82f) {
        val ar = folego((t - .28f) / .27f) * janela(t, .28f, .82f, .02f)
        this["tronco"].sy = 1 + .035f * ar
        this["cabeca"].y = -3 * ar + 5 * janela(t, .70f, .90f, .08f)
    } else esmagar(.05f * janela(t, .0f, .1f, .04f) + .07f * janela(t, .86f, .95f, .035f) - .03f * janela(t, .92f, 1f, .03f))
    this["cabeca"].graus = 6 * embalo((t - .26f) / .5f) * janela(t, .26f, .76f, .06f)
    this["rosto"].x = 4 * embalo((t - .24f) / .5f) * janela(t, .24f, .74f, .06f)
    this["rabo"].graus = 15 * vaivem(t, .20f, .78f, 6, .06f) + 12 * vaivem(t, .86f, 1f, 1, .04f)
    olhos("contente", janela(t, .30f, .72f, .045f))
}

private val rolaCabeca = Trilha(.10f, 0f, .15f, -7f, .215f, 13f, .25f, 0f, .30f, 6f, .345f, -3f, .39f, 0f, .60f, 0f, .65f, 5f, .69f, 0f)
private val rolaTronco = Trilha(.25f, -7f, .30f, 5f, .345f, -2f, .39f, 0f, .60f, 0f, .65f, -5f, .69f, 4f)
private val rolaPerna = Trilha(.25f, -34f, .30f, 16f, .345f, -7f, .39f, 0f, .60f, 0f, .65f, -10f, .69f, 24f)
private val rolaBraco = Trilha(.25f, 20f, .31f, -9f, .36f, 4f, .40f, 0f, .60f, 0f, .69f, -16f)

/**
 * Deita, procura o chão com a bochecha e tomba. De costas, se esfrega de um lado para o outro com as patas moles, para um
 * pouco olhando para nós de cabeça para baixo, rola por cima, levanta e se sacode.
 */
private val rolar = Encenacao(
    4f, false, Corpos(Corpo.FRENTE, .07f to Corpo.DEITADO, .25f to Corpo.BARRIGA, .69f to Corpo.PERFIL, .86f to Corpo.FRENTE),
) { t ->
    olhos("contente", janela(t, .17f, .60f, .03f) + janela(t, .74f, .97f, .03f))
    if (t < .07f) {
        esmagar(.06f * rampa(t, 0f, .06f))
        this["cabeca"].y = 6 * rampa(t, 0f, .06f)
        return@Encenacao
    }
    if (t < .25f) {
        val tomba = janela(t, .16f, .25f, .045f)
        this["cabeca"].graus = rolaCabeca.em(t)
        this["cabeca"].x = -4 * janela(t, .10f, .20f, .05f) + 14 * tomba
        this["cabeca"].y = 12 * tomba
        this["tronco"].graus = 3 * tomba
        this["rabo"].graus = 14 * vaivem(t, .09f, .25f, 3, .04f)
        return@Encenacao
    }
    if (t < .69f) {
        val coca = janela(t, .33f, .59f, .05f)
        val e = onda((t - .33f) / .26f, 3) * coca
        val pes = onda((t - .33f) / .26f, 3, .22f) * coca
        val solto = onda((t - .59f) / .08f) * janela(t, .59f, .67f, .025f)
        with(this["tronco"]) {
            graus = rolaTronco.em(t) + 4 * e
            x = 14 * e
            y = -8 * abs(e) - 14 * arco(t, .26f, .31f)
        }
        // A cabeça fica no chão: é o corpo que se esfrega, e ela gira ao contrário.
        this["cabeca"].graus = rolaCabeca.em(t) - 8 * pes + 3 * solto
        this["rosto"].x = 4 * pes
        this["tras"].graus = rolaPerna.em(t) + 21 * pes
        this["tras_longe"].graus = -.8f * rolaPerna.em(t) - 21 * pes
        this["tras_pe"].graus = 14 * e - .4f * rolaPerna.em(t) + 9 * solto
        this["tras_longe_pe"].graus = -14 * e + .3f * rolaPerna.em(t)
        this["frente"].graus = rolaBraco.em(t) - 11 * pes
        this["frente_longe"].graus = .8f * rolaBraco.em(t) + 13 * pes
        this["frente_mao"].graus = -26 * e + .8f * rolaBraco.em(t) + 10 * solto
        this["frente_longe_mao"].graus = 24 * e - .6f * rolaBraco.em(t)
        this["lingua_fora"].graus += 9 * pes + 6 * solto
        this["rabo"].graus = 8 * pes + 17 * vaivem(t, .57f, .69f, 3, .03f)
        piscarEm(t, .64f, dura = .012f)
        return@Encenacao
    }
    // Sai agachado, estica as pernas e se sacode do focinho para trás.
    if (t < .86f) agachar(AGACHADO * (1 - rampa(t, .70f, .775f)))
    val sacode = janela(t, .76f, .87f, .03f)
    val k = (t - .76f) / .11f
    this["cabeca"].graus = 9 * onda(k, 4) * sacode
    this["tronco"].graus = 1.8f * onda(k, 4, .2f) * sacode
    this["rabo"].graus = 22 * onda(k, 4, .4f) * sacode + 18 * vaivem(t, .87f, 1f, 2, .04f)
    orelhas(14 * onda(k, 4, .25f) * sacode)
}

/** 1 é o latido todo para fora: sai de uma vez e murcha devagar. Antes de cada um ele se enche de ar. */
private val latidoSolta = Trilha(.11f, 0f, .165f, 1f, .24f, .9f, .37f, 0f, .47f, 0f, .53f, 1.12f, .61f, 1f, .75f, 0f)
private val latidoEnche = Trilha(0f, 0f, .10f, 1f, .18f, 0f, .35f, 0f, .455f, 1.1f, .54f, 0f)

private val latir = Encenacao(1.2f, false) { t ->
    val au = latidoSolta.em(t)
    val ar = latidoEnche.em(t)
    // O tranco do latido empurra o corpo todo para trás; a cabeça é que vai para cima.
    encher(1.7f * ar)
    esmagar(.05f * ar - .035f * au)
    this["tudo"].y = -9 * au
    this["tronco"].graus = -1.6f * au + .8f * ar
    this["cabeca"].graus = 5 * ar - 9 * au
    this["cabeca"].y += 7 * ar - 13 * au
    this["rosto"].y = -4 * au
    fecharBoca(.62f * ar)
    this["queixo"].sy *= 1 + .3f * au
    this["queixo"].y += 3 * au
    this["queixo"].sx = 1 - .04f * au
    this["lingua"].sy = 1 - .1f * au
    orelhas(9 * latidoSolta.em(t - .025f))
    for (l in LADOS) this[l.testa].y = -4 * au
    for (l in LADOS) with(this[l.aberto]) { sy = 1 - .22f * au }
    this["rabo"].graus = 20 * vaivem(t, 0f, 1f, 5, .12f)
    piscarEm(t, .86f, dura = .06f)
}

/** Puxa de uma vez, segura tremendo e cede devagar. */
private val puxao = Trilha(0f, -.75f, .24f, 1f, .52f, .75f, 1f, -.75f, volta = true)

private val puxar = Encenacao(.7f, true, Corpos(Corpo.PERFIL)) { t ->
    val f = puxao.em(t)
    val atras = puxao.em((t - .07f).mod(1f))
    // Peito baixo, traseiro para cima e patas da frente fincadas: é assim que filhote puxa brinquedo.
    this["tudo"].x = -16 - 11 * f
    this["tronco"].graus = 13 - 3 * f
    this["tronco"].y = 6f + 3 * f
    this["frente"].graus = -62 - 4 * f
    this["frente_canela"].graus = -4f
    this["frente_longe"].graus = -38 - 4 * f
    this["tras"].graus = -26 - 5 * f
    this["tras_canela"].graus = 12f + 5 * f
    this["tras_longe"].graus = -18 - 5 * f
    this["tras_longe_canela"].graus = 5 * f
    // Sacode a cabeça de um lado para o outro para arrancar da mão.
    this["cabeca"].graus = -8 - 4 * atras + 5 * onda(t, 2, .1f)
    this["cabeca"].x = -4 * atras
    this["rosto"].x = 3 * onda(t, 2, .18f)
    fecharBoca(.72f)
    this["lingua"].alfa = 0f
    for (l in LADOS) {
        this[l.testa].graus = -24f * l.s
        this[l.testa].y = 6f
    }
    orelhas(3 * atras)
    this["rabo"].graus = 18 * onda(t, 3)
}

private val passoPerna = Trilha(0f, -13f, .55f, 11f, .62f, 11f, .94f, -14f, 1f, -13f, volta = true)

/**
 * Segue um cheiro: o nariz, rente ao chão, vai de um lado ao outro do rastro e o corpo vai atrás. Puxa o ar em rajadas,
 * para um instante e puxa de novo.
 */
private val farejando = Encenacao(1.8f, true, Corpos(Corpo.RASTRO)) { t ->
    val p = t * 2
    val cheira = max(janela(t, .04f, .42f, .05f), janela(t, .56f, .90f, .05f))
    val puxa = cheira * (.5f + .5f * onda(t, 11))
    this["tudo"].y = -3 * abs(onda(p))
    this["tronco"].graus = 5 + 1.1f * onda(p, 2)
    for (i in PERNAS.indices) {
        val q = (p - PASSO_DA_PERNA[i]).mod(1f)
        this[PERNAS[i]].graus = passoPerna.em(q)
        this[CANELAS[i]].graus = 20 * arco(q, .56f, 1f)
    }
    // A cabeça vai atrás do nariz, que não descola do chão.
    val torce = embalo(t, 1, .06f)
    this["cabeca"].graus = 5 * torce
    this["apoio"].x = 12 * embalo(t)
    this["apoio"].y = -4 * torce - 4 * onda(p, 2)
    this["rosto"].x += 7 * embalo(t, 1, -.03f)
    this["rosto"].y += 2 * puxa
    with(this["nariz"]) {
        x += 2.5f * onda(t, 11, .25f) * cheira
        y -= 2.5f * puxa
        sx = 1 + .07f * puxa
    }
    for (l in LADOS) {
        this[l.pupila].x = 2f + 2 * embalo(t, 1, -.05f)
        this[l.pupila].y = 4f
        this[l.testa].y = -3 * puxa
    }
    piscarEm(t, .49f, dura = .04f)
    this["rabo"].graus = 10 * onda(t, 5)
}

private val CANELAS = Array(PERNAS.size) { "${PERNAS[it]}_canela" }

/** Quando cada perna de [PERNAS] dá o passo dela: três no chão, uma no ar. */
private val PASSO_DA_PERNA = floatArrayOf(0f, .5f, .28f, .78f)

fun encenar(a: Animacao): Encenacao = when (a) {
    Animacao.PARADO -> parado
    Animacao.FELIZ -> feliz
    Animacao.TRISTE -> triste
    Animacao.DORMINDO -> dormindo
    Animacao.COMENDO -> comendo
    Animacao.CARINHO -> carinho
    Animacao.CORRENDO -> correndo
    Animacao.PULO -> pulo
    Animacao.SACUDIR -> sacudir
    Animacao.SENTAR -> sentar
    Animacao.PATA -> pata
    Animacao.DEITAR -> deitar
    Animacao.ROLAR -> rolar
    Animacao.LATIR -> latir
    Animacao.PUXAR -> puxar
    Animacao.EM_PE -> emPe
    Animacao.SENTAR_DE_PE -> sentarDePe
    Animacao.FAREJANDO -> farejando
    Animacao.INDO -> indo
    Animacao.VINDO -> vindo
    Animacao.ESPIAR -> espiar
    Animacao.INCLINAR -> inclinar
    Animacao.BOCEJAR -> bocejar
    Animacao.COCAR -> cocar
    Animacao.LAMBER -> lamber
    Animacao.LINGUINHA -> linguinha
    Animacao.FUNGAR -> fungar
    Animacao.ESPREGUICAR -> espreguicar
    Animacao.ESPIRRAR -> espirrar
    Animacao.RODAR -> rodar
    Animacao.ORELHA -> orelha
    Animacao.DESCANSAR -> descansar
    Animacao.OFEGAR -> ofegar
    Animacao.SAPATEAR -> sapatear
    Animacao.CHAMAR -> chamar
    Animacao.CARETA -> careta
    Animacao.DANCAR -> dancar
    Animacao.PASSO_E -> passoE
    Animacao.PASSO_D -> passoD
    Animacao.PASSO_ALTO -> passoAlto
    Animacao.FESTA -> festa
    Animacao.VITORIA -> vitoria
    Animacao.DESFILAR -> desfilar
    Animacao.BEIJO -> beijo
    Animacao.CHEGADA -> chegada
}
