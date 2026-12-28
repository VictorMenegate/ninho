package com.victormenegate.ninho.filhote.brincar

import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/* Bolhas de sabão. As medidas são larguras de tela: x de lado e h de altura acima do chão. */

const val BOLHAS_S = 30f
/** O que cada bolha vale cresce até aqui enquanto ele não pousa. */
const val MAIOR_SALTO = 5
private const val NA_COM_PETISCO = 3
private const val VOO = 3.6f
private const val GRAVIDADE_DA_BOLHA = 3f
/** O impulso que ele ganha ao estourar: é o tempo de mirar a próxima. */
private const val QUICA = 1.05f
private const val NA_TELA = 9

/** Estas já nascem na tela: ninguém espera para começar. */
private const val AS_PRIMEIRAS = 6

/** Uma bolha de sabão no ar. */
data class Voadora(
    val numero: Int, val x: Float, val h: Float, val raio: Float, val sobe: Float, val fase: Float,
    val comPetisco: Boolean = false, val idade: Float = 0f,
) {
    /** Sobe balançando. */
    val ondeX: Float get() = x + .028f * sin(idade * 1.7f + fase)
}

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
    /** A bolha em que ele está pulando. */
    val alvo: Int? = null,
    val paraDireita: Boolean = true,
    val pontos: Int = 0,
    /** Quantas estourou desde que saiu do chão. */
    val noAr: Int = 0,
    val desdeOFim: Float = 0f,
) {
    val resta: Float get() = (1 - tempo / BOLHAS_S).coerceAtLeast(0f)
    val voando: Boolean get() = h != 0f || alvo != null
    val acabou: Boolean get() = resta == 0f && !voando

    /** A mais perto dele, para onde ele olha. */
    val maisPerto: Voadora? get() = bolhas.minByOrNull { hypot(it.ondeX - x, it.h - h) }
}

class Estouro(val bolha: Voadora, val pontos: Int, val noAr: Int)

class PassoDasBolhas(val jogo: Bolhas, val estouro: Estouro?, val pousou: Boolean)

/** A bolha que o dedo quis: a mais perto dele, com folga. */
fun bolhaEm(j: Bolhas, x: Float, h: Float): Voadora? =
    j.bolhas.map { it to hypot(it.ondeX - x, it.h - h) - it.raio }.filter { it.second < .07f }.minByOrNull { it.second }?.first

fun pular(j: Bolhas, bolha: Voadora): Bolhas = if (j.resta == 0f) j else j.copy(alvo = bolha.numero, paraDireita = bolha.ondeX >= j.x)

fun avancar(j: Bolhas, passo: Float): PassoDasBolhas {
    val dt = min(passo, PASSO_MAXIMO)
    if (j.acabou) return PassoDasBolhas(j.copy(desdeOFim = j.desdeOFim + dt, bolhas = subir(j, dt)), null, false)
    // Antes do primeiro pulo o tempo não corre, mas as bolhas já sobem: são elas que chamam o dedo.
    val tempo = if (j.comecou) j.tempo + dt else 0f
    var bolhas = subir(j, dt)
    var sopradas = j.sopradas
    var proximaEm = j.proximaEm - dt
    if (proximaEm <= 0 && tempo < BOLHAS_S && bolhas.size < NA_TELA) {
        bolhas = bolhas + soprar(j)
        sopradas++
        // Quem emenda uma na outra gasta quase duas por segundo.
        proximaEm = if (sopradas < AS_PRIMEIRAS) 0f else .55f - .13f * tempo / BOLHAS_S
    }
    val base = j.copy(tempo = tempo, bolhas = bolhas, sopradas = sopradas, proximaEm = proximaEm)

    val alvo = bolhas.firstOrNull { it.numero == j.alvo }
    if (alvo != null) {
        // Quem encosta é o focinho, que vai na frente do corpo. As que estão abaixo dele, ele busca vindo mais para perto.
        val dx = alvo.ondeX - (if (j.paraDireita) FOCINHO_NA_FRENTE else -FOCINHO_NA_FRENTE) - j.x
        val dh = (alvo.h - ALTURA_DO_FOCINHO).coerceAtLeast(-MAIS_PERTO) - j.h
        val longe = hypot(dx, dh)
        if (longe > VOO * dt + alvo.raio * .5f) {
            val vx = dx / longe * VOO
            val vh = dh / longe * VOO
            return PassoDasBolhas(base.copy(comecou = true, x = j.x + vx * dt, h = j.h + vh * dt, vx = vx, vh = vh), null, false)
        }
        val noAr = j.noAr + 1
        val pontos = noAr.coerceAtMost(MAIOR_SALTO) + if (alvo.comPetisco) NA_COM_PETISCO else 0
        return PassoDasBolhas(
            base.copy(
                comecou = true, bolhas = bolhas - alvo, alvo = null, noAr = noAr, pontos = j.pontos + pontos,
                vx = j.vx * .22f, vh = QUICA, h = if (j.h == 0f) .001f else j.h,
            ),
            Estouro(alvo, pontos, noAr), false,
        )
    }
    if (j.h == 0f) return PassoDasBolhas(base.copy(alvo = null, noAr = 0, vx = 0f, vh = 0f), null, false)
    val vh = j.vh - GRAVIDADE_DA_BOLHA * dt
    val h = j.h + vh * dt
    val x = (j.x + j.vx * dt).coerceIn(.14f, .86f)
    return if (h > 0 || vh > 0) PassoDasBolhas(base.copy(alvo = null, x = x, h = h, vh = vh), null, false)
    else PassoDasBolhas(base.copy(alvo = null, x = x, h = 0f, vh = 0f, vx = 0f, noAr = 0), null, true)
}

/** Do chão ao focinho dele, no salto, e do meio do corpo para a frente. */
private const val ALTURA_DO_FOCINHO = .3f
private const val FOCINHO_NA_FRENTE = .14f
private const val MAIS_PERTO = .2f

private fun subir(j: Bolhas, dt: Float) = j.bolhas.map { it.copy(h = it.h + it.sobe * dt, idade = it.idade + dt) }.filter { it.h < j.alto + it.raio }

private fun soprar(j: Bolhas): Voadora {
    val acaso = Random(j.semente * 31 + j.sopradas)
    val raio = .075f + .045f * acaso.nextFloat()
    val h = if (j.sopradas < AS_PRIMEIRAS) .05f + .25f * j.sopradas else -raio - .28f
    val lado = if (j.sopradas % 2 == 0) .14f + .32f * acaso.nextFloat() else .54f + .32f * acaso.nextFloat()
    return Voadora(
        j.sopradas, lado, h, raio, sobe = .2f + .14f * acaso.nextFloat() + .1f * j.tempo / BOLHAS_S,
        fase = acaso.nextFloat() * 6.28f, comPetisco = j.sopradas >= AS_PRIMEIRAS && acaso.nextFloat() < .15f,
    )
}
