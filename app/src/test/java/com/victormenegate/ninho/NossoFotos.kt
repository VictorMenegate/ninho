package com.victormenegate.ninho

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import com.victormenegate.ninho.afazeres.Afazer
import com.victormenegate.ninho.afazeres.FormDoAfazer
import com.victormenegate.ninho.afazeres.Tipo
import com.victormenegate.ninho.datas.Data
import com.victormenegate.ninho.datas.EscolherDia
import com.victormenegate.ninho.datas.FormDaData
import com.victormenegate.ninho.humor.Humor
import com.victormenegate.ninho.humor.HumorConteudo
import com.victormenegate.ninho.humor.HumorDoDia
import com.victormenegate.ninho.nosso.NossoConteudo
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.pecas.BarraDeBaixo
import com.victormenegate.ninho.tela.pecas.ConteudoDaFolha
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config

class NossoFotos : Fotos() {
    private val hoje = LocalDate.parse("2026-12-23")
    private val datas = listOf(
        Data("n", "Natal na casa da vó", LocalDate.parse("2020-12-25"), true, "presente", "ana"),
        Data("a", "Nosso namoro", LocalDate.parse("2023-05-14"), true, "coracao", "ana"),
        Data("v", "Viagem para a praia com um nome bem comprido", LocalDate.parse("2027-01-10"), false, "mala", "beto"),
        Data("p", "Show", LocalDate.parse("2026-11-01"), false, "estrela", "beto"),
    )
    private val planos = listOf(
        Afazer("1", "Ver o pôr do sol no parque", dia = hoje, tipo = Tipo.PASSEIO),
        Afazer("2", "Cozinhar aquela receita de lasanha que a gente viu e nunca teve coragem de tentar", tipo = Tipo.COMER),
        Afazer("3", "Comprar ração do cachorro", feito = true, feitoPor = "beto"),
    )
    private val humores = listOf(HumorDoDia("beto", hoje, Humor.APAIXONADO, "Saudade de você o dia inteiro"))

    @Composable
    private fun ComBarra(conteudo: @Composable () -> Unit) = Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) { conteudo() }
        BarraDeBaixo(Rota.NOSSO, {})
    }

    /** A rolagem só anda com o relógio solto. */
    private fun rolarAte(texto: String) = tela.onNodeWithText(texto).also {
        tela.mainClock.autoAdvance = true
        it.performScrollTo()
        tela.mainClock.autoAdvance = false
    }

    @Test fun cheio() {
        var lista by mutableStateOf(planos)
        foto("nosso-cheio") {
            ComBarra {
                NossoConteudo(ana, hoje, humores, datas, lista, faltamNoMercado = 3, aoMarcar = { id, feito ->
                    lista = lista.map { if (it.id == id) it.copy(feito = feito, feitoPor = "ana".takeIf { feito }) else it }
                })
            }
        }
        rolarAte("Escolhe pra gente")
        denovo("nosso-sortear")
        rolarAte("Ver o pôr do sol no parque").performClick()
        denovo("nosso-riscando", 450)
        assertEquals(true, lista.first().feito)
        tela.mainClock.advanceTimeBy(1_500)
        rolarAte("Feitos (2)").performClick()
        tela.mainClock.advanceTimeBy(800)
        rolarAte("Esconder feitos")
        denovo("nosso-feitos")
    }

    @Test fun osDois() = foto("nosso-dois", depoisMs = 1_500) {
        ComBarra {
            NossoConteudo(
                ana, hoje, listOf(HumorDoDia("ana", hoje, Humor.FELIZ), HumorDoDia("beto", hoje, Humor.APAIXONADO)),
                listOf(datas[2].copy(titulo = "Viagem para a praia"), datas[1]), planos,
            )
        }
    }

    /** A Ana marca, o servidor paga, e os ossinhos voam da linha até a etiqueta, que só então sai. Amanhã tem outro. */
    @Test fun rende() {
        var ela by mutableStateOf(ana)
        var dia by mutableStateOf(hoje)
        var lista by mutableStateOf(planos)
        foto("nosso-rende") {
            ComBarra {
                NossoConteudo(ela, dia, humores, emptyList(), lista, aoMarcar = { id, _ ->
                    lista = lista.map { if (it.id == id) it.copy(feito = true, feitoPor = "ana") else it }
                })
            }
        }
        val etiqueta = "Um por dia rende 10 ossinhos para cada"
        rolarAte("Ver o pôr do sol no parque").performClick()
        tela.mainClock.advanceTimeBy(700)
        tela.onNodeWithContentDescription(etiqueta).assertExists()
        tela.runOnIdle { ela = ana.copy(ultimoPrograma = hoje) }
        denovo("nosso-rendendo", 900)
        tela.onNodeWithContentDescription(etiqueta).assertExists()
        tela.mainClock.advanceTimeBy(2_000)
        tela.onNodeWithContentDescription(etiqueta).assertDoesNotExist()
        tela.runOnIdle { dia = hoje.plusDays(1) }
        tela.waitForIdle()
        tela.mainClock.advanceTimeBy(300)
        tela.onNodeWithContentDescription(etiqueta).assertExists()
    }

    @Config(qualifiers = "w360dp-h720dp-xhdpi")
    @Test fun letraGrande() = foto("nosso-letra-grande", Paleta.ROXO) {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) {
            ComBarra { NossoConteudo(beto, hoje, emptyList(), emptyList(), planos) }
        }
    }

    @Test fun vazio() = foto("nosso-vazio-roxo", Paleta.ROXO) { ComBarra { NossoConteudo(beto, hoje, emptyList(), emptyList(), emptyList()) } }

    /** No celular pequeno só o fim das ideias passa da barra. */
    @Config(qualifiers = "w360dp-h720dp-xhdpi")
    @Test fun vazioPequeno() = foto("nosso-vazio-pequeno") { ComBarra { NossoConteudo(ana, hoje, emptyList(), emptyList(), emptyList()) } }

    @Test fun tudoFeito() = foto("nosso-tudo-feito", Paleta.ROXO) {
        ComBarra { NossoConteudo(beto, hoje, humores, emptyList(), planos.takeLast(1)) }
    }

    @Test fun festa() = foto("nosso-hoje", depoisMs = 1_500) {
        val meu = HumorDoDia("ana", hoje, Humor.FELIZ, "")
        ComBarra { NossoConteudo(ana, hoje, listOf(meu), listOf(datas[0].copy(titulo = "Nosso namoro", dia = hoje.minusYears(3), icone = "coracao")) + datas.drop(1), planos) }
    }

    /** Os últimos dias dos dois, com o de hoje da Ana por contar. */
    private val historia = listOf(HumorDoDia("beto", hoje, Humor.TRISTE, "Hoje o dia foi comprido, queria só um abraço e um chocolate")) + (1L..13L).flatMap { i ->
        listOfNotNull(
            HumorDoDia("ana", hoje.minusDays(i), Humor.entries[(i % 6).toInt()]).takeIf { i % 4 != 0L },
            HumorDoDia("beto", hoje.minusDays(i), Humor.entries[((i + 2) % 6).toInt()]).takeIf { i % 5 != 2L },
        )
    }

    @Test fun `tocar no humor ja conta, e so entao aparece o recado`() {
        var todos by mutableStateOf(historia)
        val contados = mutableListOf<Humor>()
        var recados = 0
        foto("humor") {
            HumorConteudo(ana, hoje, todos, aoMandarRecado = { recados++ }) {
                contados += it
                todos = listOf(HumorDoDia("ana", hoje, it)) + todos.filterNot { um -> um.autor == "ana" && um.dia == hoje }
            }
        }
        tela.onNodeWithText("Mandar recado").assertDoesNotExist()
        tela.onNodeWithContentDescription("De boa").performClick()
        denovo("humor-contado", 1_200)
        // Tocar no mesmo não conta de novo; em outro, troca.
        tela.onNodeWithContentDescription("De boa").performClick()
        tela.mainClock.advanceTimeBy(500)
        tela.onNodeWithContentDescription("Feliz").performClick()
        tela.mainClock.advanceTimeBy(500)
        assertEquals(listOf(Humor.TRANQUILO, Humor.FELIZ), contados)
        tela.onNodeWithText("Mandar recado").performClick()
        assertEquals(1, recados)
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun humorPequeno() = foto("humor-pequeno-roxo", Paleta.ROXO) {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) {
            HumorConteudo(beto, hoje, historia + HumorDoDia("ana", hoje, Humor.BRAVO))
        }
    }

    @Test fun formData() = foto("nosso-form-data") {
        Box(Modifier.background(Color.White)) { ConteudoDaFolha("Editar data") { FormDaData(datas[1], "", {}, {}) } }
    }

    @Test fun dataNova() {
        foto("nosso-data-ideia-base", Paleta.ROXO) {
            Box(Modifier.background(Color.White)) { ConteudoDaFolha("Nova data") { FormDaData(null, "Nosso namoro", {}, {}) } }
        }
        tela.onNodeWithText("Voltar").performClick()
        denovo("nosso-data-ideia")
    }

    @Test fun formPlano() = foto("nosso-form-plano", Paleta.ROXO) {
        Box(Modifier.background(Color.White)) { ConteudoDaFolha("Fazer juntos") { FormDoAfazer(Afazer("", ""), hoje, {}, {}) } }
    }

    @Test fun calendario() {
        foto("nosso-calendario-base") { EscolherDia(hoje, {}, {}) }
        tela.onNode(isDialog()).captureRoboImage("build/fotos/nosso-calendario.png")
    }
}
