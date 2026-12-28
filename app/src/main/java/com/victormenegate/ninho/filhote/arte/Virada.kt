package com.victormenegate.ninho.filhote.arte

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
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
 * [deX] e [deY] vão de onde ela se prende ao meio dela, com ela em pé.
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
    val deX: Float = 6f,
    val deY: Float = -130f,
) {
    /** O meio da cabeça, contado de onde ela se prende. */
    val meioX = escala * (deX * cos(caida * RADIANO) - deY * sin(caida * RADIANO))
    val meioY = escala * (deX * sin(caida * RADIANO) + deY * cos(caida * RADIANO))
}

private val FRENTE = Porte(340f, 396f, 0f, 347f, 347f, 410f, 400f)
private val PERFIL = Porte(499f, 374f, -6f, 455f, 304f, 494f, 398f, encolhido = 1f)
private val DEITADO = Porte(344f, 568f, 0f, 350f, 350f, 478f, 222f)
private val COSTAS = Porte(335f, 358f, 0f, 335f, 335f, 296f, 367f, .974f, encolhido = 1f, deX = 0f, deY = -118f)
private val VINDO = Porte(329f, 360f, 0f, 335f, 335f, 309f, 368f)
private val RASTRO = Porte(462f, 638f, 21f, 440f, 262f, 459f, 342f, encolhido = 1f)
private val BARRIGA = Porte(411f, 477f, 102f, 306f, 306f, 441f, 293f, encolhido = 1f)

private fun porte(c: Corpo) = when (c) {
    Corpo.FRENTE -> FRENTE
    Corpo.PERFIL -> PERFIL
    Corpo.DEITADO -> DEITADO
    Corpo.COSTAS -> COSTAS
    Corpo.VINDO -> VINDO
    Corpo.RASTRO -> RASTRO
    Corpo.BARRIGA -> BARRIGA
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
    val tomba = eu == Corpo.BARRIGA || outro == Corpo.BARRIGA
    val deita = tomba || eu == Corpo.DEITADO || outro == Corpo.DEITADO
    // De costas no chão e de lado, ele rola em volta do próprio comprido e, do lado de lá, está agachado.
    val rola = tomba && (eu in DE_LADO || outro in DE_LADO)
    val agacha = rola && eu in DE_LADO
    // A encenação pode já tê-lo abaixado, e aí levantar é com ela.
    val baixo = if (agacha) this["tronco"].y else 0f
    val desce = if (agacha) max(baixo, AGACHADO * q) else 0f
    agachar(desce - baixo)
    // Quem só abaixa a cabeça ou se deita não gira: a largura fica no meio do caminho. Nas outras, de quina, ele é estreito.
    val gira = !deita && !(eu in DE_LADO && outro in DE_LADO)
    val largura = if (gira) min(min(a.largura, b.largura), 300f) * .92f else (a.largura + b.largura) / 2
    val altura = if (rola) DE_QUINA else sqrt(a.altura * b.altura) * .95f
    val sx = 1 + (largura / a.largura - 1) * q
    val sy = 1 + (altura / (a.altura - if (agacha) AGACHADO else 0f) - 1) * q
    // Deitar e levantar não têm lado: a cabeça pende sempre para o mesmo, que é o que menos a entorta.
    val rumo = if (deita) 1f else sign(b.cabecaX - a.cabecaX) * if (s < 0) 1 else -1
    // De frente ele tomba para o lado, em volta da quina que fica no chão: o ombro desce antes, e a anca vem atrás.
    val giro = if (tomba && !rola) (if (eu == Corpo.BARRIGA) -ASSENTA else TOMBO) * q else 0f
    val r = giro * RADIANO
    val quina = a.largura / 2 * sx
    val anda = (b.patas - a.patas) / 2 * q + (1 - sx) * (a.patas - a.eixo) + sign(giro) * quina * (1 - cos(r))
    val sobe = -quina * abs(sin(r))
    with(this["tudo"]) {
        x += anda / a.encolhido
        y += sobe / a.encolhido
        graus += giro
        this.sx *= sx
        this.sy *= sy
    }
    levarCabeca(
        a, sx, sy, anda,
        (b.cabecaX + b.meioX - a.cabecaX - a.meioX) / 2 * c,
        ((b.cabecaY + b.meioY - a.cabecaY - a.meioY) / 2 + MERGULHO - baixo) * c,
        sobe, giro,
        graus = ((b.caida - a.caida) / 2 + PENDE * rumo) * c,
        tamanho = 1 + (sqrt(b.escala / a.escala) - 1) * c,
        // Do rosto para a nuca a cabeça também vira de quina.
        fina = if (eu == Corpo.COSTAS != (outro == Corpo.COSTAS)) 1 - .34f * c else 1f,
        antes = baixo, agora = desce,
    )
    this["rosto"].x += 7 * rumo * c
    // Quem vira a cabeça depressa pisca, e a piscada esconde a troca.
    piscar(1 - abs(s) / .08f)
}

private val DE_LADO = setOf(Corpo.PERFIL, Corpo.RASTRO)

/** Quantos graus ele já caiu quando fica de costas, quantos faltam daí em diante, e a altura dele deitado sobre o lado. */
private const val TOMBO = 24f
private const val ASSENTA = 15f
private const val DE_QUINA = 250f

private const val RADIANO = PI.toFloat() / 180

/** Quanto a cabeça desce e pende para o lado em que vai, no meio da virada. */
private const val MERGULHO = 12f
private const val PENDE = 5f

/** O caminho da cabeça em volta do meio dele, quando ele gira de pé: de frente e de costas no meio, de lado a esta distância. */
private const val MEIO_DA_VOLTA = 339f
private const val RAIO_DA_VOLTA = 160f

/**
 * Girando sem sair do lugar, virado [graus] para a direita. [falta] são os graus que passaram do quarto de volta em que
 * [eu] é o corpo certo, de -45 a 45; [empe] vai de 0, sentado, a 1. De quina todos os corpos têm a mesma largura.
 */
internal fun Pose.girar(eu: Corpo, graus: Float, falta: Float, espelhado: Boolean, empe: Float) {
    val p = porte(eu)
    val quina = (falta / 45).let { it * it }
    val largo = 1 + (290f / p.largura - 1) * quina
    val sx = if (espelhado) -largo else largo
    val r = graus * RADIANO
    // Espelhado, ele gira em volta do mesmo ponto do chão.
    val foi = if (espelhado) 2 * (MEIO_DA_VOLTA - p.eixo) - 8 else 0f
    with(this["tudo"]) {
        x += foi / p.encolhido
        this.sx *= sx
    }
    val cabecaX = MEIO_DA_VOLTA + RAIO_DA_VOLTA * sin(r) + 4 * cos(r)
    val cabecaY = FRENTE.cabecaY + (PERFIL.cabecaY - FRENTE.cabecaY) * empe
    levarCabeca(p, sx, 1f, foi, cabecaX - p.cabecaX, cabecaY - p.cabecaY)
}

/**
 * Põe o meio da cabeça a ([x], [y]) do lugar dele, girada [graus], com [tamanho] vezes o dela e [fina] vezes a largura, com o
 * corpo esticado por [sx] e [sy], levado [foi] para o lado e [sobe], e girado [giro] graus. [antes] e [agora] são quanto ele
 * estava agachado e quanto está.
 */
private fun Pose.levarCabeca(
    p: Porte,
    sx: Float,
    sy: Float,
    foi: Float,
    x: Float,
    y: Float,
    sobe: Float = 0f,
    giro: Float = 0f,
    graus: Float = 0f,
    tamanho: Float = 1f,
    fina: Float = 1f,
    antes: Float = 0f,
    agora: Float = 0f,
) {
    val tudo = this["tudo"]
    val caida = p.caida * RADIANO
    val pende = caida + (graus - giro) * RADIANO
    // O corpo estica, ela não: caída para o lado, é a altura dela que desconta a largura dele.
    val largo = fina * tamanho / hypot(sx * cos(pende), sy * sin(pende))
    val alto = tamanho / hypot(sx * sin(pende), sy * cos(pende))
    val meioX = p.escala * (largo * p.deX * cos(pende) - alto * p.deY * sin(pende))
    val meioY = p.escala * (largo * p.deX * sin(pende) + alto * p.deY * cos(pende))
    // Onde o meio dela tem de ficar, contado de onde ele pisa, e quanto falta para isso dentro do corpo já deformado.
    val daquiX = p.cabecaX - p.eixo
    val daquiY = p.cabecaY - PISO
    val la = tudo.sx / sx * (daquiX + p.meioX) + x - foi
    val sobre = tudo.sy / sy * (daquiY + antes + p.meioY) + y - sobe
    val g = giro * RADIANO
    val dx = (la * cos(g) + sobre * sin(g)) / tudo.sx - daquiX - meioX
    val dy = (sobre * cos(g) - la * sin(g)) / tudo.sy - daquiY - agora - meioY
    with(this["cabeca"]) {
        this.x += (dx * cos(caida) + dy * sin(caida)) / p.escala
        this.y += (dy * cos(caida) - dx * sin(caida)) / p.escala
        this.graus += graus - giro
        this.sx *= largo
        this.sy *= alto
    }
}
