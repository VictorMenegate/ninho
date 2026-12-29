package com.victormenegate.ninho.filhote.brincar

import androidx.annotation.DrawableRes
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import com.victormenegate.ninho.R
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

/** De longe assim ele larga o rumo e vai ver o que há no montinho. */
private const val PERTO_DO_MONTINHO = .22f

/** Do meio dele ao focinho, farejando, na frente do jardim. */
private const val FOCINHO = .23f

/** A cena de cada coisa que não era o tesouro: quando ela salta da terra, quando cai e quando ele volta a farejar. */
const val SALTA_S = .7f
const val CAI_S = 1.3f
const val MONTINHO_S = 2.2f

/** Por quanto tempo, depois dela, se vê o cheiro do tesouro no ar. */
const val RASTRO_S = 6f

/** Quantos toques quebram a pedra. */
const val PEDRA_DURA = 3

/** O que mais pode estar enterrado. [pe] vai do meio da figura até onde ela encosta no chão, em lados dela. */
enum class Enterrado(val nome: String, @param:DrawableRes val figura: Int, val pe: Float) {
    TENIS("um tênis", R.drawable.obj_tenis, .31f), LIMAO("um limão", R.drawable.obj_limao, .44f),
    MELANCIA("uma melancia", R.drawable.obj_melancia, .4f), CENOURA("uma cenoura", R.drawable.obj_cenoura, .44f),
    DADO("um dado", R.drawable.obj_dado, .41f), MALA("uma mala", R.drawable.obj_mala, .43f),
    URSO("um urso", R.drawable.obj_urso, .5f), TAMBOR("um tambor", R.drawable.obj_tambor, .5f),
}

enum class EtapaDoTesouro { FAREJANDO, MONTINHO, LATINDO, CAVANDO, FECHADO, ABRINDO, ABERTO }

/** Um montinho com uma coisa à toa. Não é o tesouro, mas quem a desenterra ganha o rumo dele. */
data class Montinho(val onde: Offset, val coisa: Enterrado, val achada: Boolean = false) {
    /** A coisa cai mais para a frente, onde ele não a tapa. */
    val caiu: Offset get() = onde + Offset(0f, .17f)

    /** Onde ele para com o focinho no montinho: do lado de que vem ou, na beira, do que tem espaço. */
    fun aoLado(deX: Float): Offset {
        val lado = if (onde.x < .36f) 1 else if (onde.x > .64f) -1 else if (deX < onde.x) -1 else 1
        return Offset(onde.x + lado * FOCINHO * encolhe(onde.y), onde.y)
    }
}

/** O que está no fundo do jardim fica menor. */
internal fun encolhe(y: Float) = .72f + .28f * y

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
    val montinhos: List<Montinho> = emptyList(),
    /** Segundos que o [cheiro] ainda fica à vista. */
    val rastro: Float = 0f,
    /** Em que camada a pá bate numa pedra; nula, em nenhuma. */
    val pedraEm: Int? = null,
    /** Toques que faltam para ela quebrar. */
    val pedra: Int = 0,
) {
    /** Solto no jardim, de longe, e não na cova. */
    val solto: Boolean get() = etapa == EtapaDoTesouro.FAREJANDO || etapa == EtapaDoTesouro.MONTINHO

    /** De onde o cheiro parece vir. O primeiro montinho leva para perto, e o segundo acerta. */
    val cheiro: Offset get() = if (montinhos.all { it.achada }) alvo else lerp(alvo, SAIDA, .17f / distancia(alvo, SAIDA))

    /** O montinho que ele está vendo agora. */
    val vendo: Montinho? get() = if (etapa != EtapaDoTesouro.MONTINHO) null else montinhos.filter { it.achada }.minBy { distancia(it.onde, ele) }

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

/** Dois montinhos longe da saída, do tesouro e um do outro. A mesma [semente] dá os mesmos para os dois. */
fun espalhar(semente: Int, alvo: Offset = enterrar(semente)): List<Montinho> {
    val sorte = Random(semente + 1)
    val coisas = Enterrado.entries.shuffled(sorte)
    val lugares = mutableListOf<Offset>()
    var folga = 1f
    while (lugares.size < 2) {
        // A distância pedida encolhe a cada tentativa: assim sempre há lugar.
        folga *= .995f
        val p = Offset(.1f + .8f * sorte.nextFloat(), .04f + .88f * sorte.nextFloat())
        if (distancia(p, SAIDA) > .24f * folga && (lugares + alvo).all { distancia(it, p) > .34f * folga }) lugares += p
    }
    return lugares.mapIndexed { i, onde -> Montinho(onde, coisas[i]) }
}

/** A caça de um dia inteira: o lugar, os montinhos e a pedra no meio do caminho. */
fun esconder(semente: Int): Caca = Caca(enterrar(semente), montinhos = espalhar(semente), pedraEm = 2)

fun guiar(c: Caca, para: Offset?): Caca =
    if (!c.solto) c else c.copy(destino = para?.let { Offset(it.x.coerceIn(.08f, .92f), it.y.coerceIn(0f, 1f)) })

fun avancar(c: Caca, passo: Float): Caca {
    val dt = min(passo, PASSO_MAXIMO)
    val tempo = c.tempo + dt
    return when (c.etapa) {
        EtapaDoTesouro.FAREJANDO -> farejar(c.copy(tempo = tempo, rastro = (c.rastro - dt).coerceAtLeast(0f)), dt)
        EtapaDoTesouro.MONTINHO -> if (tempo < MONTINHO_S) c.copy(tempo = tempo) else c.copy(etapa = EtapaDoTesouro.FAREJANDO, tempo = 0f, rastro = RASTRO_S)
        EtapaDoTesouro.LATINDO -> if (tempo < LATIDO_S) c.copy(tempo = tempo) else c.copy(etapa = EtapaDoTesouro.CAVANDO, tempo = 0f)
        else -> c.copy(tempo = tempo)
    }
}

private fun farejar(c: Caca, dt: Float): Caca {
    val certo = distancia(c.ele, c.alvo) < CERTEZA
    val destino = if (certo) c.alvo else c.destino ?: return c.copy(paradoHa = c.paradoHa + dt)
    val montinho = if (certo) null else c.montinhos.firstOrNull { !it.achada && distancia(it.onde, c.ele) < PERTO_DO_MONTINHO }
    val para = montinho?.aoLado(c.ele.x) ?: destino
    val falta = distancia(c.ele, para)
    val anda = PASSADA * dt
    val chega = falta <= anda
    if (certo && chega) return c.copy(ele = c.alvo, etapa = EtapaDoTesouro.LATINDO, tempo = 0f, destino = null)
    val ele = if (chega) para else c.ele + (para - c.ele) * (anda / falta)
    // Só depois de um tanto para o lado: indo reto para o fundo ele não fica virando.
    val rumou = abs(ele.x - c.vinhaDe) > .02f
    val foi = c.copy(
        ele = ele, destino = c.destino.takeUnless { chega && montinho == null }, paradoHa = 0f,
        paraDireita = if (rumou) ele.x > c.vinhaDe else c.paraDireita, vinhaDe = if (rumou) ele.x else c.vinhaDe,
    )
    if (montinho == null || !chega) return foi
    return foi.copy(
        etapa = EtapaDoTesouro.MONTINHO, tempo = 0f, rastro = 0f, paraDireita = montinho.onde.x > ele.x, vinhaDe = ele.x,
        // Visto o montinho, ele segue para onde ia, a não ser que o dedo estivesse nele.
        destino = c.destino?.takeIf { distancia(it, montinho.onde) > .1f },
        montinhos = c.montinhos.map { if (it == montinho) it.copy(achada = true) else it },
    )
}

/** [quanto] é o que o dedo andou, em larguras de tela. Qualquer rumo cava. */
fun cavar(c: Caca, quanto: Float): Caca {
    if (c.etapa != EtapaDoTesouro.CAVANDO || c.pedra > 0) return c
    // Um puxão só não abre o buraco inteiro.
    val cavado = c.cavado + quanto.coerceAtMost(.5f) / ESFREGA
    if (cavado >= 1f) return c.copy(cavado = 1f, etapa = EtapaDoTesouro.FECHADO, tempo = 0f)
    val novo = c.copy(cavado = cavado)
    return if (novo.camadas != c.camadas && novo.camadas == c.pedraEm) novo.copy(pedra = PEDRA_DURA) else novo
}

/** Uma batida na pedra. Enquanto ela está ali, esfregar não tira terra. */
fun bater(c: Caca): Caca = c.copy(pedra = (c.pedra - 1).coerceAtLeast(0))

/** Quanto falta para o próximo, na meia-noite do casal. */
fun ateOProximo(agora: Long, fuso: String): String {
    val zona = ZoneId.of(fuso)
    val amanha = LocalDate.ofInstant(Instant.ofEpochMilli(agora), zona).plusDays(1).atStartOfDay(zona).toInstant().toEpochMilli()
    val falta = amanha - agora
    return if (falta < 3_600_000) minutos(falta) else "${(falta + 1_800_000) / 3_600_000}\u00A0h"
}
