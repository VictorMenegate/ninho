package com.victormenegate.ninho.filhote.arte

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max

/*
 * A dança. O gingado é um compasso de quatro tempos e quem o conta é a música, pelo `tempo` do [FilhoteAnimado]; os
 * passos são o que ele faz por cima quando alguém acerta a nota.
 */

/** Em cada tempo do compasso ele pisa e joga o corpo para o outro lado. */
internal val dancar = Encenacao(2f, true) { t ->
    val lado = cos(4 * PI * t).toFloat()
    val sobe = abs(onda(t, 2))
    this["tudo"].x = 13 * lado
    this["tudo"].y = -17 * sobe
    esmagar(.05f * (1 - sobe) - .02f)
    this["tronco"].graus = 5 * lado
    this["cabeca"].graus = -9 * cos(4 * PI * (t - .03)).toFloat()
    this["cabeca"].y = -8 + 9 * (1 - sobe)
    this["braco_e"].y = -30 * max(0f, lado)
    this["braco_e"].graus = 10 * max(0f, lado)
    this["braco_d"].y = -30 * max(0f, -lado)
    this["braco_d"].graus = -10 * max(0f, -lado)
    this["rabo"].graus = 30 * onda(t, 4)
    orelhas(10 + 12 * onda(t, 4, .3f))
    // De olhos fechados quando a música o leva; abertos no último tempo, para ver se estão dançando com ele.
    if (t !in .62f..<.94f) olhos("contente")
}

/** Uma pata no alto e para fora. */
internal fun Pose.abanarPata(l: Lado, f: Float) {
    erguerPata(l, f, -30 * f)
    val subiu = rampa(f, VIRA_PATINHA, 1f)
    with(this[l.patinha]) {
        x += 30 * l.s * subiu
        y = -74 * subiu
        sx *= 1.12f
        sy *= 1.12f
    }
}

/** Uma pata para o alto, e ele vai para o lado dela. */
private fun passo(l: Lado) = Encenacao(.5f, false) { t ->
    val f = janela(t, 0f, 1f, .3f)
    this["tudo"].x = 34f * l.s * f
    this["tudo"].y = -30 * arco(t, .05f, .8f)
    esmagar(.07f * janela(t, .72f, 1f, .1f) - .03f * f)
    this["tronco"].graus = 9f * l.s * f
    this["cabeca"].graus = -13f * l.s * f
    this["cabeca"].y = -8 * f
    abanarPata(l, f)
    this["rabo"].graus = 30 * onda(t, 2)
    orelhas(20 * f)
    olhos("contente")
}

internal val passoE = passo(ESQUERDA)
internal val passoD = passo(DIREITA)

/** As duas patas para o alto, no pulo. */
internal val passoAlto = Encenacao(.5f, false) { t ->
    val f = janela(t, 0f, 1f, .3f)
    this["tudo"].y = -76 * arco(t, .04f, .82f)
    esmagar(.1f * janela(t, .74f, 1f, .1f) - .06f * f)
    this["cabeca"].y = -10 * f
    for (l in LADOS) abanarPata(l, f)
    this["rabo"].graus = 34 * onda(t, 2)
    orelhas(26 * f)
    olhos("contente")
}

/** Azedo: aperta os olhos, põe a língua para fora e sacode a cabeça. */
internal val careta = Encenacao(1f, false) { t ->
    val f = janela(t, 0f, 1f, .14f)
    fecharBoca(f)
    if (f > .5f) {
        olhos("fechado")
        this["lambida"].alfa = 1f
    }
    this["lambida"].sy = -f
    this["cabeca"].graus = 13 * onda(t, 5) * f
    this["cabeca"].y = 12 * f
    this["orelha_e"].graus = 20 * f + 16 * onda(t, 5, .2f) * f
    this["orelha_d"].graus = -20 * f + 16 * onda(t, 5, .2f) * f
    esmagar(.05f * f)
}
