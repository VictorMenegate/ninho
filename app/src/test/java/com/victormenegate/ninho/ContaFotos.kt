package com.victormenegate.ninho

import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import com.google.firebase.Timestamp
import com.victormenegate.ninho.ajustes.ContaConteudo
import com.victormenegate.ninho.ajustes.ContaDe
import com.victormenegate.ninho.ajustes.NaConta
import com.victormenegate.ninho.ajustes.tituloDa
import com.victormenegate.ninho.nuvem.Antes
import com.victormenegate.ninho.tela.ComSenha
import com.victormenegate.ninho.tela.EntrarConteudo
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.oQueHouve
import com.victormenegate.ninho.tela.pecas.ConteudoDaFolha
import com.victormenegate.ninho.tela.pecas.lembrarTarefa
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.robolectric.annotation.Config

class ContaFotos : Fotos() {
    private val feito = mutableListOf<String>()

    private fun seguir() = tela.mainClock.advanceTimeBy(300)

    private fun conta(nome: String, de: ContaDe, onde: NaConta = NaConta.MENU, cor: Paleta = Paleta.AZUL) = foto(nome, cor) {
        var aqui by remember { mutableStateOf(onde) }
        Surface {
            ConteudoDaFolha(tituloDa(aqui, de)) {
                ContaConteudo(
                    de, aqui, lembrarTarefa(), { aqui = it }, { feito += "fechar" }, { feito += "sair" }, { feito += "desconectar" },
                    { motivo, texto -> feito += "$motivo: $texto"; aqui = NaConta.DENUNCIADO }, { feito += "apagar" },
                )
            }
        }
    }

    @Test fun `do menu se desconecta, com uma pergunta no meio`() {
        conta("conta", ContaDe("Beto"))
        tela.onNodeWithText("Desconectar de Beto").performClick()
        denovo("conta-desconectar")
        assertEquals(emptyList<String>(), feito)
        tela.onNodeWithText("Desconectar").performClick()
        seguir()
        assertEquals(listOf("desconectar"), feito)
    }

    @Test fun `sair tambem pergunta antes`() {
        conta("conta-roxa", ContaDe("Maria Fernanda"), cor = Paleta.ROXO)
        tela.onNodeWithText("Sair da conta").performClick()
        denovo("conta-sair")
        tela.onNodeWithText("Sair").performClick()
        seguir()
        assertEquals(listOf("sair"), feito)
    }

    @Test fun `apagar so depois de escrever a palavra`() {
        conta("conta-apagar", ContaDe("Beto"), NaConta.APAGAR)
        tela.onNodeWithText("Apagar tudo").assertIsNotEnabled()
        tela.onNodeWithText("Escreva “apagar”").performTextReplacement("apaga")
        seguir()
        tela.onNodeWithText("Apagar tudo").assertIsNotEnabled()
        tela.onNodeWithText("apaga").performTextReplacement(" Apagar ")
        denovo("conta-apagar-escrito")
        tela.onNodeWithText("Apagar tudo").assertIsEnabled().performClick()
        seguir()
        assertEquals(listOf("apagar"), feito)
    }

    @Test fun `a denuncia pede o motivo, e depois oferece desconectar`() {
        conta("conta-denunciar", ContaDe("Beto"), NaConta.DENUNCIAR, Paleta.ROXO)
        tela.onNodeWithText("Denunciar").assertIsNotEnabled()
        tela.onNodeWithText("Ofensa ou ameaça").performClick()
        tela.onNodeWithText("Conte, se quiser").performTextReplacement("Me xingou no recado")
        denovo("conta-denunciar-escrito")
        tela.onNodeWithText("Denunciar").performClick()
        denovo("conta-denunciado")
        tela.onNodeWithText("Desconectar").performClick()
        seguir()
        assertEquals(listOf("ofensa: Me xingou no recado", "desconectar"), feito)
    }

    @Config(qualifiers = "pt-rBR-w360dp-h380dp-xhdpi")
    @Test fun `com o teclado aberto o botao da denuncia continua a vista`() {
        conta("conta-denunciar-teclado", ContaDe("Beto"), NaConta.DENUNCIAR)
        tela.onNodeWithText("Agora não").performClick()
        seguir()
        assertEquals(listOf("fechar"), feito)
    }

    @Test fun `quem ja se desconectou ainda denuncia, e nao tem de quem se desconectar`() {
        conta("conta-sem-par", ContaDe(null, temNinhoGuardado = true))
        tela.onNodeWithText("Desconectar", substring = true).assertDoesNotExist()
        tela.onNodeWithText("Denunciar seu par").performClick()
        seguir()
        tela.onNodeWithText("Outra coisa").performClick()
        seguir()
        tela.onNodeWithText("Denunciar").performClick()
        seguir()
        tela.onNodeWithText("Certo").performClick()
        seguir()
        assertEquals(listOf("outro: ", "fechar"), feito)
    }

    @Test fun `quem nunca teve par so sai ou apaga`() {
        conta("conta-sozinha", ContaDe(null))
        tela.onNodeWithText("Denunciar", substring = true).assertDoesNotExist()
        tela.onNodeWithText("Apagar conta").assertExists()
    }

    @Test fun `segurar o nome do app abre a entrada com senha`() {
        montar { EntrarConteudo(false, null, false, {}, {}, { feito += "senha" }) }
        tela.onNodeWithText("Ninho").performTouchInput { longClick() }
        seguir()
        assertEquals(listOf("senha"), feito)
    }

    @Test fun `a entrada com senha espera os dois campos`() {
        foto("entrar-senha") { Surface { ConteudoDaFolha("Entrar com senha") { ComSenha(false, null) { e, s -> feito += "$e $s" } } } }
        tela.onNodeWithText("E-mail").performTextReplacement("ana@example.com ")
        seguir()
        tela.onNodeWithText("Entrar").assertIsNotEnabled()
        tela.onNodeWithText("Senha").performTextReplacement("segredo")
        seguir()
        tela.onNodeWithText("Entrar").performClick()
        seguir()
        assertEquals(listOf("ana@example.com segredo"), feito)
    }

    @Test fun `o ninho de antes vale ate o prazo, e a tela diz o dia`() {
        val prazo = LocalDate.of(2027, 1, 28).atTime(15, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val gravado = mapOf("casal" to "c", "ate" to Timestamp(Date(prazo)))
        assertEquals(Antes.Guardado(prazo, "c"), Antes.de(gravado, prazo - 1))
        assertNull(Antes.de(gravado, prazo))
        assertEquals(Antes.Apagado, Antes.de(mapOf("apagada" to true), prazo))
        assertNull(Antes.de(null, prazo))
        assertEquals(
            "O ninho de vocês está guardado até 28 de janeiro. Se vocês dois se juntarem de novo, ele volta.", oQueHouve(Antes.Guardado(prazo)),
        )
    }
}
