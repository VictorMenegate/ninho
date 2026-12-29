package com.victormenegate.ninho.filhote.brincar

import androidx.compose.ui.geometry.Offset
import com.victormenegate.ninho.filhote.arte.BOCA
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

/*
 * O que o dedo fez, sem tela. As medidas são em fração do quadro do filhote (0 a 1 nos dois eixos,
 * podendo sair dele), e o nome devolvido é o id do truque.
 */

data class Ponto(val x: Float, val y: Float, val ms: Long)

/** Quanto o dedo fica parado, depois de descer, para ser "Deita" e não "Senta". */
const val SEGURAR_MS = 550L
private const val TOQUE_MS = 600L
private const val MEXEU = .07f
private const val DESCEU = .2f

private fun longe(a: Ponto, b: Ponto) = hypot(a.x - b.x, a.y - b.y)

/** [boca] é onde ela está agora: deitado ou de barriga para cima, a cabeça sai do lugar de sempre. */
fun reconhecer(pontos: List<Ponto>, boca: Offset = BOCA): String? {
    if (pontos.isEmpty()) return null
    val inicio = pontos.first()
    val fim = pontos.last()
    if (pontos.all { longe(it, inicio) < MEXEU }) {
        return if (fim.ms - inicio.ms > TOQUE_MS) null else ondeTocou(inicio, boca)
    }
    if (rodou(pontos)) return "rolar"

    val dx = fim.x - inicio.x
    val dy = fim.y - inicio.y
    if (dy < DESCEU || abs(dx) > dy * .7f) return null
    val andado = pontos.zipWithNext(::longe).sum()
    if (andado > hypot(dx, dy) * 1.6f) return null
    val chegada = pontos.first { longe(it, fim) < .05f }
    return if (fim.ms - chegada.ms >= SEGURAR_MS) "deitar" else "sentar"
}

/** Focinho no alto, patas embaixo; o resto do corpo não é truque. */
private fun ondeTocou(p: Ponto, boca: Offset): String? = when {
    noFocinho(p, Offset.Zero) || noFocinho(p, boca - BOCA) -> "latir"
    p.x in .2f..<.8f && p.y in .66f..1f -> "pata"
    else -> null
}

private fun noFocinho(p: Ponto, saiu: Offset) = hypot(p.x - .53f - saiu.x, p.y - .345f - saiu.y) < .17f

/** Soma o quanto o dedo virou em volta do meio do traço: um círculo passa de três quartos de volta. */
private fun rodou(pontos: List<Ponto>): Boolean {
    val largura = pontos.maxOf { it.x } - pontos.minOf { it.x }
    val altura = pontos.maxOf { it.y } - pontos.minOf { it.y }
    // Um risco quase reto não é roda, por mais que trema.
    if (minOf(largura, altura) < .16f) return false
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
fun demonstracao(truque: String): List<Ponto> {
    fun linha(x: Float, de: Float, ate: Float, desde: Long, dura: Long) =
        (0..20).map { Ponto(x, de + (ate - de) * it / 20, desde + dura * it / 20) }
    return when (truque) {
        "latir" -> listOf(Ponto(.53f, .345f, 0), Ponto(.53f, .345f, 120))
        "pata" -> listOf(Ponto(.44f, .87f, 0), Ponto(.44f, .87f, 120))
        "sentar" -> linha(.5f, .28f, .72f, 0, 700)
        "deitar" -> linha(.5f, .28f, .72f, 0, 700) + Ponto(.5f, .72f, 1_700)
        "rolar" -> (0..36).map {
            val a = (it / 36.0 * 2 * PI - PI / 2).toFloat()
            Ponto(.5f + .26f * kotlin.math.cos(a), .56f + .26f * kotlin.math.sin(a), it * 34L)
        }
        else -> emptyList()
    }
}
