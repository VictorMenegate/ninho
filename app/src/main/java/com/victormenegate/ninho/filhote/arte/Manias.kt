package com.victormenegate.ninho.filhote.arte

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/*
 * As manias: o que ele faz quando ninguém mexe com ele. Todas saem da pose de parado e voltam a ela, sem parar de
 * respirar no meio, para uma emendar na outra.
 */

/** Respira e abana como em parado, enquanto faz outra coisa: o rabo ora varre largo, ora quase para. */
private fun Pose.aToa(t: Float, respira: Int, abana: Int, graus: Float = 9f) {
    respirar(t, respira)
    this["rabo"].graus = graus * onda(t, abana) * (.6f + .5f * onda(t, 1, .08f))
}

/** Olhos semicerrados: 0 é aberto, 1 é fechado. A pálpebra cai mais no canto de fora: reta, ele parece bravo. */
private fun Pose.palpebras(quanto: Float) {
    if (quanto > .85f) return olhos("fechado")
    this["palpebra_e"].sy = quanto
    this["palpebra_d"].sy = quanto
    this["palpebra_e"].graus = -15f
    this["palpebra_d"].graus = 15f
}

internal fun Pose.pupilas(x: Float, y: Float = 0f) {
    for (p in PUPILAS) {
        this[p].x += x
        this[p].y += y
    }
}

/** A língua com a boca fechada: [quanto] positivo sobe até o nariz, negativo fica pendurada. */
internal fun Pose.lingua(quanto: Float, graus: Float = 0f) = with(this["lambida"]) {
    alfa = if (abs(quanto) > .06f) 1f else 0f
    sy = quanto
    sx = .82f + .18f * abs(quanto)
    this.graus = graus
}

private val espiarPupila = Trilha(0f, 0f, .06f, -6f, .40f, -5f, .47f, 6f, .80f, 5f, .90f, 0f)
private val espiarRosto = Trilha(.04f, 0f, .15f, -13f, .20f, -11f, .43f, -10f, .58f, 13f, .64f, 11f, .82f, 10f, .95f, 0f)
private val espiarCabeca = Trilha(.06f, 0f, .19f, -10f, .25f, -7f, .44f, -7f, .60f, 12f, .67f, 9f, .83f, 9f, .98f, 0f)
private val espiarTronco = Trilha(.09f, 0f, .26f, -1.8f, .46f, -1.6f, .66f, 2f, .85f, 1.8f, .99f, 0f)

/** As orelhas ouvem antes de tudo: sobem de uma vez, e de novo quando o barulho muda de lado. */
private val espiarOrelha = Trilha(.005f, 0f, .035f, 17f, .08f, 9f, .41f, 8f, .445f, 17f, .50f, 9f, .84f, 8f, .97f, 0f)

/** Ouviu alguma coisa: fecha a boca, o rabo para, e ele procura, primeiro com os olhos e depois com a cabeça. */
internal val espiar = Encenacao(3.8f, false) { t ->
    val atento = janela(t, .01f, .97f, .08f)
    aToa(t, 2, 4, 9 * (1 - atento))
    pupilas(espiarPupila.em(t))
    val vira = espiarRosto.em(t)
    this["rosto"].x = vira
    this["tronco"].graus = espiarTronco.em(t)
    this["cabeca"].graus = espiarCabeca.em(t) - espiarTronco.em(t)
    this["cabeca"].x = .4f * vira
    this["cabeca"].y -= 7 * atento
    orelhas(espiarOrelha.em(t))
    this["orelha_e"].sx = 1 + vira * .008f
    this["orelha_d"].sx = 1 - vira * .008f
    for (l in LADOS) this[l.testa].y = -4 * atento
    fecharBoca(atento)
    piscarEm(t, .10f, .49f, .52f, .9f, dura = .024f)
}

private val inclina = Trilha(.05f, 0f, .09f, -2.5f, .19f, 22f, .26f, 17f, .46f, 18f, .50f, 20f, .62f, -21f, .69f, -16f, .84f, -17f, .97f, 0f)

/** O que será isso? A cabeça cai para um lado, espera a resposta, e cai para o outro. As orelhas pendem para o chão. */
internal val inclinar = Encenacao(3f, false) { t ->
    val atento = janela(t, .02f, .97f, .1f)
    aToa(t, 1, 3, 9 * (1 - .7f * atento))
    val g = inclina.em(t)
    this["cabeca"].graus = g
    this["cabeca"].x = g * .7f
    this["cabeca"].y += abs(g) * .4f - 4 * atento
    this["tronco"].graus = -.09f * inclina.em(t - .04f)
    this["rosto"].x = .22f * g
    orelhas(10 * atento)
    this["orelha_e"].graus -= .3f * g
    this["orelha_d"].graus -= .3f * g
    fecharBoca(atento)
    for (l in LADOS) {
        this[l.aberto].sy = 1 + .07f * atento
        // A testa do lado de cima sobe mais: é cara de pergunta.
        this[l.testa].y = -6 * atento + .16f * l.s * g
    }
    piscarEm(t, .36f, .55f, dura = .03f)
}

private val bocejoAbre = Trilha(.08f, 0f, .30f, 1f, .52f, 1f, .60f, 0f)
private val bocejoFecha = Trilha(.0f, 0f, .07f, .55f, .12f, 0f, .54f, 0f, .61f, 1f, .67f, .55f, .73f, 1f, .79f, .55f, .85f, 1f, .97f, 0f)
private val bocejoCabeca = Trilha(.02f, 0f, .30f, -10f, .52f, -8f, .63f, 5f, .84f, 4f, .98f, 0f)
private val bocejoAltura = Trilha(.02f, 0f, .28f, -14f, .52f, -12f, .63f, 11f, .84f, 8f, .98f, 0f)

/** Puxa o ar, abre a boca toda, treme no fim e ainda mastiga um pouco de sono. */
internal val bocejar = Encenacao(3.4f, false) { t ->
    val abre = bocejoAbre.em(t)
    val tremor = janela(t, .38f, .54f, .05f)
    aToa(t, 1, 2, 6f)
    encher(1.3f * abre)
    this["tronco"].graus = -1.2f * abre
    this["cabeca"].graus = bocejoCabeca.em(t) + .9f * onda(t, 34) * tremor
    this["cabeca"].y += bocejoAltura.em(t)
    this["rosto"].y = -4 * abre
    fecharBoca(bocejoFecha.em(t))
    if (abre > 0) {
        this["queixo"].sy = 1 + .5f * abre
        this["queixo"].sx = 1 - .05f * abre
        this["queixo"].y = 5 * abre
        this["lingua"].sy = 1 - .12f * abre
    }
    orelhas(-9 * abre + 4 * janela(t, .6f, .9f, .1f))
    this["testa_e"].y = -7 * abre
    this["testa_d"].y = -7 * abre
    palpebras(max(rampa(t, .06f, .21f) * (1 - rampa(t, .57f, .67f)), .4f * janela(t, .56f, .97f, .06f)))
}

private const val COCAR = 3.4f
private val cocaPerna = Trilha(.26f, 0f, .56f, 1.06f, .64f, 1f, 1.62f, 1f, 1.74f, .9f, 1.88f, .92f, 1.98f, 1.02f, 2.64f, 1f, 2.90f, 0f)
private val cocaCabeca = Trilha(.06f, 0f, .16f, 6f, .30f, 5f, .60f, 21f, 1.10f, 25f, 1.60f, 21f, 1.78f, 12f, 1.90f, 13f, 2.10f, 26f, 2.62f, 23f, 2.92f, 0f)
private val cocaPeso = Trilha(.12f, 0f, .46f, 1f, 2.66f, 1f, 2.96f, -.12f, 3.16f, 0f)

/** Quantas patadas ele já deu: seis e meia por segundo, e na segunda vez mais depressa. */
private fun patadas(s: Float) = 6.5f * (s - .60f).coerceIn(0f, 1.06f) + 7.4f * (s - 1.94f).coerceIn(0f, .72f)

/**
 * Coça embaixo da orelha com a perna de trás. A orelha avisa, o peso cai no quadril do outro lado, a perna sobe e a cabeça
 * vai ao encontro dela. No meio ele para de pé no ar, para sentir se passou, e recomeça; no fim, sacode a cabeça.
 */
internal val cocar = Encenacao(COCAR, false) { t ->
    val s = t * COCAR
    val ergue = cocaPerna.em(s)
    val coca = janela(s, .56f, 1.66f, .1f) + janela(s, 1.92f, 2.66f, .08f)
    val patada = onda(patadas(s)) * coca
    val peso = cocaPeso.em(s)
    respirar(t, 1)
    // A pata raspa para fora e volta: quem bate é o jarrete, e a coxa só acompanha.
    erguerPerna(ergue)
    this["perna_erguida"].graus += 4 * patada
    this["perna_erguida"].y += 5 * patada
    this["pe_erguido"].graus += 13 * patada
    // Sentado de lado no próprio peso, com as patas da frente fincadas.
    this["tronco"].graus = -6 * peso + .7f * patada
    this["coxa_e"].x = -5 * peso
    this["coxa_e"].sx = 1 + .05f * peso
    for (l in LADOS) this[l.braco].y += 9.5f * l.s * peso
    val sacode = onda((s - 2.90f) / .42f, 3) * janela(s, 2.88f, 3.36f, .1f)
    with(this["cabeca"]) {
        graus = cocaCabeca.em(s) + 1.8f * onda(patadas(s) - .2f) * coca + 9 * sacode
        x = .75f * cocaCabeca.em(s)
        y += .8f * cocaCabeca.em(s) + 2 * patada
    }
    this["rosto"].x = .22f * cocaCabeca.em(s) + 4 * sacode
    // A orelha treme de coceira antes de tudo, e depois pula a cada patada.
    this["orelha_d"].graus = -20 * vaivem(s, .02f, .26f, 2, .06f) - 13 * max(0f, patada)
    this["orelha_e"].graus = 6 * janela(s, .4f, 2.8f, .2f)
    this["rabo"].graus = 4 * patada + 14 * vaivem(s, 2.9f, COCAR, 2, .12f)
    val gosto = janela(s, .56f, 2.86f, .14f)
    fecharBoca(.34f * gosto + .3f * janela(s, 1.68f, 1.94f, .08f))
    pupilas(6 * (janela(s, .10f, .52f, .1f) + janela(s, 1.66f, 1.96f, .06f)), 3 * janela(s, .10f, .52f, .1f))
    olhos("contente", janela(s, .52f, 1.74f, .1f) + janela(s, 1.88f, 3.2f, .1f))
}

private val lambeSobe = Trilha(.10f, 0f, .22f, 1f, .44f, .96f, .50f, .1f, .56f, .1f, .64f, .92f, .74f, .9f, .82f, 0f)
private val lambeVarre = Trilha(.12f, -34f, .24f, -26f, .44f, 28f, .50f, 30f, .56f, -8f, .74f, 6f)

/** Lambe o focinho de um lado ao outro, e mais uma vez para garantir. */
internal val lamber = Encenacao(2f, false) { t ->
    val fecha = janela(t, 0f, 1f, .1f)
    aToa(t, 1, 2, 12f)
    fecharBoca(fecha)
    val l = lambeSobe.em(t)
    lingua(l, lambeVarre.em(t))
    this["cabeca"].graus = lambeVarre.em(t - .02f) * .2f * fecha
    this["cabeca"].y -= 7 * l
    this["rosto"].x = lambeVarre.em(t) * .1f * fecha
    this["rosto"].y = -2.5f * l
    pupilas(0f, 5 * l)
    piscarEm(t, .5f, .9f, dura = .04f)
}

private val linguinhaSai = Trilha(.06f, 0f, .10f, 1.1f, .13f, 1f, .84f, 1f, .87f, 1.12f, .90f, 0f)
private val linguinhaCabeca = Trilha(.24f, 0f, .32f, 9f, .37f, 7f, .56f, 7f, .64f, -6f, .69f, -4.5f, .84f, -4f, .95f, 0f)

/** Esquece a língua para fora, fica olhando com a maior seriedade e só então a recolhe. */
internal val linguinha = Encenacao(4.2f, false) { t ->
    val fecha = janela(t, 0f, 1f, .06f)
    aToa(t, 2, 4)
    fecharBoca(fecha)
    val sai = linguinhaSai.em(t)
    lingua(-.66f * sai * (1 + .05f * onda(t, 8)))
    // Vira a cabeça e a língua vai junto, pendurada.
    this["cabeca"].graus = linguinhaCabeca.em(t)
    this["cabeca"].y -= 6 * arco(t, .86f, .94f)
    this["rosto"].x = .5f * linguinhaCabeca.em(t + .01f)
    orelhas(5 * fecha)
    piscarEm(t, .34f, .40f, .72f, .92f, dura = .022f)
}

private val fungaCabeca = Trilha(.02f, 0f, .16f, -13f, .40f, -8f, .64f, 6f, .82f, 3f, .98f, 0f)

/** Tem cheiro de alguma coisa boa: focinho para o alto, seguindo o cheiro de um lado ao outro. */
internal val fungar = Encenacao(3f, false) { t ->
    val alto = janela(t, .02f, .96f, .13f)
    // Três fungadas curtas, uma pausa, mais três.
    val funga = max(janela(t, .14f, .42f, .04f), janela(t, .52f, .8f, .04f))
    aToa(t, 1, 3, 9 + 5 * alto)
    fecharBoca(alto)
    this["cabeca"].graus = fungaCabeca.em(t)
    this["cabeca"].y -= 17 * alto + 2.5f * max(0f, onda(t, 11)) * funga
    this["rosto"].y = -7 * alto + 2.6f * onda(t, 22) * funga
    this["rosto"].x = fungaCabeca.em(t) * .5f
    orelhas(5 * alto + 3 * onda(t, 11) * funga)
    this["tronco"].sy *= 1 + .012f * onda(t, 11, .5f) * funga
    this["tronco"].graus = -.12f * fungaCabeca.em(t - .03f)
    pupilas(fungaCabeca.em(t) * .6f, -5 * alto)
    olhos("fechado", janela(t, .14f, .50f, .06f))
}

private const val ESPREGUICAR = 4.4f

/** Quanto o peito desce, quanto o corpo recua e avança, quanto as patas da frente vão adiante e quanto uma de trás fica para trás. */
private val esticaPeito = Trilha(.90f, 0f, 1.42f, 1f, 2.14f, 1.05f, 2.60f, -.10f, 3.24f, -.08f, 3.52f, 0f)
private val esticaVai = Trilha(.84f, 0f, 1.38f, -36f, 2.14f, -39f, 2.42f, -33f, 2.76f, 34f, 3.24f, 38f, 3.54f, 0f)
private val esticaPatas = Trilha(.80f, 0f, 1.16f, 64f, 1.42f, 74f, 2.44f, 74f, 2.74f, 42f, 3.26f, 40f, 3.56f, 0f)
private val esticaPerna = Trilha(2.52f, 0f, 2.84f, 1f, 3.18f, 1.04f, 3.46f, 0f)

/**
 * Levanta e faz a reverência: o peito vai ao chão com as patas esticadas e a traseira no alto, e ele boceja. Depois o peso
 * passa para a frente, e é a vez de uma perna de trás. Senta de novo.
 */
internal val espreguicar = Encenacao(ESPREGUICAR, false, Corpos(Corpo.FRENTE, .4f / ESPREGUICAR to Corpo.PERFIL, 3.9f / ESPREGUICAR to Corpo.FRENTE)) { t ->
    val s = t * ESPREGUICAR
    if (s < .4f) return@Encenacao esmagar(.05f * rampa(s, .1f, .4f))
    if (s >= 3.9f) {
        assentar(s - 3.9f)
        this["rabo"].graus = 14 * vaivem(s, 3.96f, ESPREGUICAR, 2, .12f)
        return@Encenacao
    }
    val desce = esticaPeito.em(s)
    val boceja = janela(s, 1.24f, 2.30f, .26f)
    val perna = esticaPerna.em(s)
    // No fundo de cada esticada o corpo treme.
    val tremor = onda(s, 11) * (janela(s, 1.44f, 2.14f, .2f) + janela(s, 2.80f, 3.22f, .14f))
    espreguicarDeLado(desce, esticaVai.em(s) + 1.2f * tremor, esticaPatas.em(s), perna, sentado = 1 - rampa(s, .42f, .78f) + rampa(s, 3.56f, 3.86f))
    this["cabeca"].graus += -40 * desce - 9 * perna + .9f * tremor
    this["cabeca"].x += 10 * desce + 14 * perna
    this["cabeca"].y += 6 * desce - 6 * perna
    segurarCabeca(1 - rampa(s, .4f, .7f) + rampa(s, 3.7f, 3.9f))
    this["queixo"].sy = 1 + .45f * boceja
    this["queixo"].y = 4 * boceja
    fecharBoca(.7f * janela(s, 2.36f, 3.5f, .2f))
    this["rabo"].graus = -10 * desce + 2 * tremor + 12 * vaivem(s, 2.4f, 3.6f, 3, .2f)
    orelhas(-8 * boceja)
    olhos("fechado", janela(s, 1.2f, 2.36f, .16f) + janela(s, 2.72f, 3.3f, .14f))
}

private val espirroCabeca = Trilha(.02f, 0f, .12f, -5f, .17f, -4f, .28f, -10f, .36f, -13f, .42f, 13f, .52f, -3f, .60f, 0f)
private val espirroAltura = Trilha(.02f, 0f, .12f, -7f, .17f, -5f, .28f, -13f, .36f, -18f, .42f, 34f, .54f, -4f, .62f, 0f)

/** Quando a cabeça desce com o espirro, em fração da animação. */
const val HORA_DO_ESPIRRO = .37f

/** Ah, ah... e o espirro leva a cabeça e as orelhas embora. Depois ele se sacode e pisca sem entender. */
internal val espirrar = Encenacao(2.5f, false) { t ->
    val prepara = rampa(t, .03f, .34f) * (1 - rampa(t, .38f, .41f))
    val solta = janela(t, .375f, .56f, .045f)
    val sacode = janela(t, .58f, .86f, .07f)
    aToa(t, 1, 3)
    this["cabeca"].graus = espirroCabeca.em(t) + 9 * onda(t, 14) * sacode
    this["cabeca"].y += espirroAltura.em(t)
    this["rosto"].y = -4 * prepara + 5 * solta
    if (solta > .1f || sacode > 0) fecharBoca(max(solta, .9f * sacode)) else this["queixo"].sy = 1 + .22f * prepara
    orelhas(-6 * prepara + 18 * solta)
    this["orelha_e"].graus += 9 * onda(t, 14, .2f) * sacode
    this["orelha_d"].graus += 9 * onda(t, 14, .2f) * sacode
    // O ar entra aos trancos e o espirro o dobra ao meio.
    encher(1.5f * prepara)
    this["tronco"].graus = -1.5f * prepara + 2f * solta
    this["tudo"].x = 8 * solta
    esmagar(.09f * solta - .03f * prepara)
    if (t < .36f) palpebras(prepara) else olhos("fechado", 1 - rampa(t, .80f, .87f))
    piscarEm(t, .92f, .96f, dura = .02f)
}

private fun voltaToda(t: Float) = 720 * rampa(t, .13f, .82f)

/** De frente, à direita, de costas, à esquerda; na segunda vez de frente ele está de pé, no meio da corrida. */
private val NA_VOLTA = arrayOf(
    Corpo.FRENTE, Corpo.PERFIL, Corpo.COSTAS, Corpo.PERFIL, Corpo.VINDO, Corpo.PERFIL, Corpo.COSTAS, Corpo.PERFIL, Corpo.FRENTE,
)

internal fun quarto(graus: Float) = (graus / 90).roundToInt()

/** Os corpos de quem gira [volta] graus no lugar, um para cada quarto de volta: um dá lugar ao outro no meio dele. */
internal fun girando(quais: Array<Corpo>, volta: (Float) -> Float) = Corpos(
    quais[0],
    *Array(quais.size - 1) { i -> quando(90f * i + 45, volta) to quais[i + 1] },
    emenda = false,
)

/** O ponto em que [volta], que só cresce, chega a tantos [graus]. Exato: adiantado, ele viraria espelhado por um quadro. */
private fun quando(graus: Float, volta: (Float) -> Float): Float {
    var antes = 0f
    var depois = 1f
    repeat(24) {
        val meio = (antes + depois) / 2
        if (volta(meio) < graus) antes = meio else depois = meio
    }
    return depois
}

private val corpoNaVolta = girando(NA_VOLTA, ::voltaToda)

/** Olha para trás, sai atrás do rabo por duas voltas e senta tonto. */
internal val rodar = Encenacao(2.6f, false, corpoNaVolta) { t ->
    val graus = voltaToda(t)
    val corre = janela(t, .14f, .82f, .08f)
    val prepara = janela(t, .01f, .19f, .08f)
    val passada = onda(graus / 180)
    esmagar(.07f * prepara + .09f * janela(t, .77f, .9f, .05f) - .03f * janela(t, .87f, .98f, .05f))
    this["tudo"].y = -15 * abs(passada) * corre
    for (perna in PERNAS) this[perna].graus = -4 + 30 * onda(graus / 180, 1, if (perna.startsWith("frente")) 0f else .5f) * corre
    val espelhado = quarto(graus) % 4 == 3
    // Pende para onde corre.
    this["tronco"].graus = -3 * prepara + 4 * corre * onda(graus / 360) * if (espelhado) -1 else 1
    this["rabo"].graus = 9 * onda(t, 3) * (1 - corre) + 24 * onda(graus / 120) * corre
    girar(corpoNaVolta(t), graus, graus - quarto(graus) * 90, espelhado, corre)
    // Primeiro olha o rabo; depois, tonto, a cabeça ainda dá a volta sozinha.
    val tonto = (1 - rampa(t, .84f, .99f)) * rampa(t, .8f, .86f)
    this["cabeca"].graus += -10 * prepara + 7 * onda((t - .8f) / .13f) * tonto
    this["rosto"].x += -8 * prepara + 5 * onda((t - .8f) / .13f, 1, .25f) * tonto
    if (t < .13f) for (l in LADOS) this[l.pupila].x = -5 * prepara
    olhos("contente", janela(t, .13f, .97f, .04f))
}

private val tremeOrelha = Trilha(.08f, 0f, .10f, 28f, .125f, -4f, .15f, 24f, .18f, -2f, .21f, 12f, .25f, 0f, .54f, 0f, .56f, 25f, .59f, -4f, .62f, 14f, .67f, 0f)

/** Uma mosca? A orelha espanta sozinha, e ele olha para ver o que era. */
internal val orelha = Encenacao(2.4f, false) { t ->
    aToa(t, 1, 2)
    this["orelha_e"].graus = tremeOrelha.em(t)
    this["cabeca"].graus = -.12f * tremeOrelha.em(t - .01f) - 7 * janela(t, .29f, .92f, .12f)
    this["rosto"].x = -8 * janela(t, .27f, .91f, .12f)
    pupilas(-6 * janela(t, .23f, .9f, .08f), -3 * janela(t, .23f, .9f, .08f))
    fecharBoca(janela(t, .22f, .95f, .1f))
    piscarEm(t, .13f, .5f, dura = .03f)
}

private val descansaCabeca = Trilha(.12f, 0f, .19f, 12f, .22f, 7f, .30f, 30f, .56f, 30f, .60f, 24f, .68f, 25f, .73f, 30f, .84f, 28f, .92f, 0f)

/** Deita um pouco, luta com o sono, cochila, abre um olho para conferir e volta a sentar. */
internal val descansar = Encenacao(8.5f, false, Corpos(Corpo.FRENTE, .045f to Corpo.DEITADO, .93f to Corpo.FRENTE)) { t ->
    if (t !in .045f..<.93f) {
        this["rabo"].graus = 12 * vaivem(t, .935f, 1f, 2, .02f)
        return@Encenacao
    }
    val ar = folego(t * 3) * janela(t, .08f, .93f, .05f)
    val baixa = janela(t, .20f, .90f, .08f)
    this["tronco"].sy = 1 + (.03f + .02f * baixa) * ar
    this["cabeca"].y = descansaCabeca.em(t) - 5 * folego(t * 3 - .05f) * baixa
    this["cabeca"].graus = -5 * baixa
    this["rabo"].graus = 10 * vaivem(t, .07f, .24f, 3) + 9 * vaivem(t, .58f, .70f, 2) + 2 * ar
    fecharBoca(janela(t, .06f, .92f, .05f))
    val olho = janela(t, .56f, .69f, .02f)
    // Pesca duas vezes antes de dormir.
    palpebras(max(max(.75f * janela(t, .11f, .195f, .03f), rampa(t, .21f, .28f) * (1 - rampa(t, .78f, .85f))), .45f * janela(t, .80f, .92f, .03f)))
    if (olho > .3f) {
        this["fechado_d"].alfa = 0f
        this["aberto_d"].alfa = 1f
        this["aberto_d"].sy = olho
        this["palpebra_d"].sy = .25f * olho
        this["pupila_d"].x = 5 * onda((t - .58f) / .1f) * janela(t, .58f, .68f, .02f)
        this["testa_d"].y = -5 * olho
    }
}

/** Língua para fora e fôlego curto, de quem está satisfeito. */
internal val ofegar = Encenacao(3.2f, false) { t ->
    val f = janela(t, .02f, .97f, .12f)
    val sopro = onda(t, 13)
    this["tronco"].sy = 1 + .013f * sopro * f
    this["tronco"].sx = 1 + .010f * sopro * f
    this["rabo"].graus = (9 + 9 * f) * onda(t, 6)
    this["cabeca"].graus = 4 * onda(t) * f
    this["cabeca"].y = (-4 - 2.4f * sopro) * f
    this["queixo"].sy = 1 + (.13f + .06f * sopro) * f
    this["lingua"].sy = 1 + (.05f + .06f * sopro) * f
    orelhas(4 * f)
    // De vez em quando engole e recomeça.
    olhos("contente", janela(t, .27f, .78f, .045f))
    piscarEm(t, .14f, .9f, dura = .03f)
}

/** Sapateado de quem não aguenta esperar: uma pata, a outra, uma pata, a outra. */
internal val sapatear = Encenacao(1.8f, false) { t ->
    val f = janela(t, 0f, 1f, .14f)
    val passo = onda(t, 6)
    this["braco_e"].y = -30 * max(0f, passo) * f
    this["braco_d"].y = -30 * max(0f, -passo) * f
    this["braco_e"].graus = 4 * max(0f, passo) * f
    this["braco_d"].graus = -4 * max(0f, -passo) * f
    this["tronco"].graus = 2.6f * passo * f
    this["tudo"].x = 5 * passo * f
    this["tudo"].y = -6 * abs(passo) * f
    this["cabeca"].graus = (-4.5f * onda(t, 6, .12f) + 5 * embalo(t)) * f
    this["cabeca"].y = -6 * f + 3 * abs(passo) * f
    this["rabo"].graus = 26 * onda(t, 6, .1f) * f
    orelhas((7 + 3 * onda(t, 12, .3f)) * f)
    olhos("contente", janela(t, .16f, .86f, .07f))
}
