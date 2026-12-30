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
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Tesouro
import com.victormenegate.ninho.filhote.brincar.METAS
import com.victormenegate.ninho.nuvem.DiasCuidados
import com.victormenegate.ninho.tela.pecas.figuraDe
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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

    private fun fatos(f: Filhote = recem, dias: Int = 0, marcos: Map<Marco, Int> = emptyMap(), estrelas: Map<String, Int> = emptyMap()) =
        Fatos(f, dias, agora, marcos, estrelas)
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
        val quase = fatos(recem.copy(truques = mapOf("sentar" to 5, "pata" to 4)))
        assertEquals(setOf("truque-sentar"), coladas(quase))
        assertEquals(4, uma("truque-pata").quanto(quase))
        assertEquals(1, uma("sabe-tudo").quanto(quase))
        assertEquals(9, uma("treinador").quanto(quase))
        // Ele já valia quando os truques eram cinco, e continua valendo por esses.
        val cinco = coladas(fatos(recem.copy(truques = contrato.truques.take(5).associate { it.id to it.vezes + 3 })))
        assertTrue("sabe-tudo" in cinco && "mestre" !in cinco)
        assertTrue("mestre" in coladas(fatos(recem.copy(truques = contrato.truques.associate { it.id to it.vezes }))))
    }

    @Test fun `nivel e tempo de vida`() {
        val nivel8 = recem.copy(nivel = 8)
        assertEquals(setOf("nivel-3", "nivel-5", "nivel-8"), coladas(fatos(nivel8)))
        val dia = 86_400_000L
        assertEquals(29, uma("um-mes").quanto(fatos(recem.copy(nasceu = agora - 29 * dia - 5))))
        assertEquals(setOf("um-mes"), coladas(fatos(recem.copy(nasceu = agora - 30 * dia))))
    }

    @Test fun `os dias cuidados colam as de 3, 7 e 30, com os ids de sempre`() {
        assertEquals(setOf("sequencia-3", "sequencia-7"), coladas(fatos(dias = 9)))
        assertEquals(9, uma("sequencia-30").quanto(fatos(dias = 9)))
        assertEquals(setOf("sequencia-3", "sequencia-7", "sequencia-14", "sequencia-30"), coladas(fatos(dias = 30)))
    }

    @Test fun `todo jogo com recorde tem a figurinha das tres estrelas`() {
        for (jogo in METAS.keys) assertEquals(jogo, setOf("estrelas-$jogo") + if (jogo == "show") setOf("show") else emptySet(), coladas(fatos(estrelas = mapOf(jogo to 3))))
        val quase = fatos(estrelas = METAS.keys.associateWith { 3 } + ("cabo" to 1))
        assertEquals(1, uma("estrelas-cabo").quanto(quase))
        assertEquals(28, uma("campeao").quanto(quase))
        assertTrue("todo-jogo" in coladas(quase) && "campeao" !in coladas(quase))
        assertTrue("campeao" in coladas(fatos(estrelas = METAS.keys.associateWith { 3 })))
    }

    @Test fun `fazer de tudo pede as catorze coisas`() {
        val todas = Acao.entries.associate { it.id to 1L }
        assertEquals(Acao.entries.size - 1, uma("de-tudo").quanto(fatos(recem.copy(ultimas = todas - "danca"))))
        assertTrue("de-tudo" in coladas(fatos(recem.copy(ultimas = todas))))
        // O baú fica no achado do dia, e não nas últimas.
        assertTrue("de-tudo" in coladas(fatos(recem.copy(ultimas = todas - "tesouro", tesouro = Tesouro("2026-12-23", "ana", 8, null)))))
    }

    @Test fun `o ninho conta peca, lugar completo e o que foi dos dois`() {
        val jardim = contrato.ninho.first()
        val uma = recem.copy(pecas = setOf("casinha"), vaquinhas = mapOf("casinha" to mapOf("ana" to 10, "beto" to 0), "banco" to mapOf("ana" to 1, "beto" to 1)))
        // A que ainda está juntando não vale, mesmo que seja dos dois.
        assertEquals(setOf("peca"), coladas(fatos(uma)))
        assertEquals(setOf("peca", "a-dois"), coladas(fatos(uma.copy(vaquinhas = mapOf("casinha" to mapOf("ana" to 4, "beto" to 6))))))
        val completo = recem.copy(pecas = jardim.pecas.map { it.id }.toSet(), mora = "jardim")
        assertEquals(setOf("peca", "mora", "ninho-jardim"), coladas(fatos(completo)))
        assertEquals(6, uma("pecas-12").quanto(fatos(completo)))
        val tudo = coladas(fatos(recem.copy(pecas = contrato.ninho.flatMap { l -> l.pecas.map { it.id } }.toSet())))
        assertEquals(todas.filter { it.grupo == Grupo.NINHO }.map { it.id }.toSet() - "a-dois" - "mora", tudo)
    }

    @Test fun `as de muitas vezes contam o que o banco disser`() {
        val muitas = coladas(fatos(marcos = mapOf(Marco.DESENHO to 12, Marco.VALE to 5, Marco.PROGRAMA to 30)))
        assertEquals(setOf("desenho", "desenho-10", "vale", "vale-5", "programa", "programa-10", "programa-30"), muitas)
        assertEquals(12, uma("desenho-50").quanto(fatos(marcos = mapOf(Marco.DESENHO to 12))))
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
        assertEquals(mapOf(Marco.DESENHO to 2), perguntar(900_000))
        assertEquals(mapOf(Marco.DESENHO to 3), perguntar(961_000))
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
        assertEquals(2, outra.marcos[Marco.HUMORES])
        outra.contar(mapOf(Marco.DESENHO to 7))
        assertEquals(mapOf(Marco.DESENHO to 7, Marco.HUMORES to 2), Caderno(contexto, "a").marcos.filterValues { it > 0 })
        assertEquals(setOf("comer", "vale"), outra.ganhas)
        assertEquals(setOf("comer"), outra.vistas)
        assertEquals(emptySet<String>(), Caderno(contexto, "b").ganhas)
    }

    @Test fun `toda figura existe`() {
        val estrela = figuraDe(contexto, "obj_estrela")
        fun existe(a: Arte): Unit = when (a) {
            is Arte.Objeto -> if (a.figura != "obj_estrela") assertNotEquals(a.figura, estrela, figuraDe(contexto, a.figura)) else Unit
            is Arte.Lugarzinho -> assertNotEquals(a.lar.nome, estrela, figuraDe(contexto, a.lar.fundo))
            is Arte.Pose -> for (nome in a.vestindo.values + listOfNotNull(a.segurando)) assertNotEquals(nome, estrela, figuraDe(contexto, "obj_" + nome.replace('-', '_')))
            is Arte.Estrelada -> existe(a.arte)
        }
        for (f in todas) existe(f.arte)
    }
}
