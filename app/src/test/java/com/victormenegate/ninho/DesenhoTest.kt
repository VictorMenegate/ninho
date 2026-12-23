package com.victormenegate.ninho

import com.victormenegate.ninho.desenho.Traco
import com.victormenegate.ninho.desenho.lerTracos
import com.victormenegate.ninho.desenho.paraTexto
import org.junit.Assert.assertEquals
import org.junit.Test

class DesenhoTest {
    private val tracos = listOf(
        Traco(0xFFE8655A.toInt(), 14, listOf(0, 0, 500, 320, 1000, 1000)),
        Traco(0x801D3B40.toInt(), 40, listOf(12, 900)),
    )

    @Test fun vaiEVolta() = assertEquals(tracos, lerTracos(tracos.paraTexto()))

    @Test fun formatoNaoMuda() = assertEquals("ffe8655a|14|0 0 500 320 1000 1000", tracos.take(1).paraTexto())

    @Test fun pulaLinhaEstragada() {
        val ruins = listOf("", "x", "zz|1|1 2", "ff000000|0|1 2", "ff000000|3|1", "ff000000|3|1 a", "ff000000|3|")
        assertEquals(tracos, lerTracos((ruins + tracos.paraTexto() + ruins).joinToString("\n")))
    }
}
