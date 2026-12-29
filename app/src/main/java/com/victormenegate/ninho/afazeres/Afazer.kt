package com.victormenegate.ninho.afazeres

import androidx.annotation.DrawableRes
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.victormenegate.ninho.R
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** [objeto] é a figura `obj_` dele, que também cabe na boca do filhote. */
enum class Tipo(val id: String, val nome: String, val objeto: String, @DrawableRes val figura: Int) {
    FILME("filme", "Filme", "pipoca", R.drawable.obj_pipoca),
    COMER("comer", "Comer", "pizza", R.drawable.obj_pizza),
    PASSEIO("passeio", "Passeio", "tenis", R.drawable.obj_tenis),
    OUTRO("outro", "Outro", "estrela", R.drawable.obj_estrela),
    ;

    companion object {
        /** Plano de antes de existirem os tipos conta como outro. */
        fun de(id: String?): Tipo = entries.firstOrNull { it.id == id } ?: OUTRO
    }
}

data class Afazer(
    val id: String,
    val texto: String,
    val feito: Boolean = false,
    val dia: LocalDate? = null,
    val autor: String = "",
    val feitoPor: String? = null,
    val em: Long = 0,
    val tipo: Tipo = Tipo.OUTRO,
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
            Tipo.de(d.getString("tipo")),
        )
    }
}

/** Sem [Afazer.id] é novo. As regras pedem as chaves `dia` e `feitoPor` mesmo quando vazias. */
fun salvarAfazer(s: Sessao.Juntos, afazer: Afazer) {
    val campos = mapOf("texto" to afazer.texto.trim(), "dia" to afazer.dia?.toString(), "tipo" to afazer.tipo.id)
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

/** Marcar vai com a notícia, que é por onde o servidor paga os dois. Desmarcar não tira o que já rendeu. */
fun marcarAfazer(s: Sessao.Juntos, id: String, feito: Boolean) {
    val onde = Nuvem.noCasal(s, "afazeres").document(id)
    val campos = mapOf("feito" to feito, "feitoPor" to s.uid.takeIf { feito })
    Nuvem.semEsperar(
        "marcando afazer",
        if (feito) Nuvem.avisando("programaFeito", mapOf("plano" to id)) { update(onde, campos) } else onde.update(campos),
    )
}

fun apagarAfazer(s: Sessao.Juntos, id: String) =
    Nuvem.semEsperar("apagando afazer", Nuvem.noCasal(s, "afazeres").document(id).delete())
