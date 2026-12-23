package com.victormenegate.ninho.filhote.brincar

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.ceil

/** O corpo dele em quadradinhos, em frações do quadro. A espuma é o conjunto dos quadradinhos cobertos. */
internal val CORPO: List<Offset> = buildList {
    val colunas = 8
    val linhas = 9
    for (l in 0 until linhas) for (c in 0 until colunas) {
        val x = (c + .5f) / colunas * 2 - 1
        val y = (l + .5f) / linhas * 2 - 1
        if (x * x + y * y <= 1.05f) add(Offset(.5f + x * .28f, .54f + y * .36f))
    }
}

private const val ESPONJA = .1f
private const val JATO = .13f

/** Basta quase tudo: ninguém deve caçar o último cantinho. */
private val ENSABOADO = (CORPO.size * .8f).toInt()
private val ENXAGUADO = (CORPO.size * .08f).toInt()

internal fun esfregar(espuma: Set<Int>, toque: Offset): Set<Int> =
    espuma + CORPO.indices.filter { (CORPO[it] - toque).getDistance() <= ESPONJA }

/** A água cai: leva o que está na altura do chuveiro e um tanto para baixo. */
internal fun enxaguar(espuma: Set<Int>, toque: Offset): Set<Int> = espuma.filterNotTo(mutableSetOf()) {
    val c = CORPO[it]
    abs(c.x - toque.x) <= JATO && c.y >= toque.y - JATO && c.y <= toque.y + JATO * 2.5f
}

internal fun ensaboado(espuma: Set<Int>) = espuma.size >= ENSABOADO
internal fun enxaguado(espuma: Set<Int>) = espuma.size <= ENXAGUADO

internal fun quantoEnsaboou(espuma: Set<Int>): Float = (espuma.size / ENSABOADO.toFloat()).coerceAtMost(1f)
internal fun quantoEnxaguou(espuma: Set<Int>): Float =
    ((CORPO.size - espuma.size) / (CORPO.size - ENXAGUADO).toFloat()).coerceIn(0f, 1f)

/** Um toque na ferramenta, para quem não arrasta: um terço do serviço, de cima para baixo. */
internal fun umBocado(espuma: Set<Int>, ensaboando: Boolean): Set<Int> {
    val terco = ceil(CORPO.size / 3f).toInt()
    return if (ensaboando) espuma + CORPO.indices.filter { it !in espuma }.take(terco)
    else espuma - espuma.sorted().take(terco).toSet()
}

/** Pontos entre dois toques, para o dedo rápido não deixar buraco. */
internal fun trilha(de: Offset, ate: Offset, passo: Float = ESPONJA / 2): List<Offset> {
    val n = ceil((ate - de).getDistance() / passo).toInt().coerceAtLeast(1)
    return (1..n).map { de + (ate - de) * (it / n.toFloat()) }
}
