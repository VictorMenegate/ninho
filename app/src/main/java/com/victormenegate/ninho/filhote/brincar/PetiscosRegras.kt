package com.victormenegate.ninho.filhote.brincar

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/* Chuva de petiscos. As medidas são larguras do campo: x de lado e h de altura acima do chão. */

const val PETISCOS_S = 30f
const val SEGUIDOS_PARA_DOBRAR = 5

/** Os últimos segundos: tudo cai mais junto, mais depressa e valendo o dobro. */
const val FINAL_DOS_PETISCOS_S = 7f

/** Quanto dura a chuva só de coisa boa que o osso dourado abre. O relógio da partida espera por ela. */
const val CHUVA_S = 5f
private const val GOTA_S = .21f
private const val GOTA_CAI_S = 1.3f

private const val CORRIDA = 1.9f
/** Na chuva ele corre mais. */
private const val DISPARADA = 2.5f
private const val PRIMEIRO_S = .35f
private const val LIMAO_S = 6f
private const val CARETA_S = .75f
/** Quanto o que caiu fica no chão antes de sumir. */
const val NO_CHAO_S = .8f
/** O quanto a boca alcança para os lados, para cima e para baixo: folgado, para o quase valer. */
private const val ALCANCE = .135f
private const val ACIMA = .07f
private const val ABAIXO = .16f
private const val BEIRA = .16f

/** [peso] estica ou encurta a queda; [tamanho] é o do desenho. A melancia desce devagar e vale mais, a cenoura vem num pé só. */
enum class Petisco(val pontos: Int, val peso: Float = 1f, val tamanho: Float = 1f) {
    BISCOITO(1), CENOURA(1, .8f), MACA(2, tamanho = .92f), MELANCIA(3, 1.3f, 1.4f), OSSO(3, .95f, 1.12f), LIMAO(-2), DOURADO(5, .85f, 1.3f),
}

/** Um petisco no ar. [andou] vai de 0, lá em cima, a 1, no chão; dali em diante ele está [noChao] há tantos segundos. */
data class Caindo(
    val numero: Int, val qual: Petisco,
    /** Onde ele cai. */
    val x: Float,
    val dura: Float, val andou: Float = 0f, val noChao: Float = 0f,
    /** Quanto falta para soltar: a maçã balança no galho antes. */
    val espera: Float = 0f,
    /** De que pedaço da altura ele sai, e a que distância de [x]. */
    val de: Float = 1f,
    val desvio: Float = 0f,
) {
    val ondeX: Float get() = x + desvio * (1 - andou)
    val chegaEm: Float get() = espera + (1 - andou) * dura
    fun h(alto: Float) = alto * de * (1 - andou * (.45f + .55f * andou))
}

/** O que a partida anuncia. */
enum class Momento { MACAS, FILA, DOURADO, CHUVA, FINAL }

/** O que tem hora marcada, uma vez cada. */
private val MARCADOS = listOf(5f to Momento.MACAS, 13.5f to Momento.FILA, 19f to Momento.MACAS, PETISCOS_S - FINAL_DOS_PETISCOS_S to Momento.FINAL)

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
    /** Quantos dos [MARCADOS] já foram. */
    val marcados: Int = 0,
    /** Quando vem o próximo osso dourado. Quem perde o primeiro ganha outra chance. */
    val douradoEm: Float = 8f + 4 * Random(semente).nextFloat(),
    val dourados: Int = 0,
    /** Quanto falta da chuva, e em que ponto do vaivém ela começou: em cima dele. */
    val chuva: Float = 0f,
    val vaivem: Float = 0f,
    val gotaEm: Float = 0f,
    val desdeOFim: Float = 0f,
) {
    val resta: Float get() = (1 - tempo / PETISCOS_S).coerceAtLeast(0f)
    val noFinal: Boolean get() = tempo >= PETISCOS_S - FINAL_DOS_PETISCOS_S
    val acabou: Boolean get() = resta == 0f && chuva == 0f && caindo.none { it.andou < 1f }

    /** O próximo que vale a pena, para onde ele olha. */
    val proximo: Caindo? get() = caindo.filter { it.andou < 1f && it.qual != Petisco.LIMAO }.minByOrNull { it.chegaEm }
}

class Pegou(val o: Caindo, val pontos: Int)

/** O que mudou num passo: o jogo, o que ele abocanhou, o que foi parar no chão e o que há para anunciar. */
class PassoDosPetiscos(val jogo: Petiscos, val pegou: List<Pegou> = emptyList(), val caiu: List<Caindo> = emptyList(), val momento: Momento? = null)

fun ir(j: Petiscos, alvo: Float) = j.copy(alvo = alvo.coerceIn(BEIRA, 1 - BEIRA), comecou = true)

/** [bocaX] e [bocaH] são a boca dele como está desenhada agora. */
fun avancar(j: Petiscos, passo: Float, bocaX: Float, bocaH: Float): PassoDosPetiscos {
    val dt = min(passo, PASSO_MAXIMO)
    if (!j.comecou) return PassoDosPetiscos(j)
    if (j.acabou) return PassoDosPetiscos(comemorar(j, dt))

    val pegou = mutableListOf<Pegou>()
    val caiu = mutableListOf<Caindo>()
    var seguidos = j.seguidos
    var careta = (j.careta - dt).coerceAtLeast(0f)
    val noAr = j.caindo.mapNotNull { c ->
        if (c.andou >= 1f) return@mapNotNull c.copy(noChao = c.noChao + dt).takeIf { it.noChao < NO_CHAO_S }
        if (c.espera > 0f) return@mapNotNull c.copy(espera = (c.espera - dt).coerceAtLeast(0f))
        val desceu = c.copy(andou = (c.andou + dt / c.dura).coerceAtMost(1f))
        val h = desceu.h(j.alto)
        when {
            careta == 0f && abs(desceu.ondeX - bocaX) < ALCANCE && h < bocaH + ACIMA && h > bocaH - ABAIXO -> {
                if (c.qual == Petisco.LIMAO) {
                    seguidos = 0
                    careta = CARETA_S
                    pegou += Pegou(desceu, c.qual.pontos)
                } else {
                    seguidos++
                    pegou += Pegou(desceu, (c.qual.pontos + if (seguidos > SEGUIDOS_PARA_DOBRAR) 1 else 0) * if (j.noFinal) 2 else 1)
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
    val pressa = if (j.chuva > 0f) DISPARADA else CORRIDA
    val x = if (careta > 0f) j.x else j.x + (falta * 11).coerceIn(-pressa, pressa) * dt
    val andado = j.copy(
        x = x, correndo = corre, paraDireita = if (corre) falta > 0 else j.paraDireita,
        tempo = if (j.chuva > 0f) j.tempo else j.tempo + dt, chuva = (j.chuva - dt).coerceAtLeast(0f), gotaEm = j.gotaEm - dt,
        seguidos = seguidos, careta = careta, pontos = (j.pontos + pegou.sumOf { it.pontos }).coerceAtLeast(0), caindo = noAr,
    )
    val abriu = pegou.any { it.o.qual == Petisco.DOURADO }
    val (novo, momento) = if (abriu) chover(andado) to Momento.CHUVA else soltar(andado)
    return PassoDosPetiscos(novo, pegou, caiu, momento)
}

/** Acabou: ele volta para o meio, e é lá que comemora. */
private fun comemorar(j: Petiscos, dt: Float): Petiscos {
    val falta = .5f - j.x
    val volta = abs(falta) > .02f
    return j.copy(
        x = if (volta) j.x + (falta * 9).coerceIn(-1.2f, 1.2f) * dt else j.x, correndo = volta, paraDireita = if (volta) falta > 0 else j.paraDireita,
        caindo = j.caindo.map { it.copy(noChao = it.noChao + dt) }.filter { it.noChao < NO_CHAO_S }, careta = 0f, desdeOFim = j.desdeOFim + dt,
    )
}

/** O dourado abre a chuva: os limões que estavam no ar viram biscoito, e as gotas começam em cima dele. */
private fun chover(j: Petiscos) = j.copy(
    chuva = CHUVA_S, gotaEm = 0f, vaivem = asin(((j.x - .5f) / VAIVEM).coerceIn(-1f, 1f)),
    caindo = j.caindo.map { if (it.qual == Petisco.LIMAO && it.andou < 1f) it.copy(qual = Petisco.BISCOITO) else it },
    // Quem pegou o primeiro só vê outro na mesma partida com sorte.
    douradoEm = if (Random(j.semente * 7).nextInt(3) == 0) j.douradoEm else Float.MAX_VALUE,
)

/** O caminho das gotas, de um lado ao outro: o dedo que acompanha pega todas. */
private const val VAIVEM = .32f
private const val VOLTA_DO_VAIVEM_S = 2.3f

/** Com o tempo eles vêm mais juntos e mais depressa, e no final mais ainda. */
private fun intervalo(tempo: Float) = if (tempo >= PETISCOS_S - FINAL_DOS_PETISCOS_S) .4f else .95f - .38f * (tempo / PETISCOS_S)
private fun queda(tempo: Float) = if (tempo >= PETISCOS_S - FINAL_DOS_PETISCOS_S) 1.4f else 2.6f - .9f * (tempo / PETISCOS_S)

/** Põe no ar o que estiver na hora. */
private fun soltar(j: Petiscos): Pair<Petiscos, Momento?> {
    val acaso = Random(j.semente * 31 + j.soltos)
    if (j.chuva > 0f) {
        if (j.gotaEm > 0f) return j to null
        val x = .5f + VAIVEM * sin(j.vaivem + (CHUVA_S - j.chuva) / VOLTA_DO_VAIVEM_S * 2 * PI.toFloat())
        val gota = Caindo(j.soltos, GOTAS.random(acaso), x, GOTA_CAI_S)
        return j.copy(caindo = j.caindo + gota, soltos = j.soltos + 1, gotaEm = j.gotaEm + GOTA_S) to null
    }
    if (j.tempo >= PETISCOS_S) return j to null
    val marcado = MARCADOS.getOrNull(j.marcados)
    if (marcado != null && j.tempo >= marcado.first) {
        val varios = when (marcado.second) {
            Momento.MACAS -> macas(j, acaso)
            Momento.FILA -> fila(j, acaso)
            else -> emptyList()
        }
        return j.copy(
            caindo = j.caindo + varios, soltos = j.soltos + varios.size, marcados = j.marcados + 1,
            proximoEm = if (varios.isEmpty()) j.tempo else j.tempo + varios.maxOf { it.espera } + .5f,
        ) to marcado.second
    }
    if (j.tempo < j.proximoEm) return j to null
    val dourado = j.tempo >= j.douradoEm && !j.noFinal
    val c = um(j, acaso, dourado)
    return j.copy(
        caindo = j.caindo + c, soltos = j.soltos + 1, proximoEm = j.tempo + intervalo(j.tempo),
        dourados = j.dourados + if (dourado) 1 else 0,
        douradoEm = if (!dourado) j.douradoEm else if (j.dourados == 0) 17f + 3 * acaso.nextFloat() else Float.MAX_VALUE,
    ) to if (dourado) Momento.DOURADO else null
}

private val GOTAS = listOf(Petisco.BISCOITO, Petisco.BISCOITO, Petisco.CENOURA, Petisco.MACA, Petisco.MELANCIA, Petisco.OSSO)

private fun um(j: Petiscos, acaso: Random, dourado: Boolean): Caindo {
    val sorte = acaso.nextFloat()
    val limao = !dourado && j.tempo > LIMAO_S && j.caindo.lastOrNull()?.qual != Petisco.LIMAO && acaso.nextFloat() < .22f
    val qual = when {
        dourado -> Petisco.DOURADO
        limao -> Petisco.LIMAO
        sorte < .4f -> Petisco.BISCOITO
        sorte < .66f -> Petisco.CENOURA
        // O pesado leva mais tempo: no começo a pessoa ficaria esperando.
        sorte < .84f && j.soltos > 2 -> Petisco.MELANCIA
        sorte < .84f -> Petisco.BISCOITO
        else -> Petisco.OSSO
    }
    val dura = queda(j.tempo) * qual.peso
    return Caindo(j.soltos, qual, lugar(acaso, j.caindo.filter { it.andou < 1f }, dura, limao), dura)
}

/** Um lugar a que dá tempo de chegar vindo dos outros, e longe de limão: ninguém é obrigado a morder. */
private fun lugar(acaso: Random, noAr: List<Caindo>, chega: Float, limao: Boolean): Float {
    val ultimo = noAr.lastOrNull()
    fun aperto(x: Float): Float {
        var soma = if (ultimo != null && abs(ultimo.x - x) < .22f) .05f else 0f
        for (c in noAr) {
            val entre = abs(c.chegaEm - chega)
            val longe = abs(c.x - x)
            soma += if (limao || c.qual == Petisco.LIMAO) (if (entre < .6f) .32f - longe else 0f).coerceAtLeast(0f)
            else (longe - CORRIDA * .7f * entre - ALCANCE * .8f).coerceAtLeast(0f)
        }
        return soma
    }
    return generateSequence { .12f + .76f * acaso.nextFloat() }.take(24).minBy(::aperto)
}

/** Quatro maçãs que balançam no galho, à direita, e se soltam uma depois da outra, cada uma mais longe da árvore. */
private fun macas(j: Petiscos, acaso: Random): List<Caindo> {
    val perto = acaso.nextBoolean()
    return List(4) { i ->
        val x = .84f - .2f * if (perto) i else 3 - i
        val galho = .74f + .085f * i
        Caindo(j.soltos + i, Petisco.MACA, x, queda(j.tempo) * .8f, espera = .8f + .42f * i, de = .7f + .05f * ((i * 2) % 3), desvio = galho - x)
    }
}

/** Cinco biscoitos em diagonal: uma passada do dedo pega todos. */
private fun fila(j: Petiscos, acaso: Random): List<Caindo> {
    val paraLa = acaso.nextBoolean()
    return List(5) { i -> Caindo(j.soltos + i, Petisco.BISCOITO, .18f + .16f * if (paraLa) i else 4 - i, queda(j.tempo) * .8f, espera = .17f * i) }
}
