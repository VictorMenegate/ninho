package com.victormenegate.ninho.tela

import android.Manifest
import android.os.Build
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.victormenegate.ninho.aviso.buscarDeHoraEmHora
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao

@Composable
fun App(desenhando: Boolean, mudarDesenhando: (Boolean) -> Unit) {
    val fluxo = remember { Nuvem.sessao() }
    val sessao by fluxo.collectAsStateWithLifecycle(Sessao.Carregando)

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        when (val s = sessao) {
            Sessao.Carregando -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            Sessao.Fora -> TelaEntrar()
            is Sessao.SemCasal -> TelaConectar()
            is Sessao.Juntos -> {
                PrepararAvisos(s)
                if (desenhando) {
                    BackHandler { mudarDesenhando(false) }
                    TelaDesenhar(s) { mudarDesenhando(false) }
                } else {
                    TelaCasa(s) { mudarDesenhando(true) }
                }
            }
        }
    }
}

@Composable
private fun PrepararAvisos(s: Sessao.Juntos) {
    val contexto = LocalContext.current
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(s.uid) {
        if (Build.VERSION.SDK_INT >= 33) pedir.launch(Manifest.permission.POST_NOTIFICATIONS)
        buscarDeHoraEmHora(contexto)
        runCatching { Nuvem.pedirRegistro() }.onFailure { Log.w("App", "registrando aparelho", it) }
    }
}
