package com.victormenegate.ninho.filhote.brincar

import kotlin.random.Random

/*
 * As regras do passeio, sem tela. Distâncias em dp: x cresce para a frente, h é a altura sobre o chão.
 */

/** Um passo do relógio do jogo. */
const val PASSO = 1f / 60f
private const val VELOCIDADE = 140f
private const val IMPULSO = 640f
private const val GRAVIDADE = 1700f
private const val GRAVIDADE_SEGURANDO = 900f
private const val FOLEGO = .22f
private const val LENTIDAO = 1.2f
private const val SUJEIRA = 5f

/** Toque dado um pouco antes de encostar no chão ainda vale. */
private const val TOQUE_ADIANTADO = .15f

/** Metade do apoio das patas: menor que o desenho, para a poça só pegar quem pisou mesmo. */
private const val PATAS = 10f

/** Até onde ele alcança, para os lados e para cima. */
private const val ALCANCE = 42f
private const val ALTURA_DELE = 125f

const val COMPRIMENTO = VELOCIDADE * 40f

enum class Achado { BOLINHA, CORACAO, BORBOLETA, POCA, ESQUILO, FLOR }

data class Coisa(val tipo: Achado, val x: Float, val h: Float = 0f, val largura: Float = 0f)

data class Trilha(val coisas: List<Coisa>, val comprimento: Float = COMPRIMENTO)

/** A mesma semente dá sempre o mesmo caminho. */
fun gerarTrilha(semente: Int): Trilha {
    val sorte = Random(semente)
    val coisas = mutableListOf<Coisa>()
    fun premio() = if (sorte.nextInt(3) == 0) Achado.CORACAO else Achado.BOLINHA

    // Um trecho por vez: cada um tem no máximo uma poça, e sobra chão antes da próxima.
    var x = 420f
    var trecho = 0
    while (x < COMPRIMENTO - 520f) {
        when (if (trecho < 2) trecho else sorte.nextInt(4)) {
            // Fileira no chão: só correr.
            0 -> repeat(3) { coisas += Coisa(premio(), x + it * 52f, 45f) }
            // Poça com um arco em cima: o pulo certo passa por ela e junta tudo.
            1 -> {
                val largura = 42f + sorte.nextInt(15)
                coisas += Coisa(Achado.POCA, x + 90f, largura = largura)
                for ((i, h) in listOf(150f, 195f, 150f).withIndex()) coisas += Coisa(premio(), x + 90f + (i - 1) * 48f, h)
            }
            2 -> {
                coisas += Coisa(Achado.BORBOLETA, x + 60f, 70f)
                coisas += Coisa(premio(), x + 150f, 190f)
            }
            else -> for ((i, h) in listOf(130f, 200f, 200f, 130f).withIndex()) coisas += Coisa(premio(), x + i * 46f, h)
        }
        x += 360f + sorte.nextInt(90)
        trecho++
    }
    val amigo = if (sorte.nextBoolean()) Achado.ESQUILO else Achado.FLOR
    // No meio do caminho, num vão sem poça.
    var onde = COMPRIMENTO * .55f
    while (coisas.any { it.tipo == Achado.POCA && it.x in onde - 160f..onde + 160f }) onde += 40f
    coisas += Coisa(amigo, onde)
    return Trilha(coisas.sortedBy { it.x })
}

data class Caminhada(
    val x: Float = 0f,
    val h: Float = 0f,
    val vh: Float = 0f,
    val tempo: Float = 0f,
    val folego: Float = 0f,
    val toque: Float = 0f,
    val lento: Float = 0f,
    val sujo: Float = 0f,
    /** Índices das coisas da trilha que já aconteceram: pegas, espantadas, pisadas ou encontradas. */
    val feitas: Set<Int> = emptySet(),
    val chegou: Boolean = false,
) {
    val noChao: Boolean get() = h <= 0f

    fun quantos(trilha: Trilha, tipo: Achado): Int = feitas.count { trilha.coisas[it].tipo == tipo }

    /** O que conta para o recorde. */
    fun pegas(trilha: Trilha): Int = quantos(trilha, Achado.BOLINHA) + quantos(trilha, Achado.CORACAO)
}

/** [apertou] é o dedo que acabou de encostar; [segurando], o dedo ainda na tela. */
fun andar(c: Caminhada, trilha: Trilha, apertou: Boolean = false, segurando: Boolean = false): Caminhada {
    if (c.chegou) return c
    var vh = c.vh
    var folego = c.folego
    var toque = if (apertou) TOQUE_ADIANTADO else (c.toque - PASSO).coerceAtLeast(0f)
    if (c.noChao && toque > 0f) {
        vh = IMPULSO
        folego = FOLEGO
        toque = 0f
    }
    var h = c.h
    if (vh != 0f || h > 0f) {
        // Soltou, acabou o fôlego: não dá para planar apertando de novo.
        if (!segurando && !apertou) folego = 0f
        val g = if (folego > 0f && vh > 0f) GRAVIDADE_SEGURANDO else GRAVIDADE
        folego = (folego - PASSO).coerceAtLeast(0f)
        h += vh * PASSO - g * PASSO * PASSO / 2
        vh -= g * PASSO
        if (h <= 0f) {
            h = 0f
            vh = 0f
        }
    }
    val x = c.x + VELOCIDADE * (if (c.lento > 0f) .6f else 1f) * PASSO
    var lento = (c.lento - PASSO).coerceAtLeast(0f)
    var sujo = (c.sujo - PASSO).coerceAtLeast(0f)

    var feitas = c.feitas
    trilha.coisas.forEachIndexed { i, coisa ->
        if (i in feitas) return@forEachIndexed
        val dx = coisa.x - x
        val aconteceu = when (coisa.tipo) {
            Achado.BOLINHA, Achado.CORACAO -> dx in -ALCANCE..ALCANCE && coisa.h in h..h + ALTURA_DELE
            Achado.BORBOLETA -> dx < 110f
            Achado.ESQUILO, Achado.FLOR -> dx < 70f
            Achado.POCA -> h < 8f && x + PATAS > coisa.x - coisa.largura / 2 && x - PATAS < coisa.x + coisa.largura / 2
        }
        if (aconteceu) {
            feitas = feitas + i
            if (coisa.tipo == Achado.POCA) {
                lento = LENTIDAO
                sujo = SUJEIRA
            }
        }
    }
    return Caminhada(x, h, vh, c.tempo + PASSO, folego, toque, lento, sujo, feitas, x >= trilha.comprimento)
}
