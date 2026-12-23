package com.victormenegate.ninho.recados

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Query
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Bilhete que o filhote leva na boca até a outra pessoa. */
data class Recado(val id: String, val autor: String, val texto: String, val em: Long, val visto: Boolean)

fun recados(s: Sessao.Juntos): Flow<List<Recado>> =
    Nuvem.lista(Nuvem.noCasal(s, "recados").orderBy("em", Query.Direction.DESCENDING).limit(30)).map { docs ->
        docs.mapNotNull { d ->
            Recado(
                d.id,
                d.getString("autor") ?: return@mapNotNull null,
                d.getString("texto") ?: return@mapNotNull null,
                d.getTimestamp("em", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time ?: 0,
                d.getBoolean("visto") ?: false,
            )
        }
    }

/** [id] é sorteado uma vez por bilhete: repetir a chamada que ficou sem resposta não manda em dobro. */
suspend fun mandarRecado(id: String, texto: String) { Nuvem.chamar("mandarRecado", mapOf("id" to id, "texto" to texto)) }
suspend fun marcarVisto(recado: String) { Nuvem.chamar("verRecado", mapOf("recado" to recado)) }
