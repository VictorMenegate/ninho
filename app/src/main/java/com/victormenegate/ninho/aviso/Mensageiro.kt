package com.victormenegate.ninho.aviso

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.victormenegate.ninho.MainActivity
import com.victormenegate.ninho.R
import com.victormenegate.ninho.nuvem.Nuvem
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

private const val CANAL = "desenhos"

class Mensageiro : FirebaseMessagingService() {
    override fun onRegistered(installationId: String) {
        try {
            runBlocking { withTimeoutOrNull(8_000) { Nuvem.registrarAparelho(installationId) } }
        } catch (e: Exception) {
            Log.w("Mensageiro", "registrando aparelho", e)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val dados = message.data
        if (dados["tipo"] != "desenho" || dados["para"] != Nuvem.uid) return
        // O processo pode morrer quando este método volta, então a busca acontece aqui dentro.
        val ok = runBlocking { withTimeoutOrNull(8_000) { receber(this@Mensageiro) } }
        if (ok != true) buscarAssimQueDer(this)
    }
}

/** Devolve false quando não deu para falar com o servidor. */
suspend fun receber(c: Context): Boolean = try {
    Recebido.sincronizar(c)?.let { notificar(c, it) }
    true
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Log.w("Mensageiro", "buscando desenho", e)
    false
}

class Buscador(c: Context, p: WorkerParameters) : CoroutineWorker(c, p) {
    override suspend fun doWork() = if (receber(applicationContext)) Result.success() else Result.retry()
}

private val comRede = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

fun buscarAssimQueDer(c: Context) {
    WorkManager.getInstance(c).enqueueUniqueWork(
        "buscar-agora",
        ExistingWorkPolicy.REPLACE,
        OneTimeWorkRequestBuilder<Buscador>().setConstraints(comRede).build(),
    )
}

/** Rede de segurança: se um push se perder, o widget se acerta em até uma hora. */
fun buscarDeHoraEmHora(c: Context) {
    WorkManager.getInstance(c).enqueueUniquePeriodicWork(
        "buscar-sempre",
        ExistingPeriodicWorkPolicy.KEEP,
        PeriodicWorkRequestBuilder<Buscador>(1, TimeUnit.HOURS).setConstraints(comRede).build(),
    )
}

fun criarCanal(c: Context) {
    c.getSystemService(NotificationManager::class.java).createNotificationChannel(
        NotificationChannel(CANAL, "Desenhos", NotificationManager.IMPORTANCE_HIGH),
    )
}

private fun notificar(c: Context, r: Recebido.Atual) {
    if (MainActivity.naFrente) return
    val pode = ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS)
    if (android.os.Build.VERSION.SDK_INT >= 33 && pode != PackageManager.PERMISSION_GRANTED) return

    val abrir = PendingIntent.getActivity(c, 0, MainActivity.abrir(c, desenhar = false), PendingIntent.FLAG_IMMUTABLE)
    val aviso = NotificationCompat.Builder(c, CANAL)
        .setSmallIcon(R.drawable.ic_aviso)
        .setColor(ContextCompat.getColor(c, R.color.mel))
        .setContentTitle("${r.nome} desenhou pra você")
        .setLargeIcon(r.imagem)
        .setStyle(NotificationCompat.BigPictureStyle().bigPicture(r.imagem).bigLargeIcon(null as android.graphics.Bitmap?))
        .setContentIntent(abrir)
        .setAutoCancel(true)
        .build()
    NotificationManagerCompat.from(c).notify(1, aviso)
}
