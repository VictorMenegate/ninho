package com.victormenegate.ninho.filhote

import com.victormenegate.ninho.filhote.ninho.Lar
import com.victormenegate.ninho.filhote.ninho.VAGAS
import java.time.LocalDate

/** O jeito dele agora, tirado das necessidades. Decide a animação da casa e do widget. */
enum class Jeito { FELIZ, BEM, FAMINTO, SUJO, CARENTE, COM_SONO }

data class Cuidado(val uid: String, val acao: String, val em: Long)

/** O do dia, achado por [quem]: [ossinhos], ou o [item] que veio para o filhote. [dia] é como `2026-12-23`, no fuso do casal. */
data class Tesouro(val dia: String, val quem: String, val ossinhos: Int, val item: String?)

data class Filhote(
    val nome: String,
    val nasceu: Long,
    val xp: Int,
    val necessidades: Map<Necessidade, Medida>,
    val ultimas: Map<String, Long> = emptyMap(),
    val mochila: Map<String, Int> = emptyMap(),
    val tem: Set<String> = setOf("sala"),
    val vestindo: Map<Lugar, String> = emptyMap(),
    /** O último da loja em que ele morou. */
    val cenario: String = "sala",
    val truques: Map<String, Int> = emptyMap(),
    val ultimo: Cuidado? = null,
    /** O último achado. */
    val tesouro: Tesouro? = null,
    /** `null` num documento de antes dos níveis longos, até o primeiro cuidado: a conta fica com [xp]. */
    val nivel: Int? = null,
    /** O que já juntou para o próximo nível. */
    val pontos: Int = 0,
    val hoje: Hoje? = null,
    /** As peças prontas do ninho. */
    val pecas: Set<String> = emptySet(),
    /** Quanto cada um pôs em cada peça. */
    val vaquinhas: Map<String, Map<String, Int>> = emptyMap(),
    /** O lugar do ninho em que ele mora, em vez do [cenario]. */
    val mora: String? = null,
) {
    /** O que cada um já fez no [dia], que é como `2026-12-23`: só as vezes que renderam. */
    data class Hoje(val dia: String, val feitos: Map<String, Map<String, Int>>)

    /** O valor valia em [em]; de lá para cá caiu sozinho. */
    data class Medida(val valor: Double, val em: Long)

    /** Onde ele está. O lugar do ninho que esta versão do app não conhece vira o cenário da loja. */
    val lar: Lar
        get() = VAGAS[mora]?.let { vagas -> Lar(cenario, mora, vagas.map { it.peca }.filter(pecas::contains).toSet()) } ?: Lar(cenario)

    fun quanto(n: Necessidade, contrato: Contrato, agora: Long): Int {
        val m = necessidades[n] ?: return 100
        val horas = (agora - m.em).coerceAtLeast(0) / 3_600_000.0
        return (m.valor - horas * 100 / contrato.horasAteZero.getValue(n)).coerceIn(0.0, 100.0).toInt()
    }

    fun nivel(contrato: Contrato): Int = nivel ?: (1 + xp / contrato.nivel.xpAntes)

    /** O que já juntou neste nível e quanto ele pede. */
    fun caminho(contrato: Contrato): Pair<Int, Int> =
        if (nivel == null) xp % contrato.nivel.xpAntes to contrato.nivel.xpAntes else pontos to contrato.nivel.custo(nivel)

    /** De 0 a 1, até o próximo nível. */
    fun progresso(contrato: Contrato): Float = caminho(contrato).let { (juntou, pede) -> juntou / pede.toFloat() }

    /** Quantas vezes [uid] ainda ganha com [acao] em [dia], o dia do casal. */
    fun sobram(acao: Acao, uid: String, contrato: Contrato, dia: LocalDate): Int = contrato.acoes.getValue(acao).porDia - feitos(acao.id, uid, dia)

    /** Quantas vezes [uid] ainda ensina um truque novo em [dia]. */
    fun treinos(uid: String, contrato: Contrato, dia: LocalDate): Int = contrato.treinosPorDia - feitos("treino", uid, dia)

    private fun feitos(oque: String, uid: String, dia: LocalDate) = hoje?.takeIf { it.dia == dia.toString() }?.feitos?.get(uid)?.get(oque) ?: 0

    /** Quanto os dois já puseram em [peca]. Pronta, é o preço inteiro. */
    fun posto(peca: Peca): Int = if (peca.id in pecas) peca.preco else vaquinhas[peca.id].orEmpty().values.sum()

    /**
     * Quanto falta para poder repetir a ação; 0 quando já pode. Nunca mais do que a regra: a hora da última é a
     * do servidor, e o relógio daqui pode estar atrás dela.
     */
    fun esperaMs(acao: Acao, contrato: Contrato, agora: Long): Long {
        val espera = contrato.acoes.getValue(acao).esperaMin * 60_000L
        return ((ultimas[acao.id] ?: return 0) + espera - agora).coerceIn(0, espera)
    }

    /** Se [item] ainda espera o nível dele. */
    fun trancado(item: Item, contrato: Contrato): Boolean = item.id !in tem && (item.exclusivo || nivel(contrato) < item.nivel)

    fun temTesouro(hoje: LocalDate): Boolean = tesouro?.dia != hoje.toString()

    fun sabe(truque: Truque): Boolean = (truques[truque.id] ?: 0) >= truque.vezes

    /**
     * O que ele tem e dá para resolver agora, do que mais falta ao que menos falta, com o quanto de cada. Enquanto não
     * puder dormir de novo ele não pede sono: seria um pedido que ninguém atende.
     */
    fun porUrgencia(contrato: Contrato, agora: Long): List<Pair<Necessidade, Int>> = Necessidade.entries
        .filter { it != Necessidade.ENERGIA || esperaMs(Acao.DORMIR, contrato, agora) == 0L }
        .map { it to quanto(it, contrato, agora) }
        .sortedBy { it.second }

    fun maisPrecisa(contrato: Contrato, agora: Long): Pair<Necessidade, Int> = porUrgencia(contrato, agora).first()

    fun jeito(contrato: Contrato, agora: Long): Jeito {
        val (pior, valor) = maisPrecisa(contrato, agora)
        return when {
            valor >= 60 -> Jeito.FELIZ
            valor >= 30 -> Jeito.BEM
            else -> when (pior) {
                Necessidade.BARRIGA -> Jeito.FAMINTO
                Necessidade.BANHO -> Jeito.SUJO
                Necessidade.CARINHO -> Jeito.CARENTE
                Necessidade.ENERGIA -> Jeito.COM_SONO
            }
        }
    }

    companion object {
        @Suppress("UNCHECKED_CAST")
        fun de(d: Map<String, Any?>): Filhote {
            fun mapa(campo: String) = d[campo] as? Map<String, Any?> ?: emptyMap()
            fun numero(v: Any?) = (v as? Number)?.toLong() ?: 0L
            fun porPessoa(v: Any?) = (v as? Map<String, Map<String, Any?>>).orEmpty().mapValues { (_, de) -> de.mapValues { numero(it.value).toInt() } }
            val medidas = mapa("necessidades")
            return Filhote(
                nome = d["nome"] as? String ?: "Golden",
                nasceu = numero(d["nasceu"]),
                xp = numero(d["xp"]).toInt(),
                necessidades = Necessidade.entries.mapNotNull { n ->
                    val m = medidas[n.id] as? Map<String, Any?> ?: return@mapNotNull null
                    n to Medida((m["valor"] as? Number)?.toDouble() ?: 100.0, numero(m["em"]))
                }.toMap(),
                ultimas = mapa("ultimas").mapValues { numero(it.value) },
                mochila = mapa("mochila").mapValues { numero(it.value).toInt() },
                tem = (d["tem"] as? List<String>).orEmpty().toSet(),
                vestindo = Lugar.entries.mapNotNull { l -> (mapa("vestindo")[l.id] as? String)?.let { l to it } }.toMap(),
                cenario = d["cenario"] as? String ?: "sala",
                truques = mapa("truques").mapValues { numero(it.value).toInt() },
                ultimo = (d["ultimo"] as? Map<String, Any?>)?.let {
                    Cuidado(it["uid"] as? String ?: "", it["acao"] as? String ?: "", numero(it["em"]))
                },
                tesouro = (d["tesouro"] as? Map<String, Any?>)?.let {
                    Tesouro(it["dia"] as? String ?: "", it["quem"] as? String ?: "", numero(it["ossinhos"]).toInt(), it["item"] as? String)
                },
                nivel = (d["nivel"] as? Number)?.toInt(),
                pontos = numero(d["pontos"]).toInt(),
                hoje = (d["hoje"] as? Map<String, Any?>)?.let { Hoje(it["dia"] as? String ?: "", porPessoa(it["feitos"])) },
                pecas = (d["pecas"] as? List<String>).orEmpty().toSet(),
                vaquinhas = porPessoa(d["vaquinhas"]),
                mora = d["mora"] as? String,
            )
        }
    }
}
