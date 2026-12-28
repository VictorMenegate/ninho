package com.victormenegate.ninho.pedidos

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Filter
import com.google.firebase.firestore.Query
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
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
    val confirmadoEm: Long = 0,
)

/** O que [de] oferece para a outra pessoa comprar. */
data class Vale(val id: String, val de: String, val titulo: String, val preco: Int)

/** Comprado, cobrado por quem comprou, cumprido por quem ofereceu. */
enum class Uso { GUARDADO, COBRADO, CUMPRIDO }

/** Vale comprado: [de] deve, [para] guarda. [vale] é o id de onde saiu. */
data class Guardado(
    val id: String,
    val vale: String,
    val de: String,
    val para: String,
    val titulo: String,
    val preco: Int,
    val uso: Uso = Uso.GUARDADO,
)

/** Os valores de `pedidos` em `filhote.json`, que é de onde o servidor paga; um teste confere os dois. */
enum class Tamanho(val id: String, val nome: String, val ossinhos: Int) {
    PEQUENO("pequeno", "Pequeno", 5),
    MEDIO("medio", "Médio", 10),
    GRANDE("grande", "Grande", 20),
}

/** O que espera por uma pessoa agora, dos pedidos e dos vales. */
data class ParaVoce(val cumprir: List<Guardado>, val conferir: List<Pedido>, val fazer: List<Pedido>) {
    val quantos get() = cumprir.size + conferir.size + fazer.size
}

fun paraVoce(uid: String, pedidos: List<Pedido>, guardados: List<Guardado>) = ParaVoce(
    cumprir = guardados.filter { it.de == uid && it.uso == Uso.COBRADO },
    conferir = pedidos.filter { it.de == uid && it.estado == Estado.FEITO },
    fazer = pedidos.filter { it.para == uid && it.estado == Estado.ABERTO },
)

/** O número da bolinha vermelha na aba, para quem está em outra tela. */
fun quantosEsperam(s: Sessao.Juntos): Flow<Int> =
    combine(pedidosDe(s), guardadosDe(s)) { p, g -> paraVoce(s.uid, p, g).quantos }.distinctUntilChanged()

/** Os meus pedidos que a outra pessoa confirmou depois de [vistoAte]: ainda não tiveram festa. */
fun ganhosDesde(vistoAte: Long, uid: String, pedidos: List<Pedido>): List<Pedido> =
    pedidos.filter { it.para == uid && it.estado == Estado.CONFIRMADO && it.confirmadoEm > vistoAte }

private val DocumentSnapshot.em get() = getTimestamp("em", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time ?: 0

internal fun <T> juntar(pendentes: List<T>, recentes: List<T>, id: (T) -> String, em: (T) -> Long): List<T> =
    (pendentes + recentes).distinctBy(id).sortedByDescending(em)

/** Os pendentes vêm todos: com limite, um vale guardado sumia atrás de cem compras mais novas. */
private fun <T> todos(s: Sessao.Juntos, colecao: String, pendente: Filter, ler: (DocumentSnapshot) -> T?): Flow<List<T>> {
    val casa = Nuvem.noCasal(s, colecao)
    return combine(
        Nuvem.lista(casa.where(pendente)),
        Nuvem.lista(casa.orderBy("em", Query.Direction.DESCENDING).limit(100)),
    ) { pendentes, recentes -> juntar(pendentes, recentes, { it.id }, { it.em }).mapNotNull(ler) }
}

fun pedidosDe(s: Sessao.Juntos): Flow<List<Pedido>> =
    todos(s, "pedidos", Filter.inArray("estado", listOf("aberto", "feito"))) { d ->
        val estado = Estado.entries.firstOrNull { it.name.equals(d.getString("estado"), ignoreCase = true) }
        Pedido(
            d.id,
            d.getString("de") ?: return@todos null,
            d.getString("para") ?: return@todos null,
            d.getString("titulo") ?: return@todos null,
            d.getLong("ossinhos")?.toInt() ?: return@todos null,
            estado ?: return@todos null,
            devolvido = estado == Estado.ABERTO && d.get("feitoEm") != null,
            confirmadoEm = d.getTimestamp("confirmadoEm")?.toDate()?.time ?: 0,
        )
    }

fun valesDe(s: Sessao.Juntos): Flow<List<Vale>> =
    Nuvem.lista(Nuvem.noCasal(s, "vales").orderBy("em", Query.Direction.DESCENDING).limit(100)).map { docs ->
        docs.mapNotNull { d ->
            Vale(
                d.id,
                d.getString("de") ?: return@mapNotNull null,
                d.getString("titulo") ?: return@mapNotNull null,
                d.getLong("preco")?.toInt() ?: return@mapNotNull null,
            )
        }
    }

fun guardadosDe(s: Sessao.Juntos): Flow<List<Guardado>> =
    todos(s, "guardados", Filter.or(Filter.equalTo("usadoEm", null), Filter.equalTo("cumpridoEm", null))) { d ->
        Guardado(
            d.id,
            d.getString("vale").orEmpty(),
            d.getString("de") ?: return@todos null,
            d.getString("para") ?: return@todos null,
            d.getString("titulo") ?: return@todos null,
            d.getLong("preco")?.toInt() ?: return@todos null,
            when {
                d.get("usadoEm") == null -> Uso.GUARDADO
                // Sem o campo é vale de antes de existir o cumprir: já está resolvido.
                d.contains("cumpridoEm") && d.get("cumpridoEm") == null -> Uso.COBRADO
                else -> Uso.CUMPRIDO
            },
        )
    }
