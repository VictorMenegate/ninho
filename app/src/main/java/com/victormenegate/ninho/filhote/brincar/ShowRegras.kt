package com.victormenegate.ninho.filhote.brincar

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/* O show de truques: a plateia pede uma sequência, e a pessoa a repete com os gestos, na ordem. */

const val SHOW_S = 60f

/** O que um gesto trocado gasta do relógio. */
const val ERRO_CUSTA_S = 2f

/** Errar não encerra a partida: sobra sempre este fio, e quem o gasta é o relógio. */
const val FIO_S = .5f

/** Da terceira rodada em diante os cartões viram de costas. */
const val DE_MEMORIA = 2
const val MAIOR_PEDIDO = 6

/** Entre um pedido e outro o relógio para. */
const val TROCA_S = .9f

/** Quanto o cartão certo fica à mostra depois de um erro. */
const val MOSTRA_O_CERTO_S = 1.2f

/** Quem para diante de um cartão aberto vê a mão fazer o gesto, e quem para diante de um virado o vê se abrir. */
const val AJUDA_S = 3.5f
const val PERDIDO_S = 6f

/** O bônus das sequências seguidas sem erro cresce até aqui. */
const val MAIOR_BONUS = 5

enum class VezDoShow { PEDINDO, TROCANDO, FIM }

data class Show(
    val semente: Int,
    /** Os truques que ele sabe: a plateia só pede destes. */
    val sabidos: List<String>,
    val rodada: Int = 0,
    val pedido: List<String> = pedidoDa(semente, rodada, sabidos),
    /** Quantos do pedido já saíram; o da vez é o seguinte. */
    val feitos: Int = 0,
    val vez: VezDoShow = VezDoShow.PEDINDO,
    /** Segundos na [vez]. */
    val tempo: Float = 0f,
    val resta: Float = SHOW_S,
    val virou: Boolean = false,
    /** Segundos desde o último gesto. */
    val parado: Float = 0f,
    /** Erros no cartão da vez. */
    val tropecos: Int = 0,
    val errou: Boolean = false,
    /** Sequências inteiras seguidas sem erro. */
    val limpas: Int = 0,
    val pontos: Int = 0,
    /** O que a última sequência inteira rendeu a mais. */
    val ganhou: Int = 0,
) {
    val esperado: String? get() = if (vez == VezDoShow.PEDINDO) pedido[feitos] else null

    /** Se o cartão [i] está de frente: antes de virar todos, depois os já feitos e o da vez quando a pessoa se perde. */
    fun aberto(i: Int): Boolean = !virou || i < feitos || i == feitos && (tropecos > 0 && parado < MOSTRA_O_CERTO_S || tropecos > 1 || parado > PERDIDO_S)

    /** O instante de olhar, antes de os cartões virarem. */
    private val guardando: Boolean get() = rodada >= DE_MEMORIA && !virou

    /** O truque cujo gesto a mão mostra. Enquanto a pessoa guarda a sequência, a mão não se mete. */
    val ajuda: String? get() = esperado.takeIf { !guardando && aberto(feitos) && parado > if (tropecos > 1) MOSTRA_O_CERTO_S else AJUDA_S }
}

fun tamanhoDoPedido(rodada: Int): Int = min(MAIOR_PEDIDO, 1 + (rodada + 1) / 2)

/** O instante de olhar antes de os cartões virarem. */
fun olharS(quantos: Int): Float = .9f + .45f * quantos

/** O que a sequência inteira devolve ao relógio. Cada vez menos, para a partida de quem é muito bom também ter fim. */
fun devolveS(rodada: Int): Float = max(1, 3 - rodada / 6).toFloat()

/** O pedido da [rodada], depois do de [antes]: nunca o mesmo truque três vezes seguidas, nem a mesma sequência de novo. */
fun pedidoDa(semente: Int, rodada: Int, sabidos: List<String>, antes: List<String> = emptyList()): List<String> {
    val acaso = Random(semente * 31 + rodada)
    while (true) {
        val fila = antes.takeLast(2).toMutableList()
        val novos = List(tamanhoDoPedido(rodada)) {
            val (a, b) = listOf(null, null).plus(fila).takeLast(2)
            sabidos.filter { it != a || it != b }.random(acaso).also(fila::add)
        }
        if (novos != antes) return novos
    }
}

fun avancar(j: Show, passo: Float): Show {
    val dt = min(passo, PASSO_MAXIMO)
    val tempo = j.tempo + dt
    return when (j.vez) {
        VezDoShow.FIM -> j.copy(tempo = tempo)
        VezDoShow.TROCANDO -> if (tempo < TROCA_S) j.copy(tempo = tempo) else j.copy(
            rodada = j.rodada + 1, pedido = pedidoDa(j.semente, j.rodada + 1, j.sabidos, j.pedido),
            feitos = 0, vez = VezDoShow.PEDINDO, tempo = 0f, virou = false, parado = 0f, tropecos = 0, errou = false,
        )
        VezDoShow.PEDINDO -> {
            val resta = j.resta - dt
            if (resta <= 0) j.copy(vez = VezDoShow.FIM, tempo = 0f, resta = 0f)
            else j.copy(tempo = tempo, resta = resta, parado = j.parado + dt, virou = j.virou || j.rodada >= DE_MEMORIA && tempo >= olharS(j.pedido.size))
        }
    }
}

/** Ele mostra [truque] à plateia. O certo desvira o cartão e passa ao seguinte; outro custa um pouco de tempo. */
fun mostrar(j: Show, truque: String): Show {
    if (j.vez != VezDoShow.PEDINDO) return j
    if (truque != j.esperado) return j.copy(
        resta = max(min(j.resta, FIO_S), j.resta - ERRO_CUSTA_S), parado = 0f, tropecos = j.tropecos + 1, errou = true, limpas = 0,
    )
    val feitos = j.feitos + 1
    // Quem já começou não precisa mais olhar.
    val certo = j.copy(feitos = feitos, parado = 0f, tropecos = 0, pontos = j.pontos + 1, virou = j.rodada >= DE_MEMORIA)
    if (feitos < j.pedido.size) return certo
    val limpas = if (j.errou) 0 else j.limpas + 1
    val ganhou = j.pedido.size + (limpas - 1).coerceIn(0, MAIOR_BONUS)
    return certo.copy(
        vez = VezDoShow.TROCANDO, tempo = 0f, resta = min(SHOW_S, j.resta + devolveS(j.rodada)),
        limpas = limpas, pontos = certo.pontos + ganhou, ganhou = ganhou,
    )
}
