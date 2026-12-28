package com.victormenegate.ninho.filhote.arte

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * A passagem de um corpo para outro. Há um desenho para cada lado dele, então em algum quadro um dá lugar ao outro. Para
 * parecer uma virada, nesse quadro os dois têm o mesmo tamanho, as patas da frente no mesmo ponto do chão e a cabeça, que
 * é onde se olha, no mesmo lugar: a cabeça parte primeiro e atravessa a troca sem parar, e o corpo se fecha e se abre
 * embaixo dela.
 */

/**
 * Um corpo em repouso, nas medidas do desenho: onde a cabeça se prende e quanto está caída, o meio das patas da frente, em
 * volta de onde ele estica, e o tamanho sem a cabeça. [escala] é a da cabeça; [encolhido], a do corpo em volta das patas.
 */
private class Porte(
    val cabecaX: Float,
    val cabecaY: Float,
    val caida: Float,
    val patas: Float,
    val eixo: Float,
    val largura: Float,
    val altura: Float,
    val escala: Float = 1.07f,
    val encolhido: Float = .86f,
)

private val FRENTE = Porte(359f, 345f, -14f, 367f, 331f, 372f, 400f)
private val PERFIL = Porte(499f, 374f, -6f, 455f, 304f, 494f, 398f, encolhido = 1f)
private val DEITADO = Porte(380f, 568f, 0f, 390f, 350f, 474f, 223f)
private val COSTAS = Porte(336f, 410f, 0f, 336f, 336f, 255f, 316f, .974f)
private val VINDO = Porte(333f, 414f, -6f, 336f, 336f, 262f, 316f)

private fun porte(c: Corpo) = when (c) {
    Corpo.FRENTE -> FRENTE
    Corpo.PERFIL -> PERFIL
    Corpo.DEITADO -> DEITADO
    Corpo.COSTAS -> COSTAS
    Corpo.VINDO -> VINDO
}

/** Quanto pedir à junta "tudo" de [corpo] para ele subir [quanto] na tela: cada corpo é desenhado num tamanho. */
internal fun subida(corpo: Corpo, quanto: Float) = quanto / porte(corpo).encolhido

/** Altura do chão, nas medidas do desenho. */
private const val PISO = 668f

/** Quantos segundos antes da troca ele começa a virar. */
internal const val VIRA_ANTES = .14f

/** Quantos segundos depois da troca ele ainda assenta, se houver tempo. */
internal const val VIRA_DEPOIS = .5f

/** A cabeça no caminho: 0 no lugar dela neste corpo, 1 no meio dos dois, na troca. Chega com a pressa com que saiu. */
private fun cabecaNaVirada(s: Float, ate: Float): Float {
    if (s < 0) return ((s + VIRA_ANTES) / VIRA_ANTES).coerceAtLeast(0f).let { it * it }
    return exp(-10 * s) * (cos(11 * s) - .39f * sin(11 * s)) * (1 - rampa(s, .5f * ate, ate))
}

/** O corpo, igual, mas atrás dela. */
private fun corpoNaVirada(s: Float, ate: Float): Float {
    if (s < 0) return ((s + VIRA_ANTES) / VIRA_ANTES).coerceAtLeast(0f).let { it * it * it }
    return exp(-9 * s) * cos(12 * s) * (1 - rampa(s, .5f * ate, ate))
}

/** O quanto uma pose já foi ao encontro da outra: meio caminho na troca, com a mesma pressa dos dois lados. */
internal fun encontro(s: Float): Float = .5f * if (s < 0) ((s + VIRA_ANTES) / VIRA_ANTES).coerceAtLeast(0f).let { it * it } else exp(-2 / VIRA_ANTES * s)

/**
 * Deforma o corpo [eu] rumo a [outro]. [s] são os segundos desde a troca: antes dela, negativo, [eu] é o que sai; depois,
 * o que entrou, que tem [ate] segundos para assentar.
 */
internal fun Pose.virar(eu: Corpo, outro: Corpo, s: Float, ate: Float = VIRA_DEPOIS) {
    if (eu == outro || s <= -VIRA_ANTES || s >= ate) return
    val a = porte(eu)
    val b = porte(outro)
    val q = corpoNaVirada(s, ate)
    val c = cabecaNaVirada(s, ate)
    // Deitar não é girar: a largura fica no meio do caminho. Nas outras, de quina, ele é estreito dos dois lados.
    val deita = eu == Corpo.DEITADO || outro == Corpo.DEITADO
    val largura = if (deita) (a.largura + b.largura) / 2 else min(min(a.largura, b.largura), 300f) * .92f
    val altura = sqrt(a.altura * b.altura) * .95f
    val sx = 1 + (largura / a.largura - 1) * q
    val sy = 1 + (altura / a.altura - 1) * q
    // Deitar e levantar não têm lado: a cabeça pende sempre para o mesmo, que é o que menos a entorta.
    val rumo = if (deita) 1f else sign(b.cabecaX - a.cabecaX) * if (s < 0) 1 else -1
    val pisa = (b.patas - a.patas) / 2 * q
    with(this["tudo"]) {
        x += (pisa + (1 - sx) * (a.patas - a.eixo)) / a.encolhido
        this.sx *= sx
        this.sy *= sy
    }
    levarCabeca(
        a, sx, sy, pisa + (1 - sx) * (a.patas - a.eixo),
        (b.cabecaX - a.cabecaX) / 2 * c, ((b.cabecaY - a.cabecaY) / 2 + MERGULHO) * c,
    )
    with(this["cabeca"]) {
        graus += (b.caida - a.caida) / 2 * c + PENDE * rumo * c
        val tamanho = 1 + (sqrt(b.escala / a.escala) - 1) * c
        // Do rosto para a nuca a cabeça também vira de quina.
        this.sx *= tamanho * if (eu == Corpo.COSTAS != (outro == Corpo.COSTAS)) 1 - .34f * c else 1f
        this.sy *= tamanho
    }
    this["rosto"].x += 7 * rumo * c
    // Quem vira a cabeça depressa pisca, e a piscada esconde a troca.
    piscar(1 - abs(s) / .08f)
}

/** Quanto a cabeça desce e pende para o lado em que vai, no meio da virada. */
private const val MERGULHO = 12f
private const val PENDE = 5f

/** O caminho da cabeça em volta do meio dele, quando ele gira de pé: de frente e de costas no meio, de lado a esta distância. */
private const val MEIO_DA_VOLTA = 344f
private const val RAIO_DA_VOLTA = 154f

/**
 * Girando sem sair do lugar, virado [graus] para a direita. [falta] são os graus que passaram do quarto de volta em que
 * [eu] é o corpo certo, de -45 a 45; [empe] vai de 0, sentado, a 1. De quina todos os corpos têm a mesma largura.
 */
internal fun Pose.girar(eu: Corpo, graus: Float, falta: Float, espelhado: Boolean, empe: Float) {
    val p = porte(eu)
    val quina = (falta / 45).let { it * it }
    val largo = 1 + (290f / p.largura - 1) * quina
    val sx = if (espelhado) -largo else largo
    val r = graus * PI.toFloat() / 180
    // Espelhado, ele gira em volta do mesmo ponto do chão.
    val foi = if (espelhado) 2 * (MEIO_DA_VOLTA - p.eixo) - 8 else 0f
    with(this["tudo"]) {
        x += foi / p.encolhido
        this.sx *= sx
    }
    val cabecaX = MEIO_DA_VOLTA + RAIO_DA_VOLTA * sin(r) + 14 * cos(r)
    val cabecaY = FRENTE.cabecaY + (PERFIL.cabecaY - FRENTE.cabecaY) * empe
    levarCabeca(p, sx, 1f, foi, cabecaX - p.cabecaX, cabecaY - p.cabecaY)
}

/** Põe a cabeça a ([x], [y]) do lugar dela, do tamanho dela, com o corpo esticado por [sx] e [sy] e levado [foi] para o lado. */
private fun Pose.levarCabeca(p: Porte, sx: Float, sy: Float, foi: Float, x: Float, y: Float) {
    val tudo = this["tudo"]
    // Quanto o corpo, ao se deformar, já a levou.
    val levou = foi + (1 - 1 / sx) * tudo.sx * (p.cabecaX - p.eixo)
    val baixou = -(1 - 1 / sy) * tudo.sy * (PISO - p.cabecaY)
    val dx = (x - levou) / (tudo.sx * p.escala)
    val dy = (y - baixou) / (tudo.sy * p.escala)
    val r = p.caida * PI.toFloat() / 180
    with(this["cabeca"]) {
        this.x += dx * cos(r) + dy * sin(r)
        this.y += dy * cos(r) - dx * sin(r)
        this.sx /= abs(sx)
        this.sy /= sy
    }
}
