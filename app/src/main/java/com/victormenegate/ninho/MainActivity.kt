package com.victormenegate.ninho

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.victormenegate.ninho.tela.App
import com.victormenegate.ninho.tela.TemaNinho

class MainActivity : ComponentActivity() {
    private var desenhando by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        desenhando = savedInstanceState?.getBoolean(DESENHAR) ?: intent.getBooleanExtra(DESENHAR, false)
        setContent { TemaNinho { App(desenhando) { desenhando = it } } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasExtra(DESENHAR)) desenhando = intent.getBooleanExtra(DESENHAR, false)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(DESENHAR, desenhando)
    }

    override fun onStart() {
        super.onStart()
        naFrente = true
    }

    override fun onStop() {
        super.onStop()
        naFrente = false
    }

    companion object {
        private const val DESENHAR = "desenhar"

        @Volatile var naFrente = false
            private set

        fun abrir(c: Context, desenhar: Boolean): Intent = Intent(c, MainActivity::class.java)
            // Ação própria: sem ela, widget e notificação dividiriam o mesmo PendingIntent.
            .setAction(if (desenhar) "ninho.DESENHAR" else "ninho.VER")
            .putExtra(DESENHAR, desenhar)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
