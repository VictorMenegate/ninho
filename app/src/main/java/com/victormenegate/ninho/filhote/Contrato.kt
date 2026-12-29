package com.victormenegate.ninho.filhote

import android.content.Context
import androidx.annotation.DrawableRes
import com.victormenegate.ninho.R
import org.json.JSONObject

/** 100 é satisfeito, 0 é precisando muito. */
enum class Necessidade(val id: String, val nome: String, @DrawableRes val figura: Int) {
    BARRIGA("barriga", "Barriga", R.drawable.obj_tigela),
    ENERGIA("energia", "Energia", R.drawable.obj_almofada),
    CARINHO("carinho", "Carinho", R.drawable.obj_coracao),
    BANHO("banho", "Limpeza", R.drawable.obj_esponja),
}

enum class Acao(val id: String) {
    CARINHO("carinho"), COMER("comer"), BANHO("banho"), DORMIR("dormir"),
    BOLINHA("bolinha"), CABO("cabo"), PASSEIO("passeio"), TRUQUE("truque"),
    ESCONDE("esconde"), PETISCOS("petiscos"), COPINHOS("copinhos"), BOLHAS("bolhas"), DANCA("danca"), TESOURO("tesouro"),
}

enum class Lugar(val id: String) { CABECA("cabeca"), ROSTO("rosto"), PESCOCO("pescoco") }

enum class TipoDeItem(val id: String) { COMIDA("comida"), ROUPA("roupa"), CENARIO("cenario") }

/** [porDia] é quantas vezes cada pessoa ganha com ela num dia. Depois disso ele brinca igual, só não rende. */
data class RegraDaAcao(val esperaMin: Int, val porDia: Int, val xp: Int, val ossinhos: Int, val efeito: Map<Necessidade, Int>)

data class Item(
    val id: String,
    val tipo: TipoDeItem,
    val nome: String,
    val preco: Int,
    val lugar: Lugar?,
    val efeito: Map<Necessidade, Int>,
    /** O nível em que ele aparece na loja. */
    val nivel: Int = 1,
    /** Não se compra: vem de presente ao chegar no [nivel]. */
    val exclusivo: Boolean = false,
) {
    /** `biscoito` vira `obj_biscoito`; `bandana-azul`, `obj_bandana_azul`; o cenário `praia`, `cenario_praia`. */
    val figura: String get() = (if (tipo == TipoDeItem.CENARIO) "cenario_" else "obj_") + id.replace('-', '_')
}

/** [vezes] é quantos treinos ele leva para aprender. */
data class Truque(val id: String, val nome: String, val nivel: Int, val vezes: Int)

/** O que os dois constroem juntos, com os ossinhos de cada um. */
data class Peca(val id: String, val nome: String, val preco: Int) {
    val figura: String get() = "obj_" + id.replace('-', '_')
}

/** Um dos lugares do ninho. Abre no [nivel], e com a primeira das [pecas] ele já pode morar lá. */
data class Cantinho(val id: String, val nome: String, val nivel: Int, val pecas: List<Peca>)

/** Cada nível é um pouco mais longo que o anterior, e subir paga os dois. */
class RegraDoNivel(json: JSONObject) {
    private val base = json.getInt("base")
    private val passo = json.getInt("passo")
    private val premio = json.getInt("premio")
    private val marco = json.getInt("marco")
    private val premioDoMarco = json.getInt("premioDoMarco")

    /** Quanto custava cada nível antes de eles crescerem. */
    val xpAntes = json.getInt("xpAntes")

    /** De [nivel] até o seguinte. */
    fun custo(nivel: Int): Int = base + passo * nivel

    /** Os níveis redondos, que pagam mais. */
    fun marco(nivel: Int): Boolean = nivel % marco == 0

    /** Os ossinhos que cada um ganha ao chegar em [nivel]. */
    fun premio(nivel: Int): Int = if (marco(nivel)) premioDoMarco else premio
}

/** O mesmo `filhote.json` que o servidor usa: preço e efeito têm uma fonte só. */
class Contrato(json: JSONObject) {
    val horasAteZero: Map<Necessidade, Int> =
        json.getJSONObject("horasAteZero").let { h -> Necessidade.entries.associateWith { h.getInt(it.id) } }

    val acoes: Map<Acao, RegraDaAcao> = json.getJSONObject("acoes").let { todas ->
        Acao.entries.associateWith { a ->
            val r = todas.getJSONObject(a.id)
            RegraDaAcao(r.getInt("esperaMin"), r.getInt("porDia"), r.getInt("xp"), r.getInt("ossinhos"), efeito(r))
        }
    }

    val itens: List<Item> = json.getJSONArray("itens").let { lista ->
        List(lista.length()) { i ->
            val o = lista.getJSONObject(i)
            Item(
                o.getString("id"),
                TipoDeItem.entries.first { it.id == o.getString("tipo") },
                o.getString("nome"),
                o.getInt("preco"),
                Lugar.entries.firstOrNull { it.id == o.optString("lugar") },
                efeito(o),
                o.optInt("nivel", 1),
                o.optBoolean("premio"),
            )
        }
    }

    val truques: List<Truque> = json.getJSONArray("truques").let { lista ->
        List(lista.length()) { i ->
            lista.getJSONObject(i).let { Truque(it.getString("id"), it.getString("nome"), it.getInt("nivel"), it.getInt("vezes")) }
        }
    }

    val ninho: List<Cantinho> = json.getJSONArray("ninho").let { lista ->
        List(lista.length()) { i ->
            val o = lista.getJSONObject(i)
            val pecas = o.getJSONArray("pecas")
            Cantinho(
                o.getString("id"), o.getString("nome"), o.getInt("nivel"),
                List(pecas.length()) { pecas.getJSONObject(it).run { Peca(getString("id"), getString("nome"), getInt("preco")) } },
            )
        }
    }

    /** Quantas vezes por dia cada pessoa ensina um truque novo. */
    val treinosPorDia: Int = json.getInt("treinosPorDia")
    val nivel = RegraDoNivel(json.getJSONObject("nivel"))
    val barrigaCheia: Int = json.getInt("barrigaCheia")

    /** Quanto um programa feito juntos rende para cada um. */
    val programa: Int = json.getInt("programa")

    fun item(id: String): Item? = itens.firstOrNull { it.id == id }

    private fun efeito(o: JSONObject): Map<Necessidade, Int> {
        val e = o.optJSONObject("efeito") ?: return emptyMap()
        return Necessidade.entries.filter { e.has(it.id) }.associateWith { e.getInt(it.id) }
    }

    companion object {
        @Volatile private var lido: Contrato? = null

        fun de(contexto: Context): Contrato = lido ?: Contrato(
            JSONObject(contexto.assets.open("filhote.json").bufferedReader().use { it.readText() }),
        ).also { lido = it }
    }
}
