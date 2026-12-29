package com.victormenegate.ninho

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.Fazendo
import com.victormenegate.ninho.filhote.brincar.Recorde
import com.victormenegate.ninho.filhote.brincar.Show
import com.victormenegate.ninho.filhote.brincar.ShowConteudo
import com.victormenegate.ninho.filhote.brincar.TruquesConteudo
import com.victormenegate.ninho.filhote.brincar.TruquesEShow
import com.victormenegate.ninho.filhote.brincar.tamanhoDoPedido
import com.victormenegate.ninho.tela.Paleta
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

class TruquesFotos : Fotos() {
    private val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val treinos = mutableListOf<String>()
    private var filhote by mutableStateOf(Filhote(nome = "Golden", nasceu = 0, xp = 45, necessidades = emptyMap(), truques = mapOf("sentar" to 2)))

    private val agora = System.currentTimeMillis()

    private fun abrir(nome: String, cor: Paleta = Paleta.AZUL, aprende: Boolean = false) = foto(nome, cor) {
        TruquesConteudo(
            if (cor == Paleta.ROXO) beto else ana, filhote, Contrato.de(LocalContext.current), agora,
            cuidar = {
                treinos += it
                filhote = filhote.copy(truques = filhote.truques + (it to (filhote.truques[it] ?: 0) + 1))
                if (aprende) filhote = filhote.copy(nivel = 5, pontos = 0)
                Premio(4, 0, subiu = aprende, aprendeu = aprende, nivel = 5, doNivel = 10)
            },
            voltar = {},
        )
    }

    /** O quadro do filhote fica no meio da largura: daí saem o focinho e o chão. */
    private fun TouchInjectionScope.descer() {
        down(center.copy(y = height * .38f))
        repeat(8) { moveBy(androidx.compose.ui.geometry.Offset(0f, height * .03f)) }
    }

    @Test fun treinar() {
        abrir("truques-senta")
        val dele = tela.onNodeWithContentDescription("Fazer um gesto em Golden")
        // Gesto de outro truque não conta.
        dele.performTouchInput {
            down(center.copy(x = width * .2f))
            moveBy(androidx.compose.ui.geometry.Offset(width * .5f, 0f))
            up()
        }
        denovo("truques-quase", 500)
        assertEquals(emptyList<String>(), treinos)
        dele.performTouchInput { descer(); up() }
        denovo("truques-sentando", 500)
        denovo("truques-sentado", 500)
        assertEquals(listOf("sentar"), treinos)
        denovo("truques-petisco", 550)
        // Truque novo se treina em seguida, sem pausa.
        tela.mainClock.advanceTimeBy(3_000)
        dele.performTouchInput { descer(); up() }
        tela.mainClock.advanceTimeBy(500)
        assertEquals(listOf("sentar", "sentar"), treinos)
        tela.onNodeWithContentDescription("Dá a pata").performClick()
        denovo("truques-pata", 900)
    }

    /** Quem usa leitor de tela não faz gesto: ativar treina o truque da vez. */
    @Test fun `treina sem gesto pelo leitor de tela`() {
        abrir("truques-senta")
        tela.onNodeWithContentDescription("Fazer um gesto em Golden").performSemanticsAction(SemanticsActions.OnClick)
        tela.mainClock.advanceTimeBy(500)
        assertEquals(listOf("sentar"), treinos)
    }

    @Test fun sabido() {
        filhote = filhote.copy(nivel = 4, truques = mapOf("sentar" to 5, "pata" to 5, "latir" to 5, "deitar" to 4))
        abrir("truques-deita-roxo", Paleta.ROXO, aprende = true)
        denovo("truques-deita-anel", 1_500)
        val dele = tela.onNodeWithContentDescription("Fazer um gesto em Golden")
        // Segurando, ele deita sem precisar soltar.
        dele.performTouchInput { descer() }
        tela.mainClock.advanceTimeBy(900)
        assertEquals(listOf("deitar"), treinos)
        dele.performTouchInput { up() }
        denovo("truques-aprendeu", 4_600)
        tela.onNodeWithText("Ele aprendeu!").assertExists()
        // O prêmio espera a cena sair da frente, e a tela já passa para o próximo.
        tela.onNodeWithText("Nível 5!").assertDoesNotExist()
        tela.onNodeWithText("Oba!").performClick()
        tela.mainClock.advanceTimeBy(1_600)
        tela.onNodeWithText("Nível 5!").assertExists()
        tela.onNodeWithText("Oba!").performClick()
        denovo("truques-proximo", 600)
        tela.onNodeWithText("Faça um círculo").assertExists()
        tela.onNodeWithContentDescription("Senta").performClick()
        tela.mainClock.advanceTimeBy(1_500)
        denovo("truques-mostrar", 600)
        tela.onNodeWithText("Mostrar").performClick()
        denovo("truques-mostrando", 700)
    }

    @Test fun `sem petisco ele ainda mostra o que sabe, so pela graca`() {
        quemSabeTudo()
        filhote = filhote.jaGanhou(ana, agora, "truque", vezes = 3)
        abrir("truques-livre")
        gesto.performTouchInput { descer(); up() }
        denovo("truques-livre-sentando", 500)
        assertEquals(Animacao.SENTAR, ele())
        assertEquals(emptyList<String>(), treinos)
        tela.mainClock.advanceTimeBy(3_000)
        tela.onNodeWithContentDescription("Senta").performClick()
        denovo("truques-sem-petisco", 600)
        tela.onNodeWithText("Mostrar").assertExists()
        tela.onNodeWithContentDescription("0 petiscos hoje").assertExists()
    }

    @Test fun `depois dos treinos do dia a aula continua amanha`() {
        filhote = filhote.copy(nivel = 6, truques = listOf("sentar", "pata", "latir", "deitar", "rolar").associateWith { 5 } + ("pular" to 3))
            .jaGanhou(ana, agora, "treino", vezes = 4)
        abrir("truques-pula")
        tela.onNodeWithText("Arraste para cima").assertExists()
        tela.onNodeWithContentDescription("1 petisco hoje").assertExists()
        gesto.performTouchInput { down(center.copy(y = height * .55f)); repeat(8) { moveBy(androidx.compose.ui.geometry.Offset(0f, -height * .03f)) }; up() }
        tela.mainClock.advanceTimeBy(500)
        assertEquals(Animacao.PULO, ele())
        assertEquals(listOf("pular"), treinos)
        tela.runOnIdle { filhote = filhote.jaGanhou(ana, agora, "treino", vezes = 5) }
        denovo("truques-amanha", 3_000)
        tela.onNodeWithText("Amanhã tem mais").assertExists()
        // Ele pula de novo se pedirem, mas o servidor nem fica sabendo.
        gesto.performTouchInput { down(center.copy(y = height * .55f)); repeat(8) { moveBy(androidx.compose.ui.geometry.Offset(0f, -height * .03f)) }; up() }
        tela.mainClock.advanceTimeBy(500)
        assertEquals(Animacao.PULO, ele())
        assertEquals(listOf("pular"), treinos)
    }

    /** Os sete que vieram depois ficam à direita, e a ficha do escolhido vem para a vista. */
    @Test fun `as fichas rolam ate o truque da vez`() {
        filhote = filhote.copy(nivel = 32, truques = Contrato.de(app).truques.take(10).associate { it.id to it.vezes } + ("dancar" to 9))
        abrir("truques-danca", Paleta.ROXO)
        denovo("truques-danca", 900)
        tela.onNodeWithText("Faça ziguezague").assertExists()
        tela.onNodeWithContentDescription("Dança").assertIsDisplayed()
        // Na placa e na ficha.
        tela.onAllNodesWithContentDescription("9 de 22 treinos").assertCountEquals(2)
        tela.onNodeWithContentDescription("Desfila, travado").assertExists()
        tela.onNodeWithContentDescription("Toca aqui").performClick()
        denovo("truques-toca", 700)
        tela.onNodeWithText("Mostrar").performClick()
        denovo("truques-toca-mostrando", 700)
        assertEquals(Animacao.TOCA, ele())
    }

    @Test fun `segurar o focinho da beijo com o dedo ainda la`() {
        filhote = filhote.copy(nivel = 13, truques = Contrato.de(app).truques.take(7).associate { it.id to it.vezes })
        abrir("truques-beijo")
        tela.onNodeWithText("Segure no focinho").assertExists()
        gesto.performTouchInput { down(center.copy(y = height * .42f)) }
        tela.mainClock.advanceTimeBy(900)
        assertEquals(listOf("beijo"), treinos)
        denovo("truques-beijo-dado", 400)
        gesto.performTouchInput { up() }
        assertEquals(listOf("beijo"), treinos)
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun baixa() {
        filhote = filhote.copy(xp = 0, truques = emptyMap())
        abrir("truques-baixa")
        tela.onNodeWithContentDescription("Rola, travado").performClick()
        denovo("truques-travado", 500)
        // Sem saber nada, no show ele só teria recusas para dar.
        tela.mainClock.advanceTimeBy(2_500)
        tela.onNodeWithContentDescription("Show, travado").performClick()
        tela.mainClock.advanceTimeBy(300)
        tela.onNodeWithText("Aprenda um truque").assertExists()
        tela.mainClock.advanceTimeBy(2_500)
        tela.onNodeWithText("Arraste para baixo").assertExists()
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun `em tela baixa o botao da festa cabe inteiro`() {
        filhote = filhote.copy(truques = mapOf("sentar" to 4))
        abrir("truques-aprendeu-baixa", aprende = true)
        tela.onNodeWithContentDescription("Fazer um gesto em Golden").performTouchInput { descer(); up() }
        denovo("truques-aprendeu-baixa", 3_500)
        tela.onNodeWithText("Oba!").assertHeightIsAtLeast(58.dp)
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun `letra grande`() {
        RuntimeEnvironment.setFontScale(1.3f)
        abrir("truques-letra-grande", Paleta.ROXO)
    }

    // ---- o show ----

    private val premios = mutableListOf<String>()
    private val gesto get() = tela.onNodeWithContentDescription("Fazer um gesto em Golden")

    private fun sabendo(vararg truques: String) {
        filhote = filhote.copy(nivel = 5, truques = truques.associateWith { 5 })
    }

    private fun quemSabeTudo() = sabendo("sentar", "pata", "latir", "deitar", "rolar")

    /** Dos truques ao show e de volta, como na tela de verdade. */
    private fun abrirTudo(nome: String, cor: Paleta = Paleta.AZUL, recorde: Int = 0) = foto(nome, cor) {
        TruquesEShow(
            if (cor == Paleta.ROXO) beto else ana, filhote, Contrato.de(LocalContext.current), System.currentTimeMillis(),
            { premios += it; Premio(4, 0, subiu = false, aprendeu = false) }, {}, Recorde(recorde) {},
        )
    }

    private fun jogar(nome: String, inicio: Show, cor: Paleta = Paleta.AZUL, recorde: Int = 0, depoisMs: Long = 800, cuidar: suspend (String) -> Premio = { premios += it; Premio(4, 0, false, false) }) =
        foto(nome, cor, depoisMs) {
            ShowConteudo(
                if (cor == Paleta.ROXO) beto else ana, filhote, Contrato.de(LocalContext.current), System.currentTimeMillis(), {}, cuidar,
                recorde = Recorde(recorde) {}, inicio = inicio,
            )
        }

    /** Pelo nome, como faz o leitor de tela. */
    private fun fazer(truque: String) {
        val acoes = gesto.fetchSemanticsNode().config[SemanticsActions.CustomActions]
        tela.runOnUiThread { acoes.first { it.label == truque }.action() }
        tela.mainClock.advanceTimeBy(40)
    }

    private fun daVez(): String = tela.onNode(hasStateDescription("Agora")).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()

    private fun ele(): Animacao = tela.onNode(SemanticsMatcher.keyIsDefined(Fazendo)).fetchSemanticsNode().config[Fazendo]

    private fun pedindo(vararg pedido: String, rodada: Int = pedido.size) = Show(1, filhote.truques.keys.toList(), rodada = rodada, pedido = pedido.toList())

    @Test fun `o show comeca quando a pessoa quer, e antes disso ele faz o que pedirem`() {
        quemSabeTudo()
        abrirTudo("show-antes", recorde = 60)
        gesto.performTouchInput { descer(); up() }
        tela.mainClock.advanceTimeBy(400)
        assertEquals("pedir sem jogar continua valendo", listOf("sentar"), premios)
        tela.mainClock.advanceTimeBy(3_000)
        tela.onNodeWithText("Começar").performClick()
        denovo("show-comecou", 700)
        tela.onNodeWithText("Começar").assertDoesNotExist()
        // Duas rodadas de cartões abertos, e a terceira avisa que é para guardar.
        for (rodada in 0..1) {
            repeat(tamanhoDoPedido(rodada)) {
                fazer(daVez())
                tela.mainClock.advanceTimeBy(500)
            }
            tela.mainClock.advanceTimeBy(700)
        }
        denovo("show-decore-comecou", 100)
        tela.onNodeWithText("Decore!").assertExists()
        // Voltar cai nos truques, com o show ainda escolhido.
        tela.onNodeWithContentDescription("Voltar").performClick()
        tela.mainClock.advanceTimeBy(600)
        tela.onNodeWithText("Começar").assertExists()
    }

    @Test fun `com um truque so nao ha show`() {
        sabendo("pata")
        abrirTudo("show-um-so")
        tela.onNodeWithContentDescription("Show").performClick()
        tela.mainClock.advanceTimeBy(600)
        tela.onNodeWithText("Peça um truque").assertExists()
        tela.onNodeWithText("Começar").assertDoesNotExist()
    }

    @Test fun `a plateia pede com os cartoes abertos`() {
        quemSabeTudo()
        jogar("show-pedindo", pedindo("latir", "pata", "deitar", rodada = 1).copy(limpas = 1, pontos = 5))
        fazer("Fala")
        assertEquals(Animacao.LATIR, ele())
        // O gesto seguinte vale já, no meio do latido.
        tela.mainClock.advanceTimeBy(250)
        fazer("Dá a pata")
        assertEquals(Animacao.PATA, ele())
        denovo("show-dois-feitos", 500)
        tela.onNode(cartao("Fala", "Feito")).assertExists()
        tela.onNode(cartao("Deita", "Agora")).assertExists()
        fazer("Deita")
        denovo("show-inteira", 450)
        tela.onNodeWithText("2 seguidas").assertExists()
    }

    @Test fun `quem usa os dedos tambem joga, e o focinho vale onde ele estiver`() {
        quemSabeTudo()
        jogar("show-dedos", pedindo("deitar", "latir", rodada = 1))
        // Segurando, ele deita sem precisar soltar.
        gesto.performTouchInput { down(center.copy(y = height * .5f)); repeat(8) { moveBy(androidx.compose.ui.geometry.Offset(0f, height * .03f)) } }
        tela.mainClock.advanceTimeBy(900)
        assertEquals(Animacao.DEITAR, ele())
        gesto.performTouchInput { up() }
        tela.mainClock.advanceTimeBy(500)
        // Deitado, a cabeça dele está perto do chão.
        gesto.performTouchInput { down(center.copy(y = height * .68f)); up() }
        denovo("show-dedos-deitado", 100)
        assertEquals(Animacao.LATIR, ele())
    }

    @Test fun `de memoria os cartoes viram, e cada acerto desvira o seu`() {
        quemSabeTudo()
        jogar("show-decore", pedindo("rolar", "sentar", "latir", "pata").copy(limpas = 3, pontos = 31, resta = 41f), Paleta.ROXO)
        denovo("show-virados", 2_400)
        tela.onNode(cartao("Rola", "Virado")).assertDoesNotExist()
        tela.onNode(cartao("Senta", "Virado")).assertExists()
        fazer("Rola")
        denovo("show-memoria", 900)
        tela.onNode(cartao("Rola", "Feito")).assertExists()
    }

    @Test fun `errar mostra o certo e nao acaba a partida`() {
        quemSabeTudo()
        jogar("show-erro", pedindo("rolar", "sentar", "latir").copy(virou = true, feitos = 1, limpas = 3, pontos = 24, resta = 30f))
        fazer("Deita")
        denovo("show-erro", 500)
        tela.onNodeWithText("Quase!").assertExists()
        assertEquals(Animacao.INCLINAR, ele())
        fazer("Senta")
        tela.mainClock.advanceTimeBy(300)
        assertEquals("o mesmo pedido continua", Animacao.SENTAR, ele())
    }

    @Test fun `parado, ele ve a mao fazer o gesto`() {
        quemSabeTudo()
        jogar("show-ajuda", pedindo("rolar", "sentar", rodada = 1), depoisMs = 4_300)
    }

    @Test fun `no fim a plateia comemora e o premio vem uma vez so`() {
        quemSabeTudo()
        jogar("show-fim-antes", pedindo("rolar", "sentar", "latir", "pata").copy(pontos = 131, resta = .5f), recorde = 90, depoisMs = 200)
        fazer("Rola")
        assertEquals(Animacao.ROLAR, ele())
        denovo("show-fim", 1_900)
        denovo("show-fim-estrelas", 1_300)
        tela.onNodeWithContentDescription("3 de 3 estrelas").assertExists()
        tela.onNode(hasStateDescription("Agora")).assertDoesNotExist()
        tela.onNodeWithText("Recorde! 132").assertExists()
        assertEquals(listOf("sentar"), premios)
        tela.onNodeWithText("De novo").performClick()
        denovo("show-de-novo", 900)
        assertEquals("o truque que o fim cortou não volta", Animacao.PARADO, ele())
        assertEquals(listOf("sentar"), premios)
        tela.onNodeWithText("Recorde! 132").assertDoesNotExist()
    }

    @Test fun `sem petisco no dia a partida vale por ela mesma`() {
        quemSabeTudo()
        filhote = filhote.jaGanhou(ana, agora, "truque", vezes = 3)
        jogar("show-sem-petisco", pedindo("pata").copy(pontos = 50, resta = .3f), recorde = 90, depoisMs = 2_500) { throw java.io.IOException() }
        tela.onNodeWithText("Recorde: 90").assertExists()
        tela.onNodeWithText("Pegar prêmio").assertDoesNotExist()
        tela.onNode(hasText("Ossinho.*".toRegex())).assertDoesNotExist()
    }

    @Test fun `quem sabe os doze joga com os doze`() {
        filhote = filhote.copy(nivel = 40, truques = Contrato.de(app).truques.associate { it.id to it.vezes })
        jogar("show-doze", pedindo("desfilar", "beijo", "toca", "girar", "dancar", "reverencia", rodada = 1))
        fazer("Desfila")
        assertEquals(Animacao.PASSARELA, ele())
        fazer("Beijo")
        denovo("show-doze-beijo", 700)
        assertEquals(Animacao.BEIJO, ele())
    }

    @Test fun `sem internet da para pegar o premio depois`() {
        quemSabeTudo()
        var caiu = true
        jogar("show-sem-internet", pedindo("pata").copy(pontos = 50, resta = .3f), depoisMs = 2_500) { if (caiu) throw java.io.IOException() else { premios += it; Premio(4, 0, false, false) } }
        caiu = false
        tela.onNodeWithText("Pegar prêmio").performClick()
        tela.mainClock.advanceTimeBy(600)
        assertEquals(listOf("sentar"), premios)
        tela.onNodeWithText("Pegar prêmio").assertDoesNotExist()
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun `o show em tela baixa`() {
        quemSabeTudo()
        filhote = filhote.copy(vestindo = mapOf(Lugar.CABECA to "coroa"))
        jogar("show-baixa", pedindo("rolar", "sentar", "latir", "pata", "deitar", "rolar", rodada = 10).copy(virou = true, feitos = 3, limpas = 7, pontos = 88, resta = 9f), Paleta.ROXO)
        tela.mainClock.advanceTimeBy(8_500)
        denovo("show-fim-baixa", 2_600)
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun `o show com letra grande`() {
        RuntimeEnvironment.setFontScale(1.3f)
        quemSabeTudo()
        abrirTudo("show-antes-letra-grande", Paleta.ROXO, recorde = 60)
        tela.onNodeWithText("Começar").performClick()
        tela.mainClock.advanceTimeBy(700)
        denovo("show-letra-grande", 300)
        tela.mainClock.advanceTimeBy(60_000)
        denovo("show-fim-letra-grande", 2_200)
    }

    private fun cartao(nome: String, estado: String) = hasContentDescription(nome) and hasStateDescription(estado)

    private fun hasText(padrao: Regex) = SemanticsMatcher("texto $padrao") { no ->
        no.config.getOrNull(SemanticsProperties.Text).orEmpty().any { padrao.matches(it.text) }
    }
}
