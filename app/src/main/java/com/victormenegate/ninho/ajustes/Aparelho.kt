package com.victormenegate.ninho.ajustes

import android.annotation.SuppressLint
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.victormenegate.ninho.widget.ReceptorDoWidget

/** O que ainda falta no aparelho para o desenho chegar na tela inicial e na hora. */
class Aparelho(private val contexto: Context) {
    var semWidget by mutableStateOf(false)
        private set
    var podeAtrasar by mutableStateOf(false)
        private set

    private val widget get() = ComponentName(contexto, ReceptorDoWidget::class.java)

    internal fun conferir() {
        semWidget = AppWidgetManager.getInstance(contexto).getAppWidgetIds(widget).isEmpty()
        podeAtrasar = !contexto.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(contexto.packageName)
    }

    fun porWidget() {
        AppWidgetManager.getInstance(contexto).requestPinAppWidget(widget, null, null)
    }

    // A Play Store restringe este pedido; o app é instalado direto e entrega mensagem de pessoa para pessoa.
    @SuppressLint("BatteryLife")
    fun liberarBateria() = contexto.startActivity(
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${contexto.packageName}")),
    )
}

/** Confere de novo cada vez que a tela volta: os dois pedidos acontecem fora do app. */
@Composable
fun lembrarAparelho(): Aparelho {
    val contexto = LocalContext.current
    val aparelho = remember(contexto) { Aparelho(contexto) }
    LifecycleResumeEffect(aparelho) {
        aparelho.conferir()
        onPauseOrDispose {}
    }
    return aparelho
}
