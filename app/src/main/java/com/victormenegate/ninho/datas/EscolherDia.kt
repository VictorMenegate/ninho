package com.victormenegate.ninho.datas

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val BR = Locale.forLanguageTag("pt-BR")

/** "25 de dezembro", com o ano quando ele faz diferença. */
fun LocalDate.porExtenso(hoje: LocalDate? = null): String =
    format(DateTimeFormatter.ofPattern(if (hoje != null && year == hoje.year) "d 'de' MMMM" else "d 'de' MMMM 'de' yyyy", BR))

/** "25 dez" */
fun LocalDate.curto(): String = format(DateTimeFormatter.ofPattern("d MMM", BR)).removeSuffix(".")

/** "segunda", sem o "feira". */
fun LocalDate.diaDaSemana(): String = format(DateTimeFormatter.ofPattern("EEEE", BR)).substringBefore('-')

private const val MS_POR_DIA = 86_400_000L

/** Sem [inicial], abre no mês de agora com nada marcado. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EscolherDia(inicial: LocalDate?, aoEscolher: (LocalDate) -> Unit, aoFechar: () -> Unit) {
    // O DatePicker conta em UTC: dia inteiro, sem fuso.
    val estado = rememberDatePickerState(initialSelectedDateMillis = inicial?.let { it.toEpochDay() * MS_POR_DIA })
    val cores = DatePickerDefaults.colors(containerColor = Color.White, selectedDayContainerColor = paleta.forte.face)
    DatePickerDialog(
        onDismissRequest = aoFechar,
        confirmButton = {
            BotaoTexto("Pronto", {
                estado.selectedDateMillis?.let { aoEscolher(LocalDate.ofEpochDay(it / MS_POR_DIA)) }
                aoFechar()
            })
        },
        dismissButton = { BotaoTexto("Voltar", aoFechar, cor = paleta.tintaFraca) },
        colors = cores,
    ) { DatePicker(estado, title = null, headline = null, showModeToggle = false, colors = cores) }
}
