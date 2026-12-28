package com.victormenegate.ninho

import com.victormenegate.ninho.datas.Data
import com.victormenegate.ninho.datas.Epoca
import com.victormenegate.ninho.datas.epocaEm
import com.victormenegate.ninho.datas.pascoa
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EpocaTest {
    private fun dia(texto: String) = LocalDate.parse(texto)

    @Test fun `a Pascoa cai no domingo certo`() {
        val certas = listOf(
            "2024-03-31", "2025-04-20", "2026-04-05", "2027-03-28", "2028-04-16", "2029-04-01", "2030-04-21", "2035-03-25", "2038-04-25", "2049-04-18", "2076-04-19",
        ).map(::dia)
        assertEquals(certas, certas.map { pascoa(it.year) })
    }

    @Test fun `o Carnaval e a terca antes da Quaresma`() {
        assertEquals(listOf("2026-02-17", "2027-02-09", "2028-02-29").map(::dia), (2026..2028).map { Epoca.CARNAVAL.cai(it) })
        assertTrue((2026..2060).all { Epoca.CARNAVAL.cai(it).dayOfWeek == DayOfWeek.TUESDAY })
    }

    @Test fun `cada festa enfeita seis dias antes e o proprio dia`() {
        for (e in Epoca.entries) for (ano in 2026..2030) {
            val festa = e.cai(ano)
            assertEquals("$e $ano", List(7) { e }, (0L..6L).map { epocaEm(festa.minusDays(it)) })
            assertEquals("$e $ano", listOf(false, false), listOf(festa.minusDays(7), festa.plusDays(1)).map { epocaEm(it) == e })
        }
    }

    @Test fun `o ano novo comeca quando o Natal acaba e atravessa o ano`() {
        assertEquals(
            listOf(null, Epoca.NATAL, Epoca.NATAL, Epoca.ANO_NOVO, Epoca.ANO_NOVO, Epoca.ANO_NOVO, null),
            listOf("2026-12-18", "2026-12-19", "2026-12-25", "2026-12-26", "2026-12-31", "2027-01-01", "2027-01-02").map { epocaEm(dia(it)) },
        )
    }

    @Test fun `duas festas nunca caem na mesma semana`() {
        var hoje = dia("2026-01-01")
        while (hoje.year <= 2040) {
            assertTrue("$hoje", Epoca.entries.count { it.faltam(hoje) <= 6 } <= 1)
            hoje = hoje.plusDays(1)
        }
    }

    @Test fun `o aniversario do namoro vale mais que a festa do calendario`() {
        fun namoro(icone: String = "coracao", desde: String = "2020-12-28", todoAno: Boolean = true) = listOf(Data("d", "Nosso namoro", dia(desde), todoAno, icone, "ana"))
        assertEquals(Epoca.NAMORADOS, epocaEm(dia("2026-12-23"), namoro()))
        assertEquals(Epoca.NAMORADOS, epocaEm(dia("2026-12-28"), namoro("alianca")))
        assertEquals(Epoca.ANO_NOVO, epocaEm(dia("2026-12-29"), namoro()))
        assertEquals(Epoca.NATAL, epocaEm(dia("2026-12-23"), namoro("bolo")))
        assertEquals(Epoca.NATAL, epocaEm(dia("2026-12-23"), namoro(todoAno = false, desde = "2026-12-24")))
        assertEquals(null, epocaEm(dia("2026-08-20"), namoro()))
    }
}
