package com.victormenegate.ninho.filhote.arte

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * As manias: o que ele faz quando ninguém mexe com ele. Todas saem da pose de parado e voltam a ela, sem parar de
 * respirar no meio, para uma emendar na outra.
 */

/** Respira e abana no mesmo passo de parado, enquanto faz outra coisa. */
private fun Pose.aToa(t: Float, respira: Int, abana: Int, graus: Float = 9f) {
    respirar(t, respira)
    this["rabo"].graus = graus * onda(t, abana)
}

/** Olhos semicerrados: 0 é aberto, 1 é fechado. A pálpebra cai mais no canto de fora: reta, ele parece bravo. */
private fun Pose.palpebras(quanto: Float) {
    if (quanto > .85f) return olhos("fechado")
    this["palpebra_e"].sy = quanto
    this["palpebra_d"].sy = quanto
    this["palpebra_e"].graus = -15f
    this["palpebra_d"].graus = 15f
}

private fun Pose.pupilas(x: Float, y: Float = 0f) {
    for (p in PUPILAS) {
        this[p].x += x
        this[p].y += y
    }
}

/** A língua com a boca fechada: [quanto] positivo sobe até o nariz, negativo fica pendurada. */
private fun Pose.lingua(quanto: Float, graus: Float = 0f) = with(this["lambida"]) {
    alfa = if (abs(quanto) > .06f) 1f else 0f
    sy = quanto
    sx = .82f + .18f * abs(quanto)
    this.graus = graus
}

private val espiarPupila = Trilha(0f, 0f, .07f, -6f, .40f, -5f, .48f, 6f, .80f, 5f, .90f, 0f)
private val espiarRosto = Trilha(.03f, 0f, .14f, -12f, .42f, -10f, .56f, 12f, .82f, 10f, .94f, 0f)
private val espiarCabeca = Trilha(.05f, 0f, .19f, -9f, .24f, -7f, .43f, -7f, .60f, 11f, .66f, 9f, .82f, 9f, .98f, 0f)

/** Ouviu alguma coisa: fecha a boca, o rabo para, e ele procura, primeiro com os olhos e depois com a cabeça. */
internal val espiar = Encenacao(3.8f, false) { t ->
    val atento = janela(t, .02f, .96f, .1f)
    aToa(t, 2, 4, 9 * (1 - atento))
    pupilas(espiarPupila.em(t))
    val vira = espiarRosto.em(t)
    this["rosto"].x = vira
    this["cabeca"].graus = espiarCabeca.em(t)
    this["cabeca"].y -= 5 * atento
    orelhas(9 * atento)
    this["orelha_e"].sx = 1 + vira * .008f
    this["orelha_d"].sx = 1 - vira * .008f
    fecharBoca(atento)
    piscarEm(t, .09f, .46f, .9f, dura = .026f)
}

private val inclina = Trilha(.04f, 0f, .15f, 21f, .22f, 17f, .46f, 18f, .60f, -20f, .67f, -16f, .84f, -17f, .97f, 0f)

/** O que será isso? A cabeça cai para um lado, espera a resposta, e cai para o outro. */
internal val inclinar = Encenacao(3f, false) { t ->
    val atento = janela(t, .02f, .97f, .1f)
    aToa(t, 1, 3, 9 * (1 - .7f * atento))
    val g = inclina.em(t)
    this["cabeca"].graus = g
    this["cabeca"].x = g * .7f
    this["cabeca"].y += abs(g) * .35f - 4 * atento
    // As orelhas chegam um pouco depois da cabeça.
    val atrasada = inclina.em(t - .035f)
    orelhas(10 * atento)
    this["orelha_e"].graus += (g - atrasada) * -.9f
    this["orelha_d"].graus += (g - atrasada) * -.9f
    fecharBoca(atento)
    this["aberto_e"].sy = 1 + .07f * atento
    this["aberto_d"].sy = 1 + .07f * atento
    this["testa_e"].y = -6 * atento
    this["testa_d"].y = -6 * atento
    piscarEm(t, .36f, .53f, dura = .03f)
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
    this["tronco"].sy *= 1 + .025f * abre
    this["cabeca"].graus = bocejoCabeca.em(t) + .9f * onda(t, 34) * tremor
    this["cabeca"].y += bocejoAltura.em(t)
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
    if (t in .2f..<.6f) olhos("fechado") else palpebras(max(.5f * rampa(t, .05f, .19f) * (1 - rampa(t, .19f, .2f)), .55f * janela(t, .58f, .97f, .06f)))
}

/** Coça atrás da orelha com gosto: a cabeça deita para o lado da pata, e a orelha balança junto. */
internal val cocar = Encenacao(3f, false) { t ->
    val vai = janela(t, .03f, .93f, .13f)
    val coca = janela(t, .17f, .8f, .06f)
    aToa(t, 1, 5, 9 + 6 * coca)
    if (vai > .3f) {
        this["braco_e"].alfa = 0f
        this["patinha"].alfa = 1f
        this["sombra_da_pata"].alfa = 0f
    } else {
        this["braco_e"].y = -22 * vai
    }
    val vaivem = onda(t, 19)
    with(this["patinha"]) {
        x = -16 * vai
        y = -96 * vai + 9 * vaivem * coca
        graus = -20 + 62 * vai + 8 * vaivem * coca
    }
    this["tronco"].graus = 2.5f * vai
    this["cabeca"].graus = -17 * vai + 1.6f * onda(t, 19, .3f) * coca
    this["cabeca"].y += 9 * vai
    this["orelha_e"].graus = (12 + 11 * onda(t, 19, .15f)) * coca
    this["orelha_d"].graus = -5 * vai + 3 * onda(t, 19, .4f) * coca
    if (vai > .4f) olhos("contente") else piscarEm(t, .97f)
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
    this["cabeca"].graus = lambeVarre.em(t) * .16f * fecha
    this["cabeca"].y -= 6 * l
    this["rosto"].y = -2 * l
    pupilas(0f, 5 * l)
    piscarEm(t, .5f, .9f, dura = .04f)
}

/** Esquece a língua para fora, fica olhando com a maior seriedade e só então a recolhe. */
internal val linguinha = Encenacao(4.2f, false) { t ->
    val fecha = janela(t, 0f, 1f, .06f)
    aToa(t, 2, 4)
    fecharBoca(fecha)
    val sai = janela(t, .07f, .88f, .05f)
    lingua(-.66f * sai * (1 + .06f * onda(t, 8)), 3 * onda(t, 4))
    this["cabeca"].graus = 7 * janela(t, .3f, .86f, .12f)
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
    if (t in .16f..<.46f) olhos("fechado") else pupilas(fungaCabeca.em(t) * .6f, -5 * alto)
}

private val esticaTronco = Trilha(.10f, 0f, .20f, -4f, .36f, 17f, .58f, 16f, .70f, -5f, .84f, -3f, .90f, 0f)
private val esticaFrente = Trilha(.10f, 0f, .20f, 6f, .36f, -86f, .58f, -84f, .70f, 12f, .84f, 8f, .90f, 0f)
private val esticaTras = Trilha(.10f, 0f, .36f, -17f, .58f, -16f, .70f, 34f, .82f, 32f, .90f, 0f)
private val esticaCabeca = Trilha(.10f, 0f, .22f, 6f, .38f, -20f, .58f, -18f, .72f, -8f, .84f, -4f, .90f, 0f)

/** Levanta, espicha a frente com o traseiro para cima e um bocejo, e depois estica uma perna de trás. */
internal val espreguicar = Encenacao(3.8f, false, { t -> if (t in .1f..<.9f) Corpo.PERFIL else Corpo.FRENTE }) { t ->
    esmagar(.14f * janela(t, 0f, .19f, .08f) + .14f * janela(t, .82f, 1f, .08f))
    if (t !in .1f..<.9f) {
        this["rabo"].graus = 9 * onda(t, 4)
        return@Encenacao
    }
    val boceja = janela(t, .3f, .6f, .08f)
    val tremor = onda(t, 46) * janela(t, .38f, .58f, .05f) + onda(t, 46) * janela(t, .7f, .82f, .04f)
    this["tronco"].graus = esticaTronco.em(t) + .5f * tremor
    this["tronco"].y = 30 * boceja
    this["tudo"].x = -16 * boceja + 8 * janela(t, .64f, .86f, .08f)
    this["frente"].graus = esticaFrente.em(t)
    this["frente_longe"].graus = esticaFrente.em(t) * .9f
    this["frente_canela"].graus = -4 * boceja
    this["tras"].graus = esticaTras.em(t) + 1.2f * tremor
    this["tras_longe"].graus = -14 * boceja
    this["cabeca"].graus = esticaCabeca.em(t) + .7f * tremor
    this["queixo"].sy = 1 + .45f * boceja
    this["queixo"].y = 4 * boceja
    this["rabo"].graus = 26 * boceja + 7 * onda(t, 5)
    orelhas(-8 * boceja)
    if (boceja > .35f) olhos("fechado") else piscarEm(t, .66f, .8f, dura = .02f)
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
    orelhas(-6 * prepara + 34 * solta)
    this["orelha_e"].graus += 15 * onda(t, 14, .2f) * sacode
    this["orelha_d"].graus += 15 * onda(t, 14, .2f) * sacode
    esmagar(.07f * solta - .025f * prepara)
    if (t in .34f..<.84f) olhos("fechado")
    else if (t < .34f) palpebras(.8f * prepara)
    else piscarEm(t, .89f, .95f, dura = .02f)
}

/** Duas voltas atrás do rabo. Entre um corpo e outro ele afina, como quem gira de verdade. */
internal val rodar = Encenacao(2.2f, false, { t -> CORPO_NA_VOLTA[quarto(t)] }) { t ->
    val graus = voltaToda(t)
    val q = quarto(t)
    val falta = (graus - (graus / 90).roundToInt() * 90) * PI.toFloat() / 180
    val gira = janela(t, .08f, .92f, .1f)
    with(this["tudo"]) {
        sx = cos(falta) * if (q == 3) -1 else 1
        y = -16 * abs(sin(graus * PI.toFloat() / 90)) * gira
    }
    esmagar(.12f * janela(t, 0f, .14f, .06f) + .1f * janela(t, .86f, 1f, .06f))
    val corre = onda(t, 9)
    this["frente"].graus = -8 - 26 * corre * gira
    this["frente_longe"].graus = -8 + 26 * corre * gira
    this["tras"].graus = 6 + 24 * corre * gira
    this["tras_longe"].graus = 6 - 24 * corre * gira
    this["rabo"].graus = 20 * onda(t, 9, .2f) * gira
    orelhas(18 * gira)
    if (gira > .5f) olhos("contente")
}

private val CORPO_NA_VOLTA = arrayOf(Corpo.FRENTE, Corpo.PERFIL, Corpo.COSTAS, Corpo.PERFIL)

private fun voltaToda(t: Float) = 720 * rampa(t, .06f, .94f)

/** Para que lado ele está virado: 0 de frente, 1 para a direita, 2 de costas, 3 para a esquerda. */
private fun quarto(t: Float) = (voltaToda(t) / 90).roundToInt() % 4

private val tremeOrelha = Trilha(.10f, 0f, .16f, 30f, .22f, 4f, .28f, 28f, .35f, 0f, .56f, 0f, .62f, 24f, .70f, 0f)

/** Uma mosca? A orelha espanta sozinha, e ele olha para ver o que era. */
internal val orelha = Encenacao(2.4f, false) { t ->
    aToa(t, 1, 2)
    this["orelha_e"].graus = tremeOrelha.em(t)
    this["cabeca"].graus = -.12f * tremeOrelha.em(t) - 4 * janela(t, .3f, .92f, .12f)
    pupilas(-6 * janela(t, .26f, .9f, .08f), -3 * janela(t, .26f, .9f, .08f))
    fecharBoca(janela(t, .22f, .95f, .1f))
    piscarEm(t, .13f, .5f, dura = .03f)
}

/** Deita um pouco, cochila com um olho aberto e volta a sentar. */
internal val descansar = Encenacao(8.5f, false, { t -> if (t in .045f..<.955f) Corpo.DEITADO else Corpo.FRENTE }) { t ->
    esmagar(.22f * janela(t, .005f, .085f, .036f) + .18f * janela(t, .915f, .995f, .036f))
    val r = onda(t, 3)
    val baixa = janela(t, .14f, .86f, .08f)
    this["tronco"].sy = 1 + (.012f + .02f * baixa) * r
    this["cabeca"].y = 30 * baixa - 3 * r
    this["cabeca"].graus = -5 * baixa + r
    this["rabo"].graus = 9 * onda(t, 7) * (1 - baixa) + 3 * onda(t, 3, .2f)
    fecharBoca(janela(t, .06f, .94f, .05f))
    val espia = t in .56f..<.68f
    if (t in .26f..<.8f) {
        olhos("fechado")
        if (espia) {
            this["fechado_d"].alfa = 0f
            this["aberto_d"].alfa = 1f
            this["pupila_d"].x = 5 * onda((t - .56f) / .12f)
        }
    } else palpebras(.7f * janela(t, .14f, .26f, .1f) + .5f * janela(t, .8f, .88f, .03f))
}

/** Língua para fora e fôlego curto, de quem está satisfeito. */
internal val ofegar = Encenacao(3.2f, false) { t ->
    val f = janela(t, .02f, .97f, .12f)
    val sopro = onda(t, 13)
    this["tronco"].sy = 1 + .012f * sopro * f
    this["rabo"].graus = (9 + 9 * f) * onda(t, 6)
    this["cabeca"].graus = 4 * onda(t) * f
    this["cabeca"].y = (-4 - 2.4f * sopro) * f
    this["queixo"].sy = 1 + (.13f + .06f * sopro) * f
    this["lingua"].sy = 1 + (.05f + .06f * sopro) * f
    orelhas(4 * f + 2 * onda(t, 13, .2f) * f)
    if (t in .3f..<.74f) olhos("contente") else piscarEm(t, .14f, .9f, dura = .025f)
}

/** Sapateado de quem não aguenta esperar: uma pata, a outra, uma pata, a outra. */
internal val sapatear = Encenacao(1.8f, false) { t ->
    val f = janela(t, 0f, 1f, .14f)
    val passo = onda(t, 6)
    this["braco_e"].y = -30 * max(0f, passo) * f
    this["braco_d"].y = -30 * max(0f, -passo) * f
    this["tronco"].graus = 2.6f * passo * f
    this["tudo"].x = 5 * passo * f
    this["tudo"].y = -6 * abs(passo) * f
    this["cabeca"].graus = -4.5f * onda(t, 6, .08f) * f
    this["cabeca"].y = -6 * f + 3 * abs(passo) * f
    this["rabo"].graus = 26 * onda(t, 6, .1f) * f
    orelhas((8 + 7 * onda(t, 12, .3f)) * f)
    if (t in .2f..<.8f) olhos("contente")
}
