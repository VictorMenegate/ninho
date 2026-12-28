package com.victormenegate.ninho.filhote.arte

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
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
 * As que não voltam começam e terminam na pose de [Animacao.PARADO]; só [Animacao.SENTAR_DE_PE] começa em [Animacao.EM_PE].
 * [encena] recebe o ponto da volta, de 0 a 1.
 */
class Encenacao(
    val segundos: Float,
    val volta: Boolean,
    val corpo: Corpos = Corpos(Corpo.FRENTE),
    private val encena: Pose.(t: Float) -> Unit,
) {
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
    val mao = "mao_$l"
    val tras = "tras_$l"
    val orelha = "orelha_$l"
    val aberto = "aberto_$l"
    val pupila = "pupila_$l"
    val palpebra = "palpebra_$l"
    val testa = "testa_$l"
}

internal val LADOS = arrayOf(Lado(-1, "e"), Lado(1, "d"))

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
    this["coxa"].y = -5 * alto
    this["rabo"].graus = 25 * onda(t, 4)
    this["queixo"].sy = 1 + .1f * alto
    orelhas(4f)
    olhos("contente")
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
    this["coxa"].y = -5 * treme * coceira
    this["coxa"].graus = 2.5f * treme * coceira
    this["braco_d"].y = -4 * max(0f, onda(t, 22, .3f)) * coceira
}

private val correndo = Encenacao(.52f, true, Corpos(Corpo.PERFIL)) { t ->
    val ar = onda(t, 1, .1f)
    this["tudo"].y = -22 - 16 * ar
    this["tronco"].graus = -3 + 5 * onda(t, 1, .3f)
    this["frente"].graus = -18 - 46 * onda(t)
    this["frente_canela"].graus = 26 + 26 * onda(t, 1, .3f)
    this["frente_longe"].graus = -14 - 44 * onda(t, 1, .1f)
    this["frente_longe_canela"].graus = 26 + 26 * onda(t, 1, .4f)
    this["tras"].graus = 8 + 46 * onda(t, 1, -.06f)
    this["tras_canela"].graus = 20 + 26 * onda(t, 1, .2f)
    this["tras_longe"].graus = 6 + 44 * onda(t, 1, .06f)
    this["tras_longe_canela"].graus = 20 + 26 * onda(t, 1, .32f)
    this["rabo"].graus = -16 + 12 * onda(t, 1, .4f)
    this["cabeca"].graus = 5 - 5 * onda(t, 1, .35f)
    this["orelha_e"].graus = 30 + 16 * onda(t, 1, .5f)
    this["orelha_d"].graus = 12 + 10 * onda(t, 1, .5f)
}

/** Em que ponto do galope está a perna de um [lado], de 0 (pousou) a 1. As duas não batem juntas: a direita vem logo atrás. */
private fun daPerna(t: Float, lado: Int, atraso: Float = 0f) = (t - atraso - if (lado > 0) .24f else 0f).mod(1f)

/** De costas, a perna que deixa o chão mostra a sola até dobrar e sumir debaixo dele. */
private const val DEIXA_O_CHAO = .34f
private const val SOLA_SOME = .74f
private val solaSobe = Trilha(DEIXA_O_CHAO, 4f, .52f, -92f, SOLA_SOME, -128f)
private val solaAltura = Trilha(DEIXA_O_CHAO, .5f, .48f, 1.06f, .62f, .9f, SOLA_SOME, .5f)
private val pernaSobe = Trilha(0f, -14f, DEIXA_O_CHAO, 14f, SOLA_SOME, -84f, 1f, -14f)
private val pernaAltura = Trilha(0f, .92f, DEIXA_O_CHAO, 1.04f, SOLA_SOME, .6f, 1f, .92f)
private val coxaSobe = Trilha(0f, 2f, DEIXA_O_CHAO, 0f, .54f, -14f, .8f, -6f, 1f, 2f)
private val maoSobe = Trilha(0f, -8f, .36f, 10f, .6f, -70f, .85f, -60f, 1f, -8f)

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
    this["orelha_e"].graus = 12 + 26 * onda(t, 1, .62f)
    this["orelha_d"].graus = -12 - 26 * onda(t, 1, .66f)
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
private val bracoAltura = Trilha(0f, 1.08f, .36f, .95f, .56f, .6f, .72f, .66f, 1f, 1.08f)
private val bracoDesce = Trilha(0f, 6f, .36f, -4f, .6f, -8f, 1f, 6f)
private val bracoAbre = Trilha(0f, 0f, .36f, 2f, .6f, -9f, 1f, 0f)
private val pataAltura = Trilha(0f, 1.08f, .36f, .96f, .56f, .82f, .78f, 1.1f, 1f, 1.08f)
private val pataLargura = Trilha(0f, 1.12f, .36f, .97f, .6f, .94f, .84f, 1.12f, 1f, 1.12f)
private val trasDesce = Trilha(0f, 8f, .36f, -12f, .6f, -70f, .85f, -50f, 1f, 8f)

/** Correndo para cá. */
private val vindo = Encenacao(.52f, true, Corpos(Corpo.VINDO)) { t ->
    this["tudo"].y = -18 - 22 * onda(t, 1, .3f)
    this["tronco"].graus = 3 * onda(t, 1, .1f)
    this["tronco"].y = 6 * onda(t, 1, .55f)
    this["cabeca"].graus = 4 * onda(t, 1, .16f)
    this["cabeca"].y = 8 * onda(t, 1, .62f)
    this["orelha_e"].graus = 20 + 18 * onda(t, 1, .62f)
    this["orelha_d"].graus = -18 - 16 * onda(t, 1, .66f)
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

private val pulo = Encenacao(1.1f, false) { t ->
    val agacha = janela(t, 0f, .26f, .12f)
    val voo = arco(t, .24f, .74f)
    val cai = janela(t, .72f, .98f, .11f)
    this["tudo"].y = -84 * voo
    esmagar(.13f * agacha + .12f * cai - .07f * janela(t, .24f, .5f, .1f))
    this["cabeca"].y = 12 * agacha + 10 * cai - 6 * voo
    orelhas(26 * janela(t, .45f, .8f, .14f) - 12 * janela(t, .22f, .45f, .1f))
    this["braco_e"].graus = 20 * voo
    this["braco_d"].graus = -20 * voo
    this["rabo"].graus = 30 * voo
    if (voo > .15f) olhos("contente")
}

private val sacudir = Encenacao(1.5f, false, Corpos(Corpo.FRENTE, .1f to Corpo.PERFIL, .8f to Corpo.FRENTE)) { t ->
    val forca = janela(t, .06f, .94f, .22f)
    this["tronco"].graus = 5 * onda(t, 11) * forca
    this["tronco"].sx = 1 + .03f * onda(t, 22) * forca
    this["cabeca"].graus = 17 * onda(t, 11, .2f) * forca
    this["orelha_e"].graus = 26 * forca + 34 * onda(t, 11, .35f) * forca
    this["orelha_d"].graus = -26 * forca + 34 * onda(t, 11, .35f) * forca
    this["rabo"].graus = 30 * onda(t, 11, .5f) * forca
    if (forca > .1f) {
        olhos("fechado")
        fecharBoca(.8f)
    }
    esmagar(.1f * (janela(t, 0f, .12f, .05f) + janela(t, .88f, 1f, .05f)))
}

private val emPe = Encenacao(4f, true, Corpos(Corpo.PERFIL)) { t ->
    respirar(t, 2)
    piscarEm(t, .3f, .74f, dura = .02f)
    this["rabo"].graus = 16 * onda(t, 6)
    this["cabeca"].graus = 3 * onda(t, 1, .2f)
    orelhas(3 * onda(t, 2, .25f))
}

/** [levantaAntes] é para quem já está sentado: sem levantar, sentar não se vê. */
private fun sentando(corpos: Corpos) = Encenacao(1.2f, false, corpos) { t ->
    esmagar(.14f * janela(t, .02f, .22f, .09f) + .16f * janela(t, .42f, .72f, .1f) - .05f * janela(t, .68f, .9f, .08f))
    this["rabo"].graus = 20 * onda(t, 5) * rampa(t, .5f, .7f)
    this["cabeca"].y = 12 * janela(t, .42f, .72f, .1f)
    orelhas(14 * janela(t, .5f, .8f, .12f))
    if (t > .62f && t < .95f) olhos("contente")
}

private val sentar = sentando(Corpos(Corpo.FRENTE, .13f to Corpo.PERFIL, .5f to Corpo.FRENTE))
private val sentarDePe = sentando(Corpos(Corpo.PERFIL, .5f to Corpo.FRENTE))

/** A pata da esquerda do desenho, de sola para cá. Só girada, a perna sumiria atrás da coxa. */
internal fun Pose.erguerPata(quanto: Float, graus: Float) {
    if (quanto > .35f) {
        this["braco_e"].alfa = 0f
        this["patinha"].alfa = 1f
    }
    val k = .6f + .4f * quanto
    this["patinha"].sx = k
    this["patinha"].sy = k
    this["patinha"].graus = graus
}

private val pata = Encenacao(2f, false) { t ->
    val ergue = janela(t, .08f, .9f, .13f)
    erguerPata(ergue, -26 * (1 - ergue) + 7 * onda(t, 4) * janela(t, .28f, .78f, .1f))
    this["braco_e"].y = -12 * ergue
    this["cabeca"].graus = 9 * ergue
    this["tronco"].graus = 1.5f * ergue
    this["rabo"].graus = 20 * onda(t, 6) * ergue
    piscarEm(t, .5f)
}

private val deitar = Encenacao(2.6f, false, Corpos(Corpo.FRENTE, .1f to Corpo.DEITADO, .82f to Corpo.FRENTE)) { t ->
    esmagar(.24f * janela(t, .02f, .26f, .11f) + .2f * janela(t, .74f, .98f, .11f))
    this["rabo"].graus = 14 * onda(t, 6)
    this["cabeca"].graus = 5 * onda(t, 2) * janela(t, .2f, .8f, .1f)
    if (t in .3f..<.7f) olhos("contente")
}

/** Altura do meio dele deitado, contada do chão: é em volta daí que ele rola. */
private const val MEIO_DEITADO = 190f

/** Do meio dele deitado até o alto da cabeça, que encosta no chão de barriga para cima, e até o lado do corpo. */
private const val CABECA_DEITADO = 256f
private const val LADO_DEITADO = 245f

private val rolarCorpo = Trilha(.10f, 0f, .19f, -11f, .37f, 186f, .42f, 180f, .62f, 180f, .67f, 172f, .83f, 368f, .89f, 360f)
private val rolarAnda = Trilha(.08f, 0f, .19f, -34f, .30f, 12f, .40f, 24f, .62f, 24f, .76f, 46f, .88f, 20f, .95f, 0f)
private val rolarCabeca = Trilha(.10f, 0f, .17f, -9f, .25f, 16f, .33f, 0f, .62f, 0f, .71f, 16f, .84f, -10f, .92f, 0f)
private val rolarOrelhaE = Trilha(.12f, 0f, .20f, 14f, .28f, -20f, .40f, 26f, .62f, 26f, .69f, -14f, .76f, 8f, .84f, -14f, .92f, 0f)
private val rolarOrelhaD = Trilha(.12f, 0f, .20f, 6f, .25f, -10f, .29f, 24f, .34f, 8f, .41f, -36f, .62f, -36f, .74f, 10f, .84f, 18f, .92f, 0f)
private val rolarRabo = Trilha(.08f, 0f, .19f, 40f, .27f, 74f, .36f, 74f, .44f, -8f, .60f, -8f, .68f, 78f, .79f, 78f, .90f, 0f)

/** Pega impulso para um lado, vira com a cabeça na frente, rema de barriga para cima e completa a volta. */
private val rolar = Encenacao(3.2f, false, Corpos(Corpo.FRENTE, .08f to Corpo.DEITADO, .9f to Corpo.FRENTE)) { t ->
    val esmaga = .24f * janela(t, 0f, .17f, .07f) + .1f * janela(t, .8f, .92f, .05f) + .2f * janela(t, .86f, 1f, .06f)
    if (t !in .08f..<.9f) {
        esmagar(esmaga)
        this["tudo"].x = rolarAnda.em(t)
        this["rabo"].graus = 14 * onda(t, 8)
        return@Encenacao
    }
    val deCostas = janela(t, .36f, .68f, .06f)
    val coca = if (t in .36f..<.68f) onda((t - .4f) / .24f * 2.5f) * deCostas else 0f
    val giro = rolarCorpo.em(t) + 7 * coca
    val r = giro * PI.toFloat() / 180
    val lateral = abs(sin(r))

    // Ele gira encolhido e sobe o bastante para não entrar no chão: embaixo é quadrado, na cabeça é redondo.
    val encolhe = 1 - .3f * lateral
    val lado = LADO_DEITADO * encolhe * lateral
    val alto = if (cos(r) > 0) lado + MEIO_DEITADO * cos(r) else hypot(lado, CABECA_DEITADO * cos(r))
    val salto = 16 * (arco(t, .21f, .36f) + arco(t, .68f, .82f))
    with(this["tudo"]) {
        graus = giro
        x = -MEIO_DEITADO * sin(r) + rolarAnda.em(t)
        y = MEIO_DEITADO * cos(r) - alto - salto
        sx = encolhe * (1 + .7f * esmaga)
        sy = (1 - esmaga) * (1 + .02f * coca)
    }

    // Deitado ele é reto embaixo. Virando, aparece o que o chão escondia: a barriga e as patas de trás.
    val vira = rampa(giro, 20f, 120f) * (1 - rampa(giro, 240f, 340f))
    val inclina = abs(if (giro < 180) giro else 360 - giro)
    val barriga = max(vira, .26f * min(1f, inclina / 8))
    this["barriga"].alfa = if (barriga > 0) 1f else 0f
    this["barriga"].sy = barriga
    this["pe"].alfa = (1 - 3 * vira).coerceAtLeast(0f)
    val rema = onda(t, 11) * deCostas
    for (l in LADOS) {
        with(this[l.sola]) {
            alfa = if (vira > .05f) 1f else 0f
            y = -150 * (1 - vira)
            graus = -8 * l.s + 12 * rema
        }
        with(this[l.braco]) {
            x = 6 * l.s * vira
            y = 46 * vira - 16 * l.s * rema
            graus = 16 * l.s * vira - 10 * rema
        }
    }
    this["rabo"].graus = rolarRabo.em(t) + 18 * onda(t, 14) * deCostas
    this["cabeca"].graus = rolarCabeca.em(t) - 6 * coca
    this["orelha_e"].graus = rolarOrelhaE.em(t) + 5 * rema
    this["orelha_d"].graus = rolarOrelhaD.em(t) - 5 * rema
    if (t in .19f..<.88f) olhos("contente")
    else if (t < .19f) for (l in LADOS) this[l.pupila].x = 4 * rampa(t, .1f, .15f)
}

private val latir = Encenacao(1.2f, false) { t ->
    val au = max(janela(t, .1f, .36f, .09f), janela(t, .48f, .74f, .09f))
    this["cabeca"].graus = -7 * au
    this["cabeca"].y = -12 * au
    this["queixo"].sy = .62f + .6f * au
    this["queixo"].y = -20 * (1 - au) * janela(t, .02f, .9f, .08f)
    this["tronco"].sy = 1 + .035f * au
    esmagar(-.02f * au)
    orelhas(14 * au)
    this["rabo"].graus = 22 * onda(t, 5)
}

private val puxar = Encenacao(.7f, true, Corpos(Corpo.PERFIL)) { t ->
    val f = onda(t)
    // Peito baixo, traseiro para cima e patas da frente fincadas: é assim que filhote puxa brinquedo.
    this["tudo"].x = -14 + 8 * f
    this["tronco"].graus = 13 + 2 * f
    this["tronco"].y = 6f
    this["frente"].graus = -62 + 3 * f
    this["frente_canela"].graus = -4f
    this["frente_longe"].graus = -54 + 3 * f
    this["tras"].graus = -26 + 3 * f
    this["tras_canela"].graus = 12f
    this["tras_longe"].graus = -18 + 3 * f
    this["cabeca"].graus = -8 + 5 * onda(t, 2)
    fecharBoca(.72f)
    this["lingua"].alfa = 0f
    for (l in LADOS) {
        this[l.testa].graus = -24f * l.s
        this[l.testa].y = 6f
    }
    orelhas(8 * onda(t, 2, .2f))
    this["rabo"].graus = 18 * onda(t, 4)
}

/** Anda devagar com o focinho no chão, cheirando depressa. */
private val farejando = Encenacao(.9f, true, Corpos(Corpo.PERFIL)) { t ->
    this["tudo"].y = -3 * abs(onda(t))
    this["tronco"].graus = 10 + 1.5f * onda(t, 2)
    this["tronco"].y = 4f
    for ((perna, atraso) in listOf("frente" to 0f, "tras_longe" to .1f, "tras" to .5f, "frente_longe" to .6f)) {
        this[perna].graus = -10 + 20 * onda(t, 1, atraso)
        this["${perna}_canela"].graus = 14 * max(0f, onda(t, 1, atraso + .25f))
    }
    this["cabeca"].x = 6 + 5 * onda(t)
    this["cabeca"].y = 196 + 4 * onda(t, 3)
    this["cabeca"].graus = 17 + 2.5f * onda(t, 3, .2f)
    this["rosto"].y = 5 + 2.5f * onda(t, 6)
    fecharBoca(1f)
    for (l in LADOS) this[l.pupila].y = 9f
    piscarEm(t, .4f, dura = .05f)
    orelhas(-6 + 4 * onda(t, 2, .2f))
}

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
    Animacao.CARETA -> careta
    Animacao.DANCAR -> dancar
    Animacao.PASSO_E -> passoE
    Animacao.PASSO_D -> passoD
    Animacao.PASSO_ALTO -> passoAlto
}
