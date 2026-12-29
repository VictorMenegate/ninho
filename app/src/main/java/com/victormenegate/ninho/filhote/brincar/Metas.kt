package com.victormenegate.ninho.filhote.brincar

/** Quantos pontos valem uma, duas e três estrelas. A primeira sai para quem joga até o fim; a terceira pede treino. */
internal class Metas(private vararg val minimos: Int) {
    fun estrelas(pontos: Int): Int = minimos.count { pontos >= it }
}

/** As de cada jogo, pelo nome com que o [Recorde] dele fica guardado. */
internal val METAS: Map<String, Metas> = mapOf(
    "petiscos" to Metas(15, 90, 170),
    "bolhas" to Metas(15, 100, 210),
    "copinhos" to Metas(0, 40, 75),
    "danca" to Metas(0, 75, 160),
    "danca-agitada" to Metas(0, 130, 260),
    "bolinha" to Metas(5, 16, 25),
    "cabo" to Metas(0, 28, 44),
    "esconde" to Metas(0, 48, 68),
    "passeio" to Metas(0, 62, 75),
    "show" to Metas(8, 45, 110),
)
