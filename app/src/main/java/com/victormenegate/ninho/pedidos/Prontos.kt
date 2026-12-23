package com.victormenegate.ninho.pedidos

import androidx.annotation.DrawableRes
import com.victormenegate.ninho.R

/** Ideias de um toque. As que têm [figura] aparecem grandes na tela quando não há nada esperando. */
internal class PedidoPronto(val titulo: String, val tamanho: Tamanho, @DrawableRes val figura: Int? = null)

internal val PEDIDOS_PRONTOS = listOf(
    PedidoPronto("Lavar a louça", Tamanho.MEDIO, R.drawable.obj_esponja),
    PedidoPronto("Comprar pão", Tamanho.PEQUENO, R.drawable.obj_sacola),
    PedidoPronto("Arrumar a cama", Tamanho.PEQUENO, R.drawable.obj_almofada),
    PedidoPronto("Buscar o bolo", Tamanho.MEDIO, R.drawable.obj_bolo),
    PedidoPronto("Fazer um café", Tamanho.PEQUENO),
    PedidoPronto("Me ligar", Tamanho.PEQUENO),
)

internal class ValePronto(val titulo: String, val preco: Int, @DrawableRes val figura: Int)

internal val VALES_PRONTOS = listOf(
    ValePronto("Massagem", 30, R.drawable.obj_coracao),
    ValePronto("Café na cama", 20, R.drawable.obj_sol),
    ValePronto("Escolher o filme", 10, R.drawable.obj_estrela),
    ValePronto("Jantar especial", 50, R.drawable.obj_tigela),
    ValePronto("Sem louça hoje", 15, R.drawable.obj_esponja),
)

private val OUTRAS_FIGURAS = intArrayOf(R.drawable.obj_presente, R.drawable.obj_flor, R.drawable.obj_balao, R.drawable.obj_festa)

/** Os prontos têm a sua; os outros ganham uma pelo nome, sempre a mesma. */
@DrawableRes
internal fun figuraDoVale(titulo: String): Int =
    VALES_PRONTOS.firstOrNull { it.titulo.equals(titulo, ignoreCase = true) }?.figura
        ?: OUTRAS_FIGURAS[Math.floorMod(titulo.hashCode(), OUTRAS_FIGURAS.size)]
