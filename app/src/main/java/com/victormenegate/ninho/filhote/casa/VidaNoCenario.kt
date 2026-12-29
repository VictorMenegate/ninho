package com.victormenegate.ninho.filhote.casa

import android.animation.ValueAnimator
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.datas.Epoca
import com.victormenegate.ninho.tela.pecas.pintura
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/** O que se mexe em cada um dos [cenarios], ou em qualquer um numa semana de festa. Os que não estão aqui ficam parados. */
internal enum class Vida(val cenarios: Set<String>, val pontos: Int, val cores: List<Color> = emptyList(), @param:DrawableRes val figura: Int? = null) {
    PETALAS(setOf("cerejeiras"), 10, listOf(Color(0xFFFFB3CF), Color(0xFFFFD3E3), Color(0xFFFF9FC2))),
    FOLHAS(setOf("outono"), 8, listOf(Color(0xFFD9483C), Color(0xFFFFC545), Color(0xFFA33350), Color(0xFFF58A2E))),
    NEVE(setOf("neve"), 14, listOf(Color.White)),
    VAGALUMES(setOf("estrelas", "ninho-noite"), 9, listOf(Color(0xFFFFF08A))),
    LAMPADAS(setOf("parque"), 12, listOf(Color(0xFFFFF3C2))),
    FAISCAS(setOf("arraial"), 10, listOf(Color(0xFFFFD36B), Color(0xFFFF9A4A))),
    CHUVA(setOf("quarto"), VIDRO.size, listOf(Color(0xFFBFDCFF))),
    CADENTE(setOf("lua"), 1, listOf(Color(0xFFFFF6D6))),
    BORBOLETAS(setOf("ninho-jardim", "ninho-lago", "ninho-praca"), 3, listOf(Color(0xFF4C7DFF), Color(0xFF9A5CFF), Color(0xFFFFB21F))),
    CONFETE(emptySet(), 14, listOf(Color(0xFFFF6B5E), Color(0xFFFFC23D), Color(0xFF2FB36A), Color(0xFF4C7DFF), Color(0xFFFF7FAE))),
    CORACOES(emptySet(), 6, figura = R.drawable.obj_coracao),
    BRASAS(emptySet(), 8, listOf(Color(0xFFFFC23D), Color(0xFFFF8A34))),
    BALOES(emptySet(), 4, figura = R.drawable.obj_balao),
    MORCEGOS(emptySet(), 3, figura = R.drawable.obj_morcego),
    FOGOS(emptySet(), 3, listOf(Color(0xFFFF6B5E), Color(0xFFFFB21F), Color(0xFF4C7DFF))),
}

private val Epoca.vida: Vida
    get() = when (this) {
        Epoca.ANO_NOVO -> Vida.FOGOS
        Epoca.CARNAVAL -> Vida.CONFETE
        Epoca.PASCOA -> Vida.PETALAS
        Epoca.NAMORADOS -> Vida.CORACOES
        Epoca.SAO_JOAO -> Vida.BRASAS
        Epoca.CRIANCAS -> Vida.BALOES
        Epoca.HALLOWEEN -> Vida.MORCEGOS
        Epoca.NATAL -> Vida.NEVE
    }

/** Um ponto num instante: lugar em fração da imagem, tamanho em fração da largura dela, giro em graus, e o quanto está [aberto] de lado. */
internal class Ponto(val x: Float, val y: Float, val tamanho: Float, val giro: Float = 0f, val alfa: Float = 1f, val aberto: Float = 1f)

/** Por onde a chuva corre sem passar na frente do caixilho, da caneca e do vaso: x onde acaba, y de onde sai e onde acaba. */
private val VIDRO = listOf(
    Triple(410, 550, 680), Triple(435, 515, 680), Triple(465, 485, 680), Triple(556, 495, 680), Triple(592, 515, 680), Triple(630, 560, 680),
    Triple(408, 718, 812), Triple(450, 718, 812), Triple(490, 718, 812), Triple(554, 718, 812), Triple(580, 718, 812),
)

private val TOCAS = listOf(.07f to .6f, .16f to .5f, .25f to .57f, .3f to .66f, .72f to .55f, .8f to .62f, .9f to .56f, .95f to .67f, .12f to .68f)

private const val VOLTA = 2 * PI.toFloat()

private fun sorte(i: Int, qual: Int) = (sin(i * 12.9898f + qual * 78.233f) * 4375.85f).mod(1f)

/** Aparece no primeiro décimo do caminho e some no último: quem recomeça nunca pula na tela. */
private fun beiras(k: Float) = minOf(1f, k * 10, (1 - k) * 10)

/** Onde está o ponto [i] em [t] segundos. */
internal fun Vida.ponto(i: Int, t: Float): Ponto = when (this) {
    Vida.PETALAS -> caindo(i, t, 9f, .0105f, .16f, .8f)
    Vida.FOLHAS -> caindo(i, t, 8f, .019f, .24f, .82f)
    Vida.NEVE -> caindo(i, t, 10f, .005f + .004f * sorte(i, 4), .04f, .78f, meio = true)
    Vida.CONFETE -> caindo(i, t, 7f, .012f, .04f, .78f, meio = true)
    Vida.CORACOES -> subindo(i, t, 9f, .026f + .012f * sorte(i, 4))
    Vida.BALOES -> subindo(i, t, 14f, .06f)
    Vida.VAGALUMES -> {
        val (x, y) = TOCAS[i]
        val a = t * (.35f + .25f * sorte(i, 1)) + i * 2
        Ponto(x + .035f * sin(a), y + .014f * sin(a * 1.7f + i), .0055f, alfa = (.55f + .75f * sin(t * (.9f + .5f * sorte(i, 2)) + i * 2.4f)).coerceIn(0f, 1f))
    }
    // Um terço das 36 da roda acende de cada vez, e a luz anda de uma para a vizinha.
    Vida.LAMPADAS -> {
        val passo = t / 1.1f
        val a = (i * 3 + floor(passo).toInt() % 3) / 36f * VOLTA
        // A mesma conta da câmera com que `arte/cenarios/festa.py` pôs as lâmpadas na imagem.
        val longe = 31.4f + cos(a)
        Ponto(.5f + 7.583f * cos(a) / longe, .427f - (2.945f + 3.944f * sin(a)) / longe, .0075f, alfa = sin(passo.mod(1f) * PI.toFloat()))
    }
    Vida.FAISCAS -> {
        val passo = t / (2.6f + 1.6f * sorte(i, 1)) + sorte(i, 2)
        val k = passo.mod(1f)
        val lado = sorte(i + floor(passo).toInt() * 17, 3) - .5f
        Ponto(.134f + lado * (.05f + .17f * k) + .008f * sin(k * 14 + i), .535f - .17f * k, .0048f * (1 - .5f * k), alfa = beiras(k) * (1 - k * .6f))
    }
    Vida.CHUVA -> {
        val (x, de, ate) = VIDRO[i]
        val k = (t / (.75f + .45f * sorte(i, 1)) + sorte(i, 2)).mod(1f)
        val y = de + (ate - de) * k
        Ponto((x + (ate - y) * .28f) / 1080, y / 2160, .019f, 105.6f, .75f * minOf(1f, k * 5, (1 - k) * 5))
    }
    // Saem da fogueira que fica no chão, ao lado dele.
    Vida.BRASAS -> {
        val passo = t / (2.4f + 1.4f * sorte(i, 1)) + sorte(i, 2)
        val k = passo.mod(1f)
        val lado = sorte(i + floor(passo).toInt() * 17, 3) - .5f
        Ponto(.176f + lado * (.06f + .15f * k) + .01f * sin(k * 14 + i), .6f - .2f * k, .0055f * (1 - .5f * k), alfa = beiras(k) * (1 - k * .6f))
    }
    // Passeiam dos lados, acima das peças, e batem as asas depressa e às vezes param de bater.
    Vida.BORBOLETAS -> {
        val a = t * (.32f + .1f * sorte(i, 1)) + i * 2.1f
        val (x, y) = listOf(.16f to .46f, .82f to .42f, .2f to .6f)[i]
        val pousa = (sin(t * .7f + i * 2) * 1.6f).coerceIn(0f, 1f)
        Ponto(x + .07f * sin(a) + .012f * sin(t * 2.3f + i), y + .03f * sin(a * 1.6f + i) + .006f * sin(t * 5 + i), .021f, 16 * sin(a * 1.6f + 1), aberto = .25f + .75f * abs(sin(t * (3 + 6 * pousa) + i)))
    }
    // Atravessam o alto batendo as asas, uns para cada lado.
    Vida.MORCEGOS -> {
        val k = (t / (8f + 3 * sorte(i, 1)) + sorte(i, 2)).mod(1f)
        val y = .17f + .07f * i + .022f * sin(k * 19 + i * 2)
        Ponto(if (i % 2 == 0) k else 1 - k, y, .042f, 9 * cos(k * 19 + i * 2), beiras(k), .62f + .38f * abs(sin(t * 7 + i)))
    }
    // Cada ponto é um estouro inteiro: abre depressa, para no ar e apaga.
    Vida.FOGOS -> {
        val passo = t / 3.3f + i / 3f
        val k = passo.mod(1f) / .55f
        val vez = i + floor(passo).toInt() * 3
        if (k >= 1) Ponto(0f, 0f, 0f, alfa = 0f)
        else Ponto(.12f + .76f * sorte(vez, 3), .15f + .2f * sorte(vez, 4), (.07f + .035f * sorte(vez, 5)) * (1 - (1 - k) * (1 - k) * (1 - k)), vez * 11f, minOf(1f, (1 - k) * 2.2f))
    }
    Vida.CADENTE -> {
        val k = ((t + 12) % 17) / .9f
        if (k >= 1) Ponto(0f, 0f, 0f, alfa = 0f)
        else Ponto(.7f - .37f * k, .407f + .034f * k, .11f * sin(k * PI.toFloat()), 169.6f, sin(k * PI.toFloat()))
    }
}

/** Cai balançando. Fora a neve e o confete, só pelos lados: no meio está ele. */
private fun caindo(i: Int, t: Float, segundos: Float, tamanho: Float, de: Float, ate: Float, meio: Boolean = false): Ponto {
    val passo = t / (segundos * (.8f + .5f * sorte(i, 1))) + sorte(i, 2)
    val k = passo.mod(1f)
    val faixa = sorte(i + floor(passo).toInt() * 17, 3)
    val x = if (meio) faixa else if (i % 2 == 0) .02f + .24f * faixa else .74f + .24f * faixa
    return Ponto(x + .022f * sin(t * (.7f + .5f * sorte(i, 4)) + i), de + (ate - de) * k, tamanho, (t * (if (i % 3 == 0) -34 else 34) + i * 67) % 360, beiras(k))
}

/** Sobe pelos lados, do chão até o teto, pendendo para lá e para cá. */
private fun subindo(i: Int, t: Float, segundos: Float, tamanho: Float): Ponto =
    caindo(i, t, segundos, tamanho, .72f, .1f).let { Ponto(it.x, it.y, tamanho, 11 * sin(t * 1.1f + i * 2), it.alfa) }

/** Um movimento discreto em cima do cenário e atrás de todo o resto. Com as animações do celular desligadas, nada. */
@Composable
internal fun VidaNoCenario(cenario: String, imagem: ImageBitmap, pe: Dp, modifier: Modifier = Modifier, epoca: Epoca? = null) {
    if (!ValueAnimator.areAnimatorsEnabled()) return
    for (vida in setOfNotNull(Vida.entries.find { cenario in it.cenarios }, epoca?.vida)) key(vida) { NoAr(vida, imagem, pe, modifier) }
}

@Composable
private fun NoAr(vida: Vida, imagem: ImageBitmap, pe: Dp, modifier: Modifier) {
    var t by remember(vida) { mutableFloatStateOf(0f) }
    // Com a tela apagada ou o app por trás de outro não vêm quadros, e isto para sozinho.
    LaunchedEffect(vida) {
        val inicio = withFrameNanos { it }
        while (true) t = (withFrameNanos { it } - inicio) / 1e9f
    }
    val folha = remember { folhaDePlatano() }
    val luzes = remember(vida) { vida.cores.map(::luz) }
    val figura = vida.figura?.let { pintura(it) }
    // Camada própria: a cada quadro só isto se redesenha.
    Spacer(modifier.graphicsLayer().drawBehind {
        val onde = ondeCai(imagem, pe)
        for (i in 0 until vida.pontos) {
            if (figura != null) desenhar(figura, vida.ponto(i, t), onde)
            else (i % vida.cores.size).let { desenhar(vida, vida.ponto(i, t), vida.cores[it], luzes[it], folha, onde) }
        }
    })
}

private fun DrawScope.desenhar(figura: Painter, p: Ponto, onde: Rect) {
    val r = p.tamanho * onde.width
    withTransform({
        translate(onde.left + p.x * onde.width, onde.top + p.y * onde.height)
        rotate(p.giro, Offset.Zero)
        scale(p.aberto, 1f, Offset.Zero)
        translate(-r, -r)
    }) { with(figura) { draw(Size(2 * r, 2 * r), p.alfa) } }
}

private fun DrawScope.desenhar(vida: Vida, p: Ponto, cor: Color, luz: Brush, folha: Path, onde: Rect) {
    if (p.alfa <= 0) return
    val centro = Offset(onde.left + p.x * onde.width, onde.top + p.y * onde.height)
    val r = p.tamanho * onde.width
    when (vida) {
        Vida.NEVE -> drawCircle(cor, r, centro, p.alfa * .9f)
        // Mais fina ou mais larga conforme gira, como quem cai rodando.
        Vida.PETALAS -> {
            val fina = r * (.4f + .35f * abs(cos(p.giro / 360 * VOLTA)))
            rotate(p.giro, centro) { drawOval(cor, centro - Offset(r, fina), Size(2 * r, 2 * fina), p.alfa) }
        }
        Vida.FOLHAS -> withTransform({
            translate(centro.x, centro.y)
            rotate(p.giro, Offset.Zero)
            scale(r, r, Offset.Zero)
        }) {
            drawLine(Color(0xFF8A4B3A), Offset(0f, .3f), Offset(.05f, 1.05f), .12f, StrokeCap.Round, alpha = p.alfa)
            drawPath(folha, cor, p.alfa)
            scale(.55f, Offset.Zero) { drawPath(folha, Color.White, p.alfa * .16f) }
        }
        Vida.CONFETE -> {
            val fina = r * (.2f + .5f * abs(cos(p.giro / 360 * VOLTA * 2)))
            rotate(p.giro, centro) { drawRoundRect(cor, centro - Offset(r, fina), Size(2 * r, 2 * fina), CornerRadius(r * .3f), alpha = p.alfa) }
        }
        Vida.FOGOS -> for (n in 0 until 12) {
            val a = (n / 12f + p.giro / 360) * VOLTA
            val raio = Offset(cos(a), sin(a)) * r * if (n % 2 == 0) 1f else .72f
            drawLine(cor, centro + raio * .5f, centro + raio, onde.width * .006f, StrokeCap.Round, alpha = p.alfa * .7f)
            drawCircle(cor, onde.width * .0075f, centro + raio * 1.16f, p.alfa)
        }
        Vida.VAGALUMES, Vida.LAMPADAS, Vida.FAISCAS, Vida.BRASAS -> withTransform({
            translate(centro.x, centro.y)
            scale(r * 4, r * 4, Offset.Zero)
        }) { drawCircle(luz, 1f, Offset.Zero, p.alfa) }
        // O risco fica atrás do ponto, na direção de onde ele veio.
        Vida.CHUVA, Vida.CADENTE -> {
            val a = p.giro / 360 * VOLTA
            val rastro = Offset(-cos(a), -sin(a)) * r
            val grossura = onde.width * .0032f
            for (n in 1..3) drawLine(cor, centro, centro + rastro * (n / 3f), grossura, StrokeCap.Round, alpha = p.alfa * .4f)
        }
        // As asas de um lado são as do outro viradas, e batendo se fecham sobre o corpo.
        Vida.BORBOLETAS -> withTransform({
            translate(centro.x, centro.y)
            rotate(p.giro, Offset.Zero)
            scale(r, r, Offset.Zero)
        }) {
            for (lado in intArrayOf(-1, 1)) scale(lado * p.aberto, 1f, Offset.Zero) {
                drawOval(cor, Offset(.02f, -.05f), Size(.74f, .78f), p.alfa * .85f)
                drawOval(cor, Offset(.02f, -.95f), Size(1.02f, 1.02f), p.alfa)
                drawCircle(Color.White, .2f, Offset(.6f, -.5f), p.alfa * .7f)
            }
            drawRoundRect(Color(0xFF3B2A55), Offset(-.1f, -.72f), Size(.2f, 1.36f), CornerRadius(.1f), alpha = p.alfa)
        }
        Vida.CORACOES, Vida.BALOES, Vida.MORCEGOS -> {}
    }
}

/** O ponto aceso e o clarão em volta, com raio 1. */
private fun luz(cor: Color) =
    Brush.radialGradient(.18f to cor, .27f to cor.copy(alpha = .4f), .55f to cor.copy(alpha = .13f), 1f to cor.copy(alpha = 0f), center = Offset.Zero, radius = 1f)

/** A folha dos montes do outono, com raio 1: ponta a ponta em graus e distância do meio, de quina arredondada. */
private fun folhaDePlatano(): Path {
    val pontas = listOf(90 to 1.12f, 70 to .6f, 44 to 1f, 18 to .55f, -4 to .72f, -40 to .42f, -90 to .4f, 220 to .42f, 184 to .72f, 162 to .55f, 136 to 1f, 110 to .6f)
        .map { (g, r) -> Offset(r * cos(g / 360f * VOLTA), -r * sin(g / 360f * VOLTA)) }
    return Path().apply {
        for ((i, p) in pontas.withIndex()) {
            val entra = p + (pontas[(i + pontas.size - 1) % pontas.size] - p) * .3f
            val sai = p + (pontas[(i + 1) % pontas.size] - p) * .3f
            if (i == 0) moveTo(entra.x, entra.y) else lineTo(entra.x, entra.y)
            quadraticTo(p.x, p.y, sai.x, sai.y)
        }
        close()
    }
}
