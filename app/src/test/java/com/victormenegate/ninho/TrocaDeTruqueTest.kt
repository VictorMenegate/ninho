package com.victormenegate.ninho

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.arte.PontoDaBoca
import org.junit.Assert.assertEquals
import org.junit.Test

/** No show o próximo truque entra por cima do que ele ainda está fazendo, e a cabeça não pode saltar. */
class TrocaDeTruqueTest : Fotos() {
    private var animacao by mutableStateOf(Animacao.PARADO)
    private var vez by mutableIntStateOf(0)
    private val boca = PontoDaBoca()

    private fun atuar(a: Animacao) {
        animacao = a
        vez++
        Snapshot.sendApplyNotifications()
    }

    /** O maior passo da boca entre dois quadros durante [ms], em fração do quadro. */
    private fun maiorPasso(ms: Int): Float {
        var maior = 0f
        repeat(ms / 16) {
            val antes = boca.onde
            tela.mainClock.advanceTimeByFrame()
            maior = maxOf(maior, (boca.onde - antes).getDistance())
        }
        return maior
    }

    private fun descansar() {
        atuar(Animacao.PARADO)
        tela.mainClock.advanceTimeBy(800)
    }

    @Test fun `um truque no meio do outro nao da salto`() {
        val truques = listOf(Animacao.SENTAR, Animacao.PATA, Animacao.LATIR, Animacao.DEITAR, Animacao.ROLAR)
        montar { FilhoteAnimado(animacao, Modifier.size(300.dp), vez = vez, boca = boca) }
        tela.mainClock.advanceTimeBy(300)
        /** Sozinho, sentar já é o mais ligeiro: ele se levanta de lado e volta. */
        val sozinho = (truques + Animacao.INCLINAR).associateWith { a ->
            atuar(a)
            maiorPasso(4_200).also { descansar() }
        }
        val fora = truques.flatMap { de ->
            (truques + Animacao.INCLINAR).flatMap { para ->
                // Antes, durante e depois de cada virada de corpo.
                listOf(120L, 260L, 420L, 700L, 1_100L, 1_800L).mapNotNull { quando ->
                    atuar(de)
                    tela.mainClock.advanceTimeBy(quando)
                    atuar(para)
                    val passo = maiorPasso(1_000).also { descansar() }
                    val limite = maxOf(.05f, sozinho.getValue(de), sozinho.getValue(para)) * 1.2f
                    "$de para $para em $quando ms: $passo".takeIf { passo > limite }
                }
            }
        }
        assertEquals(emptyList<String>(), fora)
    }
}
