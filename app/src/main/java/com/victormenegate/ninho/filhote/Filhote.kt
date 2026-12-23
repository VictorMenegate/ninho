package com.victormenegate.ninho.filhote

/** O jeito dele agora, tirado das necessidades. Decide a animação da casa e do widget. */
enum class Jeito { FELIZ, BEM, FAMINTO, SUJO, CARENTE, COM_SONO }

data class Cuidado(val uid: String, val acao: String, val em: Long)

data class Filhote(
    val nome: String,
    val nasceu: Long,
    val xp: Int,
    val necessidades: Map<Necessidade, Medida>,
    val ultimas: Map<String, Long> = emptyMap(),
    val mochila: Map<String, Int> = emptyMap(),
    val tem: Set<String> = setOf("sala"),
    val vestindo: Map<Lugar, String> = emptyMap(),
    val cenario: String = "sala",
    val truques: Map<String, Int> = emptyMap(),
    val ultimo: Cuidado? = null,
) {
    /** O valor valia em [em]; de lá para cá caiu sozinho. */
    data class Medida(val valor: Double, val em: Long)

    fun quanto(n: Necessidade, contrato: Contrato, agora: Long): Int {
        val m = necessidades[n] ?: return 100
        val horas = (agora - m.em).coerceAtLeast(0) / 3_600_000.0
        return (m.valor - horas * 100 / contrato.horasAteZero.getValue(n)).coerceIn(0.0, 100.0).toInt()
    }

    fun nivel(contrato: Contrato): Int = 1 + xp / contrato.xpPorNivel

    /** De 0 a 1, até o próximo nível. */
    fun progresso(contrato: Contrato): Float = (xp % contrato.xpPorNivel) / contrato.xpPorNivel.toFloat()

    /** Quanto falta para poder repetir a ação; 0 quando já pode. */
    fun esperaMs(acao: Acao, contrato: Contrato, agora: Long): Long {
        val pode = (ultimas[acao.id] ?: return 0) + contrato.acoes.getValue(acao).esperaMin * 60_000L
        return (pode - agora).coerceAtLeast(0)
    }

    fun sabe(truque: String, contrato: Contrato): Boolean = (truques[truque] ?: 0) >= contrato.vezesParaAprender

    /**
     * Do que ele mais precisa e dá para resolver agora, com o quanto dela. Enquanto não puder dormir
     * de novo ele não pede sono: seria um pedido que ninguém atende.
     */
    fun maisPrecisa(contrato: Contrato, agora: Long): Pair<Necessidade, Int> = Necessidade.entries
        .filter { it != Necessidade.ENERGIA || esperaMs(Acao.DORMIR, contrato, agora) == 0L }
        .map { it to quanto(it, contrato, agora) }
        .minBy { it.second }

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
            )
        }
    }
}
