package com.victormenegate.ninho.filhote.brincar

import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/* Os copinhos: um petisco debaixo de um deles, eles se misturam, e a pessoa diz onde ele ficou. */

/** As que todo mundo joga. Quem acerta todas ganha mais uma, a de ouro. */
const val RODADAS_DOS_COPINHOS = 5

/** O copo sobe, mostra o petisco e desce. */
private const val MOSTRA_S = 1.7f
private const val ACERTOU_S = 2.2f
private const val ERROU_S = 3.1f
/** Quem errou vê primeiro o que havia no copo dele; o certo só se levanta depois. */
const val REVELA_S = 1.45f
private const val LEVANTA_S = .26f
/** Quem demora mais que isto recebe ajuda: ele olha para o copo certo. */
const val DEMORA_S = 4f

/** Quantos copos, quantas trocas e quão depressa. Nas [fintas] os copos começam a trocar e voltam; nas [duplas] trocam dois pares juntos. */
class Rodada(val copos: Int, val trocas: Int, val trocaS: Float, val fintas: Int = 0, val duplas: Int = 0)

val RODADAS = listOf(
    Rodada(3, 3, .62f), Rodada(3, 5, .5f), Rodada(3, 7, .42f, fintas = 1),
    Rodada(4, 6, .46f, fintas = 1), Rodada(4, 8, .38f, fintas = 1, duplas = 2),
    Rodada(4, 9, .34f, fintas = 2, duplas = 3),
)

enum class VezDosCopos { MOSTRANDO, MISTURANDO, ESCOLHENDO, ABRINDO, FIM }

/** O que há debaixo de um copo errado: errar também tem graça. */
enum class Surpresa { LIMAO, FLOR, BORBOLETA, BOLINHA, PASSARINHO }

/** Os copos dos lugares [a] e [b] trocam; o de [a] passa pela frente. Na [finta] eles vão até quase a metade e voltam. */
data class Troca(val a: Int, val b: Int, val finta: Boolean = false)

/** [lugar] vai de 0 ao último, com as frações do meio da troca; [frente], de -1 (por trás dos outros) a 1. */
data class NaMesa(val lugar: Float, val frente: Float)

data class Copinhos(
    val semente: Int,
    val rodada: Int = 0,
    val vez: VezDosCopos = VezDosCopos.MOSTRANDO,
    /** Segundos na [vez]; misturando, na troca de agora. */
    val tempo: Float = 0f,
    /** Que copo está em cada lugar. */
    val ordem: List<Int> = (0..<RODADAS[rodada].copos).toList(),
    val certo: Int = Random(semente * 17 + rodada).nextInt(ordem.size),
    /** Uma troca por vez, ou duas ao mesmo tempo. */
    val trocas: List<List<Troca>> = trocasDa(semente, rodada, ordem.indexOf(certo)),
    val feitas: Int = 0,
    val escolhido: Int? = null,
    /** Como saiu cada rodada. */
    val placar: List<Boolean> = emptyList(),
    val pontos: Int = 0,
    /** O que a última escolha rendeu. */
    val ganhou: Int = 0,
) {
    val copos: Int get() = ordem.size
    val acertos: Int get() = placar.count { it }
    val acertou: Boolean get() = escolhido == certo
    val deOuro: Boolean get() = rodada == RODADAS_DOS_COPINHOS
    /** Acertou sem pensar duas vezes. */
    val foiRapido: Boolean get() = ganhou == pontosPela(0f, deOuro)
    val surpresa: Surpresa get() = Surpresa.entries[(semente + rodada * 2).mod(Surpresa.entries.size)]

    /** Ninguém escolheu ainda e já faz tempo. */
    val ajudando: Boolean get() = vez == VezDosCopos.ESCOLHENDO && tempo > DEMORA_S

    fun onde(copo: Int): NaMesa {
        val lugar = ordem.indexOf(copo)
        val parado = NaMesa(lugar.toFloat(), 0f)
        if (vez != VezDosCopos.MISTURANDO) return parado
        val troca = trocas.getOrNull(feitas)?.firstOrNull { it.a == lugar || it.b == lugar } ?: return parado
        val t = (tempo / RODADAS[rodada].trocaS).coerceIn(0f, 1f)
        val arco = sin(t * PI).toFloat()
        val k = if (troca.finta) .44f * arco else t * t * (3 - 2 * t)
        val para = if (lugar == troca.a) troca.b else troca.a
        return NaMesa(lugar + (para - lugar) * k, if (lugar == troca.a) arco else -arco)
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
     * diante se perde no meio da mistura, e só acha de novo, pelo faro, quando a pessoa demora.
     */
    val palpite: Float
        get() {
            val perdido = rodada >= 2 && (vez == VezDosCopos.MISTURANDO && feitas > 0 || vez == VezDosCopos.ESCOLHENDO && !ajudando)
            if (!perdido) return onde(if (vez == VezDosCopos.ABRINDO && !acertou && tempo < REVELA_S) escolhido ?: certo else certo).lugar
            return (copos - 1) / 2f * (1 + sin(tempo * 2.4f + rodada).coerceIn(-.8f, .8f) / .8f)
        }
}

/** Nunca o mesmo par duas vezes seguidas: ele só desfaria a troca. E quase sempre o copo certo, em [certo], está no meio dela. */
private fun trocasDa(semente: Int, rodada: Int, certo: Int): List<List<Troca>> {
    val r = RODADAS[rodada]
    val acaso = Random(semente * 31 + rodada)
    val pares = (0..<r.copos).flatMap { a -> (a + 1..<r.copos).map { a to it } }
    // A primeira é sempre simples: é nela que o olho pega o copo.
    val quais = (1..<r.trocas).shuffled(acaso)
    val fintas = quais.take(r.fintas)
    val duplas = quais.drop(r.fintas).take(r.duplas)
    var antes: Pair<Int, Int>? = null
    var onde = certo
    return List(r.trocas) { i ->
        val novos = pares.filter { it != antes }
        val comEle = novos.filter { it.first == onde || it.second == onde }
        val par = (if (acaso.nextFloat() < .7f) comEle else novos).random(acaso)
        val troca = if (acaso.nextBoolean()) Troca(par.first, par.second, i in fintas) else Troca(par.second, par.first, i in fintas)
        if (!troca.finta) {
            antes = par
            onde = if (onde == troca.a) troca.b else if (onde == troca.b) troca.a else onde
        }
        val resto = (0..<r.copos).filter { it != par.first && it != par.second }
        if (i !in duplas) listOf(troca)
        else listOf(troca, Troca(resto[0], resto[1])).also { onde = if (onde == resto[0]) resto[1] else if (onde == resto[1]) resto[0] else onde }
    }
}

fun avancar(j: Copinhos, passo: Float): Copinhos {
    val tempo = j.tempo + min(passo, PASSO_MAXIMO)
    return when (j.vez) {
        VezDosCopos.MOSTRANDO -> if (tempo < MOSTRA_S) j.copy(tempo = tempo) else j.copy(vez = VezDosCopos.MISTURANDO, tempo = 0f)
        VezDosCopos.MISTURANDO -> {
            if (tempo < RODADAS[j.rodada].trocaS) return j.copy(tempo = tempo)
            val ordem = j.ordem.toMutableList()
            for (t in j.trocas[j.feitas]) if (!t.finta) ordem[t.a] = ordem[t.b].also { ordem[t.b] = ordem[t.a] }
            val feitas = j.feitas + 1
            j.copy(ordem = ordem, feitas = feitas, tempo = 0f, vez = if (feitas == j.trocas.size) VezDosCopos.ESCOLHENDO else j.vez)
        }
        VezDosCopos.ABRINDO -> when {
            tempo < (if (j.acertou) ACERTOU_S else ERROU_S) -> j.copy(tempo = tempo)
            j.deOuro || j.rodada == RODADAS_DOS_COPINHOS - 1 && j.acertos < RODADAS_DOS_COPINHOS -> j.copy(vez = VezDosCopos.FIM, tempo = 0f)
            else -> Copinhos(
                j.semente, j.rodada + 1, ordem = j.ordem + (j.copos..<RODADAS[j.rodada + 1].copos),
                placar = j.placar, pontos = j.pontos,
            )
        }
        VezDosCopos.ESCOLHENDO, VezDosCopos.FIM -> j.copy(tempo = tempo)
    }
}

/** Acertar vale dez, na de ouro vinte e cinco, e mais um tanto para quem não ficou na dúvida. */
fun pontosPela(espera: Float, ouro: Boolean): Int = (if (ouro) 25 else 10) + RAPIDO.count { espera < it }

/** Cada marca que a pessoa vence dá mais um ponto. */
private val RAPIDO = floatArrayOf(.9f, 1.3f, 1.8f, 2.4f, 3.2f)

fun escolher(j: Copinhos, copo: Int): Copinhos {
    if (j.vez != VezDosCopos.ESCOLHENDO || copo !in j.ordem) return j
    val ganhou = if (copo == j.certo) pontosPela(j.tempo, j.deOuro) else 0
    return j.copy(
        vez = VezDosCopos.ABRINDO, tempo = 0f, escolhido = copo, placar = j.placar + (copo == j.certo), pontos = j.pontos + ganhou, ganhou = ganhou,
    )
}
