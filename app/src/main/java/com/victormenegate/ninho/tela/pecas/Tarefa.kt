package com.victormenegate.ninho.tela.pecas

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.victormenegate.ninho.nuvem.FalhaDeRegra
import com.victormenegate.ninho.nuvem.SemResposta
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Com a internet funcionando, culpá-la faria a pessoa procurar defeito onde não tem. */
internal fun porQueNaoFoi(e: Exception) = if (e is SemResposta) "Sem resposta. Tente de novo." else "Sem internet. Tente de novo."

/** Uma chamada ao servidor por vez, com o que a tela precisa mostrar enquanto isso. */
class Tarefa(private val escopo: CoroutineScope) {
    var ocupada by mutableStateOf(false)
        private set
    var erro by mutableStateOf<String?>(null)

    /** [explicar] traduz o motivo do servidor; `null` cai na frase geral. */
    fun fazer(explicar: (String) -> String? = { null }, acao: suspend () -> Unit) {
        if (ocupada) return
        ocupada = true
        erro = null
        escopo.launch {
            try {
                acao()
            } catch (e: CancellationException) {
                throw e
            } catch (e: FalhaDeRegra) {
                erro = explicar(e.motivo) ?: explicarGeral(e.motivo)
            } catch (e: Exception) {
                Log.w("Tarefa", "chamando o servidor", e)
                erro = porQueNaoFoi(e)
            } finally {
                ocupada = false
            }
        }
    }

    private fun explicarGeral(motivo: String) = when (motivo) {
        "sem-ossinhos" -> "Faltam ossinhos."
        "muito-cedo" -> "Espere um pouquinho."
        else -> "Não deu. Tente de novo."
    }
}

@Composable
fun lembrarTarefa(): Tarefa {
    val escopo = rememberCoroutineScope()
    return remember { Tarefa(escopo) }
}
