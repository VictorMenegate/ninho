package com.victormenegate.ninho.foto

import androidx.compose.ui.geometry.Offset
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.ninho.Lar
import com.victormenegate.ninho.filhote.ninho.VAGAS
import com.victormenegate.ninho.tela.Paleta
import java.io.Serializable
import java.time.LocalDate

/**
 * Uma pose tirada das animações. Na tela ele a segura mexendo-se de leve em [trecho]; a foto é sempre o
 * instante [t], de olho aberto.
 */
enum class PoseDaFoto(
    val nome: String,
    val animacao: Animacao,
    val t: Float,
    /** `null` é a volta inteira, para as animações que se repetem. */
    val trecho: ClosedFloatingPointRange<Float>?,
    /** Onde fica a cabeça, em fração do quadro dele: ela nunca sai da foto. */
    val cabeca: Float,
) {
    SENTADO("Sentado", Animacao.PARADO, 0f, null, .4f),
    CONTENTE("Contente", Animacao.FELIZ, .25f, null, .38f),
    PATA("Dá a pata", Animacao.PATA, .41f, 0.4f..0.62f, .4f),
    DEITADO("Deitado", Animacao.DEITAR, .5f, 0.32f..0.68f, .63f),
    PULANDO("Pulando", Animacao.PULO, .49f, 0.42f..0.56f, .31f),
    DORMINDO("Dormindo", Animacao.DORMINDO, 0f, null, .67f),
    ;

    fun outra(): PoseDaFoto = entries[(ordinal + 1) % entries.size]
}

/** Nas cores do casal. */
enum class Moldura(val nome: String) {
    BRANCA("branca"), CORACOES("corações"), LISTRAS("listras"), METADES("uma metade de cada");

    fun outra(): Moldura = entries[(ordinal + 1) % entries.size]
}

/** Larguras em altura da janela da foto, que é quase quadrada. */
internal const val FORMATO = 972f / 1080

/** O lado do quadro dele, em larguras da janela, sem aproximar. */
internal const val LADO = .78f

private const val MENOR = .5f
private const val MAIOR = 2.6f

/** Mais alto que isto na janela é parede, e ele flutuaria. */
private const val FUNDO_DO_CHAO = .73f

/** Do meio da cabeça ao alto do que ele usa nela, em fração do quadro dele, na pose em que mais sobe. */
private val ALTURAS = mapOf(
    "flor" to .23f, "laco" to .26f, "coroa-flores" to .26f, "pirata" to .32f, "coroa" to .33f, "aureola" to .33f, "palha" to .34f,
    "cartola" to .35f, "bone" to .37f, "festa" to .37f, "gorro" to .4f, "orelhinhas" to .42f, "coroa-real" to .42f,
)

/** O espaço que a foto guarda acima da cabeça dele. Um chapéu ainda sem medida ganha o do mais alto. */
fun alturaDoChapeu(vestindo: Map<Lugar, String>): Float = vestindo[Lugar.CABECA]?.let { ALTURAS[it] ?: ALTURAS.values.max() } ?: 0f

/** Onde ele pisa, em fração da janela da foto, e quanto foi aproximado. */
data class Enquadre(val x: Float = .5f, val y: Float = .87f, val zoom: Float = 1f) : Serializable

/** Um gesto: [arrasto] e [centro] dos dedos em fração da janela. O que está debaixo dos dedos fica debaixo deles. */
fun mexer(e: Enquadre, centro: Offset, arrasto: Offset, aumento: Float, pose: PoseDaFoto, chapeu: Float = 0f): Enquadre {
    val zoom = (e.zoom * aumento).coerceIn(MENOR, MAIOR)
    val k = zoom / e.zoom
    return Enquadre(
        centro.x + (e.x - centro.x) * k + arrasto.x,
        centro.y + (e.y - centro.y) * k + arrasto.y,
        zoom,
    ).dentro(pose, chapeu)
}

/** Puxa de volta o que deixaria a cabeça dele fora da foto, com a altura do [chapeu], ou as patas na parede. */
fun Enquadre.dentro(pose: PoseDaFoto, chapeu: Float = 0f): Enquadre {
    // Tudo em alturas da janela: um quadro dele e, das patas, até onde vai a cabeça.
    val quadro = LADO * FORMATO * zoom
    val alto = (CHAO - pose.cabeca) * quadro
    val teto = maxOf(FUNDO_DO_CHAO, alto + maxOf(.22f, chapeu * quadro))
    return copy(x = x.coerceIn(.1f, .9f), y = y.coerceIn(teto, maxOf(teto, .78f + alto)))
}

const val MAIOR_LEGENDA = 28

/** Tudo o que sai na foto. */
data class Cena(
    val lar: Lar,
    val vestindo: Map<Lugar, String>,
    val pose: PoseDaFoto,
    val enquadre: Enquadre,
    val moldura: Moldura,
    val legenda: String,
    val dia: LocalDate,
    val minha: Paleta,
    val outra: Paleta,
)

/** A foto descrita, para ir num recado: nenhuma imagem sobe, e o outro celular a revela igual. */
fun Cena.paraMandar(): Map<String, Any> = listOfNotNull(
    "pose" to pose.name,
    "moldura" to moldura.name,
    "legenda" to legenda,
    "dia" to dia.toString(),
    // O app de antes não conhece o ninho: ele revela a foto no cenário da loja.
    "cenario" to lar.cenario,
    lar.mora?.let { "mora" to it },
    lar.mora?.let { "pecas" to lar.pecas.toList() },
    "vestindo" to vestindo.entries.associate { (lugar, item) -> lugar.id to item },
    "x" to enquadre.x.toDouble(),
    "y" to enquadre.y.toDouble(),
    "zoom" to enquadre.zoom.toDouble(),
).toMap()

/** A foto que veio num recado, nas cores de quem tirou. `null` quando esta versão do app não a conhece. */
fun cenaDe(dados: Map<*, *>, minha: Paleta, outra: Paleta): Cena? {
    fun numero(campo: String) = (dados[campo] as? Number)?.toFloat()
    val roupas = dados["vestindo"] as? Map<*, *>
    return Cena(
        lar = Lar(
            dados["cenario"] as? String ?: return null,
            (dados["mora"] as? String)?.takeIf(VAGAS::contains),
            (dados["pecas"] as? List<*>).orEmpty().filterIsInstance<String>().toSet(),
        ),
        vestindo = Lugar.entries.mapNotNull { l -> (roupas?.get(l.id) as? String)?.let { l to it } }.toMap(),
        pose = PoseDaFoto.entries.firstOrNull { it.name == dados["pose"] } ?: return null,
        enquadre = Enquadre(numero("x") ?: return null, numero("y") ?: return null, numero("zoom") ?: return null),
        moldura = Moldura.entries.firstOrNull { it.name == dados["moldura"] } ?: return null,
        legenda = dados["legenda"] as? String ?: return null,
        dia = runCatching { LocalDate.parse(dados["dia"] as String) }.getOrNull() ?: return null,
        minha = minha,
        outra = outra,
    )
}
