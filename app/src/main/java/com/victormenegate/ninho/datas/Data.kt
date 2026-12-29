package com.victormenegate.ninho.datas

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val CONTAM_ANOS = setOf("coracao", "alianca")

/** [icone] é o nome de um `obj_*`, sem o prefixo. */
data class Data(
    val id: String,
    val titulo: String,
    val dia: LocalDate,
    val todoAno: Boolean,
    val icone: String,
    val autor: String,
) {
    /** A próxima vez que a data cai, contando hoje; `null` se já passou e não se repete. */
    fun proxima(hoje: LocalDate): LocalDate? {
        if (!dia.isBefore(hoje)) return dia
        if (!todoAno) return null
        // `plusYears` sai sempre do dia original: 29 de fevereiro volta a ser 29 no ano bissexto.
        val anos = ChronoUnit.YEARS.between(dia, hoje)
        return dia.plusYears(anos).takeIf { !it.isBefore(hoje) } ?: dia.plusYears(anos + 1)
    }

    fun faltam(hoje: LocalDate): Int? = proxima(hoje)?.let { ChronoUnit.DAYS.between(hoje, it).toInt() }

    /** Quantos anos o casal completa na próxima vez. Só coração e aliança contam: "Natal, 6 anos" não diz nada. */
    fun anos(hoje: LocalDate): Int? {
        if (!todoAno || icone !in CONTAM_ANOS) return null
        return proxima(hoje)?.let { it.year - dia.year }?.takeIf { it > 0 }
    }
}

/** As que ainda vêm, da mais perto para a mais longe; as que passaram ficam no fim. */
fun List<Data>.porPerto(hoje: LocalDate): List<Data> = sortedBy { it.faltam(hoje) ?: Int.MAX_VALUE }

fun datasDe(s: Sessao.Juntos): Flow<List<Data>> = Nuvem.lista(Nuvem.noCasal(s, "datas")).map { it.mapNotNull(::lerData) }

fun lerData(d: DocumentSnapshot): Data? = Data(
    d.id,
    d.getString("titulo") ?: return null,
    LocalDate.parse(d.getString("dia") ?: return null),
    d.getBoolean("todoAno") ?: false,
    d.getString("icone") ?: "coracao",
    d.getString("autor").orEmpty(),
)

/** Sem [Data.id] é nova; a que já existe guarda o autor, que as regras não deixam trocar. */
fun salvarData(s: Sessao.Juntos, data: Data) {
    val campos = mapOf(
        "titulo" to data.titulo.trim(), "dia" to data.dia.toString(), "todoAno" to data.todoAno, "icone" to data.icone,
    )
    val datas = Nuvem.noCasal(s, "datas")
    Nuvem.semEsperar(
        "salvando data",
        Nuvem.avisando("avisarData") {
            if (data.id.isEmpty()) set(datas.document(), campos + mapOf("autor" to s.uid, "em" to FieldValue.serverTimestamp()))
            else update(datas.document(data.id), campos)
        },
    )
}

fun apagarData(s: Sessao.Juntos, id: String) =
    Nuvem.semEsperar("apagando data", Nuvem.avisando("avisarData") { delete(Nuvem.noCasal(s, "datas").document(id)) })
