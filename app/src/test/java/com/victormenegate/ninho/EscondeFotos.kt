package com.victormenegate.ninho

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.brincar.Esconde
import com.victormenegate.ninho.filhote.brincar.EscondeConteudo
import com.victormenegate.ninho.filhote.brincar.Esconderijo
import com.victormenegate.ninho.filhote.brincar.RODADAS_DO_ESCONDE
import com.victormenegate.ninho.filhote.brincar.Recorde
import com.victormenegate.ninho.filhote.brincar.Vez
import com.victormenegate.ninho.filhote.brincar.atraso
import com.victormenegate.ninho.filhote.brincar.avancar
import com.victormenegate.ninho.filhote.brincar.procurar
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Paleta
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config

class EscondeFotos : Fotos() {
    private val agora = 1_800_000_000_000
    private var cuidados = 0
    private val filhote = Filhote("Golden", 0, 105, emptyMap(), tem = setOf("sala", "quintal"))

    @Composable
    private fun Esconder(semente: Int, s: Sessao.Juntos = ana, f: Filhote = filhote, ensinar: Boolean = false) = EscondeConteudo(
        s, f, Contrato.de(LocalContext.current), agora, {}, { cuidados++; Premio(6, 2, subiu = false, aprendeu = false) },
        semente = semente, ensinar = ensinar, recorde = Recorde(30) {},
    )

    private fun passar(ms: Long) = tela.mainClock.advanceTimeBy(ms)

    private fun nome(e: Esconderijo) = when (e) {
        Esconderijo.MOITA -> "Moita"
        Esconderijo.CASINHA -> "Casinha"
        Esconderijo.ARVORE -> "Árvore"
        Esconderijo.PRESENTE -> "Presente"
        Esconderijo.BALDE -> "Balde"
        Esconderijo.ALMOFADA -> "Almofada"
    }

    private fun tocar(e: Esconderijo) = tela.onNodeWithContentDescription(nome(e)).performTouchInput { down(center); up() }

    private fun semente(e: Esconderijo) = generateSequence(1) { it + 1 }.first { Esconde(it).dele == e }

    @Test fun esconderijos() {
        var qual by mutableIntStateOf(0)
        val sementes = Esconderijo.entries.map(::semente)
        for (i in sementes.indices) {
            if (i == 0) foto("esconde-comeco", depoisMs = 900) { key(qual) { Esconder(sementes[qual]) } }
            else { qual = i; passar(900) }
            passar(2_900)
            denovo("esconde-atras-$i-rabo", 1_100)
            denovo("esconde-atras-$i-cara", 2_200)
        }
    }

    @Test fun rodada() {
        val semente = semente(Esconderijo.MOITA)
        val jogo = Esconde(semente)
        foto("esconde-olhos", depoisMs = 1_780) { Esconder(semente) }
        denovo("esconde-contando", 1_500)
        passar(1_300)
        tocar(jogo.postos.first { it.qual != jogo.dele }.qual)
        denovo("esconde-errado", 350)
        tela.onNodeWithContentDescription("Ele não está aqui").assertExists()
        passar(700)
        denovo("esconde-folhas", 3_000)
        tocar(jogo.dele)
        denovo("esconde-salto", 260)
        denovo("esconde-achou", 700)
        tela.onNodeWithText("Achou!").assertExists()
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi", fontScale = 1.3f)
    @Test fun inteiro() {
        foto("esconde-baixa", Paleta.ROXO, depoisMs = 900) { Esconder(12, beto, filhote.copy(vestindo = mapOf(Lugar.CABECA to "festa"))) }
        var jogo = Esconde(12)
        repeat(RODADAS_DO_ESCONDE) { rodada ->
            // Quem não vê a semente acha por tentativa: o errado não passa a vez.
            passar(if (rodada == 0) 4_600 else 5_400)
            denovo("esconde-baixa-${rodada + 1}", 700)
            for (e in Esconderijo.entries) if (runCatching { tela.onNodeWithContentDescription(nome(e)).assertExists() }.isSuccess) {
                tocar(e)
                passar(50)
            }
        }
        assertEquals(0, cuidados)
        passar(3_000)
        assertEquals(1, cuidados)
        denovo("esconde-fim", 1_400)
        tela.onNodeWithText("De novo").assertExists()
    }

    /** Vai achando de primeira até abrir os olhos na [rodada]. */
    private fun chegar(semente: Int, rodada: Int): Esconde {
        var jogo = Esconde(semente)
        fun andar(ate: Vez) {
            var ms = 0L
            while (jogo.vez != ate) {
                jogo = avancar(jogo, .016f)
                ms += 16
            }
            passar(ms)
        }
        andar(Vez.PROCURANDO)
        repeat(rodada) {
            // A folga é para os dois relógios não brigarem por um quadro.
            repeat(30) { jogo = avancar(jogo, .016f) }
            passar(480)
            tocar(jogo.dele)
            jogo = procurar(jogo, jogo.dele)
            andar(Vez.CONTANDO)
            andar(Vez.PROCURANDO)
        }
        return jogo
    }

    private val semAtraso = generateSequence(1) { it + 1 }.first { atraso(it) == null && Esconde(it).dele == Esconderijo.MOITA }

    @Test fun noite() {
        foto("esconde-antes", depoisMs = 100) { Esconder(semAtraso) }
        val jogo = chegar(semAtraso, RODADAS_DO_ESCONDE - 1)
        denovo("esconde-noite", 1_300)
        val quem = tela.onNodeWithContentDescription(nome(jogo.postos.first { it.qual != jogo.dele }.qual))
        val dele = tela.onNodeWithContentDescription(nome(jogo.dele))
        quem.performTouchInput { down(center); moveBy(Offset(60f, 0f)) }
        denovo("esconde-noite-luz", 500)
        quem.performTouchInput { up() }
        passar(100)
        tela.onNodeWithContentDescription("Ele não está aqui").assertDoesNotExist()
        val la = dele.fetchSemanticsNode().boundsInRoot.center
        tela.onRoot().performTouchInput { down(la - Offset(90f, 0f)); moveTo(la) }
        denovo("esconde-noite-rabo", 900)
        denovo("esconde-noite-cara", 1_900)
        tela.onRoot().performTouchInput { up() }
        passar(100)
        tocar(jogo.dele)
        denovo("esconde-noite-achou", 420)
        denovo("esconde-noite-dia", 700)
        assertEquals(0, cuidados)
        passar(2_200)
        assertEquals(1, cuidados)
        denovo("esconde-resultado", 1_600)
    }

    @Test fun engano() {
        foto("esconde-antes", depoisMs = 100) { Esconder(semAtraso) }
        chegar(semAtraso, 1)
        denovo("esconde-bicho-mexe", 2_000)
        denovo("esconde-bicho-voa", 750)
    }

    @Test fun atrasado() {
        val semente = generateSequence(1) { it + 1 }.first { atraso(it) == 1 }
        foto("esconde-antes", Paleta.ROXO, depoisMs = 100) { Esconder(semente, beto) }
        val jogo = chegar(semente, 1)
        denovo("esconde-atraso-1", 380)
        denovo("esconde-atraso-2", 450)
        denovo("esconde-atraso-3", 350)
        tocar(jogo.dele)
        passar(900)
        tela.onNodeWithText("No flagra!").assertExists()
        denovo("esconde-atraso-pego", 100)
    }

    @Config(qualifiers = "w800dp-h600dp-xhdpi")
    @Test fun largo() {
        foto("esconde-antes", depoisMs = 100) { Esconder(semAtraso) }
        chegar(semAtraso, RODADAS_DO_ESCONDE - 1)
        denovo("esconde-largo", 1_300)
    }

    @Test fun dica() = foto("esconde-dica", depoisMs = 5_300) { Esconder(semente(Esconderijo.PRESENTE), ensinar = true) }
}
