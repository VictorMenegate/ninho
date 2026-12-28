package com.victormenegate.ninho.album

import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.TipoDeItem
import com.victormenegate.ninho.filhote.Truque
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.humor.Humor

enum class Grupo(val nome: String) {
    PRIMEIRAS("Primeiras vezes"), TRUQUES("Truques"), CRESCENDO("Crescendo"), TODO_DIA("Todo dia"), ESTILO("Estilo"), NOS("Nós dois"),
}

/** O que está impresso na figurinha. */
sealed interface Arte {
    /** [figura] é o nome do drawable. O [numero] vai no meio ou, com [selo], numa bolinha no canto. */
    data class Objeto(val figura: String, val numero: Int? = null, val selo: Boolean = false) : Arte
    data class Pose(val animacao: Animacao, val t: Float = 0f, val vestindo: Map<Lugar, String> = emptyMap(), val segurando: String? = null) : Arte
    /** Ele visitando um [cenario]. */
    data class Lugarzinho(val cenario: String) : Arte
}

/** O que só o banco sabe, fora do filhote. Cada um custa no máximo uma leitura, ou uma por humor. */
enum class Marco { DESENHO, RECADO, PEDIDO, VALE, DATA, HUMORES }

/** Tudo de onde as figurinhas saem. Nada disto é gravado por causa delas. */
data class Fatos(
    val filhote: Filhote,
    /** Os dias seguidos de agora: 0 se já se quebrou. */
    val sequencia: Int,
    /** A maior sequência que já fizeram: a que se quebrou ainda vale para ganhar. */
    val recorde: Int,
    val agora: Long,
    /** Quantos de cada marco; o que ainda não chegou do banco não está aqui. */
    val marcos: Map<Marco, Int> = emptyMap(),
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

/** O álbum inteiro, na ordem da parede. Truques e casas novas no contrato viram figurinha sozinhos. */
fun figurinhas(contrato: Contrato): List<Figurinha> = buildList {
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
    add(Figurinha("tesouro", Grupo.PRIMEIRAS, "Tesouro!", "O primeiro baú", "Ache o tesouro", Arte.Objeto("obj_bau_aberto"), Rota.TESOURO) {
        if (filhote.tesouro != null) 1 else 0
    })

    for (t in contrato.truques) {
        add(Figurinha("truque-${t.id}", Grupo.TRUQUES, t.nome, "Ele aprendeu!", "Ensine “${t.nome}”", poseDo(t), Rota.TRUQUES, contrato.vezesParaAprender) {
            filhote.truques[t.id] ?: 0
        })
    }
    add(
        Figurinha(
            "sabe-tudo", Grupo.TRUQUES, "Sabe-tudo", "Todos os truques", "Ensine todos",
            Arte.Pose(Animacao.FELIZ, vestindo = mapOf(Lugar.CABECA to "coroa")), Rota.TRUQUES, contrato.truques.size,
        ) { contrato.truques.count { filhote.sabe(it.id, contrato) } },
    )

    for (n in listOf(3, 5, 8, 12)) {
        add(Figurinha("nivel-$n", Grupo.CRESCENDO, "Nível $n", "Ele cresceu!", "Nível $n", Arte.Objeto("obj_estrela", n), Rota.CASA, n) { filhote.nivel(contrato) })
    }
    fun idade(id: String, nome: String, feito: String, dias: Int, arte: Arte) =
        add(Figurinha(id, Grupo.CRESCENDO, nome, feito, "$nome juntos", arte, null, dias) { ((agora - filhote.nasceu) / DIA_MS).toInt() })
    idade("um-mes", "1 mês", "Um mês com vocês", 30, Arte.Objeto("obj_bolo"))
    idade("um-ano", "1 ano", "Um ano com vocês", 365, Arte.Pose(Animacao.FELIZ, vestindo = mapOf(Lugar.CABECA to "festa")))

    for (n in listOf(3, 7, 30)) {
        add(Figurinha("sequencia-$n", Grupo.TODO_DIA, "$n dias", "Seguidos, sem faltar", "$n dias seguidos", Arte.Objeto("obj_fogo", n, selo = true), Rota.CASA, n) {
            if (recorde >= n) n else sequencia
        })
    }

    val roupas = contrato.itens.filter { it.tipo == TipoDeItem.ROUPA }.map { it.id }.toSet()
    fun guardaRoupa(id: String, nome: String, feito: String, dica: String, quantas: Int, arte: Arte) =
        add(Figurinha(id, Grupo.ESTILO, nome, feito, dica, arte, Rota.LOJA, quantas) { filhote.tem.count { it in roupas } })
    guardaRoupa("roupa", "Na moda", "A primeira roupa", "Compre uma roupa", 1, Arte.Objeto("obj_gravata"))
    guardaRoupa(
        "roupas", "Estiloso", "5 roupas no armário", "Tenha 5 roupas", 5,
        Arte.Pose(Animacao.FELIZ, vestindo = mapOf(Lugar.CABECA to "gorro", Lugar.ROSTO to "oculos", Lugar.PESCOCO to "cachecol")),
    )
    // A sala é de graça: quem já nasce com ela não ganhou nada.
    for (c in contrato.itens.filter { it.tipo == TipoDeItem.CENARIO && it.preco > 0 }) {
        add(Figurinha("casa-${c.id}", Grupo.ESTILO, c.nome, "Casa nova!", "Compre “${c.nome}”", Arte.Lugarzinho(c.id), Rota.LOJA) { if (c.id in filhote.tem) 1 else 0 })
    }

    fun nos(marco: Marco, nome: String, feito: String, dica: String, arte: Arte, rota: Rota, meta: Int = 1) =
        add(Figurinha(marco.name.lowercase(), Grupo.NOS, nome, feito, dica, arte, rota, meta, marco) { marcos[marco] ?: 0 })
    nos(Marco.DESENHO, "Artistas", "O primeiro desenho", "Faça um desenho", Arte.Objeto("obj_lapis"), Rota.DESENHAR)
    nos(Marco.RECADO, "Carteiro", "O primeiro recado", "Mande um recado", Arte.Pose(Animacao.PARADO, segurando = "envelope"), Rota.RECADO)
    nos(Marco.PEDIDO, "Deixa comigo", "O primeiro pedido feito", "Cumpra um pedido", Arte.Objeto("obj_lista"), Rota.PEDIDOS)
    nos(Marco.VALE, "Mimo", "O primeiro vale trocado", "Troque um vale", Arte.Objeto("obj_presente"), Rota.PEDIDOS)
    nos(Marco.DATA, "Dia especial", "A primeira data marcada", "Marque uma data", Arte.Objeto("obj_calendario"), Rota.NOSSO)
    nos(Marco.HUMORES, "Todo humor", "Os ${Humor.entries.size} humores contados", "Conte ${Humor.entries.size} humores", Arte.Objeto("humor_apaixonado"), Rota.HUMOR, Humor.entries.size)
}

/** Ele fazendo o truque, no melhor instante. */
private fun poseDo(truque: Truque) = when (truque.id) {
    "pata" -> Arte.Pose(Animacao.PATA, .41f)
    "latir" -> Arte.Pose(Animacao.LATIR, .23f)
    "deitar" -> Arte.Pose(Animacao.DEITAR, .5f)
    "rolar" -> Arte.Pose(Animacao.ROLAR, .49f)
    else -> Arte.Pose(Animacao.PARADO)
}

/**
 * Quais estão coladas: as que os [fatos] provam e as que este aparelho já viu ganhar. Sem a memória, a
 * sequência que se quebra ou a data apagada descolaria a figurinha da parede.
 */
fun coladas(todas: List<Figurinha>, fatos: Fatos, jaGanhas: Set<String>): Set<String> =
    todas.filter { it.id in jaGanhas || it.ganhou(fatos) }.map { it.id }.toSet()

/** O que ainda vale perguntar ao banco. */
fun marcosQueFaltam(todas: List<Figurinha>, jaGanhas: Set<String>): Set<Marco> =
    todas.filter { it.id !in jaGanhas }.mapNotNull { it.marco }.toSet()

/** As ganhas que a pessoa ainda não viu colar, na ordem da parede. */
fun novas(todas: List<Figurinha>, ganhas: Set<String>, vistas: Set<String>): List<Figurinha> =
    todas.filter { it.id in ganhas && it.id !in vistas }
