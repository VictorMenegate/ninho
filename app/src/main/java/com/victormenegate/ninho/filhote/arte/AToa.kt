package com.victormenegate.ninho.filhote.arte

import android.animation.ValueAnimator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import com.victormenegate.ninho.filhote.Jeito
import com.victormenegate.ninho.filhote.Lugar
import kotlin.random.Random
import kotlinx.coroutines.delay

/** O que ele pode fazer sozinho. O número é a chance: quanto maior, mais vezes sai. */
object Manias {
    /** Sem sair do lugar: serve onde ele só faz companhia. */
    val SENTADO = mapOf(
        Animacao.ESPIAR to 3, Animacao.INCLINAR to 3, Animacao.LAMBER to 3, Animacao.ORELHA to 3, Animacao.LINGUINHA to 2,
        Animacao.FUNGAR to 2, Animacao.OFEGAR to 2, Animacao.COCAR to 2, Animacao.BOCEJAR to 1, Animacao.ESPIRRAR to 1,
    )

    /** Com alguma coisa entre os dentes não dá para lamber, bocejar nem espirrar. */
    val BOCA_CHEIA = mapOf(Animacao.INCLINAR to 2, Animacao.ESPIAR to 2, Animacao.ORELHA to 1, Animacao.SAPATEAR to 1)

    /** De olho na comida. */
    val ESPERANDO_COMIDA = mapOf(Animacao.LAMBER to 4, Animacao.SAPATEAR to 3, Animacao.FUNGAR to 2, Animacao.INCLINAR to 2)

    /** Em casa o gesto conta como ele está: com sono boceja, sujo se coça, carente oferece a pata. */
    private val doJeito = mapOf(
        Jeito.FELIZ to mapOf(
            Animacao.FELIZ to 4, Animacao.SAPATEAR to 4, Animacao.OFEGAR to 4, Animacao.RODAR to 3, Animacao.INCLINAR to 2,
            Animacao.LINGUINHA to 2, Animacao.LAMBER to 2, Animacao.ESPIAR to 2, Animacao.ORELHA to 1, Animacao.FUNGAR to 1,
            Animacao.ESPREGUICAR to 1, Animacao.ESPIRRAR to 1, Animacao.ROLAR to 1,
        ),
        Jeito.BEM to SENTADO + mapOf(
            Animacao.ESPREGUICAR to 2, Animacao.RODAR to 2, Animacao.SAPATEAR to 1, Animacao.DESCANSAR to 1, Animacao.SACUDIR to 1,
        ),
        Jeito.FAMINTO to ESPERANDO_COMIDA + mapOf(Animacao.PATA to 1, Animacao.ESPIAR to 1),
        Jeito.SUJO to mapOf(Animacao.COCAR to 5, Animacao.SACUDIR to 3, Animacao.ESPIRRAR to 2, Animacao.ORELHA to 2, Animacao.LAMBER to 1),
        Jeito.CARENTE to mapOf(Animacao.INCLINAR to 4, Animacao.PATA to 4, Animacao.ESPIAR to 3, Animacao.LINGUINHA to 1),
        Jeito.COM_SONO to mapOf(Animacao.BOCEJAR to 5, Animacao.DESCANSAR to 4, Animacao.ESPREGUICAR to 2, Animacao.ORELHA to 1),
    )

    fun de(jeito: Jeito) = doJeito.getValue(jeito)

    /** Nenhuma das três últimas volta agora, a menos que haja poucas para escolher. */
    fun sortear(quais: Map<Animacao, Int>, ultimas: List<Animacao>, acaso: Random = Random): Animacao {
        val cansou = ultimas.takeLast(minOf(3, quais.size - 1))
        val livres = quais.filterKeys { it !in cansou }
        var n = acaso.nextInt(livres.values.sum())
        return livres.entries.first { (_, chance) -> n -= chance; n < 0 }.key
    }

    /** A que se repete dá duas voltas. */
    fun duracaoMs(mania: Animacao) = encenar(mania).run { segundos * 1000 * if (volta) 2 else 1 }.toLong()
}

/**
 * A mania da vez, ou `null` enquanto ele está só parado. Sem estar [livre] ele larga o que fazia; [atento], termina o que
 * começou e não começa outra. [aoChegar] é a primeira de todas, logo que ele aparece.
 */
@Composable
fun lembrarMania(
    quais: Map<Animacao, Int>,
    livre: Boolean = true,
    aoChegar: Animacao? = null,
    atento: () -> Boolean = { false },
): State<Animacao?> {
    val agora = remember { mutableStateOf<Animacao?>(null) }
    val ultimas = remember { mutableListOf<Animacao>() }
    val ocupado by rememberUpdatedState(atento)
    LaunchedEffect(quais, livre) {
        agora.value = null
        if (!livre || quais.isEmpty() || !ValueAnimator.areAnimatorsEnabled()) return@LaunchedEffect
        while (true) {
            val chegou = aoChegar.takeIf { ultimas.isEmpty() }
            delay(if (chegou != null) 700 else Random.nextLong(1_600, 4_000))
            while (ocupado()) delay(500)
            val esta = chegou ?: Manias.sortear(quais, ultimas)
            ultimas += esta
            agora.value = esta
            delay(Manias.duracaoMs(esta))
            agora.value = null
        }
    }
    return agora
}

/** Ele fazendo companhia: parado, com uma mania de vez em quando. */
@Composable
fun FilhoteAToa(
    modifier: Modifier = Modifier,
    vestindo: Map<Lugar, String> = emptyMap(),
    segurando: String? = null,
    manias: Map<Animacao, Int> = if (segurando == null) Manias.SENTADO else Manias.BOCA_CHEIA,
    atento: () -> Boolean = { false },
    olhar: () -> Offset = { Offset.Zero },
) {
    val mania by lembrarMania(manias, atento = atento)
    FilhoteAnimado(mania ?: Animacao.PARADO, modifier, vestindo, olhar = olhar, segurando = segurando)
}
