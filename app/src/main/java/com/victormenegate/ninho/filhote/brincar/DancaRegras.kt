package com.victormenegate.ninho.filhote.brincar

import kotlin.math.abs

/* A dança, no passo de `musica_danca`: 120 por minuto, vinte compassos de quatro tempos. */

const val COMPASSO_S = 2f
private const val COLCHEIA_S = COMPASSO_S / 8

/** Quando a música acaba e ele comemora. */
const val DANCA_S = 38.6f

/** O quanto antes ou depois da nota o dedo ainda vale. */
private const val PERFEITO_S = .09f
const val FOLGA_S = .18f

enum class Lado(val nome: String) { ESQUERDA("Esquerda"), PULO("Pulo"), DIREITA("Direita") }

data class Nota(val numero: Int, val lado: Lado, val em: Float)

/**
 * Um compasso por palavra e uma letra por colcheia: esquerda, pulo, direita. Começa num passo a cada dois tempos e vai
 * enchendo; segue o xilofone, menos nas quatro palmas que chamam o refrão e nas três batidas do fim.
 */
private const val PARTITURA = """
    ........ ........
    E...D... E...D... E...D... E.P.D...
    E.P.D.P. E.P.D.P. D.P.E.P. E.D.E.D.
    E.D.P... E.D.P... D.E.P... E.D.PPPP
    EPD.D.P. EPD.D.P. DPE.E.P. E.D.EPD.
    P..P..P. ........
"""

val NOTAS: List<Nota> = PARTITURA.trim().split(Regex("\\s+")).flatMapIndexed { compasso, letras ->
    letras.mapIndexedNotNull { i, letra ->
        Lado.entries.firstOrNull { it.name[0] == letra }?.let { it to compasso * COMPASSO_S + i * COLCHEIA_S }
    }
}.mapIndexed { i, (lado, em) -> Nota(i, lado, em) }

enum class Acerto(val pontos: Int) { PERFEITO(2), BOM(1) }

data class Danca(
    val tempo: Float = 0f,
    /** Como saiu cada nota tocada, pelo número. */
    val feitas: Map<Int, Acerto> = emptyMap(),
    /** Acertos em seguida, sem deixar nota passar. */
    val seguidas: Int = 0,
) {
    val pontos: Int get() = feitas.values.sumOf { it.pontos }
    val acabou: Boolean get() = tempo >= DANCA_S

    /** De uma a três: quem dançou até o fim já tem a primeira. */
    val estrelas: Int
        get() = when (feitas.size.toFloat() / NOTAS.size) {
            in .88f..1f -> 3
            in .55f..1f -> 2
            else -> 1
        }

    fun perdida(nota: Nota) = nota.numero !in feitas && tempo > nota.em + FOLGA_S
}

fun Danca.seguir(ate: Float): Danca {
    val deixou = NOTAS.any { it.numero !in feitas && it.em + FOLGA_S > tempo && it.em + FOLGA_S <= ate }
    return copy(tempo = ate, seguidas = if (deixou) 0 else seguidas)
}

/** Fora de hora não acontece nada: a dança não castiga dedo animado. */
fun Danca.tocar(lado: Lado): Pair<Danca, Acerto?> {
    val nota = NOTAS.filter { it.lado == lado && it.numero !in feitas && abs(it.em - tempo) <= FOLGA_S }.minByOrNull { abs(it.em - tempo) }
        ?: return this to null
    val acerto = if (abs(nota.em - tempo) <= PERFEITO_S) Acerto.PERFEITO else Acerto.BOM
    return copy(feitas = feitas + (nota.numero to acerto), seguidas = seguidas + 1) to acerto
}

/** Conta o tempo da dança: segue a música quando ela toca, e anda sozinho quando o som está desligado. */
class RelogioDaDanca {
    var tempo = 0f
        private set
    private var esperou = 0f

    /** [onde] é o ponto da música em ms, ou `null` se ela não está tocando. */
    fun andar(dt: Float, onde: Int?): Float {
        if (onde == null) {
            // Ela leva um instante para começar; se em meio segundo não veio, é porque está calada.
            if (tempo == 0f && esperou < .5f) esperou += dt else tempo += dt
            return tempo
        }
        val certo = onde / 1000f
        val erro = certo - (tempo + dt)
        // O aparelho conta de pouco em pouco: seguir à risca faria as notas tremerem.
        tempo = if (abs(erro) > .12f) certo else tempo + dt + erro * .08f
        return tempo
    }
}
