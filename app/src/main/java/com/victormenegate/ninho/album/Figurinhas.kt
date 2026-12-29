package com.victormenegate.ninho.album

import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.TipoDeItem
import com.victormenegate.ninho.filhote.Truque
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.poseDoTruque
import com.victormenegate.ninho.filhote.ninho.Lar
import com.victormenegate.ninho.humor.Humor

enum class Grupo(val nome: String) {
    PRIMEIRAS("Primeiras vezes"), TRUQUES("Truques"), JOGOS("Campeão"), CRESCENDO("Crescendo"), TODO_DIA("Todo dia"), ESTILO("Estilo"),
    NINHO("O ninho"), NOS("Nós dois"),
}

/** O que está impresso na figurinha. */
sealed interface Arte {
    /** [figura] é o nome do drawable. O [numero] vai no meio ou, com [selo], numa bolinha no canto. */
    data class Objeto(val figura: String, val numero: Int? = null, val selo: Boolean = false) : Arte
    data class Pose(val animacao: Animacao, val t: Float = 0f, val vestindo: Map<Lugar, String> = emptyMap(), val segurando: String? = null) : Arte
    /** Ele visitando um [lar]. */
    data class Lugarzinho(val lar: Lar) : Arte
    /** [arte] com três estrelas embaixo. */
    data class Estrelada(val arte: Arte) : Arte
}

/** O que só o banco sabe, fora do filhote. Cada um custa uma leitura, ou uma por humor. */
enum class Marco { DESENHO, RECADO, PEDIDO, VALE, PROGRAMA, DATA, HUMORES }

/** Tudo de onde as figurinhas saem. Nada disto é gravado por causa delas. */
data class Fatos(
    val filhote: Filhote,
    /** Em quantos dias já cuidaram dele. */
    val dias: Int,
    val agora: Long,
    /** Quantos de cada marco, como o banco disse por último. */
    val marcos: Map<Marco, Int> = emptyMap(),
    /** De 0 a 3 em cada jogo, pelo recorde de quem está com o celular na mão. */
    val estrelas: Map<String, Int> = emptyMap(),
)

/** Conta até [meta], e aí ela cola. A [dica] é o que fazer; [feito], o que foi feito. */
class Figurinha(
    val id: String,
    val grupo: Grupo,
    val nome: String,
    val feito: String,
    val dica: String,
    val arte: Arte,
    /** Onde se faz isso. As que só pedem tempo não têm. */
    val rota: Rota?,
    val meta: Int = 1,
    /** De quem depende do banco, para só perguntar o que falta. */
    val marco: Marco? = null,
    private val conta: Fatos.() -> Int,
) {
    fun quanto(fatos: Fatos): Int = fatos.conta().coerceIn(0, meta)
    fun ganhou(fatos: Fatos): Boolean = quanto(fatos) >= meta
}

private const val DIA_MS = 86_400_000L

/** O álbum inteiro, na ordem da parede. Truque, casa e lugar novos no contrato viram figurinha sozinhos. */
fun figurinhas(contrato: Contrato): List<Figurinha> =
    primeiras() + truques(contrato) + jogos() + crescendo(contrato) + todoDia() + estilo(contrato) + ninho(contrato) + nos()

private fun vestido(cabeca: String? = null, rosto: String? = null, pescoco: String? = null) = Arte.Pose(
    Animacao.FELIZ,
    vestindo = listOf(Lugar.CABECA to cabeca, Lugar.ROSTO to rosto, Lugar.PESCOCO to pescoco).mapNotNull { (l, id) -> id?.let { l to it } }.toMap(),
)

private fun primeiras() = buildList {
    fun primeira(acao: Acao, nome: String, feito: String, dica: String, arte: Arte, rota: Rota) =
        add(Figurinha(acao.id, Grupo.PRIMEIRAS, nome, feito, dica, arte, rota) { if (acao.id in filhote.ultimas) 1 else 0 })
    primeira(Acao.CARINHO, "Bom menino", "O primeiro carinho", "Faça carinho", Arte.Pose(Animacao.CARINHO), Rota.CASA)
    primeira(Acao.COMER, "Nham!", "A primeira comida", "Dê comida", Arte.Pose(Animacao.PARADO, segurando = "biscoito"), Rota.COMER)
    primeira(Acao.BANHO, "Cheiroso", "O primeiro banho", "Dê um banho", Arte.Objeto("obj_esponja"), Rota.BANHO)
    primeira(Acao.DORMIR, "Soneca", "O primeiro soninho", "Ponha na cama", Arte.Pose(Animacao.DORMINDO), Rota.CASA)
    primeira(Acao.BOLINHA, "Vai buscar!", "A primeira bolinha", "Jogue a bolinha", Arte.Objeto("obj_bolinha"), Rota.BOLINHA)
    primeira(Acao.CABO, "Puxa!", "O primeiro cabo de guerra", "Puxe o cabo", Arte.Pose(Animacao.PUXAR, segurando = "corda"), Rota.CABO)
    primeira(Acao.PASSEIO, "Na rua", "O primeiro passeio", "Leve para passear", Arte.Objeto("obj_coleira"), Rota.PASSEIO)
    primeira(Acao.ESCONDE, "Te achei!", "O primeiro esconde-esconde", "Brinque de esconder", Arte.Objeto("obj_esconde"), Rota.ESCONDE)
    fun Filhote.achouTesouro() = tesouro != null
    add(Figurinha("tesouro", Grupo.PRIMEIRAS, "Tesouro!", "O primeiro baú", "Ache o tesouro", Arte.Objeto("obj_bau_aberto"), Rota.TESOURO) {
        if (filhote.achouTesouro()) 1 else 0
    })
    primeira(Acao.PETISCOS, "Na boca!", "A primeira chuva de petiscos", "Pegue petiscos", Arte.Objeto("obj_biscoito"), Rota.PETISCOS)
    primeira(Acao.COPINHOS, "Olho vivo", "O primeiro copinho", "Ache no copinho", Arte.Objeto("obj_copo"), Rota.COPINHOS)
    primeira(Acao.BOLHAS, "Ploc!", "As primeiras bolhas", "Estoure bolhas", Arte.Objeto("obj_bolha"), Rota.BOLHAS)
    primeira(Acao.DANCA, "Pé de valsa", "A primeira dança", "Dance com ele", Arte.Objeto("obj_nota"), Rota.DANCA)
    add(Figurinha("show", Grupo.PRIMEIRAS, "Que artista!", "O primeiro show", "Faça um show", Arte.Pose(Animacao.VITORIA, .4f, mapOf(Lugar.CABECA to "cartola")), Rota.TRUQUES) {
        if ((estrelas["show"] ?: 0) > 0) 1 else 0
    })
    add(Figurinha("de-tudo", Grupo.PRIMEIRAS, "Ufa!", "Já fizeram de tudo", "Faça de tudo", Arte.Pose(Animacao.BOCEJAR, .375f), Rota.CASA, Acao.entries.size) {
        Acao.entries.count { it.id in filhote.ultimas || (it == Acao.TESOURO && filhote.achouTesouro()) }
    })
}

private fun truques(contrato: Contrato) = buildList {
    for (t in contrato.truques) {
        val (animacao, instante) = poseDoTruque(t.id)
        add(Figurinha("truque-${t.id}", Grupo.TRUQUES, t.nome, "Ele aprendeu!", "Ensine “${t.nome}”", Arte.Pose(animacao, instante), Rota.TRUQUES, t.vezes) {
            filhote.truques[t.id] ?: 0
        })
    }
    add(Figurinha("treinador", Grupo.TRUQUES, "Treinador", "50 treinos com ele", "Faça 50 treinos", Arte.Objeto("obj_biscoito", 50, selo = true), Rota.TRUQUES, 50) {
        contrato.truques.sumOf { (filhote.truques[it.id] ?: 0).coerceAtMost(it.vezes) }
    })
    fun sabe(id: String, nome: String, feito: String, dica: String, quais: List<Truque>, chapeu: String) =
        add(Figurinha(id, Grupo.TRUQUES, nome, feito, dica, vestido(chapeu), Rota.TRUQUES, quais.size) { quais.count(filhote::sabe) })
    // Quem o ganhou quando os truques eram cinco não o perde.
    sabe("sabe-tudo", "Sabe-tudo", "Os 5 primeiros truques", "Ensine os 5 primeiros", contrato.truques.take(5), "coroa")
    sabe("mestre", "Mestre", "Todos os truques", "Ensine todos", contrato.truques, "cartola")
}

/** [id] é o do recorde do jogo, e [nele], como ele entra na dica. */
private class Jogo(val id: String, val nome: String, val nele: String, val arte: Arte, val rota: Rota)

private val JOGOS = listOf(
    Jogo("bolinha", "Craque", "na bolinha", Arte.Objeto("obj_bolinha"), Rota.BOLINHA),
    Jogo("esconde", "Detetive", "no esconde", Arte.Objeto("obj_esconde"), Rota.ESCONDE),
    Jogo("petiscos", "Comilão", "nos petiscos", Arte.Objeto("obj_biscoito"), Rota.PETISCOS),
    Jogo("bolhas", "Estoura tudo", "nas bolhas", Arte.Objeto("obj_bolha"), Rota.BOLHAS),
    Jogo("copinhos", "Olho de águia", "nos copinhos", Arte.Objeto("obj_copo"), Rota.COPINHOS),
    Jogo("danca", "No ritmo", "na dança calma", Arte.Objeto("obj_nota"), Rota.DANCA),
    Jogo("danca-agitada", "Rei da pista", "na dança agitada", Arte.Objeto("obj_tambor"), Rota.DANCA),
    Jogo("cabo", "Fortão", "no cabo", Arte.Objeto("obj_corda"), Rota.CABO),
    Jogo("passeio", "Andarilho", "no passeio", Arte.Objeto("obj_coleira"), Rota.PASSEIO),
    Jogo("show", "Estrela do show", "no show", Arte.Pose(Animacao.PASSARELA, .2f), Rota.TRUQUES),
)

private fun jogos() = buildList {
    for (j in JOGOS) add(
        Figurinha("estrelas-${j.id}", Grupo.JOGOS, j.nome, "3 estrelas ${j.nele}", "3 estrelas ${j.nele}", Arte.Estrelada(j.arte), j.rota, 3) { estrelas[j.id] ?: 0 },
    )
    add(Figurinha("todo-jogo", Grupo.JOGOS, "Topa tudo", "Uma estrela em cada jogo", "1 estrela em cada", Arte.Pose(Animacao.CORRENDO, .25f, segurando = "bolinha"), Rota.CASA, JOGOS.size) {
        JOGOS.count { (estrelas[it.id] ?: 0) > 0 }
    })
    val todas = 3 * JOGOS.size
    add(Figurinha("campeao", Grupo.JOGOS, "Campeão", "As $todas estrelas", "Ganhe as $todas estrelas", Arte.Objeto("obj_medalha"), Rota.CASA, todas) {
        JOGOS.sumOf { estrelas[it.id] ?: 0 }
    })
}

private fun crescendo(contrato: Contrato) = buildList {
    for (n in listOf(3, 5, 8, 12, 16, 20, 30, 40, 50)) {
        add(Figurinha("nivel-$n", Grupo.CRESCENDO, "Nível $n", "Ele cresceu!", "Nível $n", Arte.Objeto("obj_estrela", n), Rota.CASA, n) { filhote.nivel(contrato) })
    }
    fun idade(id: String, nome: String, feito: String, dias: Int, arte: Arte) =
        add(Figurinha(id, Grupo.CRESCENDO, nome, feito, "$nome juntos", arte, null, dias) { ((agora - filhote.nasceu) / DIA_MS).toInt() })
    idade("um-mes", "1 mês", "Um mês com vocês", 30, Arte.Objeto("obj_bolo"))
    idade("seis-meses", "6 meses", "Seis meses com vocês", 182, Arte.Objeto("obj_bolo", 6, selo = true))
    idade("um-ano", "1 ano", "Um ano com vocês", 365, vestido("festa"))
}

private fun todoDia() = listOf(3, 7, 14, 30, 60, 100, 150, 200, 365).map { n ->
    // O id é do tempo em que só valiam dias seguidos: mudá-lo descolaria as já ganhas.
    Figurinha("sequencia-$n", Grupo.TODO_DIA, "$n dias", "$n dias cuidando dele", "Cuide $n dias", Arte.Objeto("obj_pata", n, selo = true), Rota.CASA, n) { dias }
}

private fun estilo(contrato: Contrato) = buildList {
    val roupas = contrato.itens.filter { it.tipo == TipoDeItem.ROUPA }.map { it.id }.toSet()
    fun guardaRoupa(id: String, nome: String, feito: String, dica: String, quantas: Int, arte: Arte) =
        add(Figurinha(id, Grupo.ESTILO, nome, feito, dica, arte, Rota.LOJA, quantas) { filhote.tem.count { it in roupas } })
    guardaRoupa("roupa", "Na moda", "A primeira roupa", "Compre uma roupa", 1, Arte.Objeto("obj_gravata"))
    guardaRoupa("roupas", "Estiloso", "5 roupas no armário", "Tenha 5 roupas", 5, vestido("gorro", "oculos", "cachecol"))
    guardaRoupa("roupas-10", "Vaidoso", "10 roupas no armário", "Tenha 10 roupas", 10, vestido("palha", pescoco = "havaiano"))
    guardaRoupa("roupas-15", "Modelo", "15 roupas no armário", "Tenha 15 roupas", 15, vestido("bone", "oculos-coracao"))
    guardaRoupa("roupas-todas", "Armário cheio", "Todas as roupas", "Tenha todas as roupas", roupas.size, vestido("coroa-real", "oculos-estrela", "medalha"))
    // A sala é de graça: quem já nasce com ela não ganhou nada.
    for (c in contrato.itens.filter { it.tipo == TipoDeItem.CENARIO && it.preco > 0 }) {
        add(Figurinha("casa-${c.id}", Grupo.ESTILO, c.nome, "Casa nova!", "Compre “${c.nome}”", Arte.Lugarzinho(Lar(c.id)), Rota.LOJA) { if (c.id in filhote.tem) 1 else 0 })
    }
}

private fun ninho(contrato: Contrato) = buildList {
    val todas = contrato.ninho.sumOf { it.pecas.size }
    fun nele(id: String, nome: String, feito: String, dica: String, arte: Arte, meta: Int = 1, conta: Fatos.() -> Int) =
        add(Figurinha(id, Grupo.NINHO, nome, feito, dica, arte, Rota.NINHO, meta, conta = conta))
    nele("peca", "Mãos à obra", "A primeira peça pronta", "Faça uma peça", Arte.Objeto("obj_casinha")) { filhote.pecas.size }
    nele("a-dois", "A dois", "Uma peça dos dois", "Façam uma juntos", Arte.Objeto("obj_banco")) {
        filhote.pecas.count { p -> filhote.vaquinhas[p].orEmpty().count { it.value > 0 } > 1 }
    }
    nele("mora", "Lar doce lar", "Ele mora no ninho", "Leve ele para morar", Arte.Objeto("obj_acampamento")) { if (filhote.mora != null) 1 else 0 }
    for (l in contrato.ninho) {
        val pronto = Lar("sala", l.id, l.pecas.map { it.id }.toSet())
        nele("ninho-${l.id}", l.nome, "Tudo pronto!", "Complete “${l.nome}”", Arte.Lugarzinho(pronto), l.pecas.size) { l.pecas.count { it.id in filhote.pecas } }
    }
    nele("pecas-12", "Metade", "12 peças prontas", "Faça 12 peças", Arte.Objeto("obj_balanco", 12, selo = true), 12) { filhote.pecas.size }
    nele("pecas-$todas", "Ninho cheio", "As $todas peças", "Faça as $todas peças", Arte.Objeto("obj_balao_ar", todas, selo = true), todas) { filhote.pecas.size }
}

private fun nos() = buildList {
    fun nos(marco: Marco, nome: String, feito: String, dica: String, arte: Arte, rota: Rota, meta: Int = 1, id: String = marco.name.lowercase()) =
        add(Figurinha(id, Grupo.NOS, nome, feito, dica, arte, rota, meta, marco) { marcos[marco] ?: 0 })
    /** As de muitas vezes: [coisas] é o que se conta, e o resto, a frase em volta. */
    fun muitas(marco: Marco, faz: String, coisas: String, feitas: String, figura: String, rota: Rota, vararg metas: Int) {
        for (n in metas) nos(marco, "$n $coisas", "$n $coisas $feitas", "$faz $n $coisas", Arte.Objeto(figura, n, selo = true), rota, n, "${marco.name.lowercase()}-$n")
    }
    nos(Marco.DESENHO, "Artistas", "O primeiro desenho", "Faça um desenho", Arte.Objeto("obj_lapis"), Rota.DESENHAR)
    muitas(Marco.DESENHO, "Façam", "desenhos", "de vocês", "obj_lapis", Rota.DESENHAR, 10, 50)
    nos(Marco.RECADO, "Carteiro", "O primeiro recado", "Mande um recado", Arte.Pose(Animacao.PARADO, segurando = "envelope"), Rota.RECADO)
    muitas(Marco.RECADO, "Mandem", "recados", "de vocês", "obj_envelope", Rota.RECADO, 10, 50)
    nos(Marco.PEDIDO, "Deixa comigo", "O primeiro pedido feito", "Cumpra um pedido", Arte.Objeto("obj_lista"), Rota.PEDIDOS)
    muitas(Marco.PEDIDO, "Cumpram", "pedidos", "cumpridos", "obj_lista", Rota.PEDIDOS, 10, 50)
    nos(Marco.VALE, "Mimo", "O primeiro vale trocado", "Troque um vale", Arte.Objeto("obj_presente"), Rota.PEDIDOS)
    muitas(Marco.VALE, "Troquem", "vales", "trocados", "obj_presente", Rota.PEDIDOS, 5, 15)
    nos(Marco.PROGRAMA, "Só nós dois", "O primeiro programa", "Façam um programa", Arte.Objeto("obj_pipoca"), Rota.NOSSO)
    muitas(Marco.PROGRAMA, "Façam", "programas", "juntos", "obj_pipoca", Rota.NOSSO, 10, 30)
    nos(Marco.DATA, "Dia especial", "A primeira data marcada", "Marque uma data", Arte.Objeto("obj_calendario"), Rota.NOSSO)
    muitas(Marco.DATA, "Marquem", "datas", "marcadas", "obj_calendario", Rota.NOSSO, 3)
    nos(Marco.HUMORES, "Todo humor", "Os ${Humor.entries.size} humores contados", "Conte ${Humor.entries.size} humores", Arte.Objeto("humor_apaixonado"), Rota.HUMOR, Humor.entries.size)
}

/**
 * Quais estão coladas: as que os [fatos] provam e as que este aparelho já viu ganhar. Sem a memória, a
 * data apagada descolaria a figurinha da parede.
 */
fun coladas(todas: List<Figurinha>, fatos: Fatos, jaGanhas: Set<String>): Set<String> =
    todas.filter { it.id in jaGanhas || it.ganhou(fatos) }.map { it.id }.toSet()

/** O que ainda vale perguntar ao banco. */
fun marcosQueFaltam(todas: List<Figurinha>, jaGanhas: Set<String>): Set<Marco> =
    todas.filter { it.id !in jaGanhas }.mapNotNull { it.marco }.toSet()

/** As ganhas que a pessoa ainda não viu colar, na ordem da parede. */
fun novas(todas: List<Figurinha>, ganhas: Set<String>, vistas: Set<String>): List<Figurinha> =
    todas.filter { it.id in ganhas && it.id !in vistas }
