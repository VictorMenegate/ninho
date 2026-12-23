package com.victormenegate.ninho.desenho

/** Tudo em unidades de 0 a [LADO], para o desenho sair igual em qualquer tela. */
const val LADO = 1000

/** Mesmo teto que as regras do banco cobram. */
const val MAX_TEXTO = 300_000

/** [pontos] alterna x e y. */
data class Traco(val cor: Int, val largura: Int, val pontos: List<Int>)

data class Desenho(val papel: Int, val tracos: List<Traco>)

/** Uma linha por traço: `cor|largura|x y x y`, com a cor em ARGB hexadecimal. */
fun List<Traco>.paraTexto(): String = joinToString("\n") { t ->
    "${t.cor.toUInt().toString(16)}|${t.largura}|${t.pontos.joinToString(" ")}"
}

/** Linha estragada é pulada: um traço ruim não pode derrubar o widget. */
fun lerTracos(texto: String): List<Traco> = texto.lineSequence().mapNotNull { linha ->
    val partes = linha.split('|')
    if (partes.size != 3) return@mapNotNull null
    val cor = partes[0].toUIntOrNull(16)?.toInt() ?: return@mapNotNull null
    val largura = partes[1].toIntOrNull()?.takeIf { it in 1..LADO } ?: return@mapNotNull null
    val pontos = partes[2].split(' ').map { it.toIntOrNull() ?: return@mapNotNull null }
    if (pontos.size < 2 || pontos.size % 2 != 0) null else Traco(cor, largura, pontos)
}.toList()
