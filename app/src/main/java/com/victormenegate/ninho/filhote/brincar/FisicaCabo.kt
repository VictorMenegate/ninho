package com.victormenegate.ninho.filhote.brincar

import kotlin.math.min
import kotlin.math.sin

enum class Vencedor { PESSOA, ELE }

/** O mais curto e o mais longo que uma disputa dura, em segundos. */
const val CABO_MINIMO_S = 6f
const val CABO_MAXIMO_S = 15f

/** [posicao] vai de -1 (ele ganhou) a 1 (a pessoa ganhou). */
data class Cabo(
    val posicao: Float = 0f,
    val tempo: Float = 0f,
    /** Puxão dado e ainda não sentido: a corda desliza em vez de saltar. */
    val reserva: Float = 0f,
    val comecou: Boolean = false,
    val vencedor: Vencedor? = null,
    val desdeOFim: Float = 0f,
) {
    /** [quanto] é o arrasto em larguras de tela. O primeiro começa a disputa. */
    fun puxar(quanto: Float): Cabo =
        if (vencedor != null || quanto <= 0f) this else copy(reserva = min(.2f, reserva + quanto * .4f), comecou = true)

    /** De tempos em tempos ele rosna e dá um tranco. */
    val rosnando: Boolean get() = comecou && vencedor == null && tempo % 2.4f in 1.5f..2.1f

    /** O tempo está no fim: vence quem estiver na frente. */
    val acabando: Boolean get() = vencedor == null && tempo > CABO_MAXIMO_S - 3
}

fun avancar(c: Cabo, passo: Float): Cabo {
    val dt = min(passo, PASSO_MAXIMO)
    if (c.vencedor != null) {
        // Quem venceu por pouco também leva a barra até a ponta dele: sem isto o fim parece empate.
        val ponta = if (c.vencedor == Vencedor.PESSOA) 1f else -1f
        return c.copy(desdeOFim = c.desdeOFim + dt, posicao = c.posicao + (ponta - c.posicao) * min(1f, 9 * dt))
    }
    if (!c.comecou) return c
    val tempo = c.tempo + dt
    val sentido = min(c.reserva, .22f * dt)
    val dele = .09f * (1 + .7f * sin(tempo * 2.6f)) * dt
    val posicao = (c.posicao + sentido - dele).coerceIn(-1f, 1f)
    val vencedor = when {
        tempo < CABO_MINIMO_S -> null
        posicao >= 1f -> Vencedor.PESSOA
        posicao <= -1f -> Vencedor.ELE
        tempo >= CABO_MAXIMO_S -> if (posicao >= 0f) Vencedor.PESSOA else Vencedor.ELE
        else -> null
    }
    return c.copy(posicao = posicao, tempo = tempo, reserva = c.reserva - sentido, vencedor = vencedor)
}
