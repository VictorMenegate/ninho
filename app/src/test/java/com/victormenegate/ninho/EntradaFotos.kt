package com.victormenegate.ninho

import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.victormenegate.ninho.ajustes.AjustesConteudo
import com.victormenegate.ninho.desenho.Carimbo
import com.victormenegate.ninho.desenho.DesenharConteudo
import com.victormenegate.ninho.desenho.Desenho
import com.victormenegate.ninho.desenho.DesenhosConteudo
import com.victormenegate.ninho.desenho.Rascunho
import com.victormenegate.ninho.desenho.tracos
import com.victormenegate.ninho.nuvem.DesenhoGuardado
import com.victormenegate.ninho.tela.Caminho
import com.victormenegate.ninho.tela.ConectarConteudo
import com.victormenegate.ninho.tela.EncontroConteudo
import com.victormenegate.ninho.tela.EntrarConteudo
import com.victormenegate.ninho.tela.Paleta
import org.junit.Test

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

    @Test fun entrar() = foto("entrar") { EntrarConteudo(false, null, false, {}, {}) }

    private fun conectar(nome: String, caminho: Caminho, codigo: String? = null, digitado: String = "", erro: String? = null) =
        foto(nome) { ConectarConteudo(caminho, codigo, 562, digitado, false, erro, {}, {}, {}, {}, {}, {}) }

    @Test fun conectarEscolher() = conectar("conectar-escolher", Caminho.ESCOLHER)
    @Test fun conectarDigitar() = conectar("conectar-digitar", Caminho.DIGITAR, digitado = "4821", erro = "Código errado ou vencido.")
    @Test fun conectarMandar() = conectar("conectar-mandar", Caminho.MANDAR, codigo = "482913")
    @Test fun encontro() = foto("encontro", depoisMs = 2500) { EncontroConteudo(ana) {} }

    @Test fun desenhar() {
        val r = Rascunho().apply { tracos.addAll(desenho(-1, 0xFF2F6BFF).tracos) }
        foto("desenhar") { DesenharConteudo(r, "Beto", Paleta.ROXO, desenhos[0], Paleta.ROXO, {}, {}, {}, {}) }
        tela.onNodeWithText("Mandar").performClick()
        denovo("desenhar-voando", 420)
    }

    @Test fun desenharVazioRoxo() = foto("desenhar-vazio-roxo", Paleta.ROXO) {
        DesenharConteudo(Rascunho().apply { carimbo = Carimbo.PATA }, "Ana", Paleta.AZUL, null, null, {}, {}, {}, {})
    }

    @Test fun mural() = foto("desenhos") { DesenhosConteudo(ana, desenhos, true, false, {}, {}, {}, {}, {}, agora) }
    @Test fun muralVazio() = foto("desenhos-vazio", Paleta.ROXO) { DesenhosConteudo(beto, emptyList(), true, true, {}, {}, {}, {}, {}, agora) }
    @Test fun grande() = foto("desenho-grande") { DesenhosConteudo(ana, desenhos, false, false, {}, {}, {}, {}, {}, agora, "2") }

    @Test fun ajustes() = foto("ajustes") { AjustesConteudo(ana, "Paçoca", emptyMap(), true, false, false, null, {}, {}, {}, {}, {}, {}) }
    @Test fun ajustesRoxo() = foto("ajustes-roxo", Paleta.ROXO) {
        AjustesConteudo(beto.copy(outroNome = "Maria Fernanda"), "Paçoca de Amendoim", emptyMap(), false, true, false, "Sem internet. Tente de novo.", {}, {}, {}, {}, {}, {})
    }
}
