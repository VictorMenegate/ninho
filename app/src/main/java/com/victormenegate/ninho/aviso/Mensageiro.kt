package com.victormenegate.ninho.aviso

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.util.Log
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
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
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.BOCA
import com.victormenegate.ninho.filhote.arte.retratoDoFilhote
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.widget.Retrato
import com.victormenegate.ninho.widget.atualizarRetrato
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

private const val DESENHOS = "desenhos"
internal const val CASAL = "casal"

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
        val tipo = dados["tipo"].orEmpty()
        fun atualizar() = runBlocking { withTimeoutOrNull(8_000) { atualizarRetrato(this@Mensageiro) } } == true
        fun avisar() {
            dados["titulo"]?.let { notificar(this, CASAL, it, dados["texto"], Rota.de(dados["tela"]) ?: Rota.CASA, tipo = tipo) }
        }
        when (tipo) {
            "desenho" -> chegouDesenho()
            // A figura do aviso de humor é o próprio humor, que só chega ao aparelho na releitura.
            "humor" -> if (aindaTemHumor(this, releu = atualizar())) avisar()
            // O que passou a esperar por mim toca na notificação presa: um aviso à parte diria o mesmo duas vezes.
            "pedido", "vale" -> {
                atualizar()
                if (!tocarPresos(this, dados["id"])) avisar()
            }
            else -> {
                avisar()
                atualizar()
            }
        }
    }

    private fun chegouDesenho() {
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

/** O push pode dormir com o celular e chegar no dia seguinte. Sem ter conseguido reler, na dúvida avisa. */
internal fun aindaTemHumor(c: Context, releu: Boolean, agora: Long = System.currentTimeMillis()): Boolean =
    !releu || Retrato.ler(c)?.humorDeHoje(agora) != null

/** Devolve false quando não deu para falar com o servidor. */
suspend fun receber(c: Context): Boolean = try {
    Recebido.sincronizar(c) { notificar(c, DESENHOS, "${it.nome} desenhou pra você", null, Rota.DESENHO, it.imagem) }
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

internal val comRede = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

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
        NotificationChannel(PRESOS, "Pedidos esperando", NotificationManager.IMPORTANCE_DEFAULT).apply {
            setSound(null, null)
            enableVibration(false)
        },
        NotificationChannel(LEMBRETES, "Datas especiais", NotificationManager.IMPORTANCE_DEFAULT),
        // À parte, para quem quiser desligar só este nos ajustes do celular.
        NotificationChannel(CHAMADO, "Filhote chamando", NotificationManager.IMPORTANCE_DEFAULT),
        NotificationChannel(VERSOES, "Versão nova", NotificationManager.IMPORTANCE_LOW),
    ),
)

const val LEMBRETES = "lembretes"
const val VERSOES = "versoes"
internal const val CHAMADO = "chamado"

/** O que o outro fez fala na cor dele e, com o app aberto, vira [Novidade]. O resto é o celular lembrando quem lê. */
private val DO_OUTRO = setOf(DESENHOS, CASAL)

/** Quem abriu a tela já está vendo: o aviso que levava até ela sai da gaveta. */
fun recolherAvisos(c: Context, rota: Rota) {
    val tipos = when (rota) {
        Rota.CASA -> listOf("recado", "filhote", "humor")
        Rota.RECADO -> listOf("recado")
        Rota.PEDIDOS -> listOf("pedido", "vale")
        Rota.HUMOR -> listOf("humor")
        Rota.NOSSO -> listOf("humor", LEMBRETES, "programa")
        Rota.DESENHOS, Rota.DESENHO -> listOf(DESENHOS)
        Rota.AJUSTES -> listOf(VERSOES)
        else -> return
    }
    for (tipo in tipos) NotificationManagerCompat.from(c).cancel(tipo, 0)
}

/**
 * Um aviso por [tipo]: o novo troca o antigo em vez de empilhar. Devolve se apareceu no sistema: sem
 * permissão, não; com o app na frente também não, e o que o outro fez sai como [Novidade].
 */
fun notificar(
    c: Context, canal: String, titulo: String, texto: String?, rota: Rota, imagem: Bitmap? = null, tipo: String = canal,
): Boolean {
    if (MainActivity.naFrente) {
        val retrato = Retrato.ler(c)
        if (canal in DO_OUTRO) Novidades.chegou(Novidade(titulo, texto, rota, imagem ?: selo(c, tipo, retrato, retrato?.corDoOutro ?: Paleta.AZUL)))
        return false
    }
    if (!podeAvisar(c)) return false

    val retrato = Retrato.ler(c)
    val cor = (if (canal in DO_OUTRO) retrato?.corDoOutro else retrato?.minhaCor) ?: Paleta.AZUL
    val abrir = PendingIntent.getActivity(c, 0, MainActivity.abrir(c, rota), PendingIntent.FLAG_IMMUTABLE)
    val aviso = NotificationCompat.Builder(c, canal)
        .setSmallIcon(R.drawable.ic_aviso)
        .setColor(cor.forte.face.toArgb())
        .setContentTitle(titulo)
        .setContentText(texto)
        .setContentIntent(abrir)
        .setAutoCancel(true)
        .setLargeIcon(imagem ?: selo(c, tipo, retrato, cor))
    if (imagem != null) {
        aviso.setStyle(NotificationCompat.BigPictureStyle().bigPicture(imagem).bigLargeIcon(null as Bitmap?))
    }
    // Humor, data e chamado são de hoje: à meia-noite deixam de ser verdade.
    if (tipo == "humor" || canal !in DO_OUTRO) {
        val agora = ZonedDateTime.now(ZoneId.of(retrato?.fuso ?: "America/Sao_Paulo"))
        aviso.setTimeoutAfter(Duration.between(agora, agora.toLocalDate().plusDays(1).atStartOfDay(agora.zone)).toMillis())
    }
    NotificationManagerCompat.from(c).notify(tipo, 0, aviso.build())
    return true
}

internal fun podeAvisar(c: Context): Boolean = Build.VERSION.SDK_INT < 33 ||
    ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

/** A figura do aviso, sobre a cor de quem mandou. */
internal fun selo(c: Context, tipo: String, retrato: Retrato?, cor: Paleta): Bitmap {
    val lado = 192
    val saida = createBitmap(lado, lado)
    val tela = Canvas(saida)
    tela.drawColor(cor.macio.toArgb())
    if (tipo == "recado" || tipo == "filhote") {
        // Só a cabeça: de corpo inteiro ele some no tamanho de um aviso.
        val dele = lado * 3 / 2
        val filhote = retratoDoFilhote(
            c, if (tipo == "recado") Animacao.PARADO else Animacao.FELIZ, retrato?.filhote?.vestindo.orEmpty(), dele,
            segurando = "envelope".takeIf { tipo == "recado" },
        )
        // A boca fica à direita do meio da cabeça: é a cabeça que se centra, e não ela.
        tela.drawBitmap(filhote, lado * .6f - dele * BOCA.x, lado * .62f - dele * BOCA.y, null)
        return saida
    }
    val figura = when (tipo) {
        "humor" -> retrato?.humorDeHoje(System.currentTimeMillis())?.figura ?: R.drawable.obj_coracao
        LEMBRETES -> R.drawable.obj_calendario
        "programa" -> R.drawable.obj_ossinho
        "vale", VERSOES -> R.drawable.obj_presente
        else -> R.drawable.obj_lista
    }
    ContextCompat.getDrawable(c, figura)?.apply {
        setBounds(lado / 8, lado / 8, lado * 7 / 8, lado * 7 / 8)
        draw(tela)
    }
    return saida
}
