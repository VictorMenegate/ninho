package com.victormenegate.ninho

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.album.AlbumConteudo
import com.victormenegate.ninho.album.Fatos
import com.victormenegate.ninho.album.Marco
import com.victormenegate.ninho.album.Recortes
import com.victormenegate.ninho.album.coladas
import com.victormenegate.ninho.album.figurinhas
import com.victormenegate.ninho.album.recortar
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Tesouro
import com.victormenegate.ninho.filhote.brincar.METAS
import com.victormenegate.ninho.tela.Paleta
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config

class AlbumFotos : Fotos() {
    private val contexto = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val contrato = Contrato.de(contexto)
    private val todas = figurinhas(contrato)
    private val agora = 1_800_000_000_000L
    private val filhote = Filhote(
        nome = "Golden", nasceu = agora - 12 * 86_400_000L, xp = 130, necessidades = emptyMap(),
        ultimas = listOf("comer", "banho", "bolinha", "cabo", "passeio").associateWith { 1L },
        tem = setOf("sala", "flor", "gravata", "praia"), truques = mapOf("sentar" to 5, "pata" to 6, "latir" to 2),
    )
    private val fatos = Fatos(filhote, 7, agora, mapOf(Marco.DESENHO to 1, Marco.RECADO to 1, Marco.HUMORES to 4))
    private val abertas = mutableListOf<Rota>()
    private var vistas by mutableStateOf(emptySet<String>())

    @Composable
    private fun Album(fatos: Fatos = this.fatos) {
        val ganhas = remember(fatos) { coladas(todas, fatos, emptySet()) }
        val recortes = remember { Recortes(contexto).also { runBlocking { it.preparar(todas, ganhas, vistas) } } }
        AlbumConteudo(todas, fatos, ganhas, vistas, recortes, { vistas = vistas + it }, { abertas += it }, {})
    }

    /** Rolar é animado: só com o relógio solto. */
    private fun rolarAte(descricao: String) {
        tela.mainClock.autoAdvance = true
        tela.onNodeWithContentDescription(descricao).performScrollTo()
        tela.mainClock.autoAdvance = false
    }

    private fun tocar(descricao: String) {
        rolarAte(descricao)
        tela.onNodeWithContentDescription(descricao).performClick()
        // A vaga não se mexe ao toque: sem isto a escrita do estado esperaria a foto seguinte.
        tela.waitForIdle()
    }

    /** O recorte grande sai de outra linha. */
    private fun esperarRecorte() {
        tela.mainClock.advanceTimeBy(100)
        Thread.sleep(600)
        tela.waitForIdle()
    }

    /** Todas de uma vez, coladas e em molde, para conferir cada recorte. */
    @Test fun recortes() {
        val lado = 170
        val porLinha = 12
        for (colada in listOf(true, false)) {
            val folha = Bitmap.createBitmap(lado * porLinha, lado * ((todas.size + porLinha - 1) / porLinha), Bitmap.Config.ARGB_8888)
            val tela = android.graphics.Canvas(folha).apply { drawColor(0xFFBBD6FF.toInt()) }
            for ((i, f) in todas.withIndex()) {
                tela.drawBitmap(recortar(contexto, f.arte, colada, lado), (i % porLinha * lado).toFloat(), (i / porLinha * lado).toFloat(), null)
            }
            File("build/fotos/album-recortes-${if (colada) "coladas" else "moldes"}.png").apply { parentFile?.mkdirs() }
                .outputStream().use { folha.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    /** Quem chegou ao fim: cada folha cheia, com a etiqueta de completo. */
    @Test fun cheio() {
        val tudo = Fatos(
            filhote.copy(
                nivel = 50, nasceu = agora - 400 * 86_400_000L, ultimas = Acao.entries.associate { it.id to 1L }, mora = "noite",
                tesouro = Tesouro("2026-12-23", "ana", 8, null),
                tem = contrato.itens.map { it.id }.toSet(), truques = contrato.truques.associate { it.id to it.vezes },
                pecas = contrato.ninho.flatMap { l -> l.pecas.map { it.id } }.toSet(), vaquinhas = mapOf("banco" to mapOf("ana" to 30, "beto" to 30)),
            ),
            365, agora, Marco.entries.associateWith { 50 }, METAS.keys.associateWith { 3 },
        )
        vistas = coladas(todas, tudo, emptySet())
        assertEquals(todas.map { it.id }.toSet(), vistas)
        foto("album-cheio") { Album(tudo) }
        for ((i, ate) in listOf("Campeão, colada", "365 dias, colada", "Ninho cheio, colada", "Todo humor, colada").withIndex()) {
            rolarAte(ate)
            denovo("album-cheio-${i + 1}")
        }
    }

    /** Com a letra em 130% a dica continua com as duas linhas. */
    @Config(qualifiers = "w360dp-h740dp-xhdpi")
    @Test fun letraGrande() {
        vistas = coladas(todas, fatos, emptySet())
        foto("album-letra-grande") {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) { Album() }
        }
    }

    @Test fun parede() {
        vistas = coladas(todas, fatos, emptySet())
        foto("album-parede") { Album() }
        rolarAte("Falta: Marque uma data")
        denovo("album-fim")
        tocar("Dá a pata, colada")
        denovo("album-virando", 120)
        esperarRecorte()
        denovo("album-costas", 900)
        tela.onNodeWithText("Ele aprendeu!").assertExists()
    }

    @Test fun falta() {
        vistas = coladas(todas, fatos, emptySet())
        foto("album-falta-roxo", Paleta.ROXO) { Album() }
        tocar("Falta: Ensine “Fala”")
        esperarRecorte()
        denovo("album-falta-roxo", 1_200)
        tela.onNodeWithText("Bora!").performClick()
        assertEquals(listOf(Rota.TRUQUES), abertas)
    }

    @Config(qualifiers = "w900dp-h675dp-hdpi")
    @Test fun aberto() {
        vistas = coladas(todas, fatos, emptySet())
        foto("album-aberto") { Album() }
        tocar("Dá a pata, colada")
        esperarRecorte()
        denovo("album-aberto-costas", 900)
    }

    /** A nova cola na frente da pessoa e só então conta como vista. */
    @Test fun colando() {
        vistas = coladas(todas, fatos, emptySet()) - "passeio" - "casa-praia"
        foto("album-voando", depoisMs = 960) { Album() }
        assertEquals(false, "passeio" in vistas)
        denovo("album-batendo", 330)
        assertEquals(true, "passeio" in vistas)
        tela.mainClock.advanceTimeBy(4_000)
        assertEquals(coladas(todas, fatos, emptySet()), vistas)
        denovo("album-colou")
    }

    @Test fun `na primeira visita todas colam depressa`() {
        foto("album-vazio-roxo", Paleta.ROXO, depoisMs = 200) { Album(Fatos(filhote.copy(xp = 0), 7, agora)) }
        tela.mainClock.advanceTimeBy(12_000)
        assertEquals(coladas(todas, Fatos(filhote.copy(xp = 0), 7, agora), emptySet()), vistas)
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun baixa() {
        vistas = coladas(todas, fatos, emptySet())
        foto("album-baixa") { Album() }
        tocar("Falta: Compre “Noite estrelada”")
        esperarRecorte()
        denovo("album-baixa-falta", 1_200)
    }
}
