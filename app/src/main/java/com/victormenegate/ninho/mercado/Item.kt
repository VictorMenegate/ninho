package com.victormenegate.ninho.mercado

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** [pegoPor] é quem pôs no carrinho; vazio, ainda falta. */
data class Item(val id: String, val texto: String, val pegoPor: String? = null, val em: Long = 0)

/** O recém-escrito fica logo embaixo do campo, à vista mesmo com o teclado aberto. */
fun List<Item>.faltando(): List<Item> = filter { it.pegoPor == null }.sortedByDescending { it.em }

fun List<Item>.noCarrinho(): List<Item> = filter { it.pegoPor != null }.sortedByDescending { it.em }

fun itensDe(s: Sessao.Juntos): Flow<List<Item>> = Nuvem.lista(Nuvem.noCasal(s, "mercado")).map { docs ->
    docs.mapNotNull { d ->
        Item(
            d.id,
            d.getString("texto") ?: return@mapNotNull null,
            d.getString("pegoPor"),
            d.getTimestamp("em", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time ?: 0,
        )
    }
}

fun porNaLista(s: Sessao.Juntos, texto: String) = Nuvem.semEsperar(
    "pondo na lista",
    Nuvem.noCasal(s, "mercado").add(
        mapOf("texto" to texto, "pegoPor" to null, "autor" to s.uid, "em" to FieldValue.serverTimestamp()),
    ),
)

fun pegarItem(s: Sessao.Juntos, id: String, pego: Boolean) =
    Nuvem.semEsperar("pegando item", Nuvem.noCasal(s, "mercado").document(id).update("pegoPor", s.uid.takeIf { pego }))

fun limparCarrinho(s: Sessao.Juntos, ids: List<String>) {
    val lista = Nuvem.noCasal(s, "mercado")
    // Um lote do Firestore leva no máximo 500 escritas.
    for (parte in ids.chunked(500)) {
        val lote = FirebaseFirestore.getInstance().batch()
        for (id in parte) lote.delete(lista.document(id))
        Nuvem.semEsperar("limpando o carrinho", lote.commit())
    }
}
