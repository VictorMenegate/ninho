package com.victormenegate.ninho.loja

import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Item
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.TipoDeItem
import com.victormenegate.ninho.filhote.ninho.Lar
import java.io.Serializable

/** A aba aberta e o que está sendo olhado nela. Provar não grava nada. */
data class Prova(val aba: TipoDeItem = TipoDeItem.COMIDA, val item: String? = null) : Serializable {
    fun tocar(id: String) = copy(item = id.takeIf { it != item })
    fun abrir(outra: TipoDeItem) = if (outra == aba) this else Prova(outra)
}

/** O que os botões de baixo fazem. */
sealed interface BotaoDaLoja {
    data class Comprar(val preco: Int) : BotaoDaLoja
    data class Faltam(val quanto: Int) : BotaoDaLoja
    data class Vestir(val lugar: Lugar, val item: String) : BotaoDaLoja
    data class Tirar(val lugar: Lugar) : BotaoDaLoja
    data class Morar(val cenario: String) : BotaoDaLoja
    /** Só no [nivel], e aí se compra ou vem de [presente]. */
    data class NoNivel(val nivel: Int, val presente: Boolean) : BotaoDaLoja
    data object Morando : BotaoDaLoja
    data object Dar : BotaoDaLoja
}

/** A ordem das prateleiras: o que já dá para comprar, e depois do nível mais perto ao mais longe. */
fun Contrato.naPrateleira(aba: TipoDeItem): List<Item> = itens.filter { it.tipo == aba }.sortedBy { it.nivel }

/** Um só, menos na comida guardada: essa já dá para dar, e sempre dá para comprar mais. A ração é de graça e não se compra. */
fun botoesDe(item: Item, filhote: Filhote, contrato: Contrato, ossinhos: Int): List<BotaoDaLoja> {
    fun comprar() =
        if (ossinhos < item.preco) BotaoDaLoja.Faltam(item.preco - ossinhos) else BotaoDaLoja.Comprar(item.preco)
    return when {
        item.tipo == TipoDeItem.COMIDA -> listOfNotNull(
            BotaoDaLoja.Dar.takeIf { item.preco == 0 || (filhote.mochila[item.id] ?: 0) > 0 },
            if (item.preco > 0) comprar() else null,
        )
        filhote.trancado(item, contrato) -> listOf(BotaoDaLoja.NoNivel(item.nivel, item.exclusivo))
        item.id !in filhote.tem -> listOf(comprar())
        item.tipo == TipoDeItem.CENARIO ->
            listOf(if (filhote.lar.nome == item.id) BotaoDaLoja.Morando else BotaoDaLoja.Morar(item.id))
        else -> item.lugar!!.let {
            listOf(if (filhote.vestindo[it] == item.id) BotaoDaLoja.Tirar(it) else BotaoDaLoja.Vestir(it, item.id))
        }
    }
}

/** O que ele usa no palquinho: o que já veste, com a peça provada no lugar dela. */
fun vestidoNoPalco(prova: Prova, filhote: Filhote, contrato: Contrato): Map<Lugar, String> {
    val item = prova.item?.let(contrato::item)
    val lugar = item?.lugar ?: return filhote.vestindo
    return filhote.vestindo + (lugar to item.id)
}

/** O fundo do palquinho: a casa em que ele mora ou, na aba das casas, a que está sendo olhada. */
fun larNoPalco(prova: Prova, filhote: Filhote): Lar =
    prova.item?.takeIf { prova.aba == TipoDeItem.CENARIO }?.let { Lar(it) } ?: filhote.lar
