package com.victormenegate.ninho

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.brincar.Bolhas
import com.victormenegate.ninho.filhote.brincar.BolhasConteudo
import com.victormenegate.ninho.filhote.brincar.Copinhos
import com.victormenegate.ninho.filhote.brincar.CopinhosConteudo
import com.victormenegate.ninho.filhote.brincar.DancaConteudo
import com.victormenegate.ninho.filhote.brincar.Jeito
import com.victormenegate.ninho.filhote.brincar.Nota
import com.victormenegate.ninho.filhote.brincar.Petiscos
import com.victormenegate.ninho.filhote.brincar.PetiscosConteudo
import com.victormenegate.ninho.filhote.brincar.Recheio
import com.victormenegate.ninho.filhote.brincar.Recorde
import com.victormenegate.ninho.filhote.brincar.VezDosCopos
import com.victormenegate.ninho.filhote.brincar.Voadora
import com.victormenegate.ninho.filhote.brincar.avancar
import com.victormenegate.ninho.filhote.brincar.escolher
import com.victormenegate.ninho.filhote.brincar.novaDanca
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Paleta
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

/** As quatro brincadeiras novas jogadas do começo ao fim. */
class JogosFotos : Fotos() {
    private val agora = 1_800_000_000_000
    private var cuidados = 0
    private var aprendeu = 0
    private val premio = Premio(6, 2, subiu = false, aprendeu = false)
    private val filhote = Filhote("Golden", 0, 105, emptyMap(), tem = setOf("sala", "quintal"))
    private val vestido = filhote.copy(vestindo = mapOf(Lugar.CABECA to "festa", Lugar.PESCOCO to "bandana-roxa"))
    private val cuidar: suspend () -> Premio = { cuidados++; premio }

    private fun passar(ms: Long) = tela.mainClock.advanceTimeBy(ms)
    private fun vezes(texto: String) = tela.onAllNodesWithText(texto).fetchSemanticsNodes().size

    @Composable
    private fun LetraGrande(conteudo: @Composable () -> Unit) {
        val d = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(d.density, 1.3f), content = conteudo)
    }

    // ---- petiscos ----

    @Composable
    private fun Petiscos(s: Sessao.Juntos = ana, f: Filhote = filhote, recorde: Recorde = Recorde(0) {}, ensinar: Boolean = false) =
        PetiscosConteudo(s, f, Contrato.de(LocalContext.current), agora, {}, cuidar, semente = 7, recorde = recorde, ensinar = ensinar, aoAprender = { aprendeu++ })

    private fun levar(x: Float) = tela.onNodeWithContentDescription("Levar ele até o petisco").performTouchInput { click(Offset(width * x, height * .85f)) }

    @Test fun petiscos() {
        foto("petiscos-dica", depoisMs = 1_000) { Petiscos(ensinar = true) }
        levar(.2f)
        assertEquals(1, aprendeu)
        denovo("petiscos-correndo", 150)
        val proximo = tela.onNodeWithContentDescription("Levar ele até o petisco")
        // O leitor de tela joga por este botão: vai sempre ao próximo.
        fun jogar(ms: Long) = repeat((ms / 100).toInt()) { if (cuidados == 0) { proximo.performSemanticsAction(SemanticsActions.OnClick); passar(100) } }
        fun ate(texto: String) { repeat(200) { if (vezes(texto) == 0) jogar(100) } }
        ate("Maçãs!")
        denovo("petiscos-macas", 500)
        jogar(1_300)
        denovo("petiscos-macas-2", 30)
        ate("Chuva!")
        denovo("petiscos-chuva", 400)
        jogar(2_600)
        denovo("petiscos-chuva-2", 30)
        ate("Tudo em dobro!")
        denovo("petiscos-final", 500)
        jogar(3_500)
        denovo("petiscos-final-2", 30)
        while (cuidados == 0) jogar(100)
        assertEquals(1, cuidados)
        denovo("petiscos-fim", 1_000)
        denovo("petiscos-fim-2", 1_600)
        tela.onNodeWithText("De novo").performClick()
        denovo("petiscos-de-novo", 700)
        tela.onNodeWithText("Pegue tudo!").assertExists()
    }

    /** O dourado no ar, enquanto ele faz careta para o limão que mordeu. */
    @Test fun petiscosRaros() {
        montar { Petiscos() }
        levar(.5f)
        passar((Petiscos(7, 1f).douradoEm * 1000).toLong() + 1_500)
        denovo("petiscos-dourado", 60)
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun petiscosBaixa() {
        foto("petiscos-baixa", Paleta.ROXO) { LetraGrande { Petiscos(beto, vestido, Recorde(99) {}) } }
        repeat(30) { i -> levar(if (i % 2 == 0) .2f else .8f); passar(180) }
        denovo("petiscos-baixa-macas", 300)
        repeat(200) { if (cuidados == 0) { levar(if (it % 4 < 2) .35f else .7f); passar(200) } }
        denovo("petiscos-baixa-fim", 3_000)
        tela.onNodeWithText("Recorde: 99").assertExists()
    }

    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    @Test fun petiscosLarga() {
        foto("petiscos-larga") { Petiscos(f = vestido) }
        repeat(34) { i -> levar(if (i % 2 == 0) .4f else .6f); passar(180) }
        denovo("petiscos-larga-meio", 30)
    }

    /** Quem troca de dedo no meio continua mandando nele: vale o último que desceu. */
    @Test fun petiscosDoisDedos() {
        montar { Petiscos() }
        val campo = tela.onNodeWithContentDescription("Levar ele até o petisco")
        campo.performTouchInput { down(0, Offset(width * .2f, height * .8f)) }
        passar(600)
        campo.performTouchInput { down(1, Offset(width * .8f, height * .8f)) }
        passar(100)
        campo.performTouchInput { moveBy(0, Offset(4f, 0f)) }
        passar(700)
        denovo("petiscos-dois-dedos", 30)
    }

    // ---- copinhos ----

    @Composable
    private fun Copinhos(s: Sessao.Juntos = ana, f: Filhote = filhote, recorde: Recorde = Recorde(0) {}, ensinar: Boolean = false, inicio: Copinhos = Copinhos(3)) =
        CopinhosConteudo(s, f, Contrato.de(LocalContext.current), agora, {}, cuidar, recorde = recorde, ensinar = ensinar, aoAprender = { aprendeu++ }, inicio = inicio)

    private val nomesDosCopos = mapOf(
        3 to listOf("Copo da esquerda", "Copo do meio", "Copo da direita"), 4 to listOf("Copo da esquerda", "Segundo copo", "Terceiro copo", "Copo da direita"),
    )

    /** A mesma partida, sem tela: é ela que diz debaixo de qual copo está. */
    private fun ateEscolher(j: Copinhos) = generateSequence(j) { avancar(it, .016f) }.first { it.vez == VezDosCopos.ESCOLHENDO }

    /** Espera o "Cadê?" e toca no copo certo, ou no do lado dele. */
    private fun escolherNa(rodada: Copinhos, certo: Boolean): Copinhos {
        val j = ateEscolher(rodada)
        var espera = 0
        while (vezes("Cadê?") == 0 && espera++ < 200) passar(100)
        val copo = if (certo) j.certo else j.ordem.first { it != j.certo }
        tela.onNodeWithContentDescription(nomesDosCopos.getValue(j.copos)[j.ordem.indexOf(copo)]).performTouchInput { click() }
        passar(50)
        return generateSequence(escolher(j, copo)) { avancar(it, .016f) }.first { it.rodada != j.rodada || it.vez == VezDosCopos.FIM }
    }

    @Test fun copinhos() {
        foto("copinhos-mostra", depoisMs = 900) { Copinhos(ensinar = true) }
        denovo("copinhos-mistura", 1_150)
        var j = Copinhos(3)
        var espera = 0
        while (vezes("Cadê?") == 0 && espera++ < 200) passar(100)
        denovo("copinhos-cade", 30)
        j = escolherNa(j, true)
        assertEquals(1, aprendeu)
        denovo("copinhos-abriu", 620)
        denovo("copinhos-abriu-2", 500)
        j = escolherNa(escolherNa(j, true), true)
        espera = 0
        while (vezes("Mais um copo!") == 0 && espera++ < 200) passar(20)
        denovo("copinhos-quarto-entra", 200)
        denovo("copinhos-quarto", 700)
        j = escolherNa(escolherNa(j, true), true)
        espera = 0
        while (vezes("Rodada de ouro!") == 0 && espera++ < 200) passar(20)
        denovo("copinhos-ouro", 700)
        denovo("copinhos-ouro-dupla", 2_300)
        j = escolherNa(j, true)
        assertEquals(VezDosCopos.FIM, j.vez)
        denovo("copinhos-ouro-acertou", 700)
        espera = 0
        while (cuidados == 0 && espera++ < 100) passar(100)
        assertEquals(1, cuidados)
        denovo("copinhos-fim", 1_600)
        tela.onNodeWithText("De novo").performClick()
        passar(500)
        tela.onNodeWithText("De novo").assertDoesNotExist()
    }

    /** O que sai de debaixo do copo errado, uma surpresa por semente. */
    @Test fun copinhosErrados() {
        var semente by mutableIntStateOf(5)
        montar { key(semente) { Copinhos(inicio = ateEscolher(Copinhos(semente))) } }
        for (n in 5..9) {
            semente = n
            passar(300)
            val j = ateEscolher(Copinhos(n))
            tela.onNodeWithContentDescription(nomesDosCopos.getValue(3)[j.ordem.indexOf(j.ordem.first { it != j.certo })]).performTouchInput { click() }
            denovo("copinhos-errou-$n", if (n == 6) 1_330 else 700)
        }
        denovo("copinhos-revela", 1_200)
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun copinhosBaixa() {
        foto("copinhos-baixa", Paleta.ROXO, 1_000) { LetraGrande { Copinhos(beto, vestido, Recorde(90) {}, inicio = Copinhos(4, rodada = 4)) } }
        var espera = 0
        while (vezes("Cadê?") == 0 && espera++ < 200) passar(100)
        denovo("copinhos-baixa-cade", 4_600)
        escolherNa(Copinhos(4, rodada = 4), true)
        espera = 0
        while (cuidados == 0 && espera++ < 100) passar(100)
        denovo("copinhos-baixa-fim", 1_600)
        tela.onNodeWithText("Recorde: 90").assertExists()
    }

    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    @Test fun copinhosLarga() = foto("copinhos-larga", depoisMs = 1_000) { Copinhos(f = vestido, inicio = Copinhos(4, rodada = 3)) }

    // ---- bolhas ----

    @Composable
    private fun Bolhas(s: Sessao.Juntos = ana, f: Filhote = filhote, recorde: Recorde = Recorde(0) {}, ensinar: Boolean = false, inicio: Bolhas = Bolhas(5, alto = 1.8f)) =
        BolhasConteudo(s, f, Contrato.de(LocalContext.current), agora, {}, cuidar, recorde = recorde, ensinar = ensinar, aoAprender = { aprendeu++ }, inicio = inicio)

    @Test fun bolhas() {
        foto("bolhas-dica", depoisMs = 1_200) { Bolhas(ensinar = true) }
        val campo = tela.onNodeWithContentDescription("Estourar bolhas")
        campo.performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(1, aprendeu)
        denovo("bolhas-pulando", 90)
        fun jogar(ms: Long) = repeat((ms / 100).toInt()) { if (cuidados == 0) { campo.performSemanticsAction(SemanticsActions.OnClick); passar(100) } }
        fun ate(texto: String) { repeat(400) { if (vezes(texto) == 0) jogar(100) } }
        jogar(3_000)
        repeat(200) { if (vezes("Vento!") == 0) passar(100) }
        denovo("bolhas-vento", 900)
        ate("Estoure tudo!")
        passar(3_000)
        denovo("bolhas-final", 600)
        jogar(1_500)
        denovo("bolhas-final-2", 30)
        // Para um pouco antes, para sobrar bolha para os latidos.
        var espera = 0
        while (cuidados == 0 && espera++ < 200) { passar(100); if (espera == 26) denovo("bolhas-latindo", 30) }
        assertEquals(1, cuidados)
        denovo("bolhas-fim", 1_500)
        tela.onNodeWithText("De novo").performClick()
        passar(600)
        tela.onNodeWithText("Estoure!").assertExists()
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun bolhasBaixa() {
        foto("bolhas-baixa", Paleta.ROXO, 2_500) { LetraGrande { Bolhas(beto, vestido, Recorde(300) {}) } }
        val campo = tela.onNodeWithContentDescription("Estourar bolhas")
        repeat(70) { campo.performSemanticsAction(SemanticsActions.OnClick); passar(110) }
        denovo("bolhas-baixa-meio", 30)
        var espera = 0
        while (cuidados == 0 && espera++ < 400) passar(100)
        denovo("bolhas-baixa-fim", 1_500)
        tela.onNodeWithText("Recorde: 300").assertExists()
    }

    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    @Test fun bolhasLarga() {
        foto("bolhas-larga") { Bolhas(f = vestido) }
        val campo = tela.onNodeWithContentDescription("Estourar bolhas")
        repeat(60) { campo.performSemanticsAction(SemanticsActions.OnClick); passar(110) }
        denovo("bolhas-larga-meio", 30)
    }

    private fun parada(numero: Int, x: Float, h: Float, raio: Float, tipo: Recheio = Recheio.COMUM) =
        Voadora(numero, x, h, raio, .03f, numero.toFloat(), tipo, vidas = if (tipo == Recheio.GIGANTE) 3 else 1)

    /** As raras, uma de cada, no meio das comuns. */
    private val raras = Bolhas(
        5, alto = 1.82f, comecou = true, tempo = 14f, sopradas = 60, proximaEm = 9f, especiais = 9, passarinhoEm = 99f,
        bolhas = listOf(
            parada(50, .52f, 1.2f, .2f, Recheio.GIGANTE), parada(51, .2f, .78f, .115f, Recheio.ARCO_IRIS), parada(52, .82f, .7f, .115f, Recheio.PASSARINHO),
            parada(53, .84f, 1.5f, .09f, Recheio.PETISCO), parada(54, .18f, 1.4f, .1f), parada(55, .1f, .42f, .08f), parada(56, .47f, .66f, .085f),
        ),
    )

    private fun tocarNa(b: Voadora, dedo: Int = 0) = tela.onNodeWithContentDescription("Estourar bolhas").performTouchInput {
        down(dedo, Offset(width * b.ondeX, height * .84f - width * b.h))
        if (dedo == 0) up(0)
    }

    @Test fun bolhasRaras() {
        foto("bolhas-raras", depoisMs = 300) { Bolhas(inicio = raras) }
        val (gigante, arco, passaro) = raras.bolhas
        tocarNa(gigante)
        denovo("bolhas-gigante", 560)
        repeat(2) { tocarNa(gigante.copy(h = 1.1f)); passar(150) }
        passar(300)
        denovo("bolhas-partida", 160)
        passar(500)
        tocarNa(passaro)
        denovo("bolhas-passarinho", 620)
        tocarNa(arco)
        passar(260)
        denovo("bolhas-arco", 60)
        denovo("bolhas-arco-2", 260)
    }

    /** Dois dedos descem quase juntos, o primeiro sem soltar: as duas bolhas estouram. */
    @Test fun bolhasDoisDedos() {
        val duas = raras.copy(bolhas = listOf(parada(1, .3f, .8f, .1f), parada(2, .7f, .9f, .1f)))
        montar { Bolhas(inicio = duas) }
        passar(100)
        val campo = tela.onNodeWithContentDescription("Estourar bolhas")
        for ((dedo, b) in duas.bolhas.withIndex()) campo.performTouchInput { down(dedo, Offset(width * b.ondeX, height * .84f - width * b.h)) }
        passar(900)
        tela.onNodeWithContentDescription("3 pontos").assertExists()
    }

    // ---- dança ----

    @Composable
    private fun Danca(s: Sessao.Juntos = ana, f: Filhote = filhote, recordes: List<Int> = listOf(0, 0), ensinar: Boolean = false) = DancaConteudo(
        s, f, Contrato.de(LocalContext.current), agora, {}, cuidar, recordes = Jeito.entries.zip(recordes.map { Recorde(it) {} }).toMap(),
        onde = { null }, sorte = Random(7), ensinar = ensinar, aoAprender = { aprendeu++ },
    )

    private var comecou = 0L

    /** A música começa meio segundo depois do botão. */
    private fun dancar(jeito: Jeito) {
        tela.onNodeWithContentDescription(jeito.nome).performClick()
        comecou = tela.mainClock.currentTime + 500
    }

    private fun ateOSegundo(s: Float) = passar((comecou + (s * 1000).toLong() - tela.mainClock.currentTime).coerceAtLeast(0))

    /** Toca cada nota na hora certa, menos as [puladas]. */
    private fun acertar(notas: List<Nota>, puladas: IntRange = IntRange.EMPTY, aoAcertar: (Nota) -> Unit) {
        for (n in notas) {
            ateOSegundo(n.em + .02f)
            if (n.numero !in puladas) tela.onNodeWithContentDescription(n.lado.nome).performTouchInput { click() }
            aoAcertar(n)
        }
    }

    private fun ateOFim() {
        var espera = 0
        while (cuidados == 0 && espera++ < 400) passar(100)
        assertEquals(1, cuidados)
    }

    @Test fun danca() {
        val ouro = novaDanca(Jeito.CALMA, Random(7)).ouro
        foto("danca-comeco") { Danca(recordes = listOf(120, 0), ensinar = true) }
        dancar(Jeito.CALMA)
        ateOSegundo(1f)
        denovo("danca-siga", 16)
        ateOSegundo(2.2f)
        denovo("danca-conta", 16)
        ateOSegundo(3.6f)
        denovo("danca-ja", 16)
        // Deixa duas passarem, para ver o palco se apagar.
        acertar(Jeito.CALMA.notas, puladas = 30..31) { n ->
            if (n.numero == ouro) denovo("danca-ouro", 340)
            when (n.numero) {
                0 -> denovo("danca-esquerda", 180)
                1 -> denovo("danca-direita", 180)
                6 -> denovo("danca-lampadas", 60)
                9 -> denovo("danca-acende", 180)
                30 -> denovo("danca-careta", 520)
                44 -> denovo("danca-cheia", 130)
                62 -> denovo("danca-batida", 160)
            }
        }
        assertTrue(aprendeu > 0)
        ateOFim()
        denovo("danca-pose", 700)
        denovo("danca-fim", 2_600)
        tela.onNodeWithText("De novo").performClick()
        passar(400)
        tela.onNodeWithContentDescription("Esquerda").assertExists()
    }

    /** As duas mãos juntas, a música inteira sem errar, e de volta à escolha. */
    @Test fun dancaAgitada() {
        montar { Danca() }
        passar(300)
        dancar(Jeito.AGITADA)
        val par = Jeito.AGITADA.notas.first { it.dupla }.numero
        acertar(Jeito.AGITADA.notas) { n ->
            when (n.numero) {
                par - 1 -> denovo("danca-par-vem", 30)
                par + 1 -> denovo("danca-par", 180)
                70 -> denovo("danca-agitada", 60)
            }
        }
        ateOFim()
        denovo("danca-agitada-fim", 2_600)
        tela.onNodeWithContentDescription("3 de 3 estrelas").assertExists()
        tela.onNodeWithContentDescription("Trocar de ritmo").performClick()
        denovo("danca-escolha", 700)
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun dancaBaixa() {
        foto("danca-baixa-comeco", Paleta.ROXO) { LetraGrande { Danca(beto, vestido, listOf(120, 90)) } }
        dancar(Jeito.CALMA)
        ateOSegundo(2.7f)
        denovo("danca-baixa-conta", 16)
        acertar(Jeito.CALMA.notas.take(24)) { n ->
            if (n.numero == 9) denovo("danca-baixa-acende", 180)
            if (n.numero == 23) denovo("danca-baixa", 60)
        }
        ateOFim()
        denovo("danca-baixa-fim", 1_200)
        tela.onNodeWithText("Recorde: 120").assertExists()
    }

    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    @Test fun dancaLarga() {
        montar { Danca(f = vestido) }
        passar(300)
        dancar(Jeito.AGITADA)
        acertar(Jeito.AGITADA.notas.filter { it.em < 21f }) { n -> if (n.numero == 40) denovo("danca-larga", 60) }
    }

    /** Um dedo parado na pista não cala o outro: os dois se revezam nas palmas. */
    @Test fun dancaDoisDedos() {
        montar { Danca() }
        passar(300)
        dancar(Jeito.CALMA)
        ateOSegundo(4.02f)
        val pista = tela.onNodeWithContentDescription("Esquerda")
        pista.performTouchInput { down(0, center) }
        passar(50)
        tela.onNodeWithContentDescription("2 pontos").assertExists()
        ateOSegundo(6.02f)
        pista.performTouchInput { down(1, center + Offset(20f, 0f)) }
        passar(50)
        tela.onNodeWithContentDescription("4 pontos").assertExists()
    }
}
