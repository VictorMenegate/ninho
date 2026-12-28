package com.victormenegate.ninho.filhote.arte

import kotlin.math.abs
import kotlin.math.max

/*
 * As comemorações. Cada ato tem hora certa, então aqui o ponto da volta vira segundos (`s`) logo na entrada.
 */

/** Uma volta inteira no lugar, para a direita dele. */
private val NUMA_VOLTA = arrayOf(Corpo.FRENTE, Corpo.PERFIL, Corpo.COSTAS, Corpo.PERFIL, Corpo.FRENTE)

/** O corpo certo para ele virado [graus]; [empe] vai de 0, sentado, a 1. */
private fun Pose.darAVolta(corpo: Corpo, graus: Float, empe: Float) =
    girar(corpo, graus, graus - quarto(graus) * 90, quarto(graus) % 4 == 3, empe)

/** Uma pata para o alto, a da direita do desenho. A da esquerda é [abanarPata]. */
private fun Pose.abanarADireita(f: Float) = with(this["braco_d"]) {
    graus = -64 * f
    y = -32 * f
}

// ---- nível novo ----

/** Quando ele sai do chão e quando cai, em segundos: a música do nível é acertada pelo salto, e o confete, pela queda. */
const val FESTA_SALTA = .64f
const val FESTA_CAI = 1.4f

/** Daqui em diante ele já se sentou, e é só este pedaço que se repete. */
private const val FESTA_SENTOU = 3.5f
private const val FESTA = 5.9f

private fun voltaDaFesta(t: Float) = 360 * rampa(t * FESTA, FESTA_SALTA - .04f, FESTA_CAI - .08f)
private val corpoNaFesta = girando(NUMA_VOLTA, ::voltaDaFesta)

/** Agacha e segura, estica, voa, cai e ainda afunda; no fim, senta. */
private val festaEsmaga = Trilha(
    0f, 0f, .20f, .15f, .54f, .21f, .70f, -.16f, .90f, -.04f, 1.26f, -.07f, 1.40f, -.01f, 1.49f, .22f, 1.64f, -.07f, 1.76f, .02f, 1.84f, 0f,
    2.98f, 0f, 3.09f, .11f, 3.24f, -.035f, 3.40f, 0f,
)
private val festaCabeca = Trilha(
    0f, 0f, .20f, 17f, .54f, 22f, .70f, -12f, .90f, -5f, 1.26f, -9f, 1.40f, 0f, 1.53f, 24f, 1.68f, -6f, 1.82f, 0f,
    2.98f, 0f, 3.12f, 12f, 3.32f, -17f, 3.5f, -14f,
)

/**
 * A festa do nível novo, em atos: agacha tremendo de alegria, salta dando uma volta inteira, cai amassado, sapateia, joga
 * uma pata para cada lado e senta de peito estufado, que é como ele fica.
 */
internal val festa = Encenacao(FESTA, true, corpoNaFesta, refrao = FESTA_SENTOU / FESTA, parada = FESTA_SENTOU / FESTA) { t ->
    val s = t * FESTA
    val virado = voltaDaFesta(t)
    val corpo = corpoNaFesta(t)
    val voa = janela(s, FESTA_SALTA - .02f, FESTA_CAI + .02f, .12f)
    // Não cabe em si: o tremor cresce até ele soltar.
    val treme = janela(s, .06f, FESTA_SALTA, .14f) * (.5f + .8f * s)
    val sapateia = janela(s, 1.74f, 2.36f, .08f)
    val passo = onda((s - 1.74f) / .62f, 3)
    val esquerda = janela(s, 2.30f, 2.68f, .12f)
    val direita = janela(s, 2.62f, 3.02f, .12f)
    val orgulho = rampa(s, 3.0f, 3.36f)
    val fim = (s - FESTA_SENTOU) / (FESTA - FESTA_SENTOU)

    with(this["tudo"]) {
        x = 3 * onda(s, 14) * treme + 11 * passo * sapateia - 44 * esquerda + 44 * direita
        y = -subida(corpo, 190 * arco(s, FESTA_SALTA, FESTA_CAI)) - 12 * abs(passo) * sapateia - 46 * arco(s, 2.30f, 2.60f) - 46 * arco(s, 2.64f, 2.94f)
    }
    // Sentado, ele cresce: o peito enche, o corpo estica e o queixo sobe.
    esmagar(festaEsmaga.em(s) - .035f * orgulho)
    this["tronco"].graus = 1.3f * onda(s, 14, .1f) * treme + 4 * passo * sapateia - 11 * esquerda + 11 * direita
    this["cabeca"].y = festaCabeca.em(s) - 7 * sapateia - 10 * (esquerda + direita)
    this["cabeca"].graus = 2f * onda(s, 14, .3f) * treme - 5 * passo * sapateia + 13 * esquerda - 13 * direita +
        orgulho * (-3 + 6 * embalo(fim))
    for (l in LADOS) with(this[l.braco]) {
        val esta = max(0f, -l.s * passo) * sapateia
        graus = -26f * l.s * voa - 4f * l.s * esta
        y = -18 * voa - 44 * esta
    }
    if (esquerda > 0) abanarPata(esquerda)
    if (direita > 0) abanarADireita(direita)
    for (l in LADOS) this[l.coxa].y = -10 * voa
    this["frente"].graus = -44 * voa
    this["frente_longe"].graus = -30 * voa
    this["tras"].graus = 38 * voa
    this["tras_longe"].graus = 24 * voa
    // O rabo a mil, em cada ato no passo dele; sentado, bate oito vezes por volta.
    this["rabo"].graus = 24 * onda(s, 7) * janela(s, 0f, FESTA_SALTA + .1f, .12f) + 26 * voa +
        30 * onda((s - 1.74f) / .62f, 3, .1f) * sapateia + 28 * onda(s, 3) * janela(s, 2.3f, 3.1f, .1f) + 27 * onda(fim, 8) * orgulho
    this["queixo"].sy = 1 + .12f * (voa + treme * .5f)
    encher((3.4f + 1.5f * folego(fim * 2)) * orgulho)
    this["rosto"].y = -8 * orgulho
    orelhas(9 * treme + 8 * voa + 14 * (esquerda + direita) + 5 * orgulho)
    for (l in LADOS) this[l.testa].y = -6 * treme
    pupilas(0f, -5 * treme)
    olhos("contente", rampa(s, FESTA_SALTA - .14f, FESTA_SALTA - .02f))
    // Só no ar ele gira: de pé, e de novo sentado antes de tocar o chão.
    if (virado > 0 && virado < 360) darAVolta(corpo, virado, janela(s, FESTA_SALTA, FESTA_CAI - .06f, .14f))
}

// ---- jogo ganho ----

private const val VITORIA = 1.2f
private val vitoriaEsmaga = Trilha(0f, 0f, .14f, .15f, .22f, .16f, .31f, -.13f, .44f, -.03f, .66f, -.05f, .76f, 0f, .85f, .16f, .98f, -.04f, 1.12f, 0f)
private val vitoriaCabeca = Trilha(0f, 0f, .15f, 15f, .22f, 15f, .32f, -12f, .5f, -6f, .68f, -8f, .88f, 17f, 1.02f, -4f, 1.16f, 0f)

/** Um pulo só, com as duas patas para o alto; no fim ele continua sorrindo. */
internal val vitoria = Encenacao(VITORIA, false, parada = .97f / VITORIA) { t ->
    val s = t * VITORIA
    val patas = janela(s, .2f, 1.12f, .17f)
    this["tudo"].y = -128 * arco(s, .26f, .78f)
    esmagar(vitoriaEsmaga.em(s))
    this["tronco"].graus = 1.5f * vaivem(s, .03f, .26f, 2, .06f)
    this["cabeca"].y = vitoriaCabeca.em(s)
    this["cabeca"].graus = -6 * patas + 5 * vaivem(s, .3f, 1.1f, 2, .15f)
    abanarPata(patas)
    abanarADireita(patas)
    for (l in LADOS) this[l.coxa].y = -9 * janela(s, .26f, .8f, .1f)
    this["rabo"].graus = 28 * vaivem(s, 0f, VITORIA, 5, .15f)
    this["queixo"].sy = 1 + .12f * patas
    orelhas(20 * patas)
    olhos("contente", rampa(s, .06f, .18f))
}

// ---- roupa nova ----

private const val DESFILE = 1.5f
private fun voltaDoDesfile(t: Float) = 360 * rampa(t * DESFILE, .06f, .92f)
private val corpoNoDesfile = girando(NUMA_VOLTA, ::voltaDoDesfile)

/** Dá uma volta para ser visto de todos os lados e posa, piscando um olho. */
internal val desfilar = Encenacao(DESFILE, false, corpoNoDesfile, parada = 1.16f / DESFILE) { t ->
    val s = t * DESFILE
    val virado = voltaDoDesfile(t)
    val anda = janela(s, .08f, .92f, .1f)
    val pose = janela(s, .88f, DESFILE, .14f)
    val passada = onda(virado / 180)
    esmagar(.07f * janela(s, 0f, .16f, .07f) + .09f * janela(s, .84f, 1.02f, .08f) - .04f * janela(s, .98f, 1.2f, .09f))
    this["tudo"].y = -13 * abs(passada) * anda
    for (perna in PERNAS) this[perna].graus = 26 * onda(virado / 180, 1, if (perna.startsWith("frente")) 0f else .5f) * anda
    this["rabo"].graus = 22 * onda(s, 4)
    encher(2.4f * pose)
    this["cabeca"].graus = 16 * pose
    this["cabeca"].y = -10 * pose
    this["braco_d"].graus = -15 * pose
    this["braco_d"].y = -12 * pose
    orelhas(8 * pose)
    if (virado > 0 && virado < 360) darAVolta(corpoNoDesfile(t), virado, anda)
    olhos("contente", janela(s, .06f, .98f, .07f))
    piscarUmOlho(janela(s, 1.04f, 1.38f, .07f))
}

/** Só o da direita do desenho. */
private fun Pose.piscarUmOlho(quanto: Float) {
    if (quanto <= 0) return
    if (quanto <= .5f) {
        this["aberto_d"].sy *= 1 - quanto
        return
    }
    this["aberto_d"].alfa = 0f
    this["contente_d"].alfa = 1f
}

// ---- beijo ----

private const val BEIJO = 2.2f

/** Em que instante, em segundos, a língua toca a tela. */
const val BEIJO_LAMBE = .62f
private val beijoLingua = Trilha(.40f, 0f, .62f, 1.7f, .78f, 1.45f, .90f, .3f, 1.08f, 1.7f, 1.24f, 1.45f, 1.42f, 0f)
private val beijoSobe = Trilha(.34f, 0f, .46f, 18f, .74f, -24f, .92f, 16f, 1.20f, -22f, 1.5f, 0f)

/** Chega o rosto para perto, dá duas lambidas de baixo para cima e volta satisfeito. */
internal val beijo = Encenacao(BEIJO, false, parada = BEIJO_LAMBE / BEIJO) { t ->
    val s = t * BEIJO
    val perto = janela(s, 0f, 2.0f, .42f)
    with(this["tudo"]) {
        sx = 1 + .07f * perto
        sy = 1 + .07f * perto
        y = 16 * perto
    }
    with(this["cabeca"]) {
        sx *= 1 + .52f * perto
        sy *= 1 + .52f * perto
        y += 96 * perto + beijoSobe.em(s)
        graus = 5 * janela(s, .34f, 1.5f, .14f)
    }
    this["rosto"].y = .35f * beijoSobe.em(s)
    fecharBoca(janela(s, .30f, 1.6f, .12f))
    lingua(beijoLingua.em(s))
    this["lambida"].sx *= 1.18f
    this["rabo"].graus = 24 * vaivem(s, 0f, BEIJO, 8, .3f)
    orelhas(9 * perto)
    pupilas(0f, 4 * janela(s, .05f, .5f, .15f))
    olhos("contente", janela(s, .44f, 2.1f, .07f))
}

// ---- chegada ----

/** O lado do quadro dele, em medidas do desenho. */
private const val QUADRO = 800f
private const val CHEGADA = 1.8f
private const val CORRE = 1.9f
private const val FREIA = .52f
private const val PAROU = .98f

/**
 * A que distância do lugar dele ele está no ponto [t] da [Animacao.CHEGADA], em quadros: vem de fora da tela, pela
 * esquerda, sempre na mesma pressa, e a perde na freada. A sombra e a poeira, que não são dele, vão junto por aqui.
 */
fun longeNaChegada(t: Float): Float {
    val s = t * CHEGADA
    val freada = PAROU - FREIA
    val u = (s - FREIA).coerceIn(0f, freada)
    return CORRE * (s.coerceAtMost(FREIA) - FREIA + u - u * u / (2 * freada) - freada / 2)
}

/** Em que ponto da [Animacao.CHEGADA] ele crava as patas. */
const val CHEGADA_FREIA = FREIA / CHEGADA

private val chegadaEsmaga = Trilha(.98f, 0f, 1.16f, 0f, 1.25f, .12f, 1.39f, -.04f, 1.52f, 0f)
private val chegadaCabeca = Trilha(1.12f, 0f, 1.27f, 15f, 1.42f, -5f, 1.55f, 0f)

/** Entra galopando de lado, freia derrapando e senta, abanando de quem estava com saudade. */
internal val chegada = Encenacao(CHEGADA, false, Corpos(Corpo.PERFIL, 1.12f / CHEGADA to Corpo.FRENTE), parada = 1f, deFora = true) { t ->
    val s = t * CHEGADA
    val para = rampa(s, FREIA, .74f)
    if (para < 1) {
        galopar((s / .42f).mod(1f))
        acalmar(para)
    }
    val derrapa = janela(s, FREIA, 1.12f, .16f)
    this["tudo"].x += longeNaChegada(t) * QUADRO
    this["tronco"].graus += -13 * derrapa
    this["frente"].graus += -36 * derrapa
    this["frente_longe"].graus += -26 * derrapa
    this["tras"].graus += -30 * derrapa
    this["tras_longe"].graus += -20 * derrapa
    this["cabeca"].graus += 13 * derrapa
    esmagar(.07f * derrapa + chegadaEsmaga.em(s))
    this["cabeca"].y += chegadaCabeca.em(s)
    this["rabo"].graus += 30 * onda(s, 5) * janela(s, 1.1f, CHEGADA, .12f)
    olhos("contente", janela(s, .86f, 1.76f, .07f))
}
