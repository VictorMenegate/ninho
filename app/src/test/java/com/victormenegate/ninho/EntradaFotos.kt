package com.victormenegate.ninho

import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.ajustes.AjustesConteudo
import com.victormenegate.ninho.ajustes.Avisos
import com.victormenegate.ninho.ajustes.BateriaConteudo
import com.victormenegate.ninho.ajustes.WidgetDoApp
import com.victormenegate.ninho.ajustes.WidgetsConteudo
import com.victormenegate.ninho.desenho.Carimbo
import com.victormenegate.ninho.desenho.DesenharConteudo
import com.victormenegate.ninho.desenho.Desenho
import com.victormenegate.ninho.desenho.DesenhosConteudo
import com.victormenegate.ninho.desenho.Rascunho
import com.victormenegate.ninho.desenho.tracos
import com.victormenegate.ninho.nuvem.Antes
import com.victormenegate.ninho.nuvem.DesenhoGuardado
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.BatizadoConteudo
import com.victormenegate.ninho.tela.Caminho
import com.victormenegate.ninho.tela.ConectarConteudo
import com.victormenegate.ninho.tela.ConviteConteudo
import com.victormenegate.ninho.tela.EncontroConteudo
import com.victormenegate.ninho.tela.EntrarConteudo
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.pecas.ConteudoDaFolha
import com.victormenegate.ninho.tela.pecas.Esperando
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

class EntradaFotos : Fotos() {
    private val agora = 1_800_000_000_000L

    private fun desenho(papel: Long, cor: Long) = Desenho(
        papel.toInt(),
        Carimbo.CORACAO.tracos(360, 420, 260, cor.toInt()) +
            Carimbo.ESTRELA.tracos(760, 240, 160, 0xFFFFC145.toInt()) +
            Carimbo.PATA.tracos(680, 730, 190, 0xFF24304D.toInt()),
    )

    private val desenhos = listOf(
        DesenhoGuardado("1", "beto", agora - 300_000, desenho(0xFFFFF1D2, 0xFFF0574A)),
        DesenhoGuardado("2", "ana", agora - 3_600_000, desenho(0xFFFFFFFF, 0xFF2F6BFF)),
        DesenhoGuardado("3", "beto", agora - 86_400_000, desenho(0xFF1B2A41, 0xFF8748F5)),
        DesenhoGuardado("4", "ana", agora - 90_000_000, desenho(0xFFCFE8F5, 0xFFFF7FAE)),
    )

    @Test fun entrar() = foto("entrar") { EntrarConteudo(false, null, false, {}, {}, {}) }

    private fun conectar(
        nome: String, caminho: Caminho, codigo: String? = null, digitado: String = "", erro: String? = null, ocupado: Boolean = false, antes: Antes? = null,
    ) = foto(nome) { ConectarConteudo(antes, caminho, codigo, 86_000_000, digitado, ocupado, erro, {}, {}, {}, {}, {}, {}) }

    @Config(qualifiers = BAIXA)
    @Test fun entrarBaixa() = foto("entrar-baixa") { EntrarConteudo(false, "Não deu para entrar. Veja a internet.", false, {}, {}, {}) }

    @Test fun conectarEscolher() = conectar("conectar-escolher", Caminho.ESCOLHER)
    @Config(qualifiers = BAIXA)
    @Test fun conectarBaixa() = conectar("conectar-baixa", Caminho.ESCOLHER)
    @Config(qualifiers = BAIXA)
    @Test fun conectarGuardado() = conectar("conectar-guardado", Caminho.ESCOLHER, antes = Antes.Guardado(agora))
    @Test fun conectarApagado() = conectar("conectar-apagado", Caminho.ESCOLHER, antes = Antes.Apagado)
    @Test fun conectarDigitar() = conectar("conectar-digitar", Caminho.DIGITAR, digitado = "4821", erro = "Código errado ou vencido.")
    @Test fun conectarMandar() = conectar("conectar-mandar", Caminho.MANDAR, codigo = "482913")
    @Config(qualifiers = BAIXA)
    @Test fun conectarMandarBaixa() = conectar("conectar-mandar-baixa", Caminho.MANDAR, codigo = "700086")
    @Test fun conectarMandarIndo() = conectar("conectar-mandar-indo", Caminho.MANDAR, ocupado = true)
    @Test fun conectarMandarSemRede() = conectar("conectar-mandar-sem-rede", Caminho.MANDAR, erro = "Sem internet. Tente de novo.")
    @Test fun encontro() = foto("encontro", depoisMs = 2500) { EncontroConteudo(ana) {} }

    private fun batizado(nome: String, dele: String?, quem: String?, escrito: String = "", cor: Paleta = Paleta.AZUL) =
        foto(nome, cor, depoisMs = 1500) { BatizadoConteudo(dele, quem, escrito, false, null, {}, {}, {}) }

    @Test fun batizando() = batizado("batizado", null, null, "Paçoca")
    @Config(qualifiers = "pt-rBR-w360dp-h380dp-xhdpi")
    @Test fun batizandoComTeclado() = batizado("batizado-teclado", null, null, "Paçoca", Paleta.ROXO)
    @Test fun batizou() = batizado("batizado-outro", "Paçoca", "Beto")

    @Test fun convite() = foto("avisos-convite", Paleta.ROXO) {
        Surface { ConteudoDaFolha("Saber na hora?") { ConviteConteudo("Ana", {}, {}) } }
    }

    private fun desenhar(nome: String, s: Sessao.Juntos, r: Rascunho, ultimo: DesenhoGuardado? = null) = foto(nome, s.minhaCor) {
        var chegou by remember { mutableStateOf(false) }
        DesenharConteudo(r, s, ultimo, emptyMap(), chegou, {}, {}, { chegou = true })
    }

    @Test fun desenhar() {
        desenhar("desenhar", ana, Rascunho().apply { colar(desenho(-1, 0xFF2F6BFF).tracos) }, desenhos[0])
        tela.onNodeWithText("Mandar pra Beto").performClick()
        denovo("desenhar-dobrando", 420)
        denovo("desenhar-levando", 1_450)
        denovo("desenhar-entregue", 1_120)
        denovo("desenhar-voltando", 850)
        denovo("desenhar-foi", 1_000)
    }

    @Test fun desenharVazioRoxo() = desenhar("desenhar-vazio-roxo", beto, Rascunho().apply { pegarCarimbo(Carimbo.PATA) })

    @Test fun desenharPapel() {
        val r = Rascunho().apply {
            Carimbo.entries.forEachIndexed { i, c -> colar(c.tracos(180 + i % 3 * 320, 280 + i / 3 * 400, 140, CORES[i])) }
        }
        desenhar("desenhar-carimbos", beto, r)
        tela.onNodeWithContentDescription("Papel").performClick()
        denovo("desenhar-papel")
        tela.onNodeWithContentDescription("Papel noite").performClick()
        denovo("desenhar-noite")
    }

    @Config(qualifiers = BAIXA)
    @Test fun desenharBaixa() = desenhar("desenhar-baixa", ana, Rascunho().apply { pegarBorracha() })

    @Config(qualifiers = "pt-rBR-w360dp-h732dp-xhdpi")
    @Test fun desenharEstreita() = desenhar("desenhar-estreita", beto.copy(outroNome = "Maria Fernanda"), Rascunho().apply { pegarPonta(48) })

    private fun mural(
        nome: String, s: Sessao.Juntos, desenhos: List<DesenhoGuardado>, avisos: Avisos = Avisos.DEMORAM, aberto: String? = null, chegou: Boolean = false,
    ) = foto(nome, s.minhaCor, depoisMs = 1_200) { DesenhosConteudo(s, desenhos, true, avisos, {}, {}, {}, {}, {}, agora, aberto, chegou) }

    @Test fun mural() = mural("desenhos", ana, desenhos)
    @Config(qualifiers = "pt-rBR-w852dp-h883dp-hdpi")
    @Test fun muralAberto() = mural("desenhos-aberto", ana, desenhos)
    @Test fun muralVazio() = mural("desenhos-vazio", beto, emptyList(), Avisos.DESLIGADOS)
    @Test fun grande() {
        mural("desenho-grande", ana, desenhos, aberto = "2")
        // A parede fica atrás: o leitor de tela não pode passear por ela.
        tela.onNodeWithText("Desenhar pra Beto").assertDoesNotExist()
        tela.onNodeWithContentDescription("Fechar").performClick()
        tela.mainClock.advanceTimeBy(300)
        tela.onNodeWithText("Desenhar pra Beto").assertExists()
    }
    @Test fun chegou() = mural("desenho-chegou", ana, desenhos, chegou = true)

    // 360 x 640 menos as barras do sistema.
    @Config(qualifiers = "pt-rBR-w360dp-h568dp-xhdpi")
    @Test fun chegouBaixa() {
        mural("desenho-chegou-baixa", ana, desenhos, chegou = true)
        val folha = tela.onNodeWithContentDescription("Desenho de Beto").getUnclippedBoundsInRoot()
        val nome = tela.onAllNodesWithText("Beto", useUnmergedTree = true).onLast().getUnclippedBoundsInRoot()
        assertTrue("o nome cabe na moldura, embaixo do desenho inteiro", nome.bottom - nome.top > 20.dp && nome.bottom <= folha.bottom)
    }

    @Test fun `tocar de novo no widget reabre o desenho fechado`() {
        val nav = Navegador(listOf(Rota.CASA, Rota.DESENHO))
        montar { DesenhosConteudo(ana, desenhos, true, Avisos.DEMORAM, {}, {}, {}, {}, {}, agora, chegou = true, vez = nav.vez) }
        tela.mainClock.advanceTimeBy(1_000)
        tela.onNodeWithContentDescription("Fechar").performClick()
        tela.mainClock.advanceTimeBy(300)
        tela.onNodeWithContentDescription("Fechar").assertDoesNotExist()
        nav.abrir(Rota.DESENHO)
        tela.waitForIdle()
        tela.mainClock.advanceTimeBy(300)
        tela.onNodeWithContentDescription("Fechar").assertExists()
    }

    @Test fun ajustes() = foto("ajustes") { AjustesConteudo(ana, "Paçoca", emptyMap(), 1, Avisos.DESLIGADOS, false, null, {}, {}, {}, {}, {}, {}) }
    @Test fun ajustesRoxo() = foto("ajustes-roxo", Paleta.ROXO) {
        AjustesConteudo(beto.copy(outroNome = "Maria Fernanda"), "Paçoca de Amendoim", emptyMap(), 3, Avisos.DEMORAM, false, "Sem internet. Tente de novo.", {}, {}, {}, {}, {}, {})
    }

    @Config(qualifiers = BAIXA)
    @Test fun ajustesSons() {
        var ligados by mutableStateOf(true)
        var presos by mutableStateOf(true)
        var musica by mutableStateOf(true)
        foto("ajustes-sons", Paleta.ROXO) {
            AjustesConteudo(
                beto, "Paçoca", emptyMap(), 3, Avisos.NA_HORA, false, null, {}, {}, {}, {}, {}, {},
                sons = ligados, mudo = true, aoLigarSons = { ligados = it }, presos = presos, aoLigarPresos = { presos = it },
                musica = musica, aoLigarMusica = { musica = it },
            )
        }
        tela.onRoot().performTouchInput { swipeUp() }
        denovo("ajustes-sons-mudo", 1_500)
        tela.onNodeWithText("Sons").performClick()
        denovo("ajustes-sons-desligados")
        assertFalse(ligados)
        tela.onNodeWithText("Pedidos à vista").performClick()
        denovo("ajustes-presos-desligados")
        assertFalse(presos)
        tela.onNodeWithText("Música").performClick()
        denovo("ajustes-musica-desligada")
        assertFalse(musica)
    }

    @Test fun widgets() = foto("ajustes-widgets") {
        Surface { ConteudoDaFolha("Na tela inicial") { WidgetsConteudo(setOf(WidgetDoApp.DESENHO), true) {} } }
    }

    @Test fun bateria() = foto("ajustes-bateria", Paleta.ROXO) {
        Surface { ConteudoDaFolha("Para chegar na hora") { BateriaConteudo {} } }
    }

    @Test fun bateriaDaLoja() = foto("ajustes-bateria-loja") {
        Surface { ConteudoDaFolha("Para chegar na hora") { BateriaConteudo(naLoja = true) {} } }
    }

    @Test fun esperando() = foto("esperando") { Esperando("Saindo…") }

    private companion object {
        const val BAIXA = "pt-rBR-w360dp-h640dp-xhdpi"
        val CORES = listOf(0xFFF0574A, 0xFF9A5B33, 0xFFFFC145, 0xFF4DBDF0, 0xFFFF7FAE, 0xFFFFC145).map { it.toInt() }
    }
}
