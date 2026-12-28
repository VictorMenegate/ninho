package com.victormenegate.ninho.aviso

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/** A próxima vez que o relógio marca [hora] em ponto, depois de [agora]. */
fun proximaVez(hora: Int, agora: ZonedDateTime): ZonedDateTime {
    val hoje = agora.toLocalDate().atTime(hora, 0).atZone(agora.zone)
    return if (hoje.isAfter(agora)) hoje else agora.toLocalDate().plusDays(1).atTime(hora, 0).atZone(agora.zone)
}

/**
 * Roda [T] uma vez por dia, perto da [hora]. Ele mesmo chama isto de novo ao terminar: sem acertar o relógio,
 * o atraso de um dia passaria para o seguinte.
 */
internal inline fun <reified T : CoroutineWorker> todoDia(
    c: Context, nome: String, hora: Int, agora: ZonedDateTime, precisa: Constraints = Constraints.NONE,
) {
    WorkManager.getInstance(c).enqueueUniquePeriodicWork(
        nome,
        ExistingPeriodicWorkPolicy.UPDATE,
        PeriodicWorkRequestBuilder<T>(24, TimeUnit.HOURS)
            .setConstraints(precisa)
            .setNextScheduleTimeOverride(proximaVez(hora, agora).toInstant().toEpochMilli())
            .build(),
    )
}
