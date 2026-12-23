package com.victormenegate.ninho.aviso

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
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
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.widget.atualizarRetrato
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

private const val DESENHOS = "desenhos"
private const val CASAL = "casal"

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
        if (dados["para"] != Nuvem.uid) return
        if (dados["tipo"] != "desenho") {
            dados["titulo"]?.let { notificar(this, CASAL, it, dados["texto"], Rota.de(dados["tela"]) ?: Rota.CASA) }
            runBlocking { withTimeoutOrNull(8_000) { atualizarRetrato(this@Mensageiro) } }
            return
        }
        // O processo pode morrer quando este método volta, então a busca acontece aqui dentro.
        val ok = runBlocking {
            withTimeoutOrNull(8_000) {
                launch { atualizarRetrato(this@Mensageiro) }
                receber(this@Mensageiro)
            }
        }
        if (ok != true) buscarAssimQueDer(this)
    }
}

/** Devolve false quando não deu para falar com o servidor. */
suspend fun receber(c: Context): Boolean = try {
    Recebido.sincronizar(c)?.let {
        notificar(c, DESENHOS, "${it.nome} desenhou pra você", null, Rota.DESENHOS, it.imagem)
    }
    true
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Log.w("Mensageiro", "buscando desenho", e)
    false
}

class Buscador(c: Context, p: WorkerParameters) : CoroutineWorker(c, p) {
    override suspend fun doWork(): Result {
        atualizarRetrato(applicationContext)
        return if (receber(applicationContext)) Result.success() else Result.retry()
    }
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

fun criarCanais(c: Context) = c.getSystemService(NotificationManager::class.java).createNotificationChannels(
    listOf(
        NotificationChannel(DESENHOS, "Desenhos", NotificationManager.IMPORTANCE_HIGH),
        NotificationChannel(CASAL, "Recados e pedidos", NotificationManager.IMPORTANCE_HIGH),
        NotificationChannel(LEMBRETES, "Datas especiais", NotificationManager.IMPORTANCE_DEFAULT),
    ),
)

const val LEMBRETES = "lembretes"

/** Um aviso por [canal] e tela: o novo troca o antigo em vez de empilhar. Com o app na frente, nada aparece. */
fun notificar(c: Context, canal: String, titulo: String, texto: String?, rota: Rota, imagem: Bitmap? = null) {
    if (MainActivity.naFrente) return
    val pode = ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS)
    if (Build.VERSION.SDK_INT >= 33 && pode != PackageManager.PERMISSION_GRANTED) return

    val abrir = PendingIntent.getActivity(c, 0, MainActivity.abrir(c, rota), PendingIntent.FLAG_IMMUTABLE)
    val aviso = NotificationCompat.Builder(c, canal)
        .setSmallIcon(R.drawable.ic_aviso)
        .setColor(ContextCompat.getColor(c, R.color.mel))
        .setContentTitle(titulo)
        .setContentText(texto)
        .setContentIntent(abrir)
        .setAutoCancel(true)
    if (imagem != null) {
        aviso.setLargeIcon(imagem)
            .setStyle(NotificationCompat.BigPictureStyle().bigPicture(imagem).bigLargeIcon(null as Bitmap?))
    }
    NotificationManagerCompat.from(c).notify(canal, rota.ordinal, aviso.build())
}
