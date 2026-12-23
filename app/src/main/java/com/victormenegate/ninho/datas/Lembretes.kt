package com.victormenegate.ninho.datas

import android.content.Context
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.victormenegate.ninho.MainActivity
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.aviso.LEMBRETES
import com.victormenegate.ninho.aviso.notificar
import com.victormenegate.ninho.humor.hoje
import com.victormenegate.ninho.nuvem.Nuvem
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

private val ANTECEDENCIAS = setOf(7, 1, 0)

data class Lembrete(val data: Data, val faltam: Int, val quando: LocalDate) {
    /** Muda a cada ano e a cada antecedência: é o que impede o mesmo aviso de sair duas vezes. */
    val chave: String get() = "${data.id}:$quando:$faltam"

    val frase: String
        get() = when (faltam) {
            0 -> "${data.titulo} é hoje!"
            1 -> "Amanhã: ${data.titulo}"
            else -> "${data.titulo} em $faltam dias"
        }
}

/** O que avisar em [hoje] e ainda não saiu, do mais perto para o mais longe. */
fun lembretesDeHoje(datas: List<Data>, hoje: LocalDate, jaAvisados: Set<String> = emptySet()): List<Lembrete> =
    datas.mapNotNull { data ->
        val quando = data.proxima(hoje) ?: return@mapNotNull null
        val faltam = data.faltam(hoje) ?: return@mapNotNull null
        if (faltam !in ANTECEDENCIAS) null else Lembrete(data, faltam, quando)
    }.filter { it.chave !in jaAvisados }.sortedBy { it.faltam }

/** Quando cai a próxima vez das 9h depois de [agora]. */
fun proximasNove(agora: ZonedDateTime): ZonedDateTime {
    val hoje = agora.toLocalDate().atTime(9, 0).atZone(agora.zone)
    return if (hoje.isAfter(agora)) hoje else agora.toLocalDate().plusDays(1).atTime(9, 0).atZone(agora.zone)
}

class LembradorDeDatas(c: Context, p: WorkerParameters) : CoroutineWorker(c, p) {
    override suspend fun doWork(): Result = try {
        val s = Nuvem.sessaoAgora()
        val datas = s?.let { Nuvem.noCasal(it, "datas").get().await().documents.mapNotNull(::lerData) }
        if (s == null || datas == null || lembrar(applicationContext, datas, hoje(s), MainActivity.naFrente)) Result.success()
        else Result.retry()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("Lembretes", "lendo as datas", e)
        Result.retry()
    }
}

/** Devolve false quando havia o que avisar e o app estava [naFrente]: nada apareceu, e o aviso sai mais tarde. */
internal fun lembrar(c: Context, datas: List<Data>, hoje: LocalDate, naFrente: Boolean): Boolean {
    val notas = c.getSharedPreferences("lembretes", Context.MODE_PRIVATE)
    val avisados = notas.getStringSet("avisados", null).orEmpty()
    val novos = lembretesDeHoje(datas, hoje, avisados)
    val primeiro = novos.firstOrNull() ?: return true
    if (naFrente) return false
    // Sem permissão também não apareceu, mas tentar de novo hoje não muda nada.
    if (!NotificationManagerCompat.from(c).areNotificationsEnabled()) return true
    // Um aviso só: `notificar` troca o anterior da mesma tela.
    notificar(c, LEMBRETES, primeiro.frase, novos.drop(1).joinToString(", ") { it.frase }.ifEmpty { null }, Rota.NOSSO)
    notas.edit {
        // As chaves de dias que já passaram não voltam a valer; saem para a lista não crescer.
        val ainda = avisados.filter { it.split(':').getOrNull(1).orEmpty() >= hoje.toString() }
        putStringSet("avisados", (ainda + novos.map { it.chave }).toSet())
    }
    return true
}

/** Uma vez por dia, perto das 9h. Cada chamada acerta a hora de novo, para o atraso não se acumular. */
fun agendarLembretes(contexto: Context, agora: ZonedDateTime = ZonedDateTime.now()) {
    val trabalhos = WorkManager.getInstance(contexto)
    trabalhos.enqueueUniquePeriodicWork(
        "lembretes-de-datas",
        ExistingPeriodicWorkPolicy.UPDATE,
        PeriodicWorkRequestBuilder<LembradorDeDatas>(24, TimeUnit.HOURS)
            .setNextScheduleTimeOverride(proximasNove(agora).toInstant().toEpochMilli())
            .build(),
    )
    // Depois das 9h, acertar a hora joga para amanhã um aviso de hoje que ainda não tenha saído.
    if (agora.hour >= 9) trabalhos.enqueueUniqueWork(
        LEMBRETES_DE_HOJE, ExistingWorkPolicy.KEEP, OneTimeWorkRequestBuilder<LembradorDeDatas>().build(),
    )
}

internal const val LEMBRETES_DE_HOJE = "lembretes-de-hoje"
