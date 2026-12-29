package com.victormenegate.ninho.afazeres

import java.time.LocalDate
import kotlin.random.Random

/** Entre o que ele pode escolher: o que está aberto e não ficou para depois de hoje. Sem [tipo], vale tudo. */
fun List<Afazer>.sorteaveis(hoje: LocalDate, tipo: Tipo? = null): List<Afazer> =
    filter { !it.feito && (it.dia == null || !it.dia.isAfter(hoje)) && (tipo == null || it.tipo == tipo) }

/**
 * Os ids que já saíram, com o sorteado de agora no fim. Ninguém repete até acabarem as [opcoes]; aí começa de novo,
 * sem trazer em seguida o que acabou de sair.
 */
fun sortear(opcoes: List<Afazer>, sairam: List<String>, acaso: Random = Random): List<String> {
    val ids = opcoes.map { it.id }
    val novos = ids - sairam.toSet()
    if (novos.isNotEmpty()) return sairam + novos.random(acaso)
    return listOfNotNull((ids - setOfNotNull(sairam.lastOrNull())).ifEmpty { ids }.randomOrNull(acaso))
}
