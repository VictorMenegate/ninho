package com.victormenegate.ninho.recados

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Query
import com.victormenegate.ninho.foto.Cena
import com.victormenegate.ninho.foto.cenaDe
import com.victormenegate.ninho.foto.paraMandar
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Bilhete que o filhote leva na boca até a outra pessoa. Com [foto], o texto pode vir vazio. */
data class Recado(val id: String, val autor: String, val texto: String, val em: Long, val visto: Boolean, val foto: Cena? = null)

fun recados(s: Sessao.Juntos, quantos: Long = 30): Flow<List<Recado>> =
    Nuvem.lista(Nuvem.noCasal(s, "recados").orderBy("em", Query.Direction.DESCENDING).limit(quantos)).map { docs ->
        docs.mapNotNull { d ->
            val autor = d.getString("autor") ?: return@mapNotNull null
            Recado(
                d.id,
                autor,
                d.getString("texto") ?: return@mapNotNull null,
                d.getTimestamp("em", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time ?: 0,
                d.getBoolean("visto") ?: false,
                (d.get("foto") as? Map<*, *>)?.let { cenaDe(it, s.corDe(autor), if (autor == s.uid) s.corDoOutro else s.minhaCor) },
            )
        }
    }

/** [id] é sorteado uma vez por bilhete: repetir a chamada que ficou sem resposta não manda em dobro. */
suspend fun mandarRecado(id: String, texto: String) { Nuvem.chamar("mandarRecado", mapOf("id" to id, "texto" to texto)) }
suspend fun mandarFoto(id: String, foto: Cena) { Nuvem.chamar("mandarRecado", mapOf("id" to id, "foto" to foto.paraMandar())) }
suspend fun marcarVisto(recado: String) { Nuvem.chamar("verRecado", mapOf("recado" to recado)) }
