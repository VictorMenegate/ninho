package com.victormenegate.ninho

import com.victormenegate.ninho.datas.Data
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DataTest {
    private fun data(dia: String, todoAno: Boolean, icone: String = "coracao") = Data("x", "x", LocalDate.parse(dia), todoAno, icone, "ana")

    @Test fun `hoje conta como zero dias`() =
        assertEquals(0, data("2020-12-23", true).faltam(LocalDate.parse("2026-12-23")))

    @Test fun `a que passou neste ano vai para o proximo`() =
        assertEquals(364, data("2020-12-22", true).faltam(LocalDate.parse("2026-12-23")))

    @Test fun `29 de fevereiro cai no 28 e volta ao 29 no bissexto`() {
        assertEquals(LocalDate.parse("2027-02-28"), data("2024-02-29", true).proxima(LocalDate.parse("2026-12-23")))
        assertEquals(LocalDate.parse("2028-02-29"), data("2024-02-29", true).proxima(LocalDate.parse("2027-12-23")))
    }

    @Test fun `namoro diz quantos anos faz na proxima vez`() {
        val hoje = LocalDate.parse("2026-12-23")
        assertEquals(4, data("2023-05-14", true).anos(hoje))
        assertEquals(3, data("2023-12-23", true).anos(hoje))
        assertNull("ainda nao fez um ano", data("2026-12-23", true).anos(hoje))
        assertNull("so conta o que se repete", data("2020-12-25", false).anos(hoje))
        assertNull("Natal nao faz anos", data("2020-12-25", true, "presente").anos(hoje))
    }

    @Test fun `a que nao se repete some depois do dia`() =
        assertNull(data("2026-12-22", false).faltam(LocalDate.parse("2026-12-23")))
}
