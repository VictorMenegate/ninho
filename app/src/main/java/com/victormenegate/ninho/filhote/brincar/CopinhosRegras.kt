package com.victormenegate.ninho.filhote.brincar

import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/* Os copinhos: um petisco debaixo de um deles, os três se misturam, e a pessoa diz onde ele ficou. */

const val RODADAS_DOS_COPINHOS = 5
const val COPOS = 3

/** O copo sobe, mostra o petisco e desce. */
private const val MOSTRA_S = 1.7f
private const val ACERTOU_S = 2.4f
private const val ERROU_S = 2.9f
/** Quem errou vê primeiro o copo vazio; o certo só se levanta depois. */
const val REVELA_S = .7f
private const val LEVANTA_S = .26f
private val TROCAS = intArrayOf(3, 4, 5, 6, 8)
private val TROCA_S = floatArrayOf(.6f, .5f, .42f, .35f, .29f)

enum class VezDosCopos { MOSTRANDO, MISTURANDO, ESCOLHENDO, ABRINDO, FIM }

/** Os copos dos lugares [a] e [b] trocam. O de [a] passa pela frente. */
data class Troca(val a: Int, val b: Int)

/** [lugar] vai de 0 a 2, com as frações do meio da troca; [frente], de -1 (por trás dos outros) a 1. */
data class NaMesa(val lugar: Float, val frente: Float)

data class Copinhos(
    val semente: Int,
    val rodada: Int = 0,
    val vez: VezDosCopos = VezDosCopos.MOSTRANDO,
    /** Segundos na [vez]; misturando, na troca de agora. */
    val tempo: Float = 0f,
    /** Que copo está em cada lugar. */
    val ordem: List<Int> = (0..<COPOS).toList(),
    val certo: Int = Random(semente).nextInt(COPOS),
    val trocas: List<Troca> = trocasDa(semente, 0),
    val feitas: Int = 0,
    val escolhido: Int? = null,
    val acertos: Int = 0,
) {
    val acertou: Boolean get() = escolhido == certo

    fun onde(copo: Int): NaMesa {
        val lugar = ordem.indexOf(copo)
        val troca = trocas.getOrNull(feitas).takeIf { vez == VezDosCopos.MISTURANDO } ?: return NaMesa(lugar.toFloat(), 0f)
        val t = (tempo / TROCA_S[rodada]).coerceIn(0f, 1f)
        val k = t * t * (3 - 2 * t)
        val arco = sin(t * PI).toFloat()
        return when (lugar) {
            troca.a -> NaMesa(troca.a + (troca.b - troca.a) * k, arco)
            troca.b -> NaMesa(troca.b + (troca.a - troca.b) * k, -arco)
            else -> NaMesa(lugar.toFloat(), 0f)
        }
    }

    /** O quanto o [copo] está levantado, de 0 a 1. */
    fun levantado(copo: Int): Float = when (vez) {
        VezDosCopos.MOSTRANDO -> if (copo == certo) sobeEDesce(.25f, MOSTRA_S - .15f) else 0f
        VezDosCopos.ABRINDO -> when (copo) {
            escolhido -> sobeEDesce(0f, if (acertou) ACERTOU_S - .1f else ERROU_S - .1f)
            certo -> sobeEDesce(REVELA_S, ERROU_S - .1f)
            else -> 0f
        }
        else -> 0f
    }

    private fun sobeEDesce(de: Float, ate: Float) = min((tempo - de) / LEVANTA_S, (ate - tempo) / LEVANTA_S).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

    /**
     * Onde ele acha que o petisco está. Nas duas primeiras ele acompanha direitinho, e olhar para ele ajuda; dali em
     * diante se perde no meio da mistura.
     */
    val palpite: Float
        get() {
            val perdido = rodada >= 2 && (vez == VezDosCopos.MISTURANDO && feitas > 0 || vez == VezDosCopos.ESCOLHENDO)
            if (!perdido) return onde(if (vez == VezDosCopos.ABRINDO && !acertou && tempo < REVELA_S) escolhido ?: certo else certo).lugar
            return 1 + sin(tempo * 2.4f + rodada).coerceIn(-.8f, .8f) / .8f
        }
}

/** Nunca a mesma troca duas vezes seguidas: ela só desfaria a outra. */
private fun trocasDa(semente: Int, rodada: Int): List<Troca> {
    val acaso = Random(semente * 31 + rodada)
    val pares = listOf(0 to 1, 1 to 2, 0 to 2)
    var antes: Pair<Int, Int>? = null
    return List(TROCAS[rodada]) {
        val par = pares.filter { it != antes }.random(acaso)
        antes = par
        if (acaso.nextBoolean()) Troca(par.first, par.second) else Troca(par.second, par.first)
    }
}

fun avancar(j: Copinhos, passo: Float): Copinhos {
    val tempo = j.tempo + min(passo, PASSO_MAXIMO)
    return when (j.vez) {
        VezDosCopos.MOSTRANDO -> if (tempo < MOSTRA_S) j.copy(tempo = tempo) else j.copy(vez = VezDosCopos.MISTURANDO, tempo = 0f)
        VezDosCopos.MISTURANDO -> {
            if (tempo < TROCA_S[j.rodada]) return j.copy(tempo = tempo)
            val troca = j.trocas[j.feitas]
            val ordem = j.ordem.toMutableList().apply { this[troca.a] = j.ordem[troca.b]; this[troca.b] = j.ordem[troca.a] }
            val feitas = j.feitas + 1
            j.copy(ordem = ordem, feitas = feitas, tempo = 0f, vez = if (feitas == j.trocas.size) VezDosCopos.ESCOLHENDO else j.vez)
        }
        VezDosCopos.ABRINDO -> when {
            tempo < (if (j.acertou) ACERTOU_S else ERROU_S) -> j.copy(tempo = tempo)
            j.rodada == RODADAS_DOS_COPINHOS - 1 -> j.copy(vez = VezDosCopos.FIM, tempo = 0f)
            else -> Copinhos(
                j.semente, j.rodada + 1, ordem = j.ordem, acertos = j.acertos,
                certo = Random(j.semente * 17 + j.rodada).nextInt(COPOS), trocas = trocasDa(j.semente, j.rodada + 1),
            )
        }
        VezDosCopos.ESCOLHENDO, VezDosCopos.FIM -> j.copy(tempo = tempo)
    }
}

fun escolher(j: Copinhos, copo: Int): Copinhos =
    if (j.vez != VezDosCopos.ESCOLHENDO) j
    else j.copy(vez = VezDosCopos.ABRINDO, tempo = 0f, escolhido = copo, acertos = j.acertos + if (copo == j.certo) 1 else 0)
