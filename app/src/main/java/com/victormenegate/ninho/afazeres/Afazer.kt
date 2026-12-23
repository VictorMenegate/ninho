package com.victormenegate.ninho.afazeres

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class Afazer(
    val id: String,
    val texto: String,
    val feito: Boolean = false,
    val dia: LocalDate? = null,
    val autor: String = "",
    val feitoPor: String? = null,
    val em: Long = 0,
)

/** Os que têm dia primeiro, do mais perto; os outros na ordem em que foram criados. */
fun List<Afazer>.naOrdem(): List<Afazer> = sortedWith(compareBy<Afazer> { it.dia ?: LocalDate.MAX }.thenBy { it.em })

fun afazeres(s: Sessao.Juntos): Flow<List<Afazer>> = Nuvem.lista(Nuvem.noCasal(s, "afazeres")).map { docs ->
    docs.mapNotNull { d ->
        Afazer(
            d.id,
            d.getString("texto") ?: return@mapNotNull null,
            d.getBoolean("feito") ?: false,
            d.getString("dia")?.let(LocalDate::parse),
            d.getString("autor").orEmpty(),
            d.getString("feitoPor"),
            d.getTimestamp("em", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time ?: 0,
        )
    }
}

/** Sem [Afazer.id] é novo. As regras pedem as chaves `dia` e `feitoPor` mesmo quando vazias. */
fun salvarAfazer(s: Sessao.Juntos, afazer: Afazer) {
    val campos = mapOf("texto" to afazer.texto.trim(), "dia" to afazer.dia?.toString())
    val lista = Nuvem.noCasal(s, "afazeres")
    Nuvem.semEsperar(
        "salvando afazer",
        if (afazer.id.isEmpty()) {
            lista.document().set(
                campos + mapOf("feito" to false, "feitoPor" to null, "autor" to s.uid, "em" to FieldValue.serverTimestamp()),
            )
        } else {
            lista.document(afazer.id).update(campos)
        },
    )
}

fun marcarAfazer(s: Sessao.Juntos, id: String, feito: Boolean) = Nuvem.semEsperar(
    "marcando afazer",
    Nuvem.noCasal(s, "afazeres").document(id).update(mapOf("feito" to feito, "feitoPor" to s.uid.takeIf { feito })),
)

fun apagarAfazer(s: Sessao.Juntos, id: String) =
    Nuvem.semEsperar("apagando afazer", Nuvem.noCasal(s, "afazeres").document(id).delete())
