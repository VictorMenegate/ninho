package com.victormenegate.ninho

import com.victormenegate.ninho.datas.Data
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DataTest {
    private fun data(dia: String, todoAno: Boolean) = Data("x", "x", LocalDate.parse(dia), todoAno, "coracao", "ana")

    @Test fun `hoje conta como zero dias`() =
        assertEquals(0, data("2020-12-23", true).faltam(LocalDate.parse("2026-12-23")))

    @Test fun `a que passou neste ano vai para o proximo`() =
        assertEquals(364, data("2020-12-22", true).faltam(LocalDate.parse("2026-12-23")))

    @Test fun `29 de fevereiro cai no 28 e volta ao 29 no bissexto`() {
        assertEquals(LocalDate.parse("2027-02-28"), data("2024-02-29", true).proxima(LocalDate.parse("2026-12-23")))
        assertEquals(LocalDate.parse("2028-02-29"), data("2024-02-29", true).proxima(LocalDate.parse("2027-12-23")))
    }

    @Test fun `a que nao se repete some depois do dia`() =
        assertNull(data("2026-12-22", false).faltam(LocalDate.parse("2026-12-23")))
}
