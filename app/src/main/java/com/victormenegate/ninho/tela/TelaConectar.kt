package com.victormenegate.ninho.tela

import android.content.Intent
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.victormenegate.ninho.nuvem.FalhaDeConvite
import com.victormenegate.ninho.nuvem.Nuvem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TelaConectar() {
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    var meuCodigo by rememberSaveable { mutableStateOf<String?>(null) }
    var expiraEm by rememberSaveable { mutableLongStateOf(0L) }
    var digitado by rememberSaveable { mutableStateOf("") }
    var erro by remember { mutableStateOf<String?>(null) }
    var ocupado by remember { mutableStateOf(false) }
    var agora by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(expiraEm) {
        while (agora < expiraEm) {
            delay(1_000)
            agora = System.currentTimeMillis()
        }
    }

    fun tentar(acao: suspend () -> Unit) = escopo.launch {
        ocupado = true
        erro = null
        try {
            acao()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FalhaDeConvite) {
            erro = when (e.motivo) {
                "proprio-codigo" -> "Esse código é seu. Quem digita é a outra pessoa."
                "muitas-tentativas" -> "Muitas tentativas. Espere uma hora."
                "ja-tem-casal" -> "Você já está em um casal."
                else -> "Código errado ou vencido. Peça um novo."
            }
        } catch (e: Exception) {
            Log.w("TelaConectar", "convite", e)
            erro = "Sem resposta do servidor. Tente de novo."
        } finally {
            ocupado = false
        }
    }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Conectar vocês dois", style = MaterialTheme.typography.headlineSmall)

        Surface(shape = MaterialTheme.shapes.large, color = Mel) {
            Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val codigo = meuCodigo?.takeIf { agora < expiraEm }
                Text("Mande seu código", style = MaterialTheme.typography.titleMedium, color = Tinta)
                if (codigo != null) {
                    val falta = (expiraEm - agora) / 1000
                    Text(
                        "${codigo.take(3)} ${codigo.drop(3)}",
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 52.sp, lineHeight = 56.sp),
                        color = Tinta,
                    )
                    Text("Vale por %d:%02d".format(falta / 60, falta % 60), color = Tinta)
                }
                val cores = ButtonDefaults.buttonColors(containerColor = Tinta, disabledContainerColor = Tinta, disabledContentColor = Nevoa)
                Button(
                    onClick = {
                        if (codigo == null) tentar {
                            val c = Nuvem.criarConvite()
                            agora = System.currentTimeMillis()
                            meuCodigo = c.codigo
                            expiraEm = c.expiraEm
                        } else {
                            val texto = Intent(Intent.ACTION_SEND).setType("text/plain")
                                .putExtra(Intent.EXTRA_TEXT, "Meu código no Ninho é $codigo. Vale por 10 minutos.")
                            contexto.startActivity(Intent.createChooser(texto, null))
                        }
                    },
                    Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    enabled = !ocupado,
                    colors = cores,
                ) { Text(if (codigo != null) "Compartilhar" else if (ocupado) "Um instante…" else "Gerar código") }
            }
        }

        Surface(shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Ou digite o que recebeu", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    digitado,
                    { digitado = it.filter(Char::isDigit).take(6) },
                    Modifier.fillMaxWidth(),
                    label = { Text("Código de 6 dígitos") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    textStyle = MaterialTheme.typography.headlineSmall,
                )
                Button(
                    { tentar { Nuvem.aceitarConvite(digitado) } },
                    Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    enabled = digitado.length == 6 && !ocupado,
                ) { Text("Conectar") }
            }
        }

        erro?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Row { TextButton({ escopo.launch { Nuvem.sair(contexto) } }) { Text("Sair da conta") } }
    }
}
