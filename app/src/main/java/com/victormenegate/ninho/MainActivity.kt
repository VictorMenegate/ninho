package com.victormenegate.ninho

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.victormenegate.ninho.aviso.buscarAssimQueDer
import com.victormenegate.ninho.filhote.casa.Saudade
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.tela.App
import com.victormenegate.ninho.tela.aquecer
import com.victormenegate.ninho.tela.pecas.Musica
import com.victormenegate.ninho.tela.pecas.Sons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    /** Tela pedida por um aviso, widget ou atalho; o app consome assim que puder abrir. */
    private var pedida by mutableStateOf<Rota?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        virarOuNao()
        // O app é sempre claro: o automático poria hora e bateria brancas no papel com o celular no modo escuro.
        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT).let { enableEdgeToEdge(it, it) }
        Sons.preparar(this)
        Musica.preparar(this)
        lifecycleScope.launch(Dispatchers.Default) { aquecer(applicationContext) }
        if (savedInstanceState == null) pedida = rotaDe(intent)
        setContent { App(pedida) { pedida = null } }
    }

    /** Dobrar, abrir ou dividir a tela não recria nada: quem redesenha é o Compose, e o que estava no meio continua. */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        virarOuNao()
    }

    /** Celular fica em pé. Numa tela grande o app gira junto: preso em pé, o Android o mostraria entre duas tarjas. */
    private fun virarOuNao() {
        // A medida do aparelho, e não a da janela, que com as tarjas já vem encolhida.
        val grande = Resources.getSystem().configuration.smallestScreenWidthDp >= TELA_GRANDE
        requestedOrientation = if (grande) ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        rotaDe(intent)?.let { pedida = it }
    }

    override fun onStart() {
        super.onStart()
        Nuvem.acordar()
        naFrente = true
        Saudade.veioParaFrente(this)
    }

    override fun onResume() {
        super.onResume()
        Musica.veioParaFrente()
        Sons.veioParaFrente()
    }

    override fun onPause() {
        super.onPause()
        Sons.foiParaTras()
        Musica.foiParaTras()
    }

    override fun onUserInteraction() = Sons.dedoNaTela()

    override fun onStop() {
        super.onStop()
        naFrente = false
        Nuvem.foiParaTras()
        Saudade.foiParaTras(this)
        // O que a pessoa fez aqui dentro (cuidar, vestir, marcar data) aparece logo nos widgets dela.
        buscarAssimQueDer(this)
    }

    private fun rotaDe(intent: Intent) = Rota.de(intent.getStringExtra(TELA))

    companion object {
        private const val TELA = "tela"
        private const val TELA_GRANDE = 600

        @Volatile var naFrente = false
            private set

        fun abrir(c: Context, rota: Rota): Intent = Intent(c, MainActivity::class.java)
            // Ação própria por tela: sem ela, dois avisos dividiriam o mesmo PendingIntent.
            .setAction("ninho.${rota.name}")
            .putExtra(TELA, rota.id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
