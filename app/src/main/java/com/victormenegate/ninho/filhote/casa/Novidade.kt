package com.victormenegate.ninho.filhote.casa

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import com.victormenegate.ninho.filhote.Cuidado
import com.victormenegate.ninho.humor.Humor
import com.victormenegate.ninho.recados.Recado
import java.time.LocalDate

/** O que o balão da casa conta, um por vez, na ordem em que estão aqui. */
sealed interface Novidade {
    data class Chegou(val recado: Recado) : Novidade

    /** O que o outro fez por ele há pouco. */
    data class Cuidou(val cuidado: Cuidado) : Novidade

    data class Sente(val humor: Humor, val dia: LocalDate) : Novidade

    /** Falta contar o meu humor. */
    data object Convida : Novidade

    /** Como ela fica guardada depois de vista. As que não têm só dão lugar à próxima quando resolvidas. */
    val marca: String?
        get() = when (this) {
            is Cuidou -> "cuidado ${cuidado.em}"
            is Sente -> "humor $dia ${humor.id}"
            is Chegou, Convida -> null
        }
}

/** O outro cuidou dele "há pouco" até aqui. */
private const val HA_POUCO_MS = 3 * 3_600_000L

/** A primeira da fila que a pessoa ainda não viu. */
fun novidade(
    outro: String, recado: Recado?, ultimo: Cuidado?, humorDoOutro: Humor?, conteiMeuHumor: Boolean, vistas: Set<String>, agora: Long, hoje: LocalDate,
): Novidade? = listOfNotNull(
    recado?.let(Novidade::Chegou),
    ultimo?.takeIf { it.uid == outro && agora - it.em < HA_POUCO_MS && oQueFez(it.acao) != null }?.let(Novidade::Cuidou),
    humorDoOutro?.let { Novidade.Sente(it, hoje) },
    Novidade.Convida.takeIf { !conteiMeuHumor },
).firstOrNull { it.marca !in vistas }

/** As que a pessoa já viu neste aparelho. De cada assunto basta a última: a seguinte toma o lugar dela. */
class Vistas(private val notas: SharedPreferences) {
    var marcas: Set<String> by mutableStateOf(notas.getStringSet(CHAVE, null).orEmpty().toSet())
        private set

    fun ver(novidade: Novidade) {
        val marca = novidade.marca ?: return
        marcas = marcas.filter { it.substringBefore(' ') != marca.substringBefore(' ') }.toSet() + marca
        notas.edit { putStringSet(CHAVE, marcas) }
    }

    private companion object {
        const val CHAVE = "vistas"
    }
}

@Composable
fun lembrarVistas(): Vistas {
    val contexto = LocalContext.current
    return remember { Vistas(contexto.getSharedPreferences("casa", Context.MODE_PRIVATE)) }
}
