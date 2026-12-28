package com.victormenegate.ninho.filhote.arte

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * O que ele faz ao longo do tempo. [segundos] é uma volta inteira; [volta] diz se ela se repete.
 * As que não voltam começam e terminam na pose de [Animacao.PARADO]; só [Animacao.SENTAR_DE_PE] começa em [Animacao.EM_PE].
 */
class Encenacao(
    val segundos: Float,
    val volta: Boolean,
    val corpo: (t: Float) -> Corpo = { Corpo.FRENTE },
    /** [t] vai de 0 a 1 dentro da volta. */
    val posar: Pose.(t: Float) -> Unit,
)

internal fun onda(t: Float, vezes: Int = 1, atraso: Float = 0f) = sin((t * vezes - atraso) * 2 * PI).toFloat()

/** Sobe de 0 a 1 entre [de] e [ate], suave nas pontas. */
internal fun rampa(t: Float, de: Float, ate: Float): Float {
    val k = ((t - de) / (ate - de)).coerceIn(0f, 1f)
    return k * k * (3 - 2 * k)
}

/** Sobe, fica e desce: 0 fora de [de]..[ate], 1 no miolo. */
internal fun janela(t: Float, de: Float, ate: Float, borda: Float) = rampa(t, de, de + borda) * (1 - rampa(t, ate - borda, ate))

/** Montinho de 0 a 1 e de volta a 0, como o arco de um pulo. */
internal fun arco(t: Float, de: Float, ate: Float): Float {
    val k = ((t - de) / (ate - de)).coerceIn(0f, 1f)
    return 4 * k * (1 - k)
}

/** Pares (quando, quanto), com passagem suave de um para o outro. Antes do primeiro e depois do último, fica parado. */
internal class Trilha(private vararg val pares: Float) {
    fun em(t: Float): Float {
        for (i in 0..<pares.size - 2 step 2) {
            if (t < pares[i + 2]) return pares[i + 1] + (pares[i + 3] - pares[i + 1]) * rampa(t, pares[i], pares[i + 2])
        }
        return pares.last()
    }
}

/** Esquerda e direita dele no desenho, e para que lado cada uma vai. */
private val LADOS = listOf("e" to -1, "d" to 1)

/** Nomes prontos: isto roda a cada quadro, em toda tela com ele. */
private val OLHOS = listOf("aberto", "contente", "fechado", "coracao").map { Triple(it, "${it}_e", "${it}_d") }

internal fun Pose.olhos(qual: String) {
    for ((nome, e, d) in OLHOS) {
        val alfa = if (nome == qual) 1f else 0f
        this[e].alfa = alfa
        this[d].alfa = alfa
    }
}

/** [quanto] de 0 (aberto) a 1 (fechado). */
internal fun Pose.piscar(quanto: Float) {
    if (quanto > .8f) return olhos("fechado")
    this["aberto_e"].sy *= 1 - quanto
    this["aberto_d"].sy *= 1 - quanto
}

internal fun Pose.piscarEm(t: Float, vararg quando: Float, dura: Float = .035f) =
    piscar(quando.maxOf { max(0f, 1 - abs(t - it) / dura) })

/** De 0 (boca de fábrica, aberta) a 1 (fechada). */
internal fun Pose.fecharBoca(quanto: Float) {
    this["queixo"].y -= 34 * quanto
    this["queixo"].sy *= 1 - .45f * quanto
    if (quanto > .6f) this["lingua"].alfa = 0f
}

internal fun Pose.respirar(t: Float, vezes: Int = 1, forca: Float = 1f) {
    val r = onda(t, vezes)
    this["tronco"].sy *= 1 + .012f * r * forca
    this["tronco"].sx *= 1 - .006f * r * forca
    this["cabeca"].y -= 1.5f * r * forca
}

internal fun Pose.orelhas(graus: Float) {
    this["orelha_e"].graus += graus
    this["orelha_d"].graus -= graus
}

/** Esmaga (positivo) ou estica (negativo) sem mudar o volume. */
internal fun Pose.esmagar(quanto: Float) {
    this["tudo"].sy *= 1 - quanto
    this["tudo"].sx *= 1 + quanto * .7f
}

private val parado = Encenacao(5f, true) { t ->
    respirar(t, 2)
    piscarEm(t, .22f, .27f, .71f, dura = .018f)
    this["rabo"].graus = 9 * onda(t, 5)
    this["cabeca"].graus = 3 * onda(t) + 1.5f * onda(t, 2, .2f)
    orelhas(2f * onda(t, 2, .25f))
    this["lingua"].sy = 1 + .05f * onda(t, 5)
}

private val feliz = Encenacao(1.2f, true) { t ->
    val salto = abs(onda(t, 1))
    this["tudo"].y = -16 * salto
    esmagar(.045f * (1 - salto) - .02f)
    this["rabo"].graus = 26 * onda(t, 3)
    this["cabeca"].graus = 7 * onda(t)
    this["queixo"].sy = 1 + .06f * salto
    orelhas(10 * salto - 3)
    olhos("contente")
}

private val triste = Encenacao(5f, true) { t ->
    respirar(t, 1, 1.4f)
    this["cabeca"].graus = 12 + 2 * onda(t)
    this["cabeca"].y += 26
    this["queixo"].alfa = 0f
    this["sorriso"].alfa = 0f
    this["boca_triste"].alfa = 1f
    for ((l, s) in LADOS) {
        this["palpebra_$l"].sy = .38f
        this["palpebra_$l"].graus = 18f * s
        this["testa_$l"].graus = 22f * s
        this["testa_$l"].y = -5f
        this["pupila_$l"].y = 2f + 2 * onda(t, 1, .3f)
    }
    this["orelha_e"].graus = -9f
    this["orelha_d"].graus = 11f
    this["rabo"].graus = -6 + 3 * onda(t)
    if (abs(t - .5f) < .02f) olhos("fechado")
}

private val dormindo = Encenacao(4.4f, true, { Corpo.DEITADO }) { t ->
    val r = onda(t)
    this["tronco"].sy = 1 + .035f * r
    this["tronco"].sx = 1 + .008f * r
    olhos("fechado")
    fecharBoca(1f)
    this["cabeca"].y = 30 - 4 * r
    this["cabeca"].graus = -5 + r
    orelhas(-2 * r)
    this["rabo"].graus = 2 * onda(t, 1, .2f)
}

private val comendo = Encenacao(.9f, true) { t ->
    val m = abs(onda(t, 1))
    this["cabeca"].y = 34 + 7 * onda(t, 2)
    this["cabeca"].graus = 13 + 2 * onda(t)
    fecharBoca(.95f - .5f * m)
    olhos("contente")
    orelhas(4 * onda(t, 2, .15f))
    this["rabo"].graus = 18 * onda(t, 2)
}

private val carinho = Encenacao(1.6f, true) { t ->
    respirar(t)
    olhos("contente")
    fecharBoca(.9f)
    this["cabeca"].graus = 6 + 8 * onda(t)
    this["cabeca"].y = -7 + 4 * onda(t, 2)
    this["cabeca"].sy = 1 + .015f * onda(t, 2)
    orelhas(-7 + 5 * onda(t, 2, .2f))
    this["rabo"].graus = 20 * onda(t, 3)
    this["braco_d"].y = -5 * max(0f, onda(t, 6))
}

private val correndo = Encenacao(.52f, true, { Corpo.PERFIL }) { t ->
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
private val indo = Encenacao(.52f, true, { Corpo.COSTAS }) { t ->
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
    for ((l, s) in LADOS) {
        val p = daPerna(t, s)
        val chuta = p > DEIXA_O_CHAO && p < SOLA_SOME
        with(this["sola_$l"]) {
            alfa = if (chuta) 1f else 0f
            y = solaSobe.em(p)
            sy = solaAltura.em(p)
            sx = .8f + .25f * sy
            graus = -6f * s
        }
        with(this["perna_$l"]) {
            alfa = if (chuta) 0f else 1f
            y = pernaSobe.em(p)
            sy = pernaAltura.em(p)
        }
        this["coxa_$l"].y = coxaSobe.em(p)
        this["mao_$l"].y = maoSobe.em(daPerna(t, s, .5f))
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
private val vindo = Encenacao(.52f, true, { Corpo.VINDO }) { t ->
    this["tudo"].y = -18 - 22 * onda(t, 1, .3f)
    this["tronco"].graus = 3 * onda(t, 1, .1f)
    this["tronco"].y = 6 * onda(t, 1, .55f)
    this["cabeca"].graus = 4 * onda(t, 1, .16f)
    this["cabeca"].y = 8 * onda(t, 1, .62f)
    this["orelha_e"].graus = 20 + 18 * onda(t, 1, .62f)
    this["orelha_d"].graus = -18 - 16 * onda(t, 1, .66f)
    this["rabo"].graus = 54 * onda(t, 2)
    for ((l, s) in LADOS) {
        val p = daPerna(t, s)
        val estica = bracoAltura.em(p)
        with(this["braco_$l"]) {
            sy = estica
            y = bracoDesce.em(p)
            graus = s * bracoAbre.em(p)
        }
        // A pata não encolhe com a perna.
        with(this["pata_$l"]) {
            sy = pataAltura.em(p) / estica
            sx = pataLargura.em(p)
        }
        this["tras_$l"].y = trasDesce.em(daPerna(t, s, .5f))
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

private val sacudir = Encenacao(1.5f, false, { t -> if (t < .06f || t > .94f) Corpo.FRENTE else Corpo.PERFIL }) { t ->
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

private val emPe = Encenacao(4f, true, { Corpo.PERFIL }) { t ->
    respirar(t, 2)
    piscarEm(t, .3f, .74f, dura = .02f)
    this["rabo"].graus = 16 * onda(t, 6)
    this["cabeca"].graus = 3 * onda(t, 1, .2f)
    orelhas(3 * onda(t, 2, .25f))
}

/** [levantaAntes] é para quem já está sentado: sem levantar, sentar não se vê. */
private fun sentando(levantaAntes: Boolean) = Encenacao(
    1.2f, false, { t -> if (t < .5f && (t >= .12f || !levantaAntes)) Corpo.PERFIL else Corpo.FRENTE },
) { t ->
    esmagar(.14f * janela(t, .02f, .22f, .09f) + .16f * janela(t, .42f, .72f, .1f) - .05f * janela(t, .68f, .9f, .08f))
    this["rabo"].graus = 20 * onda(t, 5) * rampa(t, .5f, .7f)
    this["cabeca"].y = 12 * janela(t, .42f, .72f, .1f)
    orelhas(14 * janela(t, .5f, .8f, .12f))
    if (t > .62f && t < .95f) olhos("contente")
}

private val sentar = sentando(levantaAntes = true)
private val sentarDePe = sentando(levantaAntes = false)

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

private val deitar = Encenacao(2.6f, false, { t -> if (t in .14f..<.86f) Corpo.DEITADO else Corpo.FRENTE }) { t ->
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
private val rolar = Encenacao(3.2f, false, { t -> if (t in .08f..<.92f) Corpo.DEITADO else Corpo.FRENTE }) { t ->
    val esmaga = .24f * janela(t, 0f, .17f, .07f) + .1f * janela(t, .8f, .92f, .05f) + .2f * janela(t, .86f, 1f, .06f)
    if (t !in .08f..<.92f) {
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
    for ((l, s) in LADOS) {
        with(this["sola_$l"]) {
            alfa = if (vira > .05f) 1f else 0f
            y = -150 * (1 - vira)
            graus = -8 * s + 12 * rema
        }
        with(this["braco_$l"]) {
            x = 6 * s * vira
            y = 46 * vira - 16 * s * rema
            graus = 16 * s * vira - 10 * rema
        }
    }
    this["rabo"].graus = rolarRabo.em(t) + 18 * onda(t, 14) * deCostas
    this["cabeca"].graus = rolarCabeca.em(t) - 6 * coca
    this["orelha_e"].graus = rolarOrelhaE.em(t) + 5 * rema
    this["orelha_d"].graus = rolarOrelhaD.em(t) - 5 * rema
    if (t in .19f..<.88f) olhos("contente")
    else if (t < .19f) for ((l, _) in LADOS) this["pupila_$l"].x = 4 * rampa(t, .1f, .15f)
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

private val puxar = Encenacao(.7f, true, { Corpo.PERFIL }) { t ->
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
    for ((l, s) in listOf("e" to 1, "d" to -1)) {
        this["testa_$l"].graus = 24f * s
        this["testa_$l"].y = 6f
    }
    orelhas(8 * onda(t, 2, .2f))
    this["rabo"].graus = 18 * onda(t, 4)
}

/** Anda devagar com o focinho no chão, cheirando depressa. */
private val farejando = Encenacao(.9f, true, { Corpo.PERFIL }) { t ->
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
    for (l in listOf("e", "d")) this["pupila_$l"].y = 9f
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
