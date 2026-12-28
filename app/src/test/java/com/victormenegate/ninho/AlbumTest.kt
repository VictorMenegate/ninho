package com.victormenegate.ninho

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.album.Arte
import com.victormenegate.ninho.album.Caderno
import com.victormenegate.ninho.album.Fatos
import com.victormenegate.ninho.album.Grupo
import com.victormenegate.ninho.album.Marco
import com.victormenegate.ninho.album.coladas
import com.victormenegate.ninho.album.figurinhas
import com.victormenegate.ninho.album.marcosQueFaltam
import com.victormenegate.ninho.album.novas
import com.victormenegate.ninho.album.semRepetir
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Tesouro
import com.victormenegate.ninho.nuvem.DiasCuidados
import com.victormenegate.ninho.tela.pecas.figuraDe
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AlbumTest {
    private val contexto = ApplicationProvider.getApplicationContext<Application>()
    private val contrato = Contrato.de(contexto)
    private val todas = figurinhas(contrato)
    private val agora = 1_800_000_000_000L
    private val recem = Filhote(nome = "Golden", nasceu = agora, xp = 0, necessidades = emptyMap())

    private fun fatos(f: Filhote = recem, dias: Int = 0, marcos: Map<Marco, Int> = emptyMap()) = Fatos(f, dias, agora, marcos)
    private fun coladas(f: Fatos) = coladas(todas, f, emptySet())
    private fun uma(id: String) = todas.first { it.id == id }

    @Test fun `quem acabou de chegar nao tem nenhuma`() = assertEquals(emptySet<String>(), coladas(fatos()))

    @Test fun `cada grupo enche as linhas de tres`() {
        for (g in Grupo.entries) assertEquals("$g", 0, todas.count { it.grupo == g } % 3)
        assertEquals(todas.size, todas.map { it.id }.toSet().size)
    }

    @Test fun `primeira vez vem das ultimas acoes`() {
        // Treinar um truque não é ter aprendido, e não tem figurinha própria.
        assertEquals(setOf("carinho", "esconde"), coladas(fatos(recem.copy(ultimas = mapOf("carinho" to 1L, "esconde" to 2L, "truque" to 3L)))))
        assertEquals(setOf("tesouro"), coladas(fatos(recem.copy(tesouro = Tesouro("2026-12-23", "ana", 8, null)))))
    }

    @Test fun `truque cola quando ele aprende e sabe-tudo quando aprende todos`() {
        val vezes = contrato.vezesParaAprender
        val quase = fatos(recem.copy(truques = mapOf("sentar" to vezes, "pata" to vezes - 1)))
        assertEquals(setOf("truque-sentar"), coladas(quase))
        assertEquals(vezes - 1, uma("truque-pata").quanto(quase))
        assertEquals(1, uma("sabe-tudo").quanto(quase))
        assertTrue("sabe-tudo" in coladas(fatos(recem.copy(truques = contrato.truques.associate { it.id to vezes + 3 }))))
    }

    @Test fun `nivel e tempo de vida`() {
        val nivel8 = recem.copy(xp = 7 * contrato.xpPorNivel)
        assertEquals(setOf("nivel-3", "nivel-5", "nivel-8"), coladas(fatos(nivel8)))
        val dia = 86_400_000L
        assertEquals(29, uma("um-mes").quanto(fatos(recem.copy(nasceu = agora - 29 * dia - 5))))
        assertEquals(setOf("um-mes"), coladas(fatos(recem.copy(nasceu = agora - 30 * dia))))
    }

    @Test fun `os dias cuidados colam as de 3, 7 e 30, com os ids de sempre`() {
        assertEquals(setOf("sequencia-3", "sequencia-7"), coladas(fatos(dias = 9)))
        assertEquals(9, uma("sequencia-30").quanto(fatos(dias = 9)))
        assertEquals(setOf("sequencia-3", "sequencia-7", "sequencia-30"), coladas(fatos(dias = 30)))
    }

    /** O total nasce no primeiro cuidado: antes disso o app já parte da maior sequência, e ninguém vê o zero. */
    @Test fun `casal de antes comeca com o recorde`() {
        val antiga = mapOf("dias" to 1L, "ultimoDia" to "2026-12-23", "recorde" to 8L)
        assertEquals(DiasCuidados(8, "2026-12-23"), DiasCuidados.de(null, antiga))
        assertEquals(DiasCuidados(4, "2026-12-01"), DiasCuidados.de(null, mapOf("dias" to 4L, "ultimoDia" to "2026-12-01")))
        assertEquals(DiasCuidados(9, "2026-12-24"), DiasCuidados.de(mapOf("total" to 9L, "ultimoDia" to "2026-12-24"), antiga))
        assertEquals(DiasCuidados(), DiasCuidados.de(null, null))
    }

    @Test fun `ir e voltar da casa nao pergunta tudo de novo`() = runBlocking {
        var vezes = 0
        suspend fun perguntar(agora: Long, conferir: Boolean = false) =
            semRepetir("casal-de-teste/marcos", agora, setOf(Marco.DESENHO), conferir) { vezes++; mapOf(Marco.DESENHO to vezes) }
        assertEquals(mapOf(Marco.DESENHO to 1), perguntar(1_000))
        assertEquals(mapOf(Marco.DESENHO to 1), perguntar(60_000))
        assertEquals(mapOf(Marco.DESENHO to 2), perguntar(61_000, conferir = true))
        assertEquals(mapOf(Marco.DESENHO to 2), perguntar(120_000))
        assertEquals(mapOf(Marco.DESENHO to 3), perguntar(200_000))
    }

    @Test fun `resposta pela metade nao fica valendo`() = runBlocking {
        val respostas = ArrayDeque(listOf(mapOf(Marco.VALE to 1), mapOf(Marco.VALE to 1, Marco.DATA to 1), emptyMap()))
        suspend fun perguntar(agora: Long) =
            semRepetir("casal-sem-rede/marcos", agora, setOf(Marco.VALE, Marco.DATA), false) { respostas.removeFirst() }
        assertEquals(mapOf(Marco.VALE to 1), perguntar(1_000))
        assertEquals(mapOf(Marco.VALE to 1, Marco.DATA to 1), perguntar(2_000))
        assertEquals(mapOf(Marco.VALE to 1, Marco.DATA to 1), perguntar(3_000))
    }

    @Test fun `roupa e casa vem do que ele tem`() {
        val f = recem.copy(tem = setOf("sala", "flor", "laco", "gorro", "oculos", "praia"))
        assertEquals(setOf("roupa", "casa-praia"), coladas(fatos(f)))
        assertTrue("roupas" in coladas(fatos(f.copy(tem = f.tem + "coroa"))))
    }

    @Test fun `os dois juntos`() {
        val marcos = mapOf(Marco.DESENHO to 1, Marco.VALE to 1, Marco.DATA to 0, Marco.HUMORES to 4)
        assertEquals(setOf("desenho", "vale"), coladas(fatos(marcos = marcos)))
        assertTrue("humores" in coladas(fatos(marcos = mapOf(Marco.HUMORES to 6))))
    }

    @Test fun `o que se ganhou nao descola`() {
        assertEquals(setOf("sequencia-3", "data"), coladas(todas, fatos(), setOf("sequencia-3", "data")))
    }

    @Test fun `so pergunta ao banco o que falta`() {
        assertEquals(Marco.entries.toSet(), marcosQueFaltam(todas, emptySet()))
        assertEquals(setOf(Marco.PEDIDO), marcosQueFaltam(todas, todas.map { it.id }.toSet() - "pedido" - "nivel-12"))
    }

    @Test fun `as novas saem na ordem da parede`() {
        assertEquals(listOf("banho", "vale"), novas(todas, setOf("vale", "banho", "comer"), setOf("comer")).map { it.id })
    }

    @Test fun `o caderno lembra por casal`() {
        Caderno(contexto, "a").apply { ganhar(setOf("comer", "vale")); ver("comer"); contarHumores(setOf("feliz")); contarHumores(setOf("triste")) }
        val outra = Caderno(contexto, "a")
        assertEquals(setOf("feliz", "triste"), outra.humores)
        assertEquals(setOf("comer", "vale"), outra.ganhas)
        assertEquals(setOf("comer"), outra.vistas)
        assertEquals(emptySet<String>(), Caderno(contexto, "b").ganhas)
    }

    @Test fun `toda figura existe`() {
        val estrela = figuraDe(contexto, "obj_estrela")
        for (f in todas) when (val a = f.arte) {
            is Arte.Objeto -> if (a.figura != "obj_estrela") assertNotEquals(a.figura, estrela, figuraDe(contexto, a.figura))
            is Arte.Lugarzinho -> assertNotEquals(a.cenario, estrela, figuraDe(contexto, "cenario_" + a.cenario))
            is Arte.Pose -> assertFalse(a.segurando != null && figuraDe(contexto, "obj_" + a.segurando) == estrela)
        }
    }
}
