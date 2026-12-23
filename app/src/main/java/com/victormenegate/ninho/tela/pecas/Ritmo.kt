package com.victormenegate.ninho.tela.pecas

import kotlin.random.Random

/** Mais que isto a voz dele já parece de outro bicho. */
internal const val TOM_GRAVE = .92f
internal const val TOM_AGUDO = 1.08f

/** O próximo tom de um som que se repete: ao acaso, mas nunca colado no de [antes]. [sorte] vai de 0 a 1. */
internal fun outroTom(antes: Float, sorte: Float): Float {
    val largura = TOM_AGUDO - TOM_GRAVE
    return TOM_GRAVE + (antes - TOM_GRAVE + largura * (.25f + .5f * sorte)) % largura
}

/** O tom de uma fila que sobe, como ossinhos caindo no contador. [vez] começa em 0. */
fun tomSubindo(vez: Int, quantos: Int): Float =
    if (quantos < 2) 1f else TOM_GRAVE + (TOM_AGUDO - TOM_GRAVE) * (vez / (quantos - 1f)).coerceIn(0f, 1f)

/** Quando um som repetido cabe de novo, e em que tom. */
internal class Ritmo(private val sorte: Random = Random) {
    private val ultimos = LongArray(Som.entries.size) { Long.MIN_VALUE / 2 }
    private val tons = FloatArray(Som.entries.size) { 1f }

    /** `true` conta este como o último. */
    fun cabe(som: Som, agora: Long, espera: Long): Boolean {
        if (agora - ultimos[som.ordinal] < espera) return false
        ultimos[som.ordinal] = agora
        return true
    }

    fun tom(som: Som): Float {
        if (som.espera == 0L) return 1f
        return outroTom(tons[som.ordinal], sorte.nextFloat()).also { tons[som.ordinal] = it }
    }
}
