package com.victormenegate.ninho.filhote.arte

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.tanh

/** Passo de tempo das contas, em segundos: sempre o mesmo, para dar igual em tela de 60 e de 120 quadros. */
private const val PASSO = 1 / 240f

/** Parado há mais que isto (o app saiu da tela), ele recomeça assentado. */
private const val SUMIU = .25f

/** Abaixo disto o balanço acabou, nas medidas do desenho. */
private const val QUIETO = .02f

/**
 * Um peso preso por mola ao lugar em que a pose quer a ponta de uma peça. A ponta demora a sair, corre atrás, passa um
 * pouco e assenta. [hertz] é o balanço por segundo e [freio] o quanto ele se cansa: 1 não passa do ponto.
 */
internal class Peso(hertz: Float, freio: Float, private val alcance: Float) {
    private val puxa = (2 * PI * hertz).let { it * it }.toFloat()
    private val segura = (4 * PI * hertz * freio).toFloat()
    private var vx = 0f
    private var vy = 0f

    /** Quanto a ponta está longe do lugar dela. */
    var dx = 0f
        private set
    var dy = 0f
        private set

    /** O lugar da ponta andou ([ax], [ay]) em [PASSO] segundos. */
    fun passo(ax: Float, ay: Float) {
        dx -= ax
        dy -= ay
        vx -= (puxa * dx + segura * vx) * PASSO
        vy -= (puxa * dy + segura * vy) * PASSO
        dx += vx * PASSO
        dy += vy * PASSO
        val longe = hypot(dx, dy)
        if (longe > alcance) {
            dx *= alcance / longe
            dy *= alcance / longe
        } else if (longe < QUIETO && abs(vx) + abs(vy) < QUIETO && ax == 0f && ay == 0f) assentar()
    }

    fun assentar() {
        dx = 0f; dy = 0f; vx = 0f; vy = 0f
    }

    val quieto get() = dx == 0f && dy == 0f && vx == 0f && vy == 0f
}

/** Quanto se vê de [quanto], sem nunca passar de [limite]: perto dele a peça endurece, em vez de bater e parar. */
internal fun ate(limite: Float, quanto: Float) = limite * tanh(quanto / limite)

/** [pontaX] e [pontaY] vão da raiz do osso à ponta da peça. [gira] é o limite em graus; [anda], nas medidas do desenho. */
private class Solta(
    val osso: String,
    pontaX: Float,
    pontaY: Float,
    hertz: Float,
    freio: Float,
    val gira: Float = 0f,
    val anda: Float = 0f,
    val ganho: Float = 1f,
) {
    val peso = Peso(hertz, freio, .8f * hypot(pontaX, pontaY))
    val ponta = floatArrayOf(pontaX, pontaY)

    /** A ponta, a raiz e os dois eixos do osso de cima, no desenho. */
    val aqui = FloatArray(8)

    /** O corpo do último quadro tinha esta peça: de costas não há língua. */
    var estava = false
    var x = 0f
    var y = 0f
    var graus = 0f
}

/**
 * O que nele balança por conta própria: orelhas, rabo, focinho e língua vão atrás da cabeça e do tronco. Só quem puxa é o
 * osso de cima, com o giro e o caminho somados até ele; o que a encenação manda a própria peça fazer sai como ela mandou.
 * Só existe na tela, onde o tempo corre: widget, aviso e foto são a pose pura.
 */
internal class Molas {
    private val soltas = arrayOf(
        Solta("orelha_e", -80f, 120f, 2.5f, .3f, gira = 24f, ganho = 2.1f),
        Solta("orelha_d", 60f, 140f, 2.8f, .3f, gira = 22f, ganho = 2.1f),
        Solta("rabo", -130f, -150f, 2.1f, .28f, gira = 20f, ganho = 1.8f),
        Solta("lingua", 0f, 60f, 3.6f, .32f, gira = 9f, ganho = 1.5f),
        Solta("lambida", 0f, 60f, 2.6f, .25f, gira = 16f, ganho = 1.6f),
        Solta("rosto", 0f, 40f, 5f, .5f, anda = 6f, ganho = 1.1f),
    )
    private val rabo = soltas[2]
    private val rosto = soltas.last()
    private var corpo: Corpo? = null
    private var antes = 0L
    private var sobra = 0f

    /** Leva as molas até [agora], em nanossegundos, com ele em [pose]. */
    fun seguir(boneco: Boneco, pose: Pose, corpo: Corpo, agora: Long) = synchronized(boneco) {
        val dt = (agora - antes) / 1e9f
        antes = agora
        val parou = dt > SUMIU || dt <= 0
        val passos = if (parou) 0 else ((sobra + dt) / PASSO).toInt()
        sobra = if (parou) 0f else sobra + dt - passos * PASSO
        val trocou = corpo != this.corpo
        this.corpo = corpo
        RABO.getValue(corpo).copyInto(rabo.ponta)
        boneco.articular(pose)
        for (s in soltas) {
            val x = s.aqui[0]
            val y = s.aqui[1]
            val estava = s.estava
            s.estava = boneco.presoAoDeCima(s.osso, s.ponta, s.aqui)
            if (parou || !s.estava) s.peso.assentar()
            // De um corpo para outro o rabo muda de lugar no desenho, mas ninguém o puxou.
            val puxou = passos > 0 && estava && !(trocou && s === rabo)
            val ax = if (puxou) (s.aqui[0] - x) / passos else 0f
            val ay = if (puxou) (s.aqui[1] - y) / passos else 0f
            repeat(passos) { s.peso.passo(ax, ay) }
            if (s.estava) ler(s)
        }
    }

    /** Do desenho para o osso de cima, que pode estar girado, achatado ou espelhado. */
    private fun ler(s: Solta) = with(s) {
        val ax = (aqui[4] - aqui[2]) / 100
        val ay = (aqui[5] - aqui[3]) / 100
        val bx = (aqui[6] - aqui[2]) / 100
        val by = (aqui[7] - aqui[3]) / 100
        // De quina ele some por um instante, e a conta de volta explodiria.
        val area = (ax * by - bx * ay).let { if (abs(it) < .1f) .1f else it }
        val dx = (peso.dx * by - bx * peso.dy) / area
        val dy = (ax * peso.dy - peso.dx * ay) / area
        if (anda > 0) {
            x = ate(anda, dx * ganho)
            y = ate(anda, dy * ganho)
        }
        if (gira > 0) {
            val (px, py) = ponta
            val desvio = atan2(px * (py + dy) - py * (px + dx), px * (px + dx) + py * (py + dy))
            graus = ate(gira, desvio * ganho * 180 / PI.toFloat())
        }
    }

    val quietas get() = soltas.all { it.peso.quieto }

    /** Soma o balanço de agora a [pose]. */
    fun balancar(pose: Pose) {
        for (s in soltas) with(pose[s.osso]) {
            graus += s.graus
            x += s.x
            y += s.y
        }
        // O queixo é do mesmo focinho: um sem o outro abriria a boca.
        pose["queixo"].x += rosto.x
        pose["queixo"].y += rosto.y
    }
}

/** Para onde o rabo aponta em cada corpo, contado da raiz. */
private val RABO = mapOf(
    Corpo.FRENTE to floatArrayOf(-140f, -130f),
    Corpo.PERFIL to floatArrayOf(-118f, -180f),
    Corpo.DEITADO to floatArrayOf(-190f, -10f),
    Corpo.COSTAS to floatArrayOf(100f, -170f),
    Corpo.VINDO to floatArrayOf(20f, -240f),
    Corpo.RASTRO to floatArrayOf(-118f, -180f),
    Corpo.BARRIGA to floatArrayOf(-170f, -40f),
)
