package com.victormenegate.ninho.filhote.brincar

import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/*
 * Três quedas, cada uma com ele mais forte. Quem puxa sem parar perde: quando ele rosna a corda escorrega, e o certo é
 * segurar firme; quando um passarinho o distrai, cada puxão vale em dobro.
 */

enum class Vencedor { PESSOA, ELE }

enum class MomentoDoCabo { PUXANDO, AVISANDO, ROSNANDO, DISTRAIDO, ESPIRRANDO }

const val QUEDAS = 3
/** O mais que uma queda dura, em segundos: aí vence quem estiver na frente. */
const val CABO_MAXIMO_S = 14f
/** O tombo de quem perdeu, até a queda seguinte. */
const val ENTRE_QUEDAS_S = 2.8f
/** Quando ele solta a corda no meio do espirro. */
const val ATCHIM_S = .95f

private const val POR_QUEDA = 10
private const val SO_POR_TENTAR = 3
private val FORCA = floatArrayOf(.09f, .115f, .14f)
/** O tempo de reagir ao aviso encurta. */
private val AVISO_S = floatArrayOf(.7f, .55f, .45f)
/** Quanto rende um puxão de uma largura de tela, e a que velocidade a corda anda, no máximo. */
private const val RENDE = .25f
private const val CORDA_ANDA = .2f
private const val TETO = .16f
/** Com ele rosnando: solto, a corda vai; puxando, ela escorrega. */
private const val SOLTO = .3f
private const val ESCORREGA = .46f
const val ESCORREGA_S = .5f
/** Dedo parado nunca está parado: até aqui, em larguras de tela, não é puxão. */
private const val FOLGA_DO_DEDO = .06f
/** O que se ganha por ter aguentado o rosnado inteiro. */
private const val AGUENTOU = .16f

/** O que ele faz [de] um segundo [ate] outro da queda. */
data class Trecho(val momento: MomentoDoCabo, val de: Float, val ate: Float, val numero: Int = 0)

data class Queda(val vencedor: Vencedor, val pontos: Int)

/** [posicao] vai de -1 (ele ganhou a queda) a 1 (a pessoa ganhou). */
data class Cabo(
    val semente: Int = 0,
    /** As que já acabaram. A de agora só entra aqui no fim dela. */
    val quedas: List<Queda> = emptyList(),
    val posicao: Float = 0f,
    val tempo: Float = 0f,
    val trecho: Trecho = Trecho(MomentoDoCabo.PUXANDO, 0f, 2.2f),
    /** Puxão dado e ainda não sentido: a corda desliza em vez de saltar. */
    val reserva: Float = 0f,
    val comecou: Boolean = false,
    val segurando: Boolean = false,
    /** Quanto o dedo andou com ele rosnando, quanto falta do escorregão e quantas vezes se aguentou firme até o fim. */
    val andou: Float = 0f,
    val escorregando: Float = 0f,
    val firme: Float = 0f,
    val aguentou: Int = 0,
    val vencedor: Vencedor? = null,
    val desdeOFim: Float = 0f,
) {
    val qual: Int get() = quedas.size - if (vencedor != null) 1 else 0
    val momento: MomentoDoCabo? get() = trecho.momento.takeIf { comecou && vencedor == null }
    val rosnando: Boolean get() = momento == MomentoDoCabo.ROSNANDO
    val pontos: Int get() = quedas.sumOf { it.pontos }
    fun vitorias(de: Vencedor): Int = quedas.count { it.vencedor == de }

    /** O tempo está no fim: vence quem estiver na frente. */
    val acabando: Boolean get() = vencedor == null && tempo > CABO_MAXIMO_S - 3
    val acabou: Boolean get() = vencedor != null && quedas.size == QUEDAS

    /** [quanto] é o arrasto em larguras de tela. O primeiro começa a queda. */
    fun puxar(quanto: Float): Cabo {
        if (vencedor != null || quanto <= 0f) return this
        return when (trecho.momento) {
            // O aviso perdoa: quem estava no meio do puxão ainda dá tempo de parar.
            MomentoDoCabo.AVISANDO -> this
            MomentoDoCabo.ROSNANDO -> (andou + quanto).let { copy(andou = it, escorregando = if (it > FOLGA_DO_DEDO) ESCORREGA_S else escorregando) }
            else -> copy(reserva = min(TETO * rende, reserva + quanto * RENDE * rende), comecou = true)
        }
    }

    internal val rende: Int get() = when (trecho.momento) {
        MomentoDoCabo.DISTRAIDO -> 2
        MomentoDoCabo.ESPIRRANDO -> 3
        else -> 1
    }
}

/** Uma vez em cada três partidas, numa das duas últimas quedas, o frio o faz espirrar e largar a corda. */
fun espirro(semente: Int): Int? = Random(semente * 13 + 3).run { if (nextFloat() < .34f) 1 + nextInt(2) else null }

private fun Cabo.proximo(): Trecho {
    val acaso = Random(semente * 101 + quedas.size * 17 + trecho.numero)
    val sorte = acaso.nextFloat()
    val de = trecho.ate
    val n = trecho.numero
    fun aviso() = Trecho(MomentoDoCabo.AVISANDO, de, de + AVISO_S[quedas.size], n + 1)
    fun distracao() = Trecho(MomentoDoCabo.DISTRAIDO, de, de + 1.7f + .3f * sorte, n + 1)
    return when (trecho.momento) {
        MomentoDoCabo.AVISANDO -> Trecho(MomentoDoCabo.ROSNANDO, de, de + 1.2f + .6f * sorte, n)
        MomentoDoCabo.PUXANDO -> when {
            quedas.size == espirro(semente) && n == 1 -> Trecho(MomentoDoCabo.ESPIRRANDO, de, de + 2.2f, n + 1)
            quedas.isEmpty() -> if (n % 2 == 0) aviso() else distracao()
            quedas.size == 1 -> if (n % 3 == 0) distracao() else aviso()
            // Na última é sorte, mas nunca três rosnados seguidos.
            else -> if (n % 3 == 2 || sorte < .2f) distracao() else aviso()
        }
        else -> Trecho(MomentoDoCabo.PUXANDO, de, de + 1.1f + .8f * sorte, n)
    }
}

fun avancar(c: Cabo, passo: Float): Cabo {
    val dt = min(passo, PASSO_MAXIMO)
    if (c.vencedor != null) {
        val desde = c.desdeOFim + dt
        if (!c.acabou && desde > ENTRE_QUEDAS_S) return Cabo(c.semente, c.quedas)
        // Quem venceu por pouco também leva a barra até a ponta dele: sem isto o fim parece empate.
        val ponta = if (c.vencedor == Vencedor.PESSOA) 1f else -1f
        return c.copy(desdeOFim = desde, posicao = c.posicao + (ponta - c.posicao) * min(1f, 9 * dt))
    }
    if (!c.comecou) return c
    val tempo = c.tempo + dt
    val dele = when (c.trecho.momento) {
        MomentoDoCabo.PUXANDO -> FORCA[c.quedas.size] * (1 + .7f * sin(tempo * 2.6f))
        MomentoDoCabo.ROSNANDO -> if (c.escorregando > 0) ESCORREGA else if (c.segurando) 0f else SOLTO
        else -> 0f
    } * dt
    val sentido = min(c.reserva, CORDA_ANDA * c.rende * dt)
    val posicao = (c.posicao + sentido - dele).coerceIn(-1f, 1f)
    val vencedor = when {
        posicao >= 1f -> Vencedor.PESSOA
        posicao <= -1f -> Vencedor.ELE
        tempo >= CABO_MAXIMO_S -> if (posicao >= 0f) Vencedor.PESSOA else Vencedor.ELE
        else -> null
    }
    val novo = c.copy(
        posicao = posicao, tempo = tempo, reserva = c.reserva - sentido, vencedor = vencedor,
        escorregando = (c.escorregando - dt).coerceAtLeast(0f),
        firme = if (c.rosnando && c.segurando && c.escorregando == 0f) c.firme + dt else c.firme,
        quedas = if (vencedor == null) c.quedas else c.quedas + Queda(vencedor, valor(vencedor, tempo)),
    )
    return if (vencedor == null && tempo >= c.trecho.ate) novo.virar() else novo
}

/** Passa ao trecho seguinte. Quem aguentou firme ganha um tranco: foi ele quem cansou. */
private fun Cabo.virar(): Cabo {
    val bem = trecho.momento == MomentoDoCabo.ROSNANDO && firme > (trecho.ate - trecho.de) * .6f
    val proximo = proximo()
    return copy(
        trecho = proximo, andou = 0f, firme = 0f, aguentou = aguentou + if (bem) 1 else 0,
        // O que sobrou de um puxão dado antes do aviso não vale contra ele rosnando.
        reserva = if (bem) AGUENTOU else if (proximo.momento == MomentoDoCabo.AVISANDO) 0f else reserva,
    )
}

/** Quanto mais depressa, mais vale. */
private fun valor(vencedor: Vencedor, tempo: Float): Int =
    if (vencedor == Vencedor.ELE) SO_POR_TENTAR else POR_QUEDA + (CABO_MAXIMO_S - tempo).roundToInt().coerceIn(0, 10)
