package com.victormenegate.ninho.filhote.brincar

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/*
 * O chão é um plano: [x] de lado e [h] de altura em larguras de tela (no plano de perto), [z] a fundura,
 * de 0 (na mão) a 1 (lá longe).
 */

/** Passo maior que isto é engasgo: a bola atravessaria o chão. */
const val PASSO_MAXIMO = 1f / 30
private const val GRAVIDADE = 2.6f
private const val PASSADA = 1.25f

/** Quanto encolhe o que está em [z]. */
fun escalaEm(z: Float): Float = 1f / (1f + 2f * z)

/** Até onde dá para ir de lado sem sair da tela. */
fun ladoVisivel(z: Float): Float = .4f / escalaEm(z)

data class Bola(
    val x: Float = 0f,
    val z: Float = 0f,
    val h: Float = 0f,
    val vx: Float = 0f,
    val vz: Float = 0f,
    val vh: Float = 0f,
    /** Segundos desde o último quique, e a força dele: é o que esmaga. */
    val quique: Float = 9f,
    val batida: Float = 0f,
) {
    val parada: Boolean get() = h == 0f && vh == 0f && hypot(vx, vz) < .03f
}

/** Da altura de que a bola entra no balde, e quão fundo é o chão: um passo em [z] vale dois de lado. */
const val ALTO_DO_BALDE = .22f
private const val FUNDURA = 2f

/**
 * [dx] e [dy] são o quanto o dedo arrastou, [vx] e [vy] a velocidade ao soltar, em pixels.
 * Todo gesto lança para a frente, no rumo do dedo e tão longe quanto ele andou: errar não existe. Quem puxa para baixo
 * atira para o lado contrário, como num estilingue.
 */
fun lancamento(dx: Float, dy: Float, vx: Float, vy: Float, largura: Float): Bola {
    // O dedo que solta ainda andando leva a bola um pouco além.
    val gx = (1.5f * dx + .03f * vx) / largura
    val gy = (1.5f * dy + .03f * vy) / largura
    val estilingue = gy > 0
    val longe = ((if (estilingue) 2.7f else 1f) * hypot(gx, gy)).coerceAtMost(1.3f)
    val z = (.04f + .78f * longe).coerceIn(.12f, 1f)
    val rumo = (gx / (if (estilingue) -gy.coerceAtLeast(.02f) else (-gy).coerceAtLeast(.02f))).coerceIn(-1.2f, 1.2f)
    val x = (rumo * 1.4f * z).coerceIn(-ladoVisivel(z), ladoVisivel(z))
    val x0 = (dx / largura).coerceIn(-.38f, .38f)
    val h0 = (-dy / largura).coerceIn(0f, .5f)
    val dura = .85f + .35f * z
    return Bola(x0, 0f, h0, (x - x0) / dura, z / dura, (ALTO_DO_BALDE - h0) / dura + GRAVIDADE * dura / 2)
}

/** Em quantos segundos a bola, já caindo, passa pela altura do balde. */
fun quandoChega(b: Bola): Float = (b.vh + sqrt((b.vh * b.vh + 2 * GRAVIDADE * (b.h - ALTO_DO_BALDE)).coerceAtLeast(0f))) / GRAVIDADE

/** Onde ela vai estar daqui a [t] segundos, se não bater em nada. */
fun noAr(b: Bola, t: Float) = Local(b.x + b.vx * t, b.z + b.vz * t, (b.h + b.vh * t - GRAVIDADE * t * t / 2).coerceAtLeast(0f))

/** O arrasto, em larguras de tela, que com o dedo parado leva a bola até [o]. */
fun arrastoPara(o: Local): Pair<Float, Float> {
    val rumo = o.x / (1.4f * o.z)
    val y = (o.z - .04f) / .78f / 1.5f / hypot(rumo, 1f)
    return rumo * y to -y
}

/** Um ponto do chão, ou [h] acima dele. */
data class Local(val x: Float, val z: Float, val h: Float = 0f) {
    fun longeDe(o: Local): Float = hypot(x - o.x, FUNDURA * (z - o.z))
}

fun voar(b: Bola, passo: Float): Bola {
    val dt = min(passo, PASSO_MAXIMO)
    var x = b.x + b.vx * dt
    var z = b.z + b.vz * dt
    var h = b.h + b.vh * dt
    var vx = b.vx
    var vz = b.vz
    var vh = if (b.h > 0f || b.vh != 0f) b.vh - GRAVIDADE * dt else 0f
    var quique = b.quique + dt
    var batida = b.batida
    if (h <= 0f) {
        h = 0f
        if (vh < -.3f) {
            batida = -vh
            quique = 0f
            vh = -vh * .55f
            vx *= .75f
            vz *= .75f
        } else {
            vh = 0f
            val atrito = exp(-3f * dt)
            vx *= atrito
            vz *= atrito
        }
    }
    if (z > 1f) { z = 1f; vz = -abs(vz) * .5f }
    if (z < 0f) { z = 0f; vz = abs(vz) * .5f }
    val lado = ladoVisivel(z)
    if (abs(x) > lado) { x = x.coerceIn(-lado, lado); vx = -vx * .6f }
    return Bola(x, z, h, vx, vz, vh, quique, batida)
}

/** Largura e altura da bola: achata quando bate, estica quando voa. */
fun deformacao(b: Bola): Pair<Float, Float> {
    val amasso = if (b.quique < .2f) .36f * (b.batida / 1.6f).coerceAtMost(1f) * (1 - b.quique / .2f) else 0f
    if (amasso > 0f) return 1 + amasso to 1 - amasso
    val estica = if (b.h > 0f) (abs(b.vh) * .1f).coerceAtMost(.18f) else 0f
    return 1 - estica * .6f to 1 + estica
}

/** Volume do quique, de 0 a 1: o tombo do alto é forte, o último pulinho quase não se ouve, e longe é mais baixo. */
fun forcaDoQuique(b: Bola): Float = (b.batida / 1.6f).coerceIn(0f, 1f) * (.4f + .6f * escalaEm(b.z))

/** Quantas vezes se lança numa partida. A última vale o dobro. */
const val LANCAMENTOS = 5
const val NA_MOSCA = 5
/** O que vale tocar nele quando ele foge com a bola. */
const val PEGA_PEGA = 3
/** Os dois círculos em volta do balde, em larguras de tela, e o que vale cair em cada um. */
val CIRCULOS = listOf(.3f to 3, .52f to 2)
private const val BOCA_DO_BALDE = .15f

/** O susto antes de disparar, a mordida na bola, a meia-volta e o pulo de quem entregou. */
private const val SUSTO_S = .2f
private const val MORDE_S = .14f
private const val VIRADA_S = .2f
private const val FESTA_S = 1.1f
/** Onde ele senta, ao lado da bola, e quanto o balde leva para pular até o lugar novo. */
private const val CASA_X = .295f
private const val CASA_Z = .05f
const val MUDA_S = .8f
/** Quanto a bola fica no balde, e quanto ela leva até a boca dele, no alto do pulo. */
private const val NO_BALDE_S = .5f
const val PULO_S = 1.1f
const val PEGA_NO_AR_S = .54f
private const val FUGA_S = 4.5f
/** Até onde ele vai para cada lado: pego na ponta, deita de costas sem sair da tela. */
private const val FUGA_X = .42f
private const val FUGA_Z = .3f
private const val PEGO_S = 1.1f

/** Quanto do erro o jogo perdoa em cada lançamento: a bola que ia cair perto vai para mais perto. */
private val AJUDA = floatArrayOf(.5f, .4f, .35f, .3f, .3f)
private const val AJUDA_ATE = .8f

/** Onde o balde para. [vai] é o quanto ele anda para cada lado, e [volta] em quantos segundos. */
data class Parada(val x: Float, val z: Float, val vai: Float = 0f, val volta: Float = 4f)

/** Um lado, o outro, mais longe, e do terceiro em diante ele não para quieto. */
fun parada(semente: Int, vez: Int): Parada {
    val acaso = Random(semente * 31 + vez)
    val lado = if ((semente + vez) % 2 == 0) 1 else -1
    fun perto(v: Float) = v + (acaso.nextFloat() - .5f) * .08f
    return when (vez) {
        0 -> Parada(lado * perto(.2f), perto(.38f))
        1 -> Parada(lado * perto(.46f), perto(.62f))
        2 -> Parada(lado * perto(.36f), perto(.45f), .2f, 4.2f)
        3 -> Parada(lado * perto(.56f), perto(.78f), .3f, 3.8f)
        4 -> Parada(lado * perto(.4f), perto(.6f), .34f, 3.2f)
        else -> Parada(lado * .8f, .8f)
    }
}

/** Do outro lado do balde, para não tapar a mira. No fim, no meio. */
private fun casa(semente: Int, vez: Int): Float = if (vez >= LANCAMENTOS) 0f else -CASA_X * sign(parada(semente, vez).x)

/** Em qual lançamento ele resolve não devolver. Nem toda partida tem. */
fun fujao(semente: Int): Int? = Random(semente * 17 + 5).run { if (nextFloat() < .6f) 1 + nextInt(3) else null }

enum class Fase { NA_MAO, BUSCANDO, NO_BALDE, PULANDO, FUGINDO, PEGO, VOLTANDO, FESTEJANDO, FIM }

/** [MARCOU] vem quando a bola toca o chão ou o balde pela primeira vez; o quanto valeu é o fim de [Busca.marcas]. */
enum class Lance { QUICOU, MARCOU, ESBARROU, CUSPIU, PEGOU, FUGIU, ENTREGOU }

/** Como ele aparece correndo: sumindo para o fundo, atravessando ou vindo para cá. */
enum class Vista { COSTAS, LADO, FRENTE }

data class Busca(
    val semente: Int = 0,
    val fase: Fase = Fase.NA_MAO,
    val bola: Bola = Bola(),
    val caoX: Float = casa(semente, 0),
    val caoZ: Float = CASA_Z,
    val paraDireita: Boolean = true,
    /** `null` é ele sentado, de frente. */
    val vista: Vista? = null,
    val vinhaDe: Vista? = null,
    /** Segundos desde que ele mudou de [vinhaDe] para [vista]. */
    val virou: Float = VIRADA_S,
    /** Para que lado ele pende, de -1 a 1: muda aos poucos. */
    val rumo: Float = 0f,
    /** Segundos na fase. */
    val tempo: Float = 0f,
    val buscas: Int = 0,
    /** Quanto valeu cada lançamento, e quanto veio do pega-pega. */
    val marcas: List<Int> = emptyList(),
    val pegadas: Int = 0,
    /** Quantos caíram num círculo em seguida. */
    val seguidos: Int = 0,
    /** Em que [parada] o balde está, e há quantos segundos saiu de [baldeAntes] para lá. */
    val vez: Int = 0,
    val desdeOBalde: Float = MUDA_S,
    val baldeAntes: Local = Local(0f, 0f),
    /** Com a bola dentro ele fica onde está. */
    val preso: Local? = null,
    /** Segundos desde a última trombada. */
    val balancou: Float = 9f,
    val fogeParaDireita: Boolean = true,
) {
    val pontos: Int get() = marcas.sum() + pegadas
    val acabou: Boolean get() = fase == Fase.FIM

    /** Com a bola na mão (mesmo com ele ainda pulando) dá para lançar. */
    val podeLancar: Boolean get() = fase == Fase.NA_MAO || fase == Fase.FESTEJANDO

    /** Quem busca e quem foge levam a bola na boca. */
    val naBoca: Boolean
        get() = fase == Fase.VOLTANDO || fase == Fase.FUGINDO || fase == Fase.PEGO || fase == Fase.FIM || fase == Fase.PULANDO && tempo >= PEGA_NO_AR_S

    val mordendo: Boolean get() = (fase == Fase.VOLTANDO || fase == Fase.FUGINDO) && tempo < MORDE_S
    val valeDobro: Boolean get() = marcas.size == LANCAMENTOS - 1

    fun lancar(b: Bola): Busca = if (podeLancar) copy(fase = Fase.BUSCANDO, bola = b, tempo = 0f) else this

    /** O dedo pegou o fujão. */
    fun pegar(): Busca = if (fase == Fase.FUGINDO && !mordendo) copy(fase = Fase.PEGO, tempo = 0f, pegadas = pegadas + PEGA_PEGA) else this

    /** Onde o balde vai estar daqui a [depois] segundos. */
    fun balde(depois: Float = 0f): Local {
        if (preso != null) return preso
        val p = parada(semente, vez)
        val t = desdeOBalde + depois
        if (t < MUDA_S) {
            val k = t / MUDA_S
            return Local(baldeAntes.x + (p.x - baldeAntes.x) * k, baldeAntes.z + (p.z - baldeAntes.z) * k, .16f * abs(sin(k * 3 * PI)).toFloat())
        }
        if (p.vai == 0f) return Local(p.x, p.z)
        val anda = t - MUDA_S
        return Local(p.x + p.vai * sin(anda / p.volta * 2 * PI).toFloat(), p.z, .05f * abs(sin(anda * 8f)))
    }

    /** Quem dá meia-volta passa de lado: estreita, vira e alarga de novo. */
    val aparencia: Aparencia
        get() {
            val k = virou / VIRADA_S
            if (k >= 1) return Aparencia(vista, 1f)
            val meia = setOf(vinhaDe ?: Vista.FRENTE, vista ?: Vista.FRENTE) == setOf(Vista.COSTAS, Vista.FRENTE)
            return when {
                k < .3f -> Aparencia(vinhaDe, 1 - k)
                meia && k < .7f -> Aparencia(Vista.LADO, 1 - 1.5f * abs(k - .5f))
                else -> Aparencia(vista, k.coerceAtLeast(.7f))
            }
        }
}

/** Outra partida: do meio, com a bola na boca, ele vai para o lugar dele e a entrega. */
fun outraVez(j: Busca, semente: Int) = Busca(
    semente, Fase.VOLTANDO, caoX = j.caoX, caoZ = j.caoZ, tempo = MORDE_S, vista = Vista.FRENTE, desdeOBalde = 0f, baldeAntes = j.balde().copy(h = 0f),
)

/** O que se vê dele agora, e quanto da largura. */
data class Aparencia(val vista: Vista?, val largura: Float)

/** O lançamento com a [AJUDA] da vez: conta com o balde onde ele vai estar quando a bola chegar. */
fun mirar(j: Busca, b: Bola): Bola {
    val t = quandoChega(b)
    val cai = noAr(b, t)
    val balde = j.balde(t)
    if (cai.longeDe(balde) > AJUDA_ATE) return b
    val k = AJUDA[j.vez.coerceAtMost(AJUDA.lastIndex)]
    return b.copy(vx = b.vx + (balde.x - cai.x) * k / t, vz = b.vz + (balde.z - cai.z) * k / t)
}

fun avancar(j: Busca, passo: Float): Pair<Busca, List<Lance>> {
    val dt = min(passo, PASSO_MAXIMO)
    val lances = mutableListOf<Lance>()
    val novo = andar(j.copy(tempo = j.tempo + dt, desdeOBalde = j.desdeOBalde + dt, balancou = j.balancou + dt), dt, lances)
    // Ele não desvia de brinquedo.
    val balde = novo.balde()
    if (novo.vista == null || novo.balancou < .6f || Local(novo.caoX, novo.caoZ).longeDe(balde.copy(h = 0f)) > .17f) return novo to lances
    lances += Lance.ESBARROU
    return novo.copy(balancou = 0f) to lances
}

private fun andar(j: Busca, dt: Float, lances: MutableList<Lance>): Busca = when (j.fase) {
    Fase.NA_MAO, Fase.FIM -> j
    Fase.FESTEJANDO -> if (j.tempo < FESTA_S) j else j.copy(fase = Fase.NA_MAO, tempo = 0f)
    Fase.BUSCANDO -> buscar(j, dt, lances)
    Fase.NO_BALDE -> {
        val balde = j.balde()
        val x = balde.x - .32f * sign(balde.x)
        val z = balde.z - .03f
        val andou = correr(j, x, z, dt, aoChegar = null)
        val sentou = andou.vista == null && andou.virou >= VIRADA_S && andou.caoX == x && andou.caoZ == z
        if (sentou && j.tempo > NO_BALDE_S) {
            lances += Lance.CUSPIU
            andou.copy(fase = Fase.PULANDO, tempo = 0f, balancou = 0f)
        } else andou
    }
    Fase.PULANDO -> {
        if (j.tempo >= PEGA_NO_AR_S && j.tempo - dt < PEGA_NO_AR_S) lances += Lance.PEGOU
        if (j.tempo < PULO_S) j else j.comABola(lances).copy(tempo = MORDE_S)
    }
    Fase.FUGINDO -> {
        val x = if (j.fogeParaDireita) FUGA_X else -FUGA_X
        val andou = if (j.mordendo) j else correr(j, x, FUGA_Z, dt, aoChegar = Vista.LADO, passada = 1f)
        when {
            // Cansou: volta sozinho.
            j.tempo > FUGA_S -> andou.copy(fase = Fase.VOLTANDO, tempo = MORDE_S)
            andou.caoX == x -> andou.copy(fogeParaDireita = !j.fogeParaDireita)
            else -> andou
        }
    }
    Fase.PEGO -> if (j.tempo < PEGO_S) j else j.copy(fase = Fase.VOLTANDO, tempo = MORDE_S, vista = Vista.FRENTE, vinhaDe = null, virou = VIRADA_S)
    Fase.VOLTANDO -> {
        val x = casa(j.semente, j.vez)
        val andou = if (j.mordendo) j else correr(j, x, CASA_Z, dt, aoChegar = j.vista?.let { Vista.FRENTE })
        // Só senta quem chegou e acabou de virar para cá.
        val deCostas = andou.vista != null && (andou.vista != Vista.FRENTE || andou.virou < VIRADA_S)
        if (j.mordendo || deCostas || andou.caoX != x || andou.caoZ != CASA_Z) andou
        else {
            lances += Lance.ENTREGOU
            andou.copy(
                fase = if (j.vez == LANCAMENTOS) Fase.FIM else Fase.FESTEJANDO, tempo = 0f, bola = Bola(),
                vista = null, vinhaDe = null, virou = VIRADA_S, rumo = 0f, buscas = j.buscas + 1,
            )
        }
    }
}

private fun buscar(j: Busca, dt: Float, lances: MutableList<Lance>): Busca {
    val antes = j.bola
    val voou = voar(antes, dt)
    val balde = j.balde()
    val aqui = Local(voou.x, voou.z)
    val primeira = antes.batida == 0f
    if (primeira && antes.h > ALTO_DO_BALDE && voou.h <= ALTO_DO_BALDE && aqui.longeDe(balde) < BOCA_DO_BALDE) {
        lances += Lance.MARCOU
        return j.marcar(NA_MOSCA).copy(fase = Fase.NO_BALDE, tempo = 0f, bola = voou, preso = balde.copy(h = 0f), balancou = 0f)
    }
    val quicouAgora = voou.quique == 0f
    if (quicouAgora) lances += Lance.QUICOU
    val marcado = if (primeira && quicouAgora) {
        lances += Lance.MARCOU
        j.marcar(CIRCULOS.firstOrNull { aqui.longeDe(balde) < it.first }?.second ?: 1)
    } else j

    // De lado, o balde é uma parede.
    val bate = voou.h < ALTO_DO_BALDE && aqui.longeDe(balde) < BOCA_DO_BALDE && j.balancou > .3f
    val bola = if (bate) voou.copy(vx = (if (voou.x >= balde.x) 1 else -1) * (abs(voou.vx) * .5f + .15f), vz = -voou.vz * .4f) else voou
    if (bate) lances += Lance.ESBARROU

    // Um instante de surpresa, e a bola tem de passar por ele: para trás ele não corre.
    val andou = if (j.tempo < SUSTO_S || (j.vista == null && bola.z < j.caoZ)) marcado else correr(marcado, bola.x, bola.z, dt, aoChegar = Vista.COSTAS)
    // Ele chega antes e espera ela subir do primeiro quique.
    val quicou = bola.batida > 0f && bola.quique > .12f
    val alcancou = quicou && hypot(andou.caoX - bola.x, andou.caoZ - bola.z) < .06f && bola.h < .3f
    val segue = andou.copy(bola = bola, balancou = if (bate) 0f else andou.balancou)
    if (!alcancou) return segue
    lances += Lance.PEGOU
    return segue.comABola(lances)
}

private fun Busca.marcar(quanto: Int) = copy(marcas = marcas + quanto * (if (valeDobro) 2 else 1), seguidos = if (quanto > 1) seguidos + 1 else 0)

/** Com a bola na boca: o balde já pula para o lugar seguinte, e ele volta. Ou não. */
private fun Busca.comABola(lances: MutableList<Lance>): Busca {
    val foge = fujao(semente) == vez
    if (foge) lances += Lance.FUGIU
    return copy(
        fase = if (foge) Fase.FUGINDO else Fase.VOLTANDO, tempo = 0f, fogeParaDireita = caoX < 0,
        vez = vez + 1, baldeAntes = balde().copy(h = 0f), desdeOBalde = 0f, preso = null,
    )
}

/** O fundo pesa mais que o lado, porque de longe ele encolhe. Quem já está de um jeito só muda com folga, para não piscar. */
private fun vistaDe(lado: Float, fundo: Float, antes: Vista?): Vista {
    fun ganha(v: Vista, quanto: Float) = quanto * (if (v == antes) 3f else 2.2f) > abs(lado)
    return if (ganha(Vista.COSTAS, fundo)) Vista.COSTAS else if (ganha(Vista.FRENTE, -fundo)) Vista.FRENTE else Vista.LADO
}

/** Um passo até ([x], [z]). Já perto do lugar, [aoChegar] é como ele fica. */
private fun correr(j: Busca, x: Float, z: Float, dt: Float, aoChegar: Vista?, passada: Float = PASSADA): Busca {
    val falta = hypot(x - j.caoX, z - j.caoZ)
    val anda = passada * dt
    val k = if (falta <= anda) 1f else anda / falta
    val dx = (x - j.caoX) * k
    val dz = (z - j.caoZ) * k
    val vista = if (falta < .08f) aoChegar else vistaDe(dx, dz, j.vista)
    val mudou = vista != j.vista && j.virou >= VIRADA_S
    return j.copy(
        caoX = if (k == 1f) x else j.caoX + dx,
        caoZ = if (k == 1f) z else j.caoZ + dz,
        // Indo reto para o fundo ele não fica virando de um lado para o outro.
        paraDireita = if (abs(dx) > anda * .1f) dx > 0 else j.paraDireita,
        vista = if (mudou) vista else j.vista,
        vinhaDe = if (mudou) j.vista else j.vinhaDe,
        virou = if (mudou) 0f else j.virou + dt,
        rumo = j.rumo + (dx / anda - j.rumo) * (dt * 7).coerceAtMost(1f),
    )
}
