package com.victormenegate.ninho

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.nuvem.DiasCuidados
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.TemaNinho
import com.victormenegate.ninho.tela.paleta
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Base dos testes que fotografam telas sem emulador. Cada teste chama [foto] uma vez;
 * depois pode mexer em [tela] e chamar [denovo]. As imagens saem em `app/build/fotos`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w411dp-h891dp-xhdpi", application = Application::class)
abstract class Fotos {
    @get:Rule val tela = createComposeRule()

    fun foto(nome: String, cor: Paleta = Paleta.AZUL, depoisMs: Long = 800, conteudo: @Composable () -> Unit) {
        montar(cor, conteudo)
        denovo(nome, depoisMs)
    }

    protected fun montar(cor: Paleta = Paleta.AZUL, conteudo: @Composable () -> Unit) {
        tela.mainClock.autoAdvance = false
        tela.setContent {
            TemaNinho(cor) {
                CompositionLocalProvider(
                    LocalContentColor provides cor.tinta,
                    LocalTextStyle provides MaterialTheme.typography.bodyLarge,
                ) { Box(Modifier.fillMaxSize().background(paleta.fundo)) { conteudo() } }
            }
        }
    }

    fun denovo(nome: String, depoisMs: Long = 400) {
        tela.mainClock.advanceTimeBy(depoisMs)
        tela.onRoot().captureRoboImage("build/fotos/$nome.png")
    }

    companion object {
        /** O casal das fotos: Ana é azul, Beto é roxo. */
        val ana = Sessao.Juntos(
            uid = "ana", casalId = "c", meuNome = "Ana", outroUid = "beto", outroNome = "Beto",
            ossinhos = 42, ossinhosDoOutro = 17, cuidados = DiasCuidados(12, "2026-12-23"),
        )
        val beto = ana.copy(
            uid = "beto", meuNome = "Beto", outroUid = "ana", outroNome = "Ana",
            minhaCor = Paleta.ROXO, corDoOutro = Paleta.AZUL, ossinhos = 17, ossinhosDoOutro = 42,
        )
    }
}

/** Ele no dia de [agora], quando [s] já ganhou [vezes] em cada uma das [acoes]. */
fun Filhote.jaGanhou(s: Sessao.Juntos, agora: Long, vararg acoes: String, vezes: Int = 1): Filhote =
    copy(hoje = Filhote.Hoje(s.diaEm(agora).toString(), mapOf(s.uid to acoes.associateWith { vezes })))
