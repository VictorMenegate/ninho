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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.victormenegate.ninho.BuildConfig
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.FolhaDeBaixo
import com.victormenegate.ninho.versao.Atualizador

/** [DEMORAM]: ligados, mas o Android segura para poupar bateria. */
enum class Avisos { DESLIGADOS, DEMORAM, NA_HORA }

/** O que só o aparelho sabe: os widgets que já estão na tela inicial, como os avisos chegam e se está no silencioso. */
class Aparelho(private val contexto: Context, private val naLoja: Boolean = BuildConfig.LOJA) {
    var postos by mutableStateOf(emptySet<WidgetDoApp>())
        private set

    /** A tela inicial deste celular não aceita que o app peça: tem que ser à mão. */
    var soAMao by mutableStateOf(false)
        private set
    var avisos by mutableStateOf(Avisos.NA_HORA)
        private set

    /** A janela do sistema sobre bateria assusta se vier do nada: antes dela, a [FolhaDaBateria] diz para quê. */
    var explicando by mutableStateOf(false)
        internal set
    var mudo by mutableStateOf(false)
        private set
    var atualizaSozinho by mutableStateOf<Boolean?>(null)
        private set

    private val widgets get() = AppWidgetManager.getInstance(contexto)
    private fun receptor(w: WidgetDoApp) = ComponentName(contexto, w.receptor)

    internal fun conferir() {
        postos = WidgetDoApp.entries.filterTo(mutableSetOf()) { widgets.getAppWidgetIds(receptor(it)).isNotEmpty() }
        val solto = contexto.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(contexto.packageName)
        avisos = if (!NotificationManagerCompat.from(contexto).areNotificationsEnabled()) Avisos.DESLIGADOS else if (solto) Avisos.NA_HORA else Avisos.DEMORAM
        mudo = contexto.getSystemService(AudioManager::class.java).ringerMode != AudioManager.RINGER_MODE_NORMAL
        atualizaSozinho = if (Atualizador.existe) Atualizador.permitido(contexto) else null
    }

    fun porWidget(w: WidgetDoApp) {
        soAMao = !(widgets.isRequestPinAppWidgetSupported && widgets.requestPinAppWidget(receptor(w), null, null))
    }

    /** Abre o que falta para eles chegarem. */
    fun ligarAvisos() {
        if (avisos == Avisos.DEMORAM) explicando = true
        else contexto.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, contexto.packageName))
    }

    // A loja não aceita o pedido direto: de lá, a pessoa muda na página do app.
    @SuppressLint("BatteryLife")
    fun soltarBateria() {
        explicando = false
        val onde = if (naLoja) Settings.ACTION_APPLICATION_DETAILS_SETTINGS else Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
        contexto.startActivity(Intent(onde, Uri.parse("package:${contexto.packageName}")))
    }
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

@Composable
fun FolhaDaBateria(aparelho: Aparelho) {
    if (aparelho.explicando) FolhaDeBaixo({ aparelho.explicando = false }, "Para chegar na hora") {
        BateriaConteudo(aoPermitir = aparelho::soltarBateria)
    }
}

@Composable
fun BateriaConteudo(naLoja: Boolean = BuildConfig.LOJA, aoPermitir: () -> Unit) = Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
    // Deitado, ele deixa vazia a metade de cima do quadro.
    FilhoteAnimado(Animacao.DORMINDO, Modifier.height(130.dp).wrapContentSize(Alignment.BottomCenter, unbounded = true).size(220.dp))
    Text(if (naLoja) "Toque em Bateria e deixe o Ninho sem restrição." else "Deixe o Ninho acordado para avisar.", textAlign = TextAlign.Center)
    BotaoGordo(if (naLoja) "Abrir" else "Permitir", aoPermitir, Modifier.fillMaxWidth().padding(top = 14.dp), Mel)
}
