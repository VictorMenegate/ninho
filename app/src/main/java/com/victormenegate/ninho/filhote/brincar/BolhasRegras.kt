package com.victormenegate.ninho.filhote.brincar

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/* Bolhas de sabão. As medidas são larguras do campo: x de lado e h de altura acima do chão. */

const val BOLHAS_S = 30f

/** Os últimos segundos, em que as bolhas vêm aos montes. */
const val FINAL_DAS_BOLHAS_S = 7f

/** O que cada bolha vale cresce até aqui enquanto ele não pousa. */
const val MAIOR_SALTO = 5
private const val VOO = 3.6f
private const val GRAVIDADE_DA_BOLHA = 3f
/** O impulso que ele ganha ao estourar: é o tempo de mirar a próxima. */
private const val QUICA = 1.05f
/** A gigante é uma cama elástica. */
private const val QUICA_NA_GIGANTE = 1.5f
private const val NA_TELA = 10
private const val NA_TELA_NO_FINAL = 15

/** Estas já nascem na tela: ninguém espera para começar. */
private const val AS_PRIMEIRAS = 6

/** Quantas ele guarda para pular em seguida, quando o dedo é mais rápido que ele. */
private const val NA_FILA = 4

/** Até onde ele vai para os lados. */
private const val BEIRA_DELE = .14f

/** O que há em cada bolha. [bonus] soma ao que ela já vale. */
enum class Recheio(val bonus: Int = 0) { COMUM, PETISCO(3), PASSARINHO(10), ARCO_IRIS(2), GIGANTE }

/** Uma bolha de sabão no ar. */
data class Voadora(
    val numero: Int, val x: Float, val h: Float, val raio: Float, val sobe: Float, val fase: Float,
    val tipo: Recheio = Recheio.COMUM, val idade: Float = 0f,
    /** O empurrão de quem saiu de dentro da gigante, que logo passa. */
    val vx: Float = 0f, val vh: Float = 0f,
    /** Quantas batidas ela ainda aguenta, e há quanto tempo levou a última. */
    val vidas: Int = 1, val desdeABatida: Float = 9f,
) {
    /** Sobe balançando. */
    val ondeX: Float get() = x + .028f * sin(idade * 1.7f + fase)
}

/** Uma que o arco-íris vai estourar daqui a [em] segundos. */
data class NaCadeia(val numero: Int, val em: Float)

/** O que tem hora marcada. */
private val ESPECIAIS = listOf(4.5f to Recheio.GIGANTE, 10f to Recheio.ARCO_IRIS, 16.5f to Recheio.GIGANTE, 21f to Recheio.ARCO_IRIS)

/** As rajadas: começo, fim e lado. Elas juntam as bolhas num canto, e logo depois vem um arco-íris. */
private class Rajada(val de: Float, val ate: Float, val lado: Int)
private val RAJADAS = listOf(Rajada(8.5f, 11f, 1), Rajada(19.5f, 22f, -1))

/** O vento em [tempo], em campos por segundo: negativo é para a esquerda. */
fun vento(tempo: Float): Float =
    RAJADAS.firstOrNull { tempo in it.de..it.ate }?.let { .34f * it.lado * sin((tempo - it.de) / (it.ate - it.de) * PI).toFloat() } ?: 0f

data class Bolhas(
    val semente: Int,
    /** A altura da tela acima do chão: passou dali, a bolha foi embora. */
    val alto: Float,
    val comecou: Boolean = false,
    val tempo: Float = 0f,
    val bolhas: List<Voadora> = emptyList(),
    val sopradas: Int = 0,
    val proximaEm: Float = 0f,
    val x: Float = .5f,
    val h: Float = 0f,
    val vx: Float = 0f,
    val vh: Float = 0f,
    /** A bolha em que ele está pulando, e as que vêm depois dela. */
    val alvo: Int? = null,
    val fila: List<Int> = emptyList(),
    val paraDireita: Boolean = true,
    val pontos: Int = 0,
    /** Quantas estourou desde que saiu do chão. */
    val noAr: Int = 0,
    val cadeia: List<NaCadeia> = emptyList(),
    /** Quantas das [ESPECIAIS] já vieram. */
    val especiais: Int = 0,
    /** O passarinho não vem em toda partida. */
    val passarinhoEm: Float = Random(semente * 13).let { if (it.nextInt(3) > 0) 7f + 12 * it.nextFloat() else Float.MAX_VALUE },
    /** Depois do tempo, as que sobraram estouram uma a uma. */
    val sobraEm: Float = .35f,
    val sobras: Int = 0,
    val desdeOFim: Float = 0f,
) {
    val resta: Float get() = (1 - tempo / BOLHAS_S).coerceAtLeast(0f)
    val noFinal: Boolean get() = tempo >= BOLHAS_S - FINAL_DAS_BOLHAS_S
    val voando: Boolean get() = h != 0f || alvo != null
    /** Ele late, e cada latido leva uma das que sobraram. */
    val latindo: Boolean get() = resta == 0f && !voando && bolhas.isNotEmpty()
    val acabou: Boolean get() = resta == 0f && !voando && bolhas.isEmpty()

    /** A mais perto dele, para onde ele olha. */
    val maisPerto: Voadora? get() = bolhas.minByOrNull { hypot(it.ondeX - x, it.h - h) }
}

/** [inteira]: a gigante levou uma batida e continua lá. */
class Estouro(val bolha: Voadora, val pontos: Int, val noAr: Int, val inteira: Boolean = false)

class PassoDasBolhas(val jogo: Bolhas, val estouros: List<Estouro> = emptyList(), val pousou: Boolean = false)

/** A bolha que o dedo quis: a mais perto dele, com folga. */
fun bolhaEm(j: Bolhas, x: Float, h: Float): Voadora? =
    j.bolhas.map { it to hypot(it.ondeX - x, it.h - h) - it.raio }.filter { it.second < .07f }.minByOrNull { it.second }?.first

/** Quem toca em várias seguidas vê ele ir de uma a outra; a gigante pode entrar na fila mais de uma vez. */
fun pular(j: Bolhas, bolha: Voadora): Bolhas = when {
    j.resta == 0f -> j
    j.alvo == null -> j.copy(alvo = bolha.numero, paraDireita = bolha.ondeX >= j.x)
    j.fila.size >= NA_FILA -> j
    (j.fila + j.alvo).count { it == bolha.numero } < bolha.vidas -> j.copy(fila = j.fila + bolha.numero)
    else -> j
}

fun avancar(j: Bolhas, passo: Float): PassoDasBolhas {
    val dt = min(passo, PASSO_MAXIMO)
    if (j.acabou) return PassoDasBolhas(j.copy(desdeOFim = j.desdeOFim + dt))
    val estouros = mutableListOf<Estouro>()
    var atual = soprar(subir(j, dt), dt)
    if (atual.latindo) {
        atual = atual.copy(sobraEm = atual.sobraEm - dt, cadeia = emptyList())
        if (atual.sobraEm > 0f) return PassoDasBolhas(atual)
        val sobra = atual.maisPerto ?: return PassoDasBolhas(atual)
        estouros += Estouro(sobra, 1, atual.sobras + 1)
        return PassoDasBolhas(atual.copy(bolhas = atual.bolhas - sobra, pontos = atual.pontos + 1, sobras = atual.sobras + 1, sobraEm = .13f), estouros)
    }

    val (vez, depois) = atual.cadeia.map { it.copy(em = it.em - dt) }.partition { it.em <= 0 }
    atual = atual.copy(cadeia = depois)
    for (c in vez) atual.bolhas.firstOrNull { it.numero == c.numero }?.let { atual = estourar(atual, it, estouros) }

    atual = mirar(atual)
    val alvo = atual.bolhas.firstOrNull { it.numero == atual.alvo }
    if (alvo != null) {
        // Quem encosta é o focinho, que vai na frente do corpo. As que estão abaixo dele, ele busca vindo mais para perto.
        val paraX = (alvo.ondeX - if (atual.paraDireita) FOCINHO_NA_FRENTE else -FOCINHO_NA_FRENTE).coerceIn(BEIRA_DELE, 1 - BEIRA_DELE)
        val dx = paraX - atual.x
        val dh = (alvo.h - ALTURA_DO_FOCINHO).coerceAtLeast(-MAIS_PERTO) - atual.h
        val longe = hypot(dx, dh)
        if (longe > VOO * dt + alvo.raio * .5f) {
            val vx = dx / longe * VOO
            val vh = dh / longe * VOO
            return PassoDasBolhas(atual.copy(comecou = true, x = atual.x + vx * dt, h = atual.h + vh * dt, vx = vx, vh = vh), estouros)
        }
        val quica = if (alvo.tipo == Recheio.GIGANTE) QUICA_NA_GIGANTE else QUICA
        atual = estourar(atual, alvo, estouros).copy(comecou = true, alvo = null, vx = atual.vx * .22f, vh = quica, h = if (atual.h == 0f) .001f else atual.h)
        return PassoDasBolhas(mirar(atual), estouros)
    }
    if (atual.h == 0f) return PassoDasBolhas(atual.copy(noAr = 0, vx = 0f, vh = 0f), estouros)
    val vh = atual.vh - GRAVIDADE_DA_BOLHA * dt
    val h = atual.h + vh * dt
    val x = (atual.x + atual.vx * dt).coerceIn(BEIRA_DELE, 1 - BEIRA_DELE)
    return if (h > 0 || vh > 0) PassoDasBolhas(atual.copy(x = x, h = h, vh = vh), estouros)
    else PassoDasBolhas(atual.copy(x = x, h = 0f, vh = 0f, vx = 0f, noAr = 0), estouros, true)
}

/** Do chão ao focinho dele, no salto, e do meio do corpo para a frente. */
private const val ALTURA_DO_FOCINHO = .3f
private const val FOCINHO_NA_FRENTE = .14f
private const val MAIS_PERTO = .2f

/** Se a que ele mirava sumiu, passa à próxima da fila que ainda está no ar. */
private fun mirar(j: Bolhas): Bolhas {
    fun viva(n: Int) = j.bolhas.firstOrNull { it.numero == n }
    if (j.alvo != null && viva(j.alvo) != null) return j
    if (j.alvo == null && j.fila.isEmpty()) return j
    val fila = if (j.resta == 0f) emptyList() else j.fila.filter { viva(it) != null }
    val alvo = fila.firstOrNull()?.let(::viva) ?: return j.copy(alvo = null, fila = emptyList())
    return j.copy(alvo = alvo.numero, fila = fila.drop(1), paraDireita = alvo.ondeX >= j.x)
}

/** Quantas saem da gigante, e até onde o arco-íris alcança. */
const val DENTRO_DA_GIGANTE = 6
private const val ALCANCE_DO_ARCO = .62f

private fun estourar(j: Bolhas, b: Voadora, estouros: MutableList<Estouro>): Bolhas {
    val noAr = j.noAr + 1
    val pontos = noAr.coerceAtMost(MAIOR_SALTO) + b.tipo.bonus
    val inteira = b.vidas > 1
    estouros += Estouro(b, pontos, noAr, inteira)
    val conta = j.copy(noAr = noAr, pontos = j.pontos + pontos, bolhas = j.bolhas - b)
    if (inteira) return conta.copy(bolhas = conta.bolhas + b.copy(vidas = b.vidas - 1, desdeABatida = 0f, vh = -.55f))
    return when (b.tipo) {
        Recheio.GIGANTE -> conta.copy(
            sopradas = conta.sopradas + DENTRO_DA_GIGANTE,
            bolhas = conta.bolhas + List(DENTRO_DA_GIGANTE) { i ->
                val rumo = (i + .5f) / DENTRO_DA_GIGANTE * 2 * PI.toFloat()
                Voadora(
                    conta.sopradas + i, (b.ondeX + .1f * cos(rumo)).coerceIn(.1f, .9f), b.h + .1f * sin(rumo), .062f + .012f * (i % 3), .13f + .03f * (i % 2), rumo,
                    tipo = if (i == 0) Recheio.PETISCO else Recheio.COMUM, vx = .95f * cos(rumo), vh = .8f * sin(rumo),
                )
            },
        )
        Recheio.ARCO_IRIS -> conta.copy(
            cadeia = conta.bolhas.filter { it.h > -.3f && hypot(it.ondeX - b.ondeX, it.h - b.h) < ALCANCE_DO_ARCO }
                .sortedBy { hypot(it.ondeX - b.ondeX, it.h - b.h) }.mapIndexed { i, v -> NaCadeia(v.numero, .12f + .09f * i) },
        )
        else -> conta
    }
}

private fun subir(j: Bolhas, dt: Float): Bolhas {
    val sopra = vento(j.tempo)
    val freia = exp(-2.6f * dt)
    // Antes do primeiro pulo o tempo não corre, mas as bolhas já sobem: são elas que chamam o dedo.
    return j.copy(
        tempo = if (j.comecou) j.tempo + dt else 0f,
        bolhas = j.bolhas.map {
            // As pequenas o vento leva mais.
            val x = (it.x + (it.vx + sopra * (.12f / it.raio).coerceIn(.6f, 1.6f)) * dt).coerceIn(it.raio * .8f, 1 - it.raio * .8f)
            it.copy(x = x, h = it.h + (it.sobe + it.vh) * dt, idade = it.idade + dt, vx = it.vx * freia, vh = it.vh * freia, desdeABatida = it.desdeABatida + dt)
        }.filter { it.h < j.alto + it.raio && (j.resta > 0f || it.h > -.3f) },
    )
}

private fun soprar(j: Bolhas, dt: Float): Bolhas {
    val espera = j.proximaEm - dt
    if (espera > 0 || j.tempo >= BOLHAS_S || j.bolhas.size >= if (j.noFinal) NA_TELA_NO_FINAL else NA_TELA) return j.copy(proximaEm = espera)
    val acaso = Random(j.semente * 31 + j.sopradas)
    val asPrimeiras = j.sopradas < AS_PRIMEIRAS
    val especial = ESPECIAIS.getOrNull(j.especiais)?.takeIf { j.tempo >= it.first }?.second
    val passarinho = especial == null && j.tempo >= j.passarinhoEm
    val petisco = acaso.nextFloat() < .15f
    val tipo = when {
        asPrimeiras -> Recheio.COMUM
        especial != null -> especial
        passarinho -> Recheio.PASSARINHO
        petisco -> Recheio.PETISCO
        else -> Recheio.COMUM
    }
    val raio = when (tipo) {
        Recheio.GIGANTE -> .2f
        Recheio.ARCO_IRIS, Recheio.PASSARINHO -> .115f
        else -> (if (j.noFinal) .065f else .075f) + .045f * acaso.nextFloat()
    }
    val lado = when {
        tipo == Recheio.GIGANTE -> .32f + .36f * acaso.nextFloat()
        j.sopradas % 2 == 0 -> .14f + .32f * acaso.nextFloat()
        else -> .54f + .32f * acaso.nextFloat()
    }
    val sobe = if (tipo == Recheio.GIGANTE) .24f else .2f + .14f * acaso.nextFloat() + .1f * j.tempo / BOLHAS_S + if (j.noFinal) .16f else 0f
    val nova = Voadora(
        j.sopradas, lado, if (asPrimeiras) .05f + .25f * j.sopradas else -raio - .28f, raio, sobe, acaso.nextFloat() * 6.28f, tipo,
        vidas = if (tipo == Recheio.GIGANTE) 3 else 1,
    )
    return j.copy(
        bolhas = j.bolhas + nova, sopradas = j.sopradas + 1, especiais = j.especiais + if (especial != null) 1 else 0,
        passarinhoEm = if (passarinho) Float.MAX_VALUE else j.passarinhoEm,
        // Quem emenda uma na outra gasta quase duas por segundo.
        proximaEm = if (j.sopradas + 1 < AS_PRIMEIRAS) 0f else if (j.noFinal) .2f else .52f - .1f * j.tempo / BOLHAS_S,
    )
}
