package com.victormenegate.ninho.pedidos

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Filter
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.victormenegate.ninho.humor.hoje
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

enum class Estado { ABERTO, FEITO, CONFIRMADO }

/** De quanto em quanto tempo o pedido volta. Quem pede e quem faz são sempre os mesmos. */
enum class Repete(val id: String, val nome: String) { DIA("dia", "Todo dia"), SEMANA("semana", "Toda semana") }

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
    val repete: Repete? = null,
    /** Se repete, o dia a partir do qual dá para fazer. */
    val valeDe: LocalDate? = null,
)

/** O próximo de um que se repete, antes do dia dele: aparece à parte e não chama ninguém. */
fun Pedido.ficaParaDepois(hoje: LocalDate) = estado == Estado.ABERTO && valeDe != null && valeDe > hoje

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
    PEQUENO("pequeno", "Pequeno", 3),
    MEDIO("medio", "Médio", 6),
    GRANDE("grande", "Grande", 12),
}

/** No pequeno o “Fiz!” já paga, sem ninguém conferir. A mesma conta do servidor: o de antes pagava cinco e ainda é pequeno. */
val Pedido.pagaNaHora get() = ossinhos < Tamanho.MEDIO.ossinhos

/** O que espera por uma pessoa agora, dos pedidos e dos vales. */
data class ParaVoce(val cumprir: List<Guardado>, val conferir: List<Pedido>, val fazer: List<Pedido>) {
    val quantos get() = cumprir.size + conferir.size + fazer.size
}

fun paraVoce(uid: String, pedidos: List<Pedido>, guardados: List<Guardado>, hoje: LocalDate) = ParaVoce(
    cumprir = guardados.filter { it.de == uid && it.uso == Uso.COBRADO },
    conferir = pedidos.filter { it.de == uid && it.estado == Estado.FEITO },
    fazer = pedidos.filter { it.para == uid && it.estado == Estado.ABERTO && !it.ficaParaDepois(hoje) },
)

/** O que espera por mim fora da tela de pedidos: o número na aba e as linhas da notificação presa. */
data class Espera(val id: String, val tipo: Tipo, val titulo: String) {
    enum class Tipo { CUMPRIR, CONFERIR, FAZER, REFAZER }
}

/** Na mesma ordem da tela. */
fun ParaVoce.emLinhas(): List<Espera> =
    cumprir.map { Espera(it.id, Espera.Tipo.CUMPRIR, it.titulo) } +
        conferir.map { Espera(it.id, Espera.Tipo.CONFERIR, it.titulo) } +
        fazer.map { Espera(it.id, if (it.devolvido) Espera.Tipo.REFAZER else Espera.Tipo.FAZER, it.titulo) }

/** Fica à escuta com o app aberto. Só os pendentes: com os cem últimos junto, cada abertura leria a história toda outra vez. */
fun oQueEspera(s: Sessao.Juntos, hoje: LocalDate): Flow<List<Espera>> {
    fun <T> ouvir(colecao: String, pendente: Filter, ler: (DocumentSnapshot) -> T?): Flow<List<T>> =
        Nuvem.lista(Nuvem.noCasal(s, colecao).where(pendente)).map { docs -> docs.sortedByDescending { it.em }.mapNotNull(ler) }
    return combine(ouvir("pedidos", PEDIDO_PENDENTE, ::lerPedido), ouvir("guardados", VALE_PENDENTE, ::lerGuardado)) { p, g ->
        paraVoce(s.uid, p, g, hoje).emLinhas()
    }.distinctUntilChanged()
}

/** O mesmo, lido uma vez, para quando não há tela aberta. Só do servidor: sem ele, a leitura viria vazia e sem erro. */
suspend fun oQueEsperaAgora(s: Sessao.Juntos): List<Espera> {
    suspend fun <T> ler(colecao: String, pendente: Filter, ler: (DocumentSnapshot) -> T?): List<T> =
        Nuvem.noCasal(s, colecao).where(pendente).get(Source.SERVER).await().documents.sortedByDescending { it.em }.mapNotNull(ler)
    return paraVoce(s.uid, ler("pedidos", PEDIDO_PENDENTE, ::lerPedido), ler("guardados", VALE_PENDENTE, ::lerGuardado), hoje(s)).emLinhas()
}

/** O que eu fiz e foi pago depois de [vistoAte]: ainda não teve festa. */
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

private val PEDIDO_PENDENTE = Filter.inArray("estado", listOf("aberto", "feito"))
private val VALE_PENDENTE = Filter.or(Filter.equalTo("usadoEm", null), Filter.equalTo("cumpridoEm", null))

fun pedidosDe(s: Sessao.Juntos): Flow<List<Pedido>> = todos(s, "pedidos", PEDIDO_PENDENTE, ::lerPedido)

private fun lerPedido(d: DocumentSnapshot): Pedido? {
    val estado = Estado.entries.firstOrNull { it.name.equals(d.getString("estado"), ignoreCase = true) }
    return Pedido(
        d.id,
        d.getString("de") ?: return null,
        d.getString("para") ?: return null,
        d.getString("titulo") ?: return null,
        d.getLong("ossinhos")?.toInt() ?: return null,
        estado ?: return null,
        devolvido = estado == Estado.ABERTO && d.get("feitoEm") != null,
        confirmadoEm = d.getTimestamp("confirmadoEm")?.toDate()?.time ?: 0,
        repete = Repete.entries.firstOrNull { it.id == d.getString("repete") },
        valeDe = d.getString("valeDe")?.let(LocalDate::parse),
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

fun guardadosDe(s: Sessao.Juntos): Flow<List<Guardado>> = todos(s, "guardados", VALE_PENDENTE, ::lerGuardado)

private fun lerGuardado(d: DocumentSnapshot): Guardado? = Guardado(
    d.id,
    d.getString("vale").orEmpty(),
    d.getString("de") ?: return null,
    d.getString("para") ?: return null,
    d.getString("titulo") ?: return null,
    d.getLong("preco")?.toInt() ?: return null,
    when {
        d.get("usadoEm") == null -> Uso.GUARDADO
        // Sem o campo é vale de antes de existir o cumprir: já está resolvido.
        d.contains("cumpridoEm") && d.get("cumpridoEm") == null -> Uso.COBRADO
        else -> Uso.CUMPRIDO
    },
)
