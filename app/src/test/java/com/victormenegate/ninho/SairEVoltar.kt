package com.victormenegate.ninho

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.ComposeContentTestRule

/** Desmonta a tela e monta de novo só com o que ela mandou guardar, com o relógio parado das fotos. */
class SairEVoltar(private val tela: ComposeContentTestRule) {
    private var aberta by mutableStateOf(true)

    @Composable
    fun Guardando(conteudo: @Composable () -> Unit) {
        val guardado = rememberSaveableStateHolder()
        if (aberta) guardado.SaveableStateProvider("tela") { conteudo() }
    }

    /** [fora] acontece com a tela fechada. */
    fun agora(fora: () -> Unit = {}) {
        for (estado in listOf(false, true)) {
            if (estado) fora()
            aberta = estado
            // Sem isto a escrita só chegaria à tela depois de o relógio andar.
            tela.waitForIdle()
            tela.mainClock.advanceTimeBy(100)
        }
    }
}
