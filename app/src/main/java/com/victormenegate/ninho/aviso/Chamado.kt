package com.victormenegate.ninho.aviso

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.victormenegate.ninho.MainActivity
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.humor.hoje
import com.victormenegate.ninho.nuvem.Nuvem
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

internal const val CHAMADO_DO_DIA = "chamado-do-dia"

/** O celular pode soltar o trabalho bem depois das 19h. De madrugada ele não chama ninguém. */
private val HORAS = 19..22

/** Um por noite, revezando. Nenhum cobra: ele tem uma coisa boa para mostrar. */
private val CONVITES = listOf(
    Triple("farejou um tesouro", "Vem cavar com ele", Rota.TESOURO),
    Triple("quer brincar", "A bolinha já está aqui", Rota.CASA),
)

/** Se ninguém cuidou dele hoje, ele chama perto das 19h. O tesouro do dia e os dias seguidos ainda dão tempo. */
class Chamador(c: Context, p: WorkerParameters) : CoroutineWorker(c, p) {
    override suspend fun doWork(): Result = try {
        val agora = ZonedDateTime.now()
        val s = Nuvem.sessaoAgora()
        if (s != null && !MainActivity.naFrente && podeChamar(applicationContext, s.sequencia.ultimoDia, hoje(s), agora.hour)) {
            val ele = Filhote.de(Nuvem.noCasal(s, "filhote").document("atual").get().await().data.orEmpty())
            chamar(applicationContext, ele.nome, hoje(s))
        }
        agendarChamado(applicationContext, agora)
        Result.success()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("Chamado", "vendo se alguém cuidou", e)
        Result.retry()
    }
}

private fun notas(c: Context) = c.getSharedPreferences("chamado", Context.MODE_PRIVATE)

/** [ultimoDia] é o último em que alguém do casal cuidou dele. */
internal fun podeChamar(c: Context, ultimoDia: String?, hoje: LocalDate, hora: Int): Boolean =
    hora in HORAS && hoje.toString() != ultimoDia && hoje.toString() != notas(c).getString("dia", null)

internal fun chamar(c: Context, nome: String, hoje: LocalDate) {
    val (faz, texto, rota) = CONVITES[(hoje.toEpochDay() % CONVITES.size).toInt()]
    if (notificar(c, CHAMADO, "$nome $faz", texto, rota, tipo = "filhote")) notas(c).edit { putString("dia", hoje.toString()) }
}

fun agendarChamado(c: Context, agora: ZonedDateTime = ZonedDateTime.now()) =
    todoDia<Chamador>(c, CHAMADO_DO_DIA, HORAS.first, agora, comRede)
