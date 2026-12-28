package com.victormenegate.ninho.filhote.brincar

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

/* A dança, no passo de `musica_danca`: 120 por minuto, vinte compassos de quatro tempos. */

const val COMPASSO_S = 2f
private const val COLCHEIA_S = COMPASSO_S / 8

/** Quando a música acaba e ele comemora. */
const val DANCA_S = 38.6f

/** As três batidas que fecham a música. */
const val BATIDAS_S = 36f

/** O quanto antes ou depois da nota o dedo ainda vale. */
private const val PERFEITO_S = .09f
const val FOLGA_S = .18f

/** Quantos acertos em seguida acendem o palco. Aceso, tudo vale o dobro. */
const val ACENDE = 10
const val OURO_VALE = 10

enum class Lado(val nome: String) { ESQUERDA("Esquerda"), PULO("Pulo"), DIREITA("Direita") }

/** [dupla] é a que vem com outra na mesma hora, uma para cada mão. */
data class Nota(val numero: Int, val lado: Lado, val em: Float, val dupla: Boolean = false)

/**
 * Os dois jeitos de dançar a mesma música. Na partitura, um compasso por palavra e uma letra por colcheia: esquerda, pulo,
 * direita, e J para as duas de fora juntas. As duas seguem o xilofone, menos nas quatro palmas que chamam o refrão e nas
 * três batidas do fim. [id] é o nome do recorde, e [vem] quanto a nota leva até o botão.
 */
enum class Jeito(val nome: String, val id: String, val vem: Float, partitura: String) {
    /** Um passo a cada dois tempos, e vai enchendo. */
    CALMA(
        "Calma", "danca", 1.7f, """
        ........ ........
        E...D... E...D... E...D... E.P.D...
        E.P.D.P. E.P.D.P. D.P.E.P. E.D.E.D.
        E.D.P... E.D.P... D.E.P... E.D.PPPP
        EPD.D.P. EPD.D.P. DPE.E.P. E.D.EPD.
        P..P..P. ........
        """,
    ),
    AGITADA(
        "Agitada", "danca-agitada", 1.4f, """
        ........ ........
        E.P.D.P. E.P.D.P. D.P.E.P. EPD.E.D.
        EPD.E.D. EPD.E.D. DPE.D.E. EPDPEPD.
        J.P.EPD. J.P.DPE. J.P.EPD. J.J.PPPP
        EPDPJ.J. DPEPJ.J. EPDPJ.J. EPDPEPDP
        J..J..J. ........
        """,
    ),
    ;

    val notas: List<Nota> = partitura.trim().split(Regex("\\s+")).flatMapIndexed { compasso, letras ->
        letras.toList().flatMapIndexed { i, letra ->
            val lados = if (letra == 'J') listOf(Lado.ESQUERDA, Lado.DIREITA) else Lado.entries.filter { it.name[0] == letra }
            lados.map { Triple(it, compasso * COMPASSO_S + i * COLCHEIA_S, lados.size > 1) }
        }
    }.mapIndexed { i, (lado, em, dupla) -> Nota(i, lado, em, dupla) }
}

/** O que o xilofone toca em cada colcheia, do terceiro compasso em diante, em semitons acima do dó. */
private val MELODIA: List<Int> = run {
    val riff = "0 4 7 9 7 7 4 4  0 4 9 12 9 9 4 4  5 9 12 9 5 5 0 0  7 11 14 11 7 9 11 14 "
    val meio = "9 9 12 12 9 7 5 5  11 11 14 14 11 9 7 7  7 7 11 11 7 4 -1 -1  9 12 16 16 12 12 9 9 "
    (riff + riff + meio + riff + "7 7 7 12 12 12 12 12").split(Regex("\\s+")).map(String::toInt)
}

/** O tom em que o som de estrela, que é um sol, dá a mesma nota que a música está tocando em [em]. */
fun tomDaMelodia(em: Float): Float {
    val colcheia = ((em - 2 * COMPASSO_S) / COLCHEIA_S).roundToInt().coerceIn(MELODIA.indices)
    return 2f.pow((MELODIA[colcheia] - 7) / 12f)
}

enum class Acerto(val pontos: Int) { PERFEITO(2), BOM(1) }

data class Danca(
    val jeito: Jeito = Jeito.CALMA,
    /** O número da nota de ouro, que vale [OURO_VALE]. */
    val ouro: Int? = null,
    val tempo: Float = 0f,
    /** Como saiu cada nota tocada, pelo número. */
    val feitas: Map<Int, Acerto> = emptyMap(),
    /** Acertos em seguida, sem deixar nota passar. */
    val seguidas: Int = 0,
    val pontos: Int = 0,
    /** A última que alguém acertou. */
    val ultima: Nota? = null,
) {
    val aceso: Boolean get() = seguidas >= ACENDE
    val acabou: Boolean get() = tempo >= DANCA_S

    fun perdida(nota: Nota) = nota.numero !in feitas && tempo > nota.em + FOLGA_S
}

/** Com uma nota de ouro no meio da música, sempre sozinha: par já é difícil. */
fun novaDanca(jeito: Jeito, sorte: Random = Random) =
    Danca(jeito, jeito.notas.filter { !it.dupla && it.em in 6 * COMPASSO_S..<BATIDAS_S }.random(sorte).numero)

fun Danca.seguir(ate: Float): Danca {
    val deixou = jeito.notas.any { it.numero !in feitas && it.em + FOLGA_S > tempo && it.em + FOLGA_S <= ate }
    return copy(tempo = ate, seguidas = if (deixou) 0 else seguidas)
}

/** Fora de hora não acontece nada: a dança não castiga dedo animado. */
fun Danca.tocar(lado: Lado): Pair<Danca, Acerto?> {
    val nota = jeito.notas.filter { it.lado == lado && it.numero !in feitas && abs(it.em - tempo) <= FOLGA_S }
        .minByOrNull { abs(it.em - tempo) } ?: return this to null
    val acerto = if (abs(nota.em - tempo) <= PERFEITO_S) Acerto.PERFEITO else Acerto.BOM
    val nova = copy(feitas = feitas + (nota.numero to acerto), seguidas = seguidas + 1, ultima = nota)
    val vale = if (nota.numero == ouro) OURO_VALE else acerto.pontos
    return nova.copy(pontos = pontos + if (nova.aceso) vale * 2 else vale) to acerto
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
