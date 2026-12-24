package com.victormenegate.ninho.tela

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.victormenegate.ninho.nuvem.Sessao
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onEach

/** O último valor de cada escuta, só na memória. */
object Ultimos {
    private class Valor(val valor: Any?)

    private val valores = ConcurrentHashMap<String, Valor>()

    fun guardar(chave: String, valor: Any?) { valores[chave] = Valor(valor) }

    @Suppress("UNCHECKED_CAST")
    fun <T> ler(chave: String, vazio: T): T = valores[chave]?.let { it.valor as T } ?: vazio

    fun esquecer() = valores.clear()
}

/**
 * Ouve o banco enquanto a tela está à vista. Quem volta começa com o que já tinha visto em vez de [vazio],
 * e a tela não pisca até a escuta responder de novo. O [nome] é um por consulta.
 */
@Composable
fun <T> aoVivo(s: Sessao.Juntos, nome: String, vazio: T, fluxo: () -> Flow<T>): State<T> {
    val chave = "${s.casalId}/${s.uid}/$nome"
    // Sem o `key`, mudar de consulta deixaria o valor da anterior até a nova responder.
    return key(chave) {
        remember { fluxo().onEach { Ultimos.guardar(chave, it) } }
            .collectAsStateWithLifecycle(remember { Ultimos.ler(chave, vazio) })
    }
}
