package com.victormenegate.ninho.datas

import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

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
}

/** As que ainda vêm, da mais perto para a mais longe; as que passaram ficam no fim. */
fun List<Data>.porPerto(hoje: LocalDate): List<Data> = sortedBy { it.faltam(hoje) ?: Int.MAX_VALUE }

fun datasDe(s: Sessao.Juntos): Flow<List<Data>> = Nuvem.lista(Nuvem.noCasal(s, "datas")).map { docs ->
    docs.mapNotNull { d ->
        Data(
            d.id,
            d.getString("titulo") ?: return@mapNotNull null,
            LocalDate.parse(d.getString("dia") ?: return@mapNotNull null),
            d.getBoolean("todoAno") ?: false,
            d.getString("icone") ?: "coracao",
            d.getString("autor").orEmpty(),
        )
    }
}
