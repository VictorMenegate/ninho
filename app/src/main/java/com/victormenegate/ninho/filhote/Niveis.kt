package com.victormenegate.ninho.filhote

/** Uma das coisas que um nível traz. */
sealed interface Abre {
    /** Ele já pode aprender. */
    data class UmTruque(val truque: Truque) : Abre

    /** Mais um lugar do ninho para os dois encherem. */
    data class UmLugar(val lugar: Cantinho) : Abre

    /** Roupa que não se compra. */
    data class UmPresente(val item: Item) : Abre

    /** Passa a ter na loja. */
    data class NaLoja(val item: Item) : Abre
}

/** Tudo que o [nivel] traz, do que mais importa ao que menos importa. */
fun Contrato.abreNo(nivel: Int): List<Abre> =
    ninho.filter { it.nivel == nivel }.map(Abre::UmLugar) +
        truques.filter { it.nivel == nivel }.map(Abre::UmTruque) +
        itens.filter { it.nivel == nivel && nivel > 1 }.map { if (it.exclusivo) Abre.UmPresente(it) else Abre.NaLoja(it) }

/** O seguinte e, dali em diante, só os que trazem mais do que os ossinhos de sempre. */
fun Contrato.proximosNiveis(nivel: Int): List<Int> {
    val ultimo = maxOf(ninho.maxOf { it.nivel }, truques.maxOf { it.nivel }, itens.maxOf { it.nivel })
    return (nivel + 1..maxOf(ultimo, nivel + 5)).filter { it == nivel + 1 || this.nivel.marco(it) || abreNo(it).isNotEmpty() }
}
