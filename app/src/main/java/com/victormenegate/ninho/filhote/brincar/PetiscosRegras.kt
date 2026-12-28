package com.victormenegate.ninho.filhote.brincar

import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random

/* Chuva de petiscos. As medidas são larguras de tela: [x] de lado e [h] de altura acima do chão. */

const val PETISCOS_S = 30f
const val SEGUIDOS_PARA_DOBRAR = 5
private const val CORRIDA = 1.9f
private const val PRIMEIRO_S = .35f
private const val LIMAO_S = 5f
private const val CARETA_S = .75f
/** Quanto o que caiu fica no chão antes de sumir. */
const val NO_CHAO_S = .8f
/** O quanto a boca alcança para os lados, para cima e para baixo: folgado, para o quase valer. */
private const val ALCANCE = .135f
private const val ACIMA = .07f
private const val ABAIXO = .16f
private const val BEIRA = .16f

enum class Petisco(val pontos: Int) { BISCOITO(1), CENOURA(1), MELANCIA(2), OSSO(3), LIMAO(-2) }

/** Um petisco no ar. [andou] vai de 0, lá em cima, a 1, no chão; dali em diante ele está [noChao] há tantos segundos. */
data class Caindo(val numero: Int, val qual: Petisco, val x: Float, val dura: Float, val andou: Float = 0f, val noChao: Float = 0f) {
    fun h(alto: Float) = alto * (1 - andou * (.45f + .55f * andou))
}

data class Petiscos(
    val semente: Int,
    /** De que altura eles caem. */
    val alto: Float,
    val x: Float = .5f,
    val alvo: Float = .5f,
    val correndo: Boolean = false,
    val paraDireita: Boolean = true,
    val comecou: Boolean = false,
    val tempo: Float = 0f,
    val caindo: List<Caindo> = emptyList(),
    val soltos: Int = 0,
    val proximoEm: Float = PRIMEIRO_S,
    val pontos: Int = 0,
    val seguidos: Int = 0,
    /** Quanto falta da careta de limão. Fazendo careta ele não corre. */
    val careta: Float = 0f,
    val desdeOFim: Float = 0f,
) {
    val resta: Float get() = (1 - tempo / PETISCOS_S).coerceAtLeast(0f)
    val acabou: Boolean get() = resta == 0f && caindo.none { it.andou < 1f }

    /** O próximo que vale a pena, para onde ele olha. */
    val proximo: Caindo? get() = caindo.filter { it.andou < 1f && it.qual != Petisco.LIMAO }.maxByOrNull { it.andou / it.dura }
}

class Pegou(val o: Caindo, val pontos: Int)

/** O que mudou num passo: o jogo, o que ele abocanhou e o que foi parar no chão. */
class PassoDosPetiscos(val jogo: Petiscos, val pegou: List<Pegou>, val caiu: List<Caindo>)

fun ir(j: Petiscos, alvo: Float) = j.copy(alvo = alvo.coerceIn(BEIRA, 1 - BEIRA), comecou = true)

/** [bocaX] e [bocaH] são a boca dele como está desenhada agora. */
fun avancar(j: Petiscos, passo: Float, bocaX: Float, bocaH: Float): PassoDosPetiscos {
    val dt = min(passo, PASSO_MAXIMO)
    if (!j.comecou) return PassoDosPetiscos(j, emptyList(), emptyList())
    if (j.acabou) {
        val noChao = j.caindo.map { it.copy(noChao = it.noChao + dt) }.filter { it.noChao < NO_CHAO_S }
        return PassoDosPetiscos(j.copy(caindo = noChao, correndo = false, careta = 0f, desdeOFim = j.desdeOFim + dt), emptyList(), emptyList())
    }

    val pegou = mutableListOf<Pegou>()
    val caiu = mutableListOf<Caindo>()
    var seguidos = j.seguidos
    var careta = (j.careta - dt).coerceAtLeast(0f)
    val caindo = j.caindo.mapNotNull { c ->
        if (c.andou >= 1f) return@mapNotNull c.copy(noChao = c.noChao + dt).takeIf { it.noChao < NO_CHAO_S }
        val desceu = c.copy(andou = (c.andou + dt / c.dura).coerceAtMost(1f))
        val h = desceu.h(j.alto)
        when {
            careta == 0f && abs(c.x - bocaX) < ALCANCE && h < bocaH + ACIMA && h > bocaH - ABAIXO -> {
                if (c.qual == Petisco.LIMAO) {
                    seguidos = 0
                    careta = CARETA_S
                    pegou += Pegou(desceu, c.qual.pontos)
                } else {
                    seguidos++
                    pegou += Pegou(desceu, c.qual.pontos + if (seguidos > SEGUIDOS_PARA_DOBRAR) 1 else 0)
                }
                null
            }
            desceu.andou >= 1f -> {
                if (c.qual != Petisco.LIMAO) seguidos = 0
                caiu += desceu
                desceu
            }
            else -> desceu
        }
    }

    val falta = j.alvo - j.x
    val corre = careta == 0f && abs(falta) > if (j.correndo) .02f else .07f
    val x = if (careta > 0f) j.x else j.x + (falta * 11).coerceIn(-CORRIDA, CORRIDA) * dt
    val tempo = j.tempo + dt
    val solta = tempo >= j.proximoEm && tempo < PETISCOS_S
    return PassoDosPetiscos(
        j.copy(
            x = x, correndo = corre, paraDireita = if (corre) falta > 0 else j.paraDireita,
            tempo = tempo, seguidos = seguidos, careta = careta,
            pontos = (j.pontos + pegou.sumOf { it.pontos }).coerceAtLeast(0),
            caindo = if (solta) caindo + soltar(j, tempo) else caindo,
            soltos = j.soltos + if (solta) 1 else 0,
            proximoEm = if (solta) tempo + intervalo(tempo) else j.proximoEm,
        ),
        pegou, caiu,
    )
}

/** Com o tempo eles vêm mais juntos e mais depressa. */
private fun intervalo(tempo: Float) = .95f - .45f * (tempo / PETISCOS_S)
private fun queda(tempo: Float) = 2.6f - 1.1f * (tempo / PETISCOS_S)

private fun soltar(j: Petiscos, tempo: Float): Caindo {
    val acaso = Random(j.semente * 31 + j.soltos)
    val antes = j.caindo.lastOrNull()
    val limao = tempo > LIMAO_S && antes?.qual != Petisco.LIMAO && acaso.nextFloat() < .22f
    val sorte = acaso.nextFloat()
    val qual = when {
        limao -> Petisco.LIMAO
        sorte < .42f -> Petisco.BISCOITO
        sorte < .7f -> Petisco.CENOURA
        sorte < .9f -> Petisco.MELANCIA
        else -> Petisco.OSSO
    }
    // Sempre dá para alcançar, e o que vem depois do limão cai longe dele: ninguém é obrigado a morder.
    val longe = CORRIDA * intervalo(tempo) * .75f
    val x = generateSequence { .12f + .76f * acaso.nextFloat() }.take(40).firstOrNull {
        antes == null || abs(it - antes.x) < longe && (abs(it - antes.x) > .28f || !limao && antes.qual != Petisco.LIMAO)
    } ?: if ((antes?.x ?: 0f) < .5f) .8f else .2f
    return Caindo(j.soltos, qual, x, queda(tempo))
}
