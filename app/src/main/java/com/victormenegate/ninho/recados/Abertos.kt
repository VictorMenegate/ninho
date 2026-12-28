package com.victormenegate.ninho.recados

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.victormenegate.ninho.nuvem.Sessao
import kotlinx.coroutines.CancellationException

internal fun notas(c: Context): SharedPreferences = c.getSharedPreferences("recados", Context.MODE_PRIVATE)

/**
 * Os bilhetes que a pessoa já abriu neste aparelho e o servidor ainda não sabe. Ficam guardados até ele confirmar:
 * o que foi lido sem internet não pode voltar como novo.
 */
class Abertos(private val notas: SharedPreferences, private val chave: String, private val marcar: suspend (String) -> Unit) {
    var ids by mutableStateOf(notas.getStringSet(chave, null).orEmpty().toSet())
        private set

    fun abrir(recado: Recado) = guardar(ids + recado.id)

    /** Esquece os que o servidor já confirmou e conta os outros a ele. */
    suspend fun acertar(bilhetes: List<Recado>) {
        guardar(ids - bilhetes.filter { it.visto }.map { it.id }.toSet())
        for (b in bilhetes) if (b.id in ids) try {
            marcar(b.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("Recados", "marcando recado", e)
        }
    }

    private fun guardar(novos: Set<String>) {
        if (novos == ids) return
        ids = novos
        notas.edit { putStringSet(chave, novos) }
    }
}

/** Tenta de novo a cada bilhete aberto e sempre que o app volta para a frente. */
@Composable
fun lembrarAbertos(s: Sessao.Juntos, bilhetes: List<Recado>, marcar: suspend (String) -> Unit = ::marcarVisto): Abertos {
    val contexto = LocalContext.current
    val ciclo = LocalLifecycleOwner.current.lifecycle
    val abertos = remember(s.casalId, s.uid) { Abertos(notas(contexto), "abertos/${s.casalId}/${s.uid}", marcar) }
    LaunchedEffect(abertos, abertos.ids, bilhetes, ciclo) {
        ciclo.repeatOnLifecycle(Lifecycle.State.STARTED) { abertos.acertar(bilhetes) }
    }
    return abertos
}

/** O que a outra pessoa mandou e ainda está no envelope. */
fun List<Recado>.fechados(s: Sessao.Juntos, abertos: Set<String>): List<Recado> =
    filter { it.autor == s.outroUid && !it.visto && it.id !in abertos }
