package com.victormenegate.ninho.filhote.casa

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit

/** Fora por este tempo, ele sente falta. */
private const val SAUDADE_MS = 60 * 60_000L

/** Mais que isto depois de abrir o app, quem aparece na casa veio de outra tela. */
private const val ACABOU_DE_ABRIR_MS = 10_000L

/** Se ele sentiu falta de quem [voltou] agora. [saiu] é quando o app foi para trás pela última vez, nulo se nunca foi. */
internal fun sentiuFalta(saiu: Long?, voltou: Long) = saiu != null && voltou - saiu >= SAUDADE_MS

/** Se é para ele entrar correndo na casa. [abriu] é quando o app abriu e ele sentia falta; nulo se não sentia ou se já veio. */
internal fun vemCorrendo(abriu: Long?, agora: Long) = abriu != null && agora - abriu in 0..ACABOU_DE_ABRIR_MS

/** Quem abre a casa depois de um bom tempo fora é recebido na corrida, uma vez por volta. */
object Saudade {
    internal var relogio: () -> Long = System::currentTimeMillis
    private var abriu by mutableStateOf<Long?>(null)

    val vemCorrendo get() = vemCorrendo(abriu, relogio())

    fun foiParaTras(c: Context) = notas(c).edit { putLong("saiu", relogio()) }

    fun veioParaFrente(c: Context) {
        abriu = relogio().takeIf { sentiuFalta(notas(c).getLong("saiu", 0).takeIf { saiu -> saiu > 0 }, it) }
    }

    fun veio() {
        abriu = null
    }

    private fun notas(c: Context) = c.getSharedPreferences("saudade", Context.MODE_PRIVATE)
}
