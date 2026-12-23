package com.victormenegate.ninho.desenho

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Figuras prontas feitas só de traços, para o desenho continuar no mesmo formato. */
enum class Carimbo(val nome: String) { CORACAO("Coração"), PATA("Patinha"), ESTRELA("Estrela") }

/** [raio] é metade do tamanho; o centro é puxado para dentro para a figura sair inteira. */
fun Carimbo.tracos(x: Int, y: Int, raio: Int, cor: Int): List<Traco> {
    val cx = x.coerceIn(raio, LADO - raio)
    val cy = y.coerceIn(raio, LADO - raio)

    /** [pontos] em frações do raio, a partir do centro. */
    fun traco(largura: Float, pontos: List<Pair<Double, Double>>) = Traco(
        cor,
        (largura * raio).roundToInt().coerceAtLeast(1),
        pontos.flatMap { (px, py) ->
            listOf((cx + px * raio).roundToInt().coerceIn(0, LADO), (cy + py * raio).roundToInt().coerceIn(0, LADO))
        },
    )

    // Contornos um dentro do outro, grossos o bastante para se encostarem: preenche.
    fun cheio(largura: Float, contorno: List<Pair<Double, Double>>) =
        listOf(1.0, .78, .56, .34, .12).map { k -> traco(largura, contorno.map { it.first * k to it.second * k }) }

    return when (this) {
        Carimbo.CORACAO -> cheio(
            .3f,
            (0..36).map { i ->
                val t = i * 2 * PI / 36
                val s = sin(t)
                (s * abs(s)) * .9 to -(13 * cos(t) - 5 * cos(2 * t) - 2 * cos(3 * t) - cos(4 * t) + 2.5) / 17 * .9
            },
        )

        Carimbo.ESTRELA -> cheio(
            .28f,
            (0..10).flatMap { i ->
                val a = -PI / 2 + i * PI / 5
                val r = if (i % 2 == 0) .92 else .45
                val ponta = cos(a) * r to sin(a) * r + .06
                // Repetido, o ponto segura o bico: sozinho, a curva do pintor o arredondaria.
                listOf(ponta, ponta)
            },
        )

        Carimbo.PATA -> listOf(
            traco(.3f, listOf(-.66 to -.1)),
            traco(.36f, listOf(-.26 to -.52)),
            traco(.36f, listOf(.26 to -.52)),
            traco(.3f, listOf(.66 to -.1)),
            traco(.54f, listOf(-.26 to .48, .26 to .48)),
            traco(.62f, listOf(0.0 to .28)),
        )
    }
}
