package com.victormenegate.ninho.loja

import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Item
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.TipoDeItem

/** A aba aberta e o que está sendo olhado nela. Provar não grava nada. */
data class Prova(val aba: TipoDeItem = TipoDeItem.COMIDA, val item: String? = null) {
    fun tocar(id: String) = copy(item = id.takeIf { it != item })
    fun abrir(outra: TipoDeItem) = if (outra == aba) this else Prova(outra)
}

/** O que o único botão de baixo faz agora. */
sealed interface BotaoDaLoja {
    data class Comprar(val preco: Int) : BotaoDaLoja
    data class Faltam(val quanto: Int) : BotaoDaLoja
    data class Vestir(val lugar: Lugar, val item: String) : BotaoDaLoja
    data class Tirar(val lugar: Lugar) : BotaoDaLoja
    data class Morar(val cenario: String) : BotaoDaLoja
    data object Morando : BotaoDaLoja
    /** A ração é de graça e não se compra. */
    data object DarRacao : BotaoDaLoja
}

fun botaoDe(item: Item, filhote: Filhote, ossinhos: Int): BotaoDaLoja {
    fun comprar() =
        if (ossinhos < item.preco) BotaoDaLoja.Faltam(item.preco - ossinhos) else BotaoDaLoja.Comprar(item.preco)
    return when {
        item.tipo == TipoDeItem.COMIDA -> if (item.preco == 0) BotaoDaLoja.DarRacao else comprar()
        item.id !in filhote.tem -> comprar()
        item.tipo == TipoDeItem.CENARIO ->
            if (filhote.cenario == item.id) BotaoDaLoja.Morando else BotaoDaLoja.Morar(item.id)
        else -> item.lugar!!.let { if (filhote.vestindo[it] == item.id) BotaoDaLoja.Tirar(it) else BotaoDaLoja.Vestir(it, item.id) }
    }
}

/** O que ele usa no palquinho: o que já veste, com a peça provada no lugar dela. */
fun vestidoNoPalco(prova: Prova, filhote: Filhote, contrato: Contrato): Map<Lugar, String> {
    val item = prova.item?.let(contrato::item)
    val lugar = item?.lugar ?: return filhote.vestindo
    return filhote.vestindo + (lugar to item.id)
}

/** O fundo do palquinho: a casa em que ele mora ou, na aba das casas, a que está sendo olhada. */
fun cenarioNoPalco(prova: Prova, filhote: Filhote): String =
    prova.item?.takeIf { prova.aba == TipoDeItem.CENARIO } ?: filhote.cenario
