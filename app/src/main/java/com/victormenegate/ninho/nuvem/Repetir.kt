package com.victormenegate.ninho.nuvem

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Sem resposta, não dá para saber se o servidor chegou a fazer. Quem tenta de novo logo depois manda o mesmo id,
 * e o servidor devolve a resposta da primeira vez em vez de cobrar outra.
 */
class Repetir(private val agora: () -> Long = System::currentTimeMillis) {
    private data class SemResposta(val id: String, val em: Long)

    private val pendentes = ConcurrentHashMap<String, SemResposta>()

    /** [chave] diz o que é a mesma coisa: dois biscoitos são, um biscoito e um bolo não. */
    suspend fun <T> com(chave: String, chamar: suspend (id: String) -> T): T {
        val id = pendentes.remove(chave)?.takeIf { agora() - it.em < VALE }?.id ?: UUID.randomUUID().toString()
        try {
            return chamar(id)
        } catch (e: TimeoutCancellationException) {
            pendentes[chave] = SemResposta(id, agora())
            throw e
        } catch (e: CancellationException) {
            // Quem saiu da tela não está tentando de novo: o próximo toque é outra vontade.
            throw e
        } catch (e: FalhaDeRegra) {
            throw e
        } catch (e: Exception) {
            pendentes[chave] = SemResposta(id, agora())
            throw e
        }
    }

    private companion object {
        const val VALE = 2 * 60_000L
    }
}
