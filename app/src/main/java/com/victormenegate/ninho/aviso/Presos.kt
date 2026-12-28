package com.victormenegate.ninho.aviso

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import com.victormenegate.ninho.MainActivity
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.pedidos.Espera
import com.victormenegate.ninho.widget.Retrato
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Fica à vista sem fazer barulho. O pedido que acabou de chegar toca pelo canal dos recados e pedidos. */
internal const val PRESOS = "presos"

/** Mais que isso o Android corta. */
private const val LINHAS = 6

/** Do que espera por mim, o que já tocou ou já vi no app. Dois avisos que chegam juntos não falam duas vezes do mesmo. */
private const val SABIDOS = "sabidos"
private val Espera.chave get() = "$tipo:$id"

private fun notas(c: Context) = c.getSharedPreferences("avisos", Context.MODE_PRIVATE)

fun prendePedidos(c: Context): Boolean = notas(c).getBoolean("prender", true)

fun ligarPresos(c: Context, sim: Boolean) {
    notas(c).edit { putBoolean("prender", sim) }
    prenderPedidos(c)
}

/** Quem a desliga pelos ajustes do celular também não a quer. */
private fun NotificationManagerCompat.presosDesligados() = getNotificationChannel(PRESOS)?.importance == NotificationManager.IMPORTANCE_NONE

/**
 * A notificação que fica no celular enquanto houver pedido ou vale esperando por quem o usa. Sai da cópia no
 * aparelho, então volta depois de reiniciar mesmo sem internet. Com [novos], os ids do que acabou de chegar, ela
 * toca e eles vêm primeiro. Devolve se ficou na gaveta.
 */
fun prenderPedidos(c: Context, novos: Set<String> = emptySet()): Boolean {
    val gaveta = NotificationManagerCompat.from(c)
    val retrato = Retrato.ler(c)?.takeIf { it.esperando.isNotEmpty() }
    val sabidos = notas(c).getStringSet(SABIDOS, null).orEmpty()
    val ainda = retrato?.esperando.orEmpty().filter { it.id in novos || it.chave in sabidos }.map { it.chave }.toSet()
    if (ainda != sabidos) notas(c).edit { putStringSet(SABIDOS, ainda) }
    if (retrato == null || !prendePedidos(c) || !podeAvisar(c) || gaveta.presosDesligados()) {
        gaveta.cancel(PRESOS, 0)
        return false
    }
    val esperando = retrato.esperando.sortedByDescending { it.id in novos }
    val titulo = tituloDosPresos(retrato.outroNome, esperando)
    val linhas = linhasDosPresos(esperando)
    val aberta = NotificationCompat.InboxStyle()
    // Cabendo todas, a última linha é a última; senão ela conta as que faltam.
    val cabem = if (linhas.size <= LINHAS) linhas else linhas.take(LINHAS - 1) + "e mais ${linhas.size - LINHAS + 1}"
    cabem.forEach(aberta::addLine)
    gaveta.notify(
        PRESOS, 0,
        NotificationCompat.Builder(c, if (novos.isEmpty()) PRESOS else CASAL)
            .setSmallIcon(R.drawable.ic_aviso)
            .setLargeIcon(selo(c, "pedido", retrato, retrato.corDoOutro))
            .setColor(retrato.corDoOutro.forte.face.toArgb())
            .setContentTitle(titulo)
            .setContentText(linhas.joinToString(" · "))
            .setStyle(aberta)
            .setNumber(esperando.size)
            .setContentIntent(PendingIntent.getActivity(c, 0, MainActivity.abrir(c, Rota.PEDIDOS), PendingIntent.FLAG_IMMUTABLE))
            .setDeleteIntent(PendingIntent.getBroadcast(c, 0, Intent(c, DevolvePresos::class.java), PendingIntent.FLAG_IMMUTABLE))
            .setOngoing(true)
            .setShowWhen(false)
            .setOnlyAlertOnce(novos.isEmpty())
            .build(),
    )
    return true
}

/** Com o app aberto, a lista vem da tela, que a ouve ao vivo. */
suspend fun prenderPedidos(c: Context, esperando: List<Espera>) = withContext(Dispatchers.IO) {
    Retrato.esperam(c, esperando)
    notas(c).edit { putStringSet(SABIDOS, esperando.map { it.chave }.toSet()) }
    prenderPedidos(c)
}

/**
 * Chegou o aviso do pedido ou do vale [id], e a cópia já foi relida: o que espera por mim e ainda não tocou toca na
 * presa. Devolve se ela já diz o que o aviso diria.
 */
internal fun tocarPresos(c: Context, id: String?): Boolean {
    if (MainActivity.naFrente) return false
    val esperando = Retrato.ler(c)?.esperando.orEmpty()
    val sabidos = notas(c).getStringSet(SABIDOS, null).orEmpty()
    val novos = esperando.filter { it.chave !in sabidos }.map { it.id }.toSet()
    return prenderPedidos(c, novos) && esperando.any { it.id == id }
}

internal fun tituloDosPresos(outro: String, esperando: List<Espera>): String {
    val n = esperando.size
    return when (esperando.map { it.tipo }.toSet()) {
        setOf(Espera.Tipo.CUMPRIR) -> if (n == 1) "$outro quer usar um vale" else "$outro quer usar $n vales"
        setOf(Espera.Tipo.CONFERIR) -> if (n == 1) "$outro fez! Confira" else "$outro fez $n coisas! Confira"
        setOf(Espera.Tipo.REFAZER) -> "$outro disse: ainda não"
        setOf(Espera.Tipo.FAZER) -> if (n == 1) "$outro pediu uma coisa" else "$outro pediu $n coisas"
        setOf(Espera.Tipo.FAZER, Espera.Tipo.REFAZER) -> "$outro pediu $n coisas"
        else -> "$n coisas esperando você"
    }
}

/** Todas do mesmo tipo, o título já disse o que são. */
internal fun linhasDosPresos(esperando: List<Espera>): List<String> {
    if (esperando.distinctBy { it.tipo }.size <= 1) return esperando.map { it.titulo }
    return esperando.map {
        val tipo = when (it.tipo) {
            Espera.Tipo.CUMPRIR -> "Vale"
            Espera.Tipo.CONFERIR -> "Conferir"
            Espera.Tipo.FAZER -> "Fazer"
            Espera.Tipo.REFAZER -> "De novo"
        }
        "$tipo: ${it.titulo}"
    }
}

/** Do Android 14 em diante dá para arrastar até uma notificação presa, e reiniciar ou atualizar o app limpa a gaveta. */
class DevolvePresos : BroadcastReceiver() {
    override fun onReceive(c: Context, intent: Intent) {
        prenderPedidos(c)
    }
}
