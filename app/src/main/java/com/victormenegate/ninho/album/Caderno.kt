package com.victormenegate.ninho.album

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import com.google.firebase.firestore.Query
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.humor.Humor
import com.victormenegate.ninho.humor.hoje
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sequencia
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Ultimos
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await

/** A memória do álbum neste aparelho: o que já se ganhou, que não descola mais, o que a pessoa já viu colar e os humores já contados. */
@Stable
class Caderno(contexto: Context, private val casalId: String) {
    private val guardado = contexto.getSharedPreferences("album", Context.MODE_PRIVATE)

    var ganhas by mutableStateOf(ler("ganhas"))
        private set
    var vistas by mutableStateOf(ler("vistas"))
        private set

    var humores = ler("humores")
        private set

    private fun ler(o: String): Set<String> = guardado.getStringSet("$o-$casalId", null).orEmpty().toSet()
    private fun gravar(o: String, ids: Set<String>) = guardado.edit { putStringSet("$o-$casalId", ids) }

    fun ganhar(ids: Set<String>) {
        if (ganhas.containsAll(ids)) return
        ganhas = ganhas + ids
        gravar("ganhas", ganhas)
    }

    fun ver(id: String) {
        if (id in vistas) return
        vistas = vistas + id
        gravar("vistas", vistas)
    }

    /** Estes não se perguntam mais ao banco. */
    fun contarHumores(ids: Set<String>) {
        if (humores.containsAll(ids)) return
        humores = humores + ids
        gravar("humores", humores)
    }
}

/** O álbum de agora: a parede, o que se sabe e o que está colado. */
@Stable
class Album(val todas: List<Figurinha>, val fatos: Fatos, val caderno: Caderno) {
    val temNova: Boolean get() = novas(todas, caderno.ganhas, caderno.vistas).isNotEmpty()
}

/** Com [conferir], pergunta ao banco mesmo que tenha acabado de perguntar. */
@Composable
fun lembrarAlbum(s: Sessao.Juntos, filhote: Filhote, contrato: Contrato, agora: Long, conferir: Boolean = false): Album {
    val contexto = LocalContext.current
    val todas = remember(contrato) { figurinhas(contrato) }
    val caderno = remember(s.casalId) { Caderno(contexto, s.casalId) }
    // Enquanto o banco não responde, os humores que o aparelho já sabe: a barra não começa do zero.
    val marcos by produceState(mapOf(Marco.HUMORES to caderno.humores.size), s.casalId) {
        val quais = marcosQueFaltam(todas, caderno.ganhas)
        value = value + semRepetir("${s.casalId}/marcos", System.currentTimeMillis(), quais, conferir) { contarMarcos(s, quais, caderno) }
    }
    val fatos = fatosDe(filhote, s.sequencia, hoje(s), agora, marcos)
    val coladas = remember(filhote, s.sequencia, marcos, agora / HORA_MS) { coladas(todas, fatos, caderno.ganhas) }
    LaunchedEffect(coladas) { caderno.ganhar(coladas) }
    return Album(todas, fatos, caderno)
}

internal fun fatosDe(filhote: Filhote, sequencia: Sequencia, hoje: LocalDate, agora: Long, marcos: Map<Marco, Int> = emptyMap()): Fatos {
    val viva = sequencia.ultimoDia.let { it == hoje.toString() || it == hoje.minusDays(1).toString() }
    return Fatos(filhote, if (viva) sequencia.dias else 0, maxOf(sequencia.recorde, sequencia.dias), agora, marcos)
}

private const val HORA_MS = 3_600_000L
private const val DE_NOVO_MS = 120_000L

private class Contagem(val marcos: Map<Marco, Int>, val em: Long)

/**
 * Ir e voltar da casa não refaz as perguntas: a resposta de há pouco serve, menos para quem quer [conferir].
 * Se faltou a de algum dos marcos em [quais], a próxima vez pergunta de novo.
 */
internal suspend fun semRepetir(
    chave: String, agora: Long, quais: Set<Marco>, conferir: Boolean, perguntar: suspend () -> Map<Marco, Int>,
): Map<Marco, Int> {
    val ultima = Ultimos.ler<Contagem?>(chave, null)
    if (!conferir && ultima != null && agora - ultima.em < DE_NOVO_MS) return ultima.marcos
    return perguntar().also { if (it.keys.containsAll(quais)) Ultimos.guardar(chave, Contagem(it, agora)) }
}

/** Uma leitura por marco que falta, sem ouvir o banco. O que falhar fica fora da resposta. */
private suspend fun contarMarcos(s: Sessao.Juntos, quais: Set<Marco>, caderno: Caderno): Map<Marco, Int> = coroutineScope {
    suspend fun tem(consulta: Query): Int = if (consulta.limit(1).get().await().isEmpty) 0 else 1
    fun em(colecao: String) = Nuvem.noCasal(s, colecao)
    suspend fun humores(): Int {
        val achados = Humor.entries.map { it.id }.filter { it !in caderno.humores }
            .map { async { it.takeIf { id -> tem(em("humores").whereEqualTo("humor", id)) > 0 } } }.awaitAll()
        caderno.contarHumores(achados.filterNotNull().toSet())
        return caderno.humores.size
    }
    quais.map { marco ->
        async {
            try {
                marco to when (marco) {
                    Marco.DESENHO -> tem(em("desenhos"))
                    Marco.RECADO -> tem(em("recados"))
                    Marco.PEDIDO -> tem(em("pedidos").whereEqualTo("estado", "confirmado"))
                    Marco.VALE -> tem(em("guardados"))
                    Marco.DATA -> tem(em("datas"))
                    Marco.HUMORES -> humores()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("Album", "contando $marco", e)
                null
            }
        }
    }.awaitAll().filterNotNull().toMap()
}
