package com.victormenegate.ninho.filhote.brincar

import androidx.compose.ui.geometry.Offset
import com.victormenegate.ninho.filhote.casa.minutos
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.random.Random

/*
 * O jardim é um plano: x de 0 a 1 é a largura da tela, y de 0 (junto da cerca) a 1 (na frente).
 */

private val SAIDA = Offset(.5f, .8f)
private const val FUNDURA = .7f
private const val PASSADA = .46f

/** Perto assim o cheiro é tão forte que ele vai sozinho. */
private const val CERTEZA = .13f
const val LATIDO_S = 1.7f

/** Quantas larguras de tela o dedo esfrega até o baú aparecer. */
private const val ESFREGA = 8.5f
const val CAMADAS_DE_TERRA = 4

/** Sem achar até aqui, o lugar começa a brilhar. */
private const val AJUDA_EM_S = 13f

enum class Temperatura { FRIO, MORNO, QUENTE }

enum class EtapaDoTesouro { FAREJANDO, LATINDO, CAVANDO, FECHADO, ABRINDO, ABERTO }

data class Caca(
    val alvo: Offset,
    val etapa: EtapaDoTesouro = EtapaDoTesouro.FAREJANDO,
    /** Segundos na [etapa]. */
    val tempo: Float = 0f,
    val ele: Offset = SAIDA,
    /** Onde o dedo pediu para cheirar. */
    val destino: Offset? = null,
    val paraDireita: Boolean = true,
    /** O x da última vez que deu para ver para que lado ele anda. */
    val vinhaDe: Float = ele.x,
    /** Segundos desde o último passo. */
    val paradoHa: Float = 1f,
    /** De 0 a 1. */
    val cavado: Float = 0f,
) {
    val calor: Float get() = (1 - distancia(ele, alvo) / .62f).coerceIn(0f, 1f)

    val temperatura: Temperatura
        get() = if (calor < .4f) Temperatura.FRIO else if (calor < .72f) Temperatura.MORNO else Temperatura.QUENTE

    /** Com folga: atrás de um dedo lento ele chega e sai de novo a cada quadro. */
    val andando: Boolean get() = etapa == EtapaDoTesouro.FAREJANDO && paradoHa < .25f

    /** De 0 a 1, quanto o lugar já brilha para quem não acha. */
    val ajuda: Float get() = if (etapa == EtapaDoTesouro.FAREJANDO) ((tempo - AJUDA_EM_S) / 8).coerceIn(0f, 1f) else 0f

    /** Quantas camadas de terra já saíram. */
    val camadas: Int get() = (cavado * CAMADAS_DE_TERRA).toInt()
}

/** A fundura conta menos que a largura, como na tela. */
internal fun distancia(a: Offset, b: Offset) = hypot(a.x - b.x, (a.y - b.y) * FUNDURA)

/** Um lugar longe da saída: de cara não tem graça. A mesma [semente] dá o mesmo lugar para os dois. */
fun enterrar(semente: Int): Offset {
    val sorte = Random(semente)
    return generateSequence { Offset(.14f + .72f * sorte.nextFloat(), .04f + .92f * sorte.nextFloat()) }
        .first { distancia(it, SAIDA) > .36f }
}

fun guiar(c: Caca, para: Offset?): Caca =
    if (c.etapa != EtapaDoTesouro.FAREJANDO) c else c.copy(destino = para?.let { Offset(it.x.coerceIn(.08f, .92f), it.y.coerceIn(0f, 1f)) })

fun avancar(c: Caca, passo: Float): Caca {
    val dt = min(passo, PASSO_MAXIMO)
    val tempo = c.tempo + dt
    return when (c.etapa) {
        EtapaDoTesouro.FAREJANDO -> farejar(c.copy(tempo = tempo), dt)
        EtapaDoTesouro.LATINDO -> if (tempo < LATIDO_S) c.copy(tempo = tempo) else c.copy(etapa = EtapaDoTesouro.CAVANDO, tempo = 0f)
        else -> c.copy(tempo = tempo)
    }
}

private fun farejar(c: Caca, dt: Float): Caca {
    val certo = distancia(c.ele, c.alvo) < CERTEZA
    val para = if (certo) c.alvo else c.destino ?: return c.copy(paradoHa = c.paradoHa + dt)
    val falta = distancia(c.ele, para)
    val anda = PASSADA * dt
    val chega = falta <= anda
    if (certo && chega) return c.copy(ele = c.alvo, etapa = EtapaDoTesouro.LATINDO, tempo = 0f, destino = null)
    val ele = if (chega) para else c.ele + (para - c.ele) * (anda / falta)
    // Só depois de um tanto para o lado: indo reto para o fundo ele não fica virando.
    val rumou = abs(ele.x - c.vinhaDe) > .02f
    return c.copy(
        ele = ele, destino = para.takeUnless { chega }, paradoHa = 0f,
        paraDireita = if (rumou) ele.x > c.vinhaDe else c.paraDireita, vinhaDe = if (rumou) ele.x else c.vinhaDe,
    )
}

/** [quanto] é o que o dedo andou, em larguras de tela. Qualquer rumo cava. */
fun cavar(c: Caca, quanto: Float): Caca {
    if (c.etapa != EtapaDoTesouro.CAVANDO) return c
    // Um puxão só não abre o buraco inteiro.
    val cavado = c.cavado + quanto.coerceAtMost(.5f) / ESFREGA
    return if (cavado < 1f) c.copy(cavado = cavado) else c.copy(cavado = 1f, etapa = EtapaDoTesouro.FECHADO, tempo = 0f)
}

/** Quanto falta para o próximo, na meia-noite do casal. */
fun ateOProximo(agora: Long, fuso: String): String {
    val zona = ZoneId.of(fuso)
    val amanha = LocalDate.ofInstant(Instant.ofEpochMilli(agora), zona).plusDays(1).atStartOfDay(zona).toInstant().toEpochMilli()
    val falta = amanha - agora
    return if (falta < 3_600_000) minutos(falta) else "${(falta + 1_800_000) / 3_600_000}\u00A0h"
}
