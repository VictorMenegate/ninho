package com.victormenegate.ninho.filhote.brincar

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.min

/*
 * O chão é um plano: [x] de lado e [h] de altura em larguras de tela (no plano de perto), [z] a fundura,
 * de 0 (na mão) a 1 (lá longe).
 */

/** Passo maior que isto é engasgo: a bola atravessaria o chão. */
const val PASSO_MAXIMO = 1f / 30
const val BUSCAS_DA_RODADA = 3
private const val GRAVIDADE = 2.6f
private const val PASSADA = 1.15f
private const val CASA_Z = .15f
private const val FESTA_S = 1.3f
/** O susto antes de disparar, a mordida na bola e a meia-volta. */
private const val SUSTO_S = .2f
private const val MORDE_S = .14f
private const val VIRADA_S = .2f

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

/**
 * [dx] e [dy] são o quanto o dedo arrastou, [vx] e [vy] a velocidade ao soltar, em pixels.
 * Todo gesto lança para a frente: errar não existe.
 */
fun lancamento(dx: Float, dy: Float, vx: Float, vy: Float, largura: Float): Bola {
    val rapido = hypot(vx, vy) > largura * .8f
    // Devagar é estilingue: puxou para baixo, sai para o outro lado.
    val forca = if (rapido) hypot(vx, vy) / (largura * 7) else hypot(dx, dy) / (largura * .6f)
    val f = forca.coerceIn(0f, 1f)
    val lado = if (rapido) vx / largura * .2f else if (dy > 0) -dx / largura else dx / largura
    return Bola(
        x = (dx / largura).coerceIn(-.4f, .4f),
        h = (-dy / largura).coerceIn(0f, .6f),
        vx = lado.coerceIn(-.7f, .7f),
        vz = .3f + .75f * f,
        vh = .75f + .85f * f,
    )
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

enum class Fase { NA_MAO, BUSCANDO, VOLTANDO, FESTEJANDO }

enum class Lance { QUICOU, PEGOU, ENTREGOU }

/** Como ele aparece correndo: sumindo para o fundo, atravessando ou vindo para cá. */
enum class Vista { COSTAS, LADO, FRENTE }

data class Busca(
    val fase: Fase = Fase.NA_MAO,
    val bola: Bola = Bola(),
    val caoX: Float = 0f,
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
) {
    /** Com a bola na mão (mesmo com ele ainda pulando) dá para lançar. */
    val podeLancar: Boolean get() = fase == Fase.NA_MAO || fase == Fase.FESTEJANDO

    val mordendo: Boolean get() = fase == Fase.VOLTANDO && tempo < MORDE_S

    fun lancar(b: Bola): Busca = if (podeLancar) copy(fase = Fase.BUSCANDO, bola = b, tempo = 0f) else this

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

/** O que se vê dele agora, e quanto da largura. */
data class Aparencia(val vista: Vista?, val largura: Float)

fun avancar(j: Busca, passo: Float): Pair<Busca, List<Lance>> {
    val dt = min(passo, PASSO_MAXIMO)
    val tempo = j.tempo + dt
    return when (j.fase) {
        Fase.NA_MAO -> j.copy(tempo = tempo) to emptyList()
        Fase.FESTEJANDO ->
            (if (tempo < FESTA_S) j.copy(tempo = tempo) else j.copy(fase = Fase.NA_MAO, tempo = 0f)) to emptyList()
        Fase.BUSCANDO -> {
            val bola = voar(j.bola, dt)
            val lances = mutableListOf<Lance>()
            if (bola.quique == 0f) lances += Lance.QUICOU
            // Um instante de surpresa, e a bola tem de passar por ele: para trás ele não corre.
            val andou = if (tempo < SUSTO_S || (j.vista == null && bola.z < j.caoZ)) j else correr(j, bola.x, bola.z, dt, aoChegar = Vista.COSTAS)
            // Ele chega antes e espera ela subir do primeiro quique.
            val quicou = bola.batida > 0f && bola.quique > .12f
            val alcancou = quicou && hypot(andou.caoX - bola.x, andou.caoZ - bola.z) < .06f && bola.h < .3f
            if (alcancou) lances += Lance.PEGOU
            andou.copy(bola = bola, fase = if (alcancou) Fase.VOLTANDO else Fase.BUSCANDO, tempo = if (alcancou) 0f else tempo) to lances
        }
        Fase.VOLTANDO -> {
            val andou = if (j.mordendo) j else correr(j, 0f, CASA_Z, dt, aoChegar = j.vista?.let { Vista.FRENTE })
            // Só senta quem chegou e acabou de virar para cá.
            val deCostas = andou.vista != null && (andou.vista != Vista.FRENTE || andou.virou < VIRADA_S)
            if (j.mordendo || deCostas || andou.caoX != 0f || andou.caoZ != CASA_Z) andou.copy(tempo = tempo) to emptyList()
            else Busca(Fase.FESTEJANDO, buscas = j.buscas + 1) to listOf(Lance.ENTREGOU)
        }
    }
}

/** O fundo pesa mais que o lado, porque de longe ele encolhe. Quem já está de um jeito só muda com folga, para não piscar. */
private fun vistaDe(lado: Float, fundo: Float, antes: Vista?): Vista {
    fun ganha(v: Vista, quanto: Float) = quanto * (if (v == antes) 3f else 2.2f) > abs(lado)
    return if (ganha(Vista.COSTAS, fundo)) Vista.COSTAS else if (ganha(Vista.FRENTE, -fundo)) Vista.FRENTE else Vista.LADO
}

/** Um passo até ([x], [z]). Já perto do lugar, [aoChegar] é como ele fica. */
private fun correr(j: Busca, x: Float, z: Float, dt: Float, aoChegar: Vista?): Busca {
    val falta = hypot(x - j.caoX, z - j.caoZ)
    val anda = PASSADA * dt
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
