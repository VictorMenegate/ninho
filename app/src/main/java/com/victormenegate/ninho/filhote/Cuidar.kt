package com.victormenegate.ninho.filhote

import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Repetir
import com.victormenegate.ninho.nuvem.Sessao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** O que o servidor devolve depois de um cuidado, para a tela comemorar. */
data class Premio(
    val xp: Int,
    val ossinhos: Int,
    val subiu: Boolean,
    val aprendeu: Boolean,
    /** O nível em que ele ficou. */
    val nivel: Int = 0,
    /** Os ossinhos de subir de nível, que vão para os dois. */
    val doNivel: Int = 0,
    /** As roupas que só vêm com o nível. */
    val ganhou: List<String> = emptyList(),
)

/** O que aconteceu na vaquinha de uma peça. [pos] nunca é mais do que faltava. */
data class Posto(val pos: Int, val pronta: Boolean, val premio: Premio)

/** O que saiu do baú: os ossinhos do [premio], ou o [item] que agora é do filhote. */
data class BauAberto(val premio: Premio, val item: String?)

/** Tudo que muda o filhote passa pelo servidor: os dois celulares mexem no mesmo. */
object CuidadorDaNuvem {
    private val repetir = Repetir()

    /** [item] é a comida, em [Acao.COMER], ou o truque, em [Acao.TRUQUE]. */
    suspend fun cuidar(acao: Acao, item: String? = null): Premio {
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
        (r["nivel"] as? Number)?.toInt() ?: 0,
        (r["premio"] as? Number)?.toInt() ?: 0,
        (r["ganhou"] as? List<*>).orEmpty().filterIsInstance<String>(),
    )

    suspend fun juntar(peca: String, quanto: Int): Posto {
        val r = repetir.com("juntar $peca $quanto") { Nuvem.chamar("juntar", mapOf("peca" to peca, "quanto" to quanto, "id" to it)) }
        return Posto((r["pos"] as? Number)?.toInt() ?: 0, r["pronta"] == true, premioDe(r))
    }

    suspend fun comprar(item: String) {
        repetir.com("comprar $item") { Nuvem.chamar("comprar", mapOf("item" to item, "id" to it)) }
    }

    /** `null` tira o que estiver no lugar. */
    suspend fun vestir(lugar: Lugar, item: String?) { Nuvem.chamar("vestir", mapOf("lugar" to lugar.id, "item" to item)) }
    suspend fun morarEm(cenario: String) { Nuvem.chamar("morarEm", mapOf("cenario" to cenario)) }
    suspend fun morarNoNinho(lugar: String) { Nuvem.chamar("morarEm", mapOf("lugar" to lugar)) }
    suspend fun batizar(nome: String) { Nuvem.chamar("batizar", mapOf("nome" to nome)) }
}

fun filhoteDe(s: Sessao.Juntos): Flow<Filhote> =
    Nuvem.documento("casais/${s.casalId}/filhote/atual").map { Filhote.de(it.data.orEmpty()) }
