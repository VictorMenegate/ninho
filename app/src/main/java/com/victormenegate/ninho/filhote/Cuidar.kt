package com.victormenegate.ninho.filhote

import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Repetir
import com.victormenegate.ninho.nuvem.Sessao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** O que o servidor devolve depois de um cuidado, para a tela comemorar. */
data class Premio(val xp: Int, val ossinhos: Int, val subiu: Boolean, val aprendeu: Boolean)

/** O que saiu do baú: os ossinhos do [premio], ou o [item] que agora é do filhote. */
data class BauAberto(val premio: Premio, val item: String?)

/** Tudo que muda o filhote passa pelo servidor: os dois celulares mexem no mesmo. */
interface Cuidador {
    /** [item] é a comida, em [Acao.COMER], ou o truque, em [Acao.TRUQUE]. */
    suspend fun cuidar(acao: Acao, item: String? = null): Premio
    suspend fun comprar(item: String)
    /** `null` tira o que estiver no lugar. */
    suspend fun vestir(lugar: Lugar, item: String?)
    suspend fun morarEm(cenario: String)
    suspend fun batizar(nome: String)
}

object CuidadorDaNuvem : Cuidador {
    private val repetir = Repetir()

    override suspend fun cuidar(acao: Acao, item: String?): Premio {
        val r = repetir.com("${acao.id} $item") { Nuvem.chamar("cuidar", mapOf("acao" to acao.id, "item" to item, "id" to it)) }
        return premioDe(r)
    }

    /** O tesouro do dia. Um só para os dois: quem chega depois recebe "ja-achou". */
    suspend fun acharTesouro(): BauAberto {
        val r = repetir.com("tesouro") { Nuvem.chamar("acharTesouro", mapOf("id" to it)) }
        return BauAberto(premioDe(r), r["item"] as? String)
    }

    private fun premioDe(r: Map<String, Any?>) = Premio(
        (r["xp"] as? Number)?.toInt() ?: 0,
        (r["ossinhos"] as? Number)?.toInt() ?: 0,
        r["subiu"] == true,
        r["aprendeu"] == true,
    )

    override suspend fun comprar(item: String) {
        repetir.com("comprar $item") { Nuvem.chamar("comprar", mapOf("item" to item, "id" to it)) }
    }

    override suspend fun vestir(lugar: Lugar, item: String?) { Nuvem.chamar("vestir", mapOf("lugar" to lugar.id, "item" to item)) }
    override suspend fun morarEm(cenario: String) { Nuvem.chamar("morarEm", mapOf("cenario" to cenario)) }
    override suspend fun batizar(nome: String) { Nuvem.chamar("batizar", mapOf("nome" to nome)) }
}

fun filhoteDe(s: Sessao.Juntos): Flow<Filhote> =
    Nuvem.documento("casais/${s.casalId}/filhote/atual").map { Filhote.de(it.data.orEmpty()) }
