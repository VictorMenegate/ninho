package com.victormenegate.ninho.tela

import android.util.Log
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.victormenegate.ninho.BuildConfig
import com.victormenegate.ninho.R
import com.victormenegate.ninho.nuvem.Nuvem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun TelaEntrar() {
    val tela = LocalActivity.current
    // Fundo escuro: os ícones da barra de status precisam ficar claros só aqui.
    DisposableEffect(tela) {
        val barra = tela?.window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        barra?.isAppearanceLightStatusBars = false
        onDispose { barra?.isAppearanceLightStatusBars = true }
    }
    val escopo = rememberCoroutineScope()
    var ocupado by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }

    fun tentar(acao: suspend () -> Unit) = escopo.launch {
        ocupado = true
        erro = null
        try {
            acao()
        } catch (e: CancellationException) {
            throw e
        } catch (_: GetCredentialCancellationException) {
        } catch (e: Exception) {
            Log.w("TelaEntrar", "entrando", e)
            erro = "Não deu para entrar. Confira a internet e tente de novo."
        } finally {
            ocupado = false
        }
    }

    Column(
        Modifier.fillMaxSize().background(paleta.forte.face).safeDrawingPadding().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))
        Image(painterResource(R.drawable.filhote), null, Modifier.size(280.dp))
        Text("Ninho", style = MaterialTheme.typography.displaySmall, color = Color.White)
        Text("Um cantinho só de vocês dois.", style = MaterialTheme.typography.bodyLarge, color = Color.White)
        Spacer(Modifier.weight(1f))
        erro?.let { Text(it, Modifier.padding(bottom = 12.dp), color = Color.White) }

        val cores = ButtonDefaults.buttonColors(containerColor = Mel.face, contentColor = Mel.texto)
        if (BuildConfig.EMULADOR) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (nome in listOf("Ana", "Beto")) {
                    Button({ tentar { Nuvem.entrarDeTeste(nome) } }, Modifier.weight(1f).heightIn(min = 56.dp), !ocupado, colors = cores) {
                        Text("Sou $nome")
                    }
                }
            }
        } else {
            Button(
                { tela?.let { tentar { Nuvem.entrar(it) } } },
                Modifier.fillMaxWidth().heightIn(min = 56.dp),
                !ocupado,
                colors = cores,
            ) { Text(if (ocupado) "Entrando…" else "Entrar com o Google") }
        }
    }
}
