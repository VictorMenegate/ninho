package com.victormenegate.ninho.pedidos

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Query
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class Estado { ABERTO, FEITO, CONFIRMADO }

/** [de] pediu, [para] faz. Aberto com [devolvido] é o que voltou com um "ainda não". */
data class Pedido(
    val id: String,
    val de: String,
    val para: String,
    val titulo: String,
    val ossinhos: Int,
    val estado: Estado = Estado.ABERTO,
    val devolvido: Boolean = false,
)

/** O que [de] oferece para a outra pessoa comprar. */
data class Vale(val id: String, val de: String, val titulo: String, val preco: Int)

/** Vale comprado: [de] deve, [para] guarda. [vale] é o id de onde saiu. */
data class Guardado(
    val id: String,
    val vale: String,
    val de: String,
    val para: String,
    val titulo: String,
    val preco: Int,
    val usado: Boolean = false,
)

enum class Tamanho(val id: String, val nome: String, val ossinhos: Int) {
    PEQUENO("pequeno", "Pequeno", 5),
    MEDIO("medio", "Médio", 10),
    GRANDE("grande", "Grande", 20),
}

private fun <T> recentes(s: Sessao.Juntos, colecao: String, ler: (DocumentSnapshot) -> T?): Flow<List<T>> =
    Nuvem.lista(Nuvem.noCasal(s, colecao).orderBy("em", Query.Direction.DESCENDING).limit(100))
        .map { it.mapNotNull(ler) }

fun pedidosDe(s: Sessao.Juntos): Flow<List<Pedido>> = recentes(s, "pedidos") { d ->
    val estado = Estado.entries.firstOrNull { it.name.equals(d.getString("estado"), ignoreCase = true) }
    Pedido(
        d.id,
        d.getString("de") ?: return@recentes null,
        d.getString("para") ?: return@recentes null,
        d.getString("titulo") ?: return@recentes null,
        d.getLong("ossinhos")?.toInt() ?: return@recentes null,
        estado ?: return@recentes null,
        devolvido = estado == Estado.ABERTO && d.get("feitoEm") != null,
    )
}

fun valesDe(s: Sessao.Juntos): Flow<List<Vale>> = recentes(s, "vales") { d ->
    Vale(
        d.id,
        d.getString("de") ?: return@recentes null,
        d.getString("titulo") ?: return@recentes null,
        d.getLong("preco")?.toInt() ?: return@recentes null,
    )
}

fun guardadosDe(s: Sessao.Juntos): Flow<List<Guardado>> = recentes(s, "guardados") { d ->
    Guardado(
        d.id,
        d.getString("vale").orEmpty(),
        d.getString("de") ?: return@recentes null,
        d.getString("para") ?: return@recentes null,
        d.getString("titulo") ?: return@recentes null,
        d.getLong("preco")?.toInt() ?: return@recentes null,
        usado = d.get("usadoEm") != null,
    )
}
