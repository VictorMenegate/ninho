package com.victormenegate.ninho

import com.victormenegate.ninho.nuvem.FalhaDeRegra
import com.victormenegate.ninho.nuvem.Repetir
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.io.IOException

class RepetirTest {
    private var agora = 0L
    private val repetir = Repetir { agora }

    private fun chamar(chave: String = "comprar biscoito", falha: Exception? = null): String = runBlocking {
        var usado = ""
        runCatching { repetir.com(chave) { usado = it; if (falha != null) throw falha } }
        usado
    }

    @Test
    fun `sem resposta, a mesma coisa vai com o mesmo id`() {
        val primeiro = chamar(falha = IOException())
        assertNotEquals(primeiro, chamar("comprar bolo"))
        assertEquals(primeiro, chamar(falha = IOException()))
        assertEquals(primeiro, chamar())
        assertNotEquals(primeiro, chamar())
    }

    @Test
    fun `resposta, recusa ou desistência gastam o id`() {
        assertNotEquals(chamar(falha = FalhaDeRegra("cheio")), chamar())
        assertNotEquals(chamar(falha = CancellationException()), chamar())
    }

    @Test
    fun `tempo esgotado também é falta de resposta`() = runBlocking {
        var primeiro = ""
        var segundo = ""
        withTimeoutOrNull(20) { repetir.com("banho") { primeiro = it; awaitCancellation() } }
        repetir.com("banho") { segundo = it }
        assertEquals(primeiro, segundo)
    }

    @Test
    fun `muito depois já é outra vontade`() {
        val primeiro = chamar(falha = IOException())
        agora = 2 * 60_000L
        assertNotEquals(primeiro, chamar())
    }
}
