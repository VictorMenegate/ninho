package com.victormenegate.ninho.ajustes

import android.annotation.SuppressLint
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

/** O que só o aparelho sabe: os widgets que já estão na tela inicial, se os avisos chegam na hora e se está no silencioso. */
class Aparelho(private val contexto: Context) {
    var postos by mutableStateOf(emptySet<WidgetDoApp>())
        private set

    /** A tela inicial deste celular não aceita que o app peça: tem que ser à mão. */
    var soAMao by mutableStateOf(false)
        private set
    var avisaNaHora by mutableStateOf(true)
        private set
    var mudo by mutableStateOf(false)
        private set

    private val widgets get() = AppWidgetManager.getInstance(contexto)
    private val podeAvisar get() = NotificationManagerCompat.from(contexto).areNotificationsEnabled()
    private fun receptor(w: WidgetDoApp) = ComponentName(contexto, w.receptor)

    internal fun conferir() {
        postos = WidgetDoApp.entries.filterTo(mutableSetOf()) { widgets.getAppWidgetIds(receptor(it)).isNotEmpty() }
        val semTravaDeBateria = contexto.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(contexto.packageName)
        avisaNaHora = podeAvisar && semTravaDeBateria
        mudo = contexto.getSystemService(AudioManager::class.java).ringerMode != AudioManager.RINGER_MODE_NORMAL
    }

    fun porWidget(w: WidgetDoApp) {
        soAMao = !(widgets.isRequestPinAppWidgetSupported && widgets.requestPinAppWidget(receptor(w), null, null))
    }

    /** Falta a permissão ou a bateria solta; o que faltar primeiro abre. */
    // A Play Store restringe o pedido da bateria; o app é instalado direto e entrega mensagem de pessoa para pessoa.
    @SuppressLint("BatteryLife")
    fun ligarAvisos() = contexto.startActivity(
        if (!podeAvisar) Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, contexto.packageName)
        else Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${contexto.packageName}")),
    )
}

/** Confere de novo cada vez que a tela volta, porque os pedidos acontecem fora do app, e quando o silencioso muda. */
@Composable
fun lembrarAparelho(): Aparelho {
    val contexto = LocalContext.current
    val aparelho = remember(contexto) { Aparelho(contexto) }
    LifecycleResumeEffect(aparelho) {
        aparelho.conferir()
        val ouvinte = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) = aparelho.conferir()
        }
        val quando = IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION)
        ContextCompat.registerReceiver(contexto, ouvinte, quando, ContextCompat.RECEIVER_NOT_EXPORTED)
        onPauseOrDispose { contexto.unregisterReceiver(ouvinte) }
    }
    return aparelho
}
