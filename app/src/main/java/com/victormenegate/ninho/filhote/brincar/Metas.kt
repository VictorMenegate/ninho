package com.victormenegate.ninho.filhote.brincar

/** Quantos pontos valem uma, duas e três estrelas. A primeira sai para quem joga até o fim; a terceira pede treino. */
internal class Metas(private vararg val minimos: Int) {
    fun estrelas(pontos: Int): Int = minimos.count { pontos >= it }
}

/** As de cada jogo, pelo nome com que o [Recorde] dele fica guardado. */
internal val METAS: Map<String, Metas> = mapOf(
    "petiscos" to Metas(8, 30, 55),
    "bolhas" to Metas(15, 60, 120),
    "danca" to Metas(0, 55, 100),
    "bolinha" to Metas(5, 16, 25),
    "cabo" to Metas(0, 28, 44),
    "esconde" to Metas(0, 48, 68),
    "passeio" to Metas(0, 62, 75),
)
