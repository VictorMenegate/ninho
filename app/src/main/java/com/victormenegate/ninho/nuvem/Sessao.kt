package com.victormenegate.ninho.nuvem

import com.victormenegate.ninho.tela.Paleta

sealed interface Sessao {
    data object Carregando : Sessao
    data object Fora : Sessao
    data class SemCasal(val uid: String) : Sessao

    data class Juntos(
        val uid: String,
        val casalId: String,
        val meuNome: String,
        val outroUid: String,
        val outroNome: String,
        val minhaCor: Paleta = Paleta.AZUL,
        val corDoOutro: Paleta = Paleta.ROXO,
        val ossinhos: Int = 0,
        val ossinhosDoOutro: Int = 0,
        val sequencia: Sequencia = Sequencia(),
        val fuso: String = "America/Sao_Paulo",
    ) : Sessao {
        fun nomeDe(quem: String) = if (quem == uid) meuNome else outroNome
        fun corDe(quem: String) = if (quem == uid) minhaCor else corDoOutro
    }
}

/**
 * Dias seguidos em que os dois fizeram algo um pelo outro. [ultimoDia] vem como `2026-12-23`.
 * [recorde] é a maior já feita; casal de antes de ele existir não tem.
 */
data class Sequencia(val dias: Int = 0, val ultimoDia: String? = null, val recorde: Int = 0)

/** O servidor disse não, com um motivo que a tela sabe explicar. */
class FalhaDeRegra(val motivo: String) : Exception(motivo)
