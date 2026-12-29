package com.victormenegate.ninho.filhote.brincar

import androidx.compose.ui.geometry.Offset
import com.victormenegate.ninho.filhote.arte.BOCA
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/*
 * O que o dedo fez, sem tela. As medidas são em fração do quadro do filhote (0 a 1 nos dois eixos,
 * podendo sair dele), e o nome devolvido é o id do truque.
 */

data class Ponto(val x: Float, val y: Float, val ms: Long)

/** Quanto o dedo fica parado, depois de descer, para ser "Deita" e não "Senta". */
const val SEGURAR_MS = 550L

/** Até aqui é um toque; daqui em diante, segurar. */
private const val TOQUE_MS = 600L
private const val MEXEU = .07f
private const val ANDOU = .2f

/** Quanto o dedo precisa voltar para ser outra perna do traço, e não um tremor. */
private const val VOLTOU = .12f

/** Os que valem com o dedo ainda lá: quem segura espera ver. */
internal val DE_SEGURAR = setOf("deitar", "beijo", "toca")

private fun longe(a: Ponto, b: Ponto) = hypot(a.x - b.x, a.y - b.y)

/** [boca] é onde ela está agora: deitado ou de barriga para cima, a cabeça sai do lugar de sempre. */
fun reconhecer(pontos: List<Ponto>, boca: Offset = BOCA): String? {
    if (pontos.isEmpty()) return null
    val inicio = pontos.first()
    val fim = pontos.last()
    if (pontos.all { longe(it, inicio) < MEXEU }) return ondeTocou(inicio, boca, segurou = fim.ms - inicio.ms > TOQUE_MS)
    if (rodou(pontos)) return "rolar"

    val lados = pontos.map { it.x }
    val alturas = pontos.map { it.y }
    val largura = lados.max() - lados.min()
    val altura = alturas.max() - alturas.min()
    val deLado = pernas(lados)
    if (deLado.size >= 3) return "dancar"
    // Na diagonal não dá para saber o que a pessoa quis.
    if (maxOf(largura, altura) < ANDOU || minOf(largura, altura) > .7f * maxOf(largura, altura)) return null
    if (largura > altura) return when (deLado.size) {
        1 -> "girar"
        2 -> "desfilar"
        else -> null
    }
    val emPe = pernas(alturas)
    return when {
        emPe.size == 2 && emPe[0] > 0 -> "reverencia"
        emPe.size != 1 -> null
        emPe[0] < 0 -> "pular"
        else -> {
            val chegada = pontos.first { longe(it, fim) < .05f }
            if (fim.ms - chegada.ms >= SEGURAR_MS) "deitar" else "sentar"
        }
    }
}

/** As idas e voltas do dedo num dos eixos: quanto ele andou em cada uma, com o sinal do lado. */
private fun pernas(eixo: List<Float>): List<Float> {
    val pernas = mutableListOf<Float>()
    var menor = eixo[0]
    var maior = eixo[0]
    var sentido = 0
    for (v in eixo) {
        menor = minOf(menor, v)
        maior = maxOf(maior, v)
        // Saiu do lugar, ou voltou o bastante: a perna que vinha acabou na ponta, e outra começa nela.
        val sobe = v - menor > VOLTOU && sentido != 1
        val desce = maior - v > VOLTOU && sentido != -1
        if (!sobe && !desce) continue
        if (sentido != 0) pernas += (maior - menor) * sentido
        sentido = if (sobe) 1 else -1
        if (sobe) maior = v else menor = v
    }
    if (sentido != 0) pernas += (maior - menor) * sentido
    return pernas
}

/** Focinho no alto, patas embaixo; o resto do corpo não é truque. */
private fun ondeTocou(p: Ponto, boca: Offset, segurou: Boolean): String? = when {
    noFocinho(p, Offset.Zero) || noFocinho(p, boca - BOCA) -> if (segurou) "beijo" else "latir"
    p.x in .2f..<.8f && p.y in .66f..1f -> if (segurou) "toca" else "pata"
    else -> null
}

private fun noFocinho(p: Ponto, saiu: Offset) = hypot(p.x - .53f - saiu.x, p.y - .345f - saiu.y) < .17f

/** Soma o quanto o dedo virou em volta do meio do traço: um círculo passa de três quartos de volta. */
private fun rodou(pontos: List<Ponto>): Boolean {
    val largura = pontos.maxOf { it.x } - pontos.minOf { it.x }
    val altura = pontos.maxOf { it.y } - pontos.minOf { it.y }
    // Um risco quase reto não é roda, por mais que trema; nem ir e voltar de lado com a mão caindo.
    if (minOf(largura, altura) < maxOf(.16f, .4f * maxOf(largura, altura))) return false
    val cx = pontos.minOf { it.x } + largura / 2
    val cy = pontos.minOf { it.y } + altura / 2
    var soma = 0.0
    var antes = atan2(pontos[0].y - cy, pontos[0].x - cx)
    for (p in pontos.drop(1)) {
        val agora = atan2(p.y - cy, p.x - cx)
        var virou = (agora - antes).toDouble()
        if (virou > PI) virou -= 2 * PI
        if (virou < -PI) virou += 2 * PI
        soma += virou
        antes = agora
    }
    return abs(soma) > 1.6 * PI
}

/** O gesto feito certo, ponto a ponto: é o caminho que a mão mostra. */
fun demonstracao(truque: String): List<Ponto> = when (truque) {
    "latir" -> parada(.53f, .345f, 120)
    "pata" -> parada(.44f, .87f, 120)
    "beijo" -> parada(.53f, .345f, 1_100)
    "toca" -> parada(.44f, .87f, 1_100)
    "sentar" -> tracado(700, .5f to .28f, .5f to .72f)
    "deitar" -> tracado(700, .5f to .28f, .5f to .72f) + Ponto(.5f, .72f, 1_700)
    "pular" -> tracado(520, .5f to .76f, .5f to .26f)
    "girar" -> tracado(620, .18f to .5f, .82f to .5f)
    "reverencia" -> tracado(560, .5f to .3f, .5f to .74f, .5f to .3f)
    "desfilar" -> tracado(560, .18f to .52f, .82f to .52f, .18f to .56f)
    "dancar" -> tracado(330, .24f to .3f, .76f to .42f, .24f to .54f, .76f to .66f, .24f to .78f)
    "rolar" -> (0..36).map {
        val a = (it / 36.0 * 2 * PI - PI / 2).toFloat()
        Ponto(.5f + .26f * cos(a), .56f + .26f * sin(a), it * 34L)
    }
    else -> emptyList()
}

private fun parada(x: Float, y: Float, ms: Long) = listOf(Ponto(x, y, 0), Ponto(x, y, ms))

/** Uma linha por todos os [cantos], [ms] em cada pedaço. */
private fun tracado(ms: Long, vararg cantos: Pair<Float, Float>) = cantos.toList().zipWithNext().flatMapIndexed { i, (de, ate) ->
    (0..20).drop(if (i == 0) 0 else 1).map { Ponto(de.first + (ate.first - de.first) * it / 20, de.second + (ate.second - de.second) * it / 20, ms * i + ms * it / 20) }
}
