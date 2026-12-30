package com.victormenegate.ninho.nuvem

import com.google.firebase.Timestamp
import com.victormenegate.ninho.tela.Paleta
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

sealed interface Sessao {
    data object Carregando : Sessao
    data object Fora : Sessao
    data class SemCasal(val uid: String, val antes: Antes? = null) : Sessao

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
        val cuidados: DiasCuidados = DiasCuidados(),
        /** O último dia em que um programa feito juntos rendeu ossinhos: é um por dia. */
        val ultimoPrograma: LocalDate? = null,
        val fuso: String = "America/Sao_Paulo",
    ) : Sessao {
        fun nomeDe(quem: String) = if (quem == uid) meuNome else outroNome
        fun corDe(quem: String) = if (quem == uid) minhaCor else corDoOutro

        /** Que dia é, para o casal, no instante [agora]. */
        fun diaEm(agora: Long): LocalDate = Instant.ofEpochMilli(agora).atZone(ZoneId.of(fuso)).toLocalDate()
    }
}

/** Onde foi parar o ninho de quem ficou sem par. */
sealed interface Antes {
    /** Se os mesmos dois se juntarem até o instante [ate], ele volta, com o mesmo [casal]. */
    data class Guardado(val ate: Long, val casal: String? = null) : Antes

    /** O par apagou a conta, e o ninho foi junto. */
    data object Apagado : Antes

    companion object {
        fun de(antes: Map<String, Any?>?, agora: Long = System.currentTimeMillis()): Antes? =
            if (antes?.get("apagada") == true) Apagado
            else (antes?.get("ate") as? Timestamp)?.toDate()?.time?.takeIf { it > agora }?.let { Guardado(it, antes?.get("casal") as? String) }
    }
}

/** Em quantos dias alguém do casal cuidou do filhote: só sobe. [ultimoDia] vem como `2026-12-23`. */
data class DiasCuidados(val total: Int = 0, val ultimoDia: String? = null) {
    companion object {
        /** O servidor cria o total no primeiro cuidado. Até lá vale a maior [sequencia], que é de onde ele parte. */
        fun de(cuidados: Map<String, Any?>?, sequencia: Map<String, Any?>?) = DiasCuidados(
            ((cuidados?.get("total") ?: sequencia?.get("recorde") ?: sequencia?.get("dias")) as? Number)?.toInt() ?: 0,
            (cuidados ?: sequencia)?.get("ultimoDia") as? String,
        )
    }
}

/** O servidor disse não, com um motivo que a tela sabe explicar. */
class FalhaDeRegra(val motivo: String) : Exception(motivo)

/** A chamada saiu, ou podia sair, e não voltou nada que sirva. Sem internet, quem falha é o próprio Firestore. */
class SemResposta(porque: String) : IOException(porque)

/** O que o servidor escreveu na [chamada]; `null` enquanto não responde. */
@Suppress("UNCHECKED_CAST")
fun respostaDe(chamada: Map<String, Any?>): Map<String, Any?>? = when (val erro = chamada["erro"]) {
    null -> chamada["resposta"] as? Map<String, Any?>
    // Um defeito dele, e não uma regra: pode ter feito metade, então conta como falta de resposta.
    "servidor" -> throw SemResposta("o servidor falhou")
    else -> throw FalhaDeRegra(erro.toString())
}
