package com.victormenegate.ninho

import com.victormenegate.ninho.datas.Data
import com.victormenegate.ninho.datas.lembretesDeHoje
import com.victormenegate.ninho.datas.proximasNove
import java.time.LocalDate
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class LembretesTest {
    private val hoje = LocalDate.parse("2026-12-23")
    private fun data(id: String, dia: String, todoAno: Boolean = true) =
        Data(id, id, LocalDate.parse(dia), todoAno, "coracao", "ana")

    @Test fun `avisa sete dias antes, um antes e no dia, do mais perto`() {
        val datas = listOf(
            data("semana", "2020-12-30"), data("amanha", "2020-12-24"), data("hoje", "2020-12-23"),
            data("seis", "2020-12-29"), data("dois", "2020-12-25"), data("passou", "2026-12-22", todoAno = false),
        )
        assertEquals(listOf("hoje é hoje!", "Amanhã: amanha", "semana em 7 dias"), lembretesDeHoje(datas, hoje).map { it.frase })
    }

    @Test fun `o mesmo aviso nao sai duas vezes, mas volta no ano que vem`() {
        val datas = listOf(data("a", "2020-12-23"))
        val saiu = lembretesDeHoje(datas, hoje).map { it.chave }.toSet()
        assertEquals(emptyList<Any>(), lembretesDeHoje(datas, hoje, saiu))
        assertEquals(1, lembretesDeHoje(datas, hoje.plusYears(1), saiu).size)
    }

    @Test fun `as nove de hoje ou de amanha`() {
        fun nove(agora: String) = proximasNove(ZonedDateTime.parse(agora)).toString()
        assertEquals("2026-12-23T09:00-03:00", nove("2026-12-23T07:00:00-03:00"))
        assertEquals("2026-12-24T09:00-03:00", nove("2026-12-23T09:00:00-03:00"))
    }
}
