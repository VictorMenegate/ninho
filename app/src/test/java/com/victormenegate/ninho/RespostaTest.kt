package com.victormenegate.ninho

import com.victormenegate.ninho.nuvem.FalhaDeRegra
import com.victormenegate.ninho.nuvem.respostaDe
import com.victormenegate.ninho.tela.pecas.porQueNaoFoi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException

class RespostaTest {
    private val chamada = mapOf("de" to "ana", "funcao" to "cuidar", "dados" to emptyMap<String, Any>())

    @Test
    fun `sem resposta ainda, continua esperando`() = assertNull(respostaDe(chamada))

    @Test
    fun `a resposta vale mesmo vazia`() {
        assertEquals(mapOf("xp" to 5L), respostaDe(chamada + ("resposta" to mapOf("xp" to 5L))))
        assertEquals(emptyMap<String, Any>(), respostaDe(chamada + ("resposta" to emptyMap<String, Any>())))
    }

    @Test
    fun `regra que nao deixa traz o motivo, e defeito do servidor conta como falta de resposta`() {
        assertEquals("cheio", assertThrows(FalhaDeRegra::class.java) { respostaDe(chamada + ("erro" to "cheio")) }.motivo)
        assertThrows(IOException::class.java) { respostaDe(chamada + ("erro" to "servidor")) }
    }

    @Test
    fun `quem nao respondeu nao leva a culpa para a internet`() {
        val doServidor = assertThrows(IOException::class.java) { respostaDe(chamada + ("erro" to "servidor")) }
        assertEquals("Sem resposta. Tente de novo.", porQueNaoFoi(doServidor))
        assertEquals("Sem internet. Tente de novo.", porQueNaoFoi(IOException()))
    }
}
