package com.victormenegate.ninho.filhote.brincar

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

const val RODADAS_DO_ESCONDE = 3

/** Ele se despede antes do primeiro "1, 2, 3!". */
const val COMECO_S = 1.9f
const val CONTAGEM_S = 1.9f
const val ACHOU_S = 2.6f

/** Quanto leva para os olhos de quem procura fecharem ou abrirem. */
const val PALPEBRA_S = .32f

enum class Esconderijo { MOITA, CASINHA, ARVORE, PRESENTE, BALDE, ALMOFADA }

/** Um esconderijo no jardim: [x] em larguras de tela, [perto] de 0 (junto da cerca) a 1 (na frente). */
data class Posto(val qual: Esconderijo, val x: Float, val perto: Float) {
    /** O rabo e a cara saem para o lado em que sobra tela. */
    val paraDireita: Boolean get() = x <= .5f
}

/** A casinha e a árvore ficam sempre no fundo, que é onde elas moram no quintal. */
private val VAGAS = listOf(
    listOf(.26f to .1f, .76f to 0f, .27f to .84f, .73f to 1f),
    listOf(.23f to .02f, .78f to 0f, .52f to .42f, .22f to .9f, .77f to 1f),
    listOf(.21f to 0f, .79f to 0f, .36f to .47f, .81f to .56f, .2f to 1f, .62f to 1f),
)

fun arrumar(semente: Int, rodada: Int): List<Posto> {
    val soltos = listOf(Esconderijo.MOITA, Esconderijo.PRESENTE, Esconderijo.BALDE, Esconderijo.ALMOFADA).shuffled(Random(semente * 31 + rodada))
    return VAGAS[rodada].mapIndexed { i, (x, perto) ->
        Posto(if (i == 0) Esconderijo.CASINHA else if (i == 1) Esconderijo.ARVORE else soltos[i - 2], x, perto)
    }
}

enum class Vez { COMECO, CONTANDO, PROCURANDO, ACHOU, FIM }

enum class TipoDePista { RABO, CARA, FOLHAS, AU }

/** O que se vê dele agora. [forca] sobe e desce de 0 a 1; [clareza] diz quanto ele já facilita. */
data class Pista(val tipo: TipoDePista, val forca: Float, val clareza: Float, val vez: Int)

data class Esconde(
    val semente: Int,
    val rodada: Int = 0,
    val postos: List<Posto> = arrumar(semente, 0),
    val dele: Esconderijo = postos.random(Random(semente)).qual,
    val vez: Vez = Vez.COMECO,
    /** Segundos na [vez]. */
    val tempo: Float = 0f,
    val erros: Int = 0,
) {
    val ultima: Boolean get() = rodada == RODADAS_DO_ESCONDE - 1

    /** De 0 (olhos abertos) a 1 (fechados). */
    val palpebra: Float
        get() = when (vez) {
            Vez.COMECO -> ((tempo - COMECO_S) / PALPEBRA_S + 1).coerceIn(0f, 1f)
            Vez.CONTANDO -> 1f
            Vez.PROCURANDO -> (1 - tempo / PALPEBRA_S).coerceIn(0f, 1f)
            Vez.ACHOU -> if (ultima) 0f else ((tempo - ACHOU_S) / PALPEBRA_S + 1).coerceIn(0f, 1f)
            Vez.FIM -> 0f
        }

    /** 1, 2 ou 3 enquanto conta. */
    val numero: Int? get() = if (vez == Vez.CONTANDO) (tempo / CONTAGEM_S * 3).toInt().coerceAtMost(2) + 1 else null
}

fun avancar(j: Esconde, passo: Float): Esconde {
    val tempo = j.tempo + min(passo, PASSO_MAXIMO)
    return when {
        j.vez == Vez.COMECO && tempo >= COMECO_S -> j.copy(vez = Vez.CONTANDO, tempo = 0f)
        j.vez == Vez.CONTANDO && tempo >= CONTAGEM_S -> j.copy(vez = Vez.PROCURANDO, tempo = 0f)
        j.vez == Vez.ACHOU && tempo >= ACHOU_S -> if (j.ultima) j.copy(vez = Vez.FIM, tempo = 0f) else proxima(j)
        else -> j.copy(tempo = tempo)
    }
}

/** De olhos fechados tudo muda de lugar, e ele nunca se esconde duas vezes no mesmo. */
private fun proxima(j: Esconde): Esconde {
    val rodada = j.rodada + 1
    val postos = arrumar(j.semente, rodada)
    val dele = postos.filter { it.qual != j.dele }.random(Random(j.semente + rodada)).qual
    return j.copy(rodada = rodada, postos = postos, dele = dele, vez = Vez.CONTANDO, tempo = 0f, erros = 0)
}

/** Procurar no lugar errado não custa nada: só faz ele facilitar. */
fun procurar(j: Esconde, onde: Esconderijo): Esconde = when {
    j.vez != Vez.PROCURANDO || j.tempo < PALPEBRA_S -> j
    onde == j.dele -> j.copy(vez = Vez.ACHOU, tempo = 0f)
    else -> j.copy(erros = j.erros + 1)
}

private const val PRIMEIRA_PISTA_S = .6f
private const val CADA_PISTA_S = 2.2f
private const val SURGE_S = .18f
private val DURA_S = floatArrayOf(1.5f, 1.05f, .7f)

/** Até a terceira pista ele não ajuda; dali a uns nove segundos se mostra inteiro. */
private fun clareza(j: Esconde, desde: Float) = max((desde - 6.5f) / 9f, j.erros * .3f).coerceIn(0f, 1f)

fun pista(j: Esconde): Pista? {
    if (j.vez != Vez.PROCURANDO || j.tempo < PRIMEIRA_PISTA_S) return null
    val vez = floor((j.tempo - PRIMEIRA_PISTA_S) / CADA_PISTA_S).toInt()
    val inicio = PRIMEIRA_PISTA_S + vez * CADA_PISTA_S
    val clareza = clareza(j, inicio)
    val dura = DURA_S[j.rodada] + (CADA_PISTA_S - .3f - DURA_S[j.rodada]) * clareza
    val passou = j.tempo - inicio
    val forca = min(passou / SURGE_S, (dura - passou) / SURGE_S).coerceAtMost(1f)
    if (forca <= 0f) return null
    return Pista(tipoDaPista(j, vez, clareza), forca, clareza, vez)
}

private fun tipoDaPista(j: Esconde, vez: Int, clareza: Float): TipoDePista {
    // Com dó de quem procura, ele só dá as que mostram onde está.
    if (clareza >= .6f) return if (vez % 2 == 0) TipoDePista.CARA else TipoDePista.RABO
    // A primeira de todas ensina o jogo.
    if (j.rodada == 0) return TipoDePista.entries[vez % TipoDePista.entries.size]
    val ordem = TipoDePista.entries.shuffled(Random(j.semente * 7 + j.rodada))
    return ordem[vez % ordem.size]
}
