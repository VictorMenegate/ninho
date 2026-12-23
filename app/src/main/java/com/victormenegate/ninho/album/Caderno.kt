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
import com.victormenegate.ninho.nuvem.Sessao
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await

/** A memória do álbum neste aparelho: o que já se ganhou, que não descola mais, e o que a pessoa já viu colar. */
@Stable
class Caderno(contexto: Context, private val casalId: String) {
    private val guardado = contexto.getSharedPreferences("album", Context.MODE_PRIVATE)

    var ganhas by mutableStateOf(ler("ganhas"))
        private set
    var vistas by mutableStateOf(ler("vistas"))
        private set

    private fun ler(o: String): Set<String> = guardado.getStringSet("$o-$casalId", null).orEmpty().toSet()

    fun ganhar(ids: Set<String>) {
        if (ganhas.containsAll(ids)) return
        ganhas = ganhas + ids
        guardado.edit { putStringSet("ganhas-$casalId", ganhas) }
    }

    fun ver(id: String) {
        if (id in vistas) return
        vistas = vistas + id
        guardado.edit { putStringSet("vistas-$casalId", vistas) }
    }
}

/** O álbum de agora: a parede, o que se sabe e o que está colado. */
@Stable
class Album(val todas: List<Figurinha>, val fatos: Fatos, val caderno: Caderno) {
    val temNova: Boolean get() = novas(todas, caderno.ganhas, caderno.vistas).isNotEmpty()
}

@Composable
fun lembrarAlbum(s: Sessao.Juntos, filhote: Filhote, contrato: Contrato, agora: Long): Album {
    val contexto = LocalContext.current
    val todas = remember(contrato) { figurinhas(contrato) }
    val caderno = remember(s.casalId) { Caderno(contexto, s.casalId) }
    val marcos by produceState(emptyMap<Marco, Int>(), s.casalId) { value = contarMarcos(s, marcosQueFaltam(todas, caderno.ganhas)) }
    val hoje = hoje(s)
    val viva = s.sequencia.ultimoDia.let { it == hoje.toString() || it == hoje.minusDays(1).toString() }
    val fatos = Fatos(filhote, s.sequencia.dias, viva, agora, marcos)
    val coladas = remember(filhote, s.sequencia, marcos, agora / HORA_MS) { coladas(todas, fatos, caderno.ganhas) }
    LaunchedEffect(coladas) { caderno.ganhar(coladas) }
    return Album(todas, fatos, caderno)
}

private const val HORA_MS = 3_600_000L

/** Uma leitura por marco que falta, sem ouvir o banco. O que falhar fica para a próxima vez que a tela abrir. */
private suspend fun contarMarcos(s: Sessao.Juntos, quais: Set<Marco>): Map<Marco, Int> = coroutineScope {
    suspend fun tem(consulta: Query): Int = if (consulta.limit(1).get().await().isEmpty) 0 else 1
    fun em(colecao: String) = Nuvem.noCasal(s, colecao)
    quais.map { marco ->
        async {
            try {
                marco to when (marco) {
                    Marco.DESENHO -> tem(em("desenhos"))
                    Marco.RECADO -> tem(em("recados"))
                    Marco.PEDIDO -> tem(em("pedidos").whereEqualTo("estado", "confirmado"))
                    Marco.VALE -> tem(em("guardados"))
                    Marco.DATA -> tem(em("datas"))
                    Marco.HUMORES -> Humor.entries.map { async { tem(em("humores").whereEqualTo("humor", it.id)) } }.awaitAll().sum()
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
