package com.victormenegate.ninho.filhote.brincar

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/** A última é de noite, com a lanterna. */
const val RODADAS_DO_ESCONDE = 4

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
    // De noite eles se afastam, para a lanterna mostrar um por vez.
    listOf(.24f to 0f, .77f to 0f, .22f to .5f, .78f to .52f, .29f to 1f, .73f to 1f),
)

/** Ele hesita, e só então corre: quem abriu os olhos ainda o vê no meio do jardim. */
const val ATRASO_S = 1.5f
private const val HESITA_S = .4f

/** Em que rodada ele se atrasa e é visto correndo para o esconderijo. Não é em toda partida. */
fun atraso(semente: Int): Int? = Random(semente * 13 + 5).let { if (it.nextFloat() < .45f) 1 + it.nextInt(2) else null }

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
    /** Nesta rodada. */
    val erros: Int = 0,
    val pontos: Int = 0,
    /** Quanto valeu achar da última vez. */
    val ganho: Int = 0,
    /** Que parte do caminho até o esconderijo ele tinha feito quando foi achado. */
    val feito: Float = 1f,
) {
    val ultima: Boolean get() = rodada == RODADAS_DO_ESCONDE - 1

    /** De 0 (no meio do jardim) a 1 (escondido). Só leva tempo quando ele se atrasa. */
    val caminho: Float
        get() = if (vez != Vez.PROCURANDO || rodada != atraso(semente)) 1f
        else ((tempo - HESITA_S) / (ATRASO_S - HESITA_S)).coerceIn(0f, 1f)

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
    return j.copy(rodada = rodada, postos = postos, dele = dele, vez = Vez.CONTANDO, tempo = 0f, erros = 0, feito = 1f)
}

/** Procurar no lugar errado não passa a vez: vale menos, e faz ele facilitar. */
fun procurar(j: Esconde, onde: Esconderijo): Esconde = when {
    j.vez != Vez.PROCURANDO || j.tempo < PALPEBRA_S -> j
    onde == j.dele -> valeu(j).let { j.copy(vez = Vez.ACHOU, tempo = 0f, pontos = j.pontos + it, ganho = it, feito = j.caminho) }
    else -> j.copy(erros = j.erros + 1)
}

const val DE_PRIMEIRA = 10
private const val CADA_ERRO = 4
private const val RAPIDEZ = 8
private const val NO_FLAGRA = 5

/** Sem erro vale mais, e depressa mais ainda. De noite há mais tempo, que a lanterna só mostra um pedaço. */
private fun valeu(j: Esconde): Int {
    val passou = (j.tempo - atrasado(j)) / if (j.ultima) 2.2f else 1f
    val rapidez = (RAPIDEZ * (1 - (passou - 1.2f) / 5)).toInt().coerceIn(0, RAPIDEZ)
    return max(DE_PRIMEIRA - CADA_ERRO * j.erros, 1) + rapidez + if (j.caminho < 1) NO_FLAGRA else 0
}

/** Um bicho mexe o lugar errado: começa igual à pista das folhas, e só depois ele sai voando. */
data class Engodo(val onde: Esconderijo, val vez: Int, val forca: Float)

private const val MEXE_S = .6f

/** Quando, em cada rodada. A primeira ensina o jogo, e não engana ninguém. */
private val ENGODOS_S = listOf(floatArrayOf(), floatArrayOf(1.8f, 6.2f), floatArrayOf(.45f, 3.9f), floatArrayOf(1.7f, 5.9f))

fun engodo(j: Esconde): Engodo? {
    if (j.vez != Vez.PROCURANDO) return null
    val passou = j.tempo - atrasado(j)
    val vez = ENGODOS_S[j.rodada].indexOfFirst { passou >= it && passou < it + MEXE_S }
    if (vez < 0) return null
    val errados = j.postos.filter { it.qual != j.dele }
    val t = (passou - ENGODOS_S[j.rodada][vez]) / MEXE_S
    return Engodo(errados[Random(j.semente * 17 + j.rodada * 5 + vez).nextInt(errados.size)].qual, vez, min(t / .2f, (1 - t) / .2f).coerceAtMost(1f))
}

private fun atrasado(j: Esconde) = if (j.rodada == atraso(j.semente)) ATRASO_S else 0f

private const val PRIMEIRA_PISTA_S = .6f
private const val CADA_PISTA_S = 2.2f
private const val SURGE_S = .18f
private val DURA_S = floatArrayOf(1.5f, 1.05f, .7f, 1.6f)

/** Até a terceira pista ele não ajuda; dali a uns nove segundos se mostra inteiro. */
private fun clareza(j: Esconde, desde: Float) = max((desde - 6.5f) / 9f, j.erros * .3f).coerceIn(0f, 1f)

fun pista(j: Esconde): Pista? {
    val primeira = PRIMEIRA_PISTA_S + atrasado(j)
    if (j.vez != Vez.PROCURANDO || j.tempo < primeira) return null
    val vez = floor((j.tempo - primeira) / CADA_PISTA_S).toInt()
    val inicio = primeira + vez * CADA_PISTA_S
    val clareza = clareza(j, inicio)
    val dura = DURA_S[j.rodada] + (CADA_PISTA_S - .3f - DURA_S[j.rodada]) * clareza
    val passou = j.tempo - inicio
    val forca = min(passou / SURGE_S, (dura - passou) / SURGE_S).coerceAtMost(1f)
    if (forca <= 0f) return null
    return Pista(tipoDaPista(j, vez, clareza), forca, clareza, vez)
}

private fun tipoDaPista(j: Esconde, vez: Int, clareza: Float): TipoDePista {
    // No escuro folha mexendo não se vê: ou ele aparece na luz, ou late.
    if (j.ultima) return listOf(TipoDePista.RABO, TipoDePista.CARA, TipoDePista.AU)[vez % 3]
    // Com dó de quem procura, ele só dá as que mostram onde está.
    if (clareza >= .6f) return if (vez % 2 == 0) TipoDePista.CARA else TipoDePista.RABO
    // A primeira de todas ensina o jogo.
    if (j.rodada == 0) return TipoDePista.entries[vez % TipoDePista.entries.size]
    val ordem = TipoDePista.entries.shuffled(Random(j.semente * 7 + j.rodada))
    return ordem[vez % ordem.size]
}
