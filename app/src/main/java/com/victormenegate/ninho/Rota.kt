package com.victormenegate.ninho

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue

/** O [id] viaja nos avisos do servidor, nos widgets e nos atalhos. */
enum class Rota(val id: String, val aba: Boolean = false) {
    CASA("casa", aba = true),
    /** A aba Mandar, que também leva a [RECADO] e a [FOTO]. */
    DESENHAR("desenhar", aba = true),
    PEDIDOS("pedidos", aba = true),
    NOSSO("nosso", aba = true),
    DESENHOS("desenhos"),
    /** O último que chegou, aberto: é para onde leva o aviso. */
    DESENHO("desenho"),
    HUMOR("humor"),
    LOJA("loja"),
    NINHO("ninho"),
    RECADO("recado"),
    AJUSTES("ajustes"),
    COMER("comer"),
    BANHO("banho"),
    BOLINHA("bolinha"),
    CABO("cabo"),
    PASSEIO("passeio"),
    TRUQUES("truques"),
    ESCONDE("esconde"),
    PETISCOS("petiscos"),
    COPINHOS("copinhos"),
    BOLHAS("bolhas"),
    DANCA("danca"),
    TESOURO("tesouro"),
    ALBUM("album"),
    FOTO("foto"),
    MERCADO("mercado"),
    SORTEIO("sorteio"),
    ;

    /** Se o que leva a [outra] já aparece nesta tela. */
    fun mostra(outra: Rota): Boolean = this == outra || (this == DESENHOS && outra == DESENHO)

    companion object {
        fun de(id: String?): Rota? = entries.firstOrNull { it.id == id }
    }
}

/** Pilha de telas. A primeira é sempre a casa: voltar de qualquer lugar termina no filhote. */
class Navegador(inicio: List<Rota> = listOf(Rota.CASA)) {
    var pilha by mutableStateOf(inicio)
        private set

    /** O que a tela já abre escolhido: a comida que faltou, na loja. */
    var item: String? = null
        private set

    /** Cresce quando pedem a tela em que já se está: o widget tocado de novo reabre o desenho que foi fechado. */
    var vez by mutableIntStateOf(0)
        private set

    val atual: Rota get() = pilha.last()
    val podeVoltar: Boolean get() = pilha.size > 1

    fun abrir(rota: Rota, item: String? = null) {
        this.item = item
        if (rota == atual) vez++
        pilha = when {
            rota == Rota.CASA -> listOf(Rota.CASA)
            rota.aba -> listOf(Rota.CASA, rota)
            else -> pilha - rota + rota
        }
    }

    /** Outra tela no lugar desta: voltar sai das duas. */
    fun trocar(rota: Rota) {
        pilha = pilha.dropLast(1) - rota + rota
    }

    fun voltar() {
        if (podeVoltar) pilha = pilha.dropLast(1)
    }

    companion object {
        val Guardar = Saver<Navegador, List<String>>(
            save = { n -> n.pilha.map { it.id } },
            restore = { ids -> Navegador(ids.mapNotNull(Rota::de).ifEmpty { listOf(Rota.CASA) }) },
        )
    }
}
