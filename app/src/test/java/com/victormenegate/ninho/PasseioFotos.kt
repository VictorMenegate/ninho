package com.victormenegate.ninho

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.brincar.Achado
import com.victormenegate.ninho.filhote.brincar.Camadas
import com.victormenegate.ninho.filhote.brincar.Caminhada
import com.victormenegate.ninho.filhote.brincar.PasseioConteudo
import com.victormenegate.ninho.filhote.brincar.PASSO
import com.victormenegate.ninho.filhote.brincar.Recorde
import com.victormenegate.ninho.filhote.brincar.Trilha
import com.victormenegate.ninho.filhote.brincar.andar
import com.victormenegate.ninho.filhote.brincar.gerarTrilha
import com.victormenegate.ninho.filhote.brincar.passada
import com.victormenegate.ninho.tela.Paleta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

class PasseioFotos : Fotos() {
    private var premios = 0

    @Composable
    private fun Passeio(recorde: Recorde = Recorde(0) {}, semente: Int = 3) = PasseioConteudo(
        Filhote(nome = "Golden", nasceu = 0, xp = 105, necessidades = emptyMap()),
        Contrato.de(LocalContext.current), semente, LocalContext.current.let { remember { Camadas(it) } },
        cuidar = { premios++; Premio(15, 5, subiu = false, aprendeu = false) },
        voltar = {}, outraVez = {}, recorde = recorde,
    )

    /** O passeio inteiro: parado, correndo, pulando, sujo e chegando, com um prêmio só. */
    @Test fun inteiro() {
        foto("passeio-antes") { Passeio() }
        tela.onNodeWithText("Vamos!").performClick()
        denovo("passeio-correndo", 2_000)
        // Sem pular, ele pisa na primeira poça.
        val poca = gerarTrilha(3).coisas.first { it.tipo == Achado.POCA }
        val pisa = ((poca.x - poca.largura / 2 - 10) / 140 * 1000).toLong()
        denovo("passeio-splash", pisa - 2_000 + 350)
        val pular = tela.onNodeWithContentDescription("Pular")
        pular.performTouchInput { down(center) }
        denovo("passeio-pulo", 330)
        pular.performTouchInput { up() }
        tela.mainClock.advanceTimeBy(36_000)
        denovo("passeio-chegada", 2_500)
        assertEquals(1, premios)
        tela.onNodeWithText("Recorde! ", substring = true).assertExists()
    }

    /** Joga a trilha [semente], pulando e segurando como quem treinou, e fotografa quando [olha] pede. */
    private fun jogar(semente: Int, fotos: List<Pair<String, (Caminhada, Trilha) -> Boolean>>) {
        val trilha = gerarTrilha(semente)
        foto("passeio-saindo") { Passeio(semente = semente) }
        val pular = tela.onNodeWithContentDescription("Pular")
        var c = Caminhada()
        var dedo = false
        var segura = 0
        val faltam = fotos.toMutableList()
        val decididas = mutableSetOf<Int>()
        // O primeiro toque sai de casa pulando.
        pular.performTouchInput { down(center) }
        dedo = true
        // O jogo dá o primeiro passo dois quadros depois do toque, e a cada quadro de 16 ms falta um pedacinho do passo.
        tela.mainClock.advanceTimeBy(32)
        var sobra = 0f
        while (!c.chegou && faltam.isNotEmpty()) {
            sobra += .016f
            if (sobra < PASSO) {
                tela.mainClock.advanceTimeBy(16)
                continue
            }
            sobra -= PASSO
            val v = passada(c.x / trilha.comprimento).velocidade
            val alvo = if (!c.noChao) null else trilha.coisas.withIndex().firstOrNull { (i, it) ->
                val adianta = if (it.tipo == Achado.ESTRELA) .5f else .4f
                i !in decididas && i !in c.feitas && (it.tipo == Achado.POCA || it.tipo == Achado.ESTRELA || (it.tipo == Achado.OSSO && it.h > 100)) && (it.x - c.x) / v in 0f..adianta
            }
            val apertou = alvo != null && !dedo
            if (alvo != null && apertou) {
                decididas += alvo.index
                segura = if (alvo.value.tipo == Achado.ESTRELA) 18 else 3
                pular.performTouchInput { down(center) }
                dedo = true
            } else if (dedo && segura-- <= 0) {
                pular.performTouchInput { up() }
                dedo = false
            }
            c = andar(c, trilha, apertou, dedo)
            tela.mainClock.advanceTimeBy(16)
            val (nome, olha) = faltam.first()
            if (olha(c, trilha)) {
                denovo(nome, 0)
                faltam.removeAt(0)
            }
        }
        assertTrue("faltou ${faltam.map { it.first }}", faltam.isEmpty())
    }

    private fun Caminhada.perto(trilha: Trilha, tipo: Achado, antes: Float) = trilha.coisas.any { it.tipo == tipo && it.x - x in 0f..antes }

    private val comEsquilo = generateSequence(1) { it + 1 }.first { s -> gerarTrilha(s).coisas.any { it.tipo == Achado.ESQUILO } }

    @Test fun estrela() = jogar(comEsquilo, listOf("passeio-estrela" to { c, t -> c.perto(t, Achado.ESTRELA, 60f) && c.h > 60 }))

    @Test fun esquilo() = jogar(comEsquilo, listOf("passeio-esquilo" to { c, t -> t.coisas.first { it.tipo == Achado.ESQUILO }.x < c.x - 260 }))

    @Test fun festa() = jogar(
        comEsquilo,
        listOf("passeio-festa" to { c, t -> c.x > t.comprimento * .85f }, "passeio-reta-final" to { c, t -> c.x > t.comprimento * .93f }),
    )

    @Test fun ossoMagico() = jogar(comEsquilo, listOf("passeio-osso" to { c, _ -> c.ima in 2f..4.2f }))

    @Test fun `o recorde fica guardado, e so muda quando passa`() {
        var guardado = 0
        val recorde = Recorde(18) { guardado = it }
        assertEquals(listOf(false, false, true, false), listOf(3, 18, 19, 19).map(recorde::bater))
        assertEquals(19, guardado)
    }

    /** O outro sobe um nível no meio do passeio, e a chegada sobe mais um. */
    @Test fun `a festa conta o nivel de agora, e nao o da saida`() {
        var dele by mutableStateOf(Filhote(nome = "Golden", nasceu = 0, xp = 35, necessidades = emptyMap()))
        foto("passeio-nivel") {
            PasseioConteudo(
                dele, Contrato.de(LocalContext.current), semente = 3, LocalContext.current.let { remember { Camadas(it) } },
                cuidar = { Premio(15, 5, subiu = true, aprendeu = false) }, voltar = {}, outraVez = {},
            )
        }
        tela.onNodeWithText("Vamos!").performClick()
        tela.mainClock.advanceTimeBy(5_000)
        dele = dele.copy(xp = 75)
        tela.mainClock.advanceTimeBy(42_000)
        tela.onNodeWithText("Nível 3!").assertExists()
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi", fontScale = 1.3f)
    @Test fun baixa() {
        foto("passeio-baixa", Paleta.ROXO) { Passeio(remember { Recorde(99) {} }) }
        tela.onNodeWithText("Vamos!").performClick()
        tela.mainClock.advanceTimeBy(43_000)
        denovo("passeio-baixa-chegada", 2_500)
        tela.onNodeWithText("Recorde: 99").assertExists()
    }
}
