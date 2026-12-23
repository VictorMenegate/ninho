package com.victormenegate.ninho

import com.victormenegate.ninho.desenho.Carimbo
import com.victormenegate.ninho.desenho.LADO
import com.victormenegate.ninho.desenho.Rascunho
import com.victormenegate.ninho.desenho.lerTracos
import com.victormenegate.ninho.desenho.paraTexto
import com.victormenegate.ninho.desenho.tracos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CarimboTest {
    @Test fun `carimbo na quina sai inteiro e no formato de sempre`() {
        for (c in Carimbo.entries) {
            val tracos = c.tracos(0, LADO, 100, -1)
            assertEquals(tracos, lerTracos(tracos.paraTexto()))
            assertTrue(tracos.all { t -> t.pontos.all { it in 0..LADO } })
        }
    }

    @Test fun `desfazer tira o carimbo inteiro`() {
        val r = Rascunho()
        r.marcar()
        r.tracos.addAll(Carimbo.PATA.tracos(500, 500, 100, -1))
        r.desfazer()
        assertTrue(r.tracos.isEmpty())
    }
}
