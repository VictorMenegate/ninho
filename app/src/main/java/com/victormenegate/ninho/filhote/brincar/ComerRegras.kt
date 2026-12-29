package com.victormenegate.ninho.filhote.brincar

import androidx.compose.ui.geometry.Offset

internal enum class Alcance { LONGE, PERTO, NA_BOCA }

/** As duas distâncias são em quadros dele: [PERTO] faz abrir a boca, [NA_BOCA] já é mordida. */
internal fun alcance(comida: Offset, boca: Offset, lado: Float): Alcance {
    val distancia = (comida - boca).getDistance()
    return when {
        distancia <= lado * .15f -> Alcance.NA_BOCA
        distancia <= lado * .36f -> Alcance.PERTO
        else -> Alcance.LONGE
    }
}

internal fun barrigaDepois(barriga: Int, efeito: Int): Int = (barriga + efeito).coerceIn(0, 100)

/** Quantas mostrar com uma a caminho da boca. O servidor pode descontar no meio da mordida: [havia] evita contar a mesma duas vezes. */
internal fun sobram(guardadas: Int, havia: Int): Int = minOf(guardadas, havia - 1)
