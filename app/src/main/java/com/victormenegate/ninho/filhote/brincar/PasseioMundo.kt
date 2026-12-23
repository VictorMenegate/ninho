package com.victormenegate.ninho.filhote.brincar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.tela.pecas.figuraDe
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.sin

/** As camadas pintadas do passeio; a que não existir é desenhada aqui mesmo. */
internal class Camadas(val ceu: ImageBitmap?, val longe: ImageBitmap?, val perto: ImageBitmap?, val chao: ImageBitmap?)

@Composable
internal fun lembrarCamadas(): Camadas {
    val contexto = LocalContext.current
    return remember {
        fun ler(nome: String) = figuraDe(contexto, "passeio_$nome").takeIf { it != R.drawable.obj_estrela }
            ?.let { ImageBitmap.imageResource(contexto.resources, it) }
        Camadas(ler("ceu"), ler("longe"), ler("perto"), ler("chao"))
    }
}

/** Fração da altura da tela que é chão. */
private const val CHAO_DA_TELA = .3f

/** Onde as patas pisam: no meio da calçada. */
internal fun DrawScope.pista() = size.height * (1 - CHAO_DA_TELA * .6f)

/** O mundo atrás das coisas. [andou] é quanto o filhote já correu, em px. */
internal fun DrawScope.paisagem(camadas: Camadas, andou: Float) {
    val alturaDoChao = size.height * CHAO_DA_TELA
    val topoDoChao = size.height - alturaDoChao
    // Px de tela por px das imagens, que têm 640 de altura no chão.
    val escala = alturaDoChao / 640f

    val ceu = camadas.ceu
    if (ceu != null) ladrilhar(ceu, size.height * ceu.width / ceu.height, size.height, 0f, andou * .03f)
    else ceuDesenhado(andou * .03f)

    val longe = camadas.longe
    if (longe != null) ladrilhar(longe, longe.width * escala, longe.height * escala, topoDoChao + (90 - longe.height) * escala, andou * .15f)
    else morros(topoDoChao, andou * .15f)

    val perto = camadas.perto
    if (perto != null) ladrilhar(perto, perto.width * escala, perto.height * escala, topoDoChao + (50 - perto.height) * escala, andou * .5f)
    else arbustos(topoDoChao, andou * .5f)

    val chao = camadas.chao
    if (chao != null) ladrilhar(chao, chao.width * escala, alturaDoChao, topoDoChao, andou)
    else calcada(topoDoChao, alturaDoChao, andou)
}

private fun DrawScope.ladrilhar(imagem: ImageBitmap, largura: Float, altura: Float, topo: Float, rolou: Float) {
    var x = -(rolou % largura)
    while (x < size.width) {
        // Um px a mais fecha a fresta do arredondamento.
        drawImage(
            imagem,
            dstOffset = IntOffset(x.roundToInt(), topo.roundToInt()),
            dstSize = IntSize(ceil(largura).toInt() + 1, ceil(altura).toInt()),
        )
        x += largura
    }
}

/** Chama [desenho] em cada x visível de algo que se repete a cada [volta] px. */
private fun DrawScope.repetindo(volta: Float, rolou: Float, desenho: (x: Float) -> Unit) {
    var x = -(rolou % volta) - volta
    while (x < size.width + volta) {
        desenho(x)
        x += volta
    }
}

private fun DrawScope.ceuDesenhado(rolou: Float) {
    drawRect(Brush.verticalGradient(0f to Color(0xFF4FB2F7), .5f to Color(0xFFA5DEFF), .75f to Color(0xFFE9F8FF)))
    val u = 1.dp.toPx()
    repetindo(size.width * 1.1f, rolou) { x ->
        for ((dx, y, r) in listOf(Triple(.12f, .2f, 26f), Triple(.68f, .3f, 34f), Triple(.4f, .44f, 20f))) {
            val c = Offset(x + size.width * dx, size.height * y)
            drawCircle(Color.White, r * u, c)
            drawCircle(Color.White, r * .7f * u, c + Offset(-r * u, r * .28f * u))
            drawCircle(Color.White, r * .75f * u, c + Offset(r * u, r * .24f * u))
        }
    }
}

private fun DrawScope.morros(chao: Float, rolou: Float) {
    val u = 1.dp.toPx()
    repetindo(360 * u, rolou) { x ->
        drawOval(Color(0xFFA2D9D6), Offset(x - 60 * u, chao - 170 * u), Size(300 * u, 340 * u))
        drawOval(Color(0xFF9BE0B5), Offset(x + 130 * u, chao - 110 * u), Size(280 * u, 220 * u))
    }
}

private fun DrawScope.arbustos(chao: Float, rolou: Float) {
    val u = 1.dp.toPx()
    repetindo(250 * u, rolou) { x ->
        drawRoundRect(Color(0xFF9C6B46), Offset(x + 34 * u, chao - 70 * u), Size(14 * u, 70 * u), CornerRadius(7 * u))
        drawCircle(Color(0xFF43B96C), 38 * u, Offset(x + 41 * u, chao - 92 * u))
        for ((dx, r) in listOf(120f to 24f, 148f to 32f, 180f to 22f)) drawCircle(Color(0xFF4CC36B), r * u, Offset(x + dx * u, chao))
    }
}

private fun DrawScope.calcada(topo: Float, altura: Float, rolou: Float) {
    val u = 1.dp.toPx()
    drawRect(Color(0xFF63CB70), Offset(0f, topo), Size(size.width, altura))
    val de = topo + altura * .17f
    val fundo = altura * .45f
    drawRect(Color(0xFFE9E1FF), Offset(0f, de - 6 * u), Size(size.width, fundo + 12 * u))
    repetindo(72 * u, rolou) { x -> drawRoundRect(Color(0xFFC3B6EA), Offset(x + 2 * u, de), Size(68 * u, fundo), CornerRadius(8 * u)) }
    repetindo(190 * u, rolou) { x ->
        for ((dx, dy) in listOf(30f to .76f, 128f to .9f)) {
            val c = Offset(x + dx * u, topo + altura * dy)
            drawCircle(Color.White, 6 * u, c)
            drawCircle(Color(0xFFFFC145), 2.5f * u, c)
        }
    }
}

/** A casinha do fim, com a base em [pe]. */
internal fun DrawScope.casinha(meio: Float, pe: Float, largura: Float) {
    val l = largura
    drawRoundRect(Color(0xFF8A5430), Offset(meio + l * .2f, pe - l * .98f), Size(l * .12f, l * .3f), CornerRadius(l * .03f))
    drawRoundRect(Color(0xFFFFF3DC), Offset(meio - l * .4f, pe - l * .62f), Size(l * .8f, l * .62f), CornerRadius(l * .07f))
    val telhado = Path().apply {
        moveTo(meio - l * .52f, pe - l * .56f)
        lineTo(meio, pe - l * 1.04f)
        lineTo(meio + l * .52f, pe - l * .56f)
        close()
    }
    // A borda arredondada e a sombra embaixo dão o volume das casas pintadas.
    drawRect(Color.Black.copy(alpha = .08f), Offset(meio - l * .4f, pe - l * .56f), Size(l * .8f, l * .08f))
    drawPath(telhado, Color(0xFFD9483C), style = Stroke(l * .09f, join = StrokeJoin.Round))
    drawPath(telhado, Color(0xFFF0574A))
    drawRoundRect(Color(0xFF8A5430), Offset(meio - l * .13f, pe - l * .36f), Size(l * .26f, l * .36f), CornerRadius(l * .13f))
    drawCircle(Color(0xFFFFC145), l * .024f, Offset(meio + l * .07f, pe - l * .17f))
    drawCircle(Color(0xFF9CC2FF), l * .09f, Offset(meio, pe - l * .64f))
}

/** Poça de lama, achatada no chão. */
internal fun DrawScope.poca(meio: Float, pe: Float, largura: Float) {
    val alto = 20.dp.toPx()
    val l = largura + 16.dp.toPx()
    drawOval(Color(0xFF7A4B2B), Offset(meio - l / 2, pe - alto / 2), Size(l, alto))
    drawOval(Color(0xFF9C6840), Offset(meio - l * .4f, pe - alto * .32f), Size(l * .8f, alto * .64f))
    drawOval(Color.White.copy(alpha = .45f), Offset(meio - l * .24f, pe - alto * .2f), Size(l * .22f, alto * .18f))
}

/** [lado] é a altura dele; olha para a esquerda, de onde vem o filhote. */
internal fun DrawScope.esquilo(meio: Float, pe: Float, lado: Float, balanco: Float = 0f) {
    val pelo = Color(0xFFD97B3A)
    val escuro = Color(0xFFB85F26)
    val claro = Color(0xFFFFE3BF)
    fun bola(cor: Color, x: Float, y: Float, l: Float, a: Float) =
        drawOval(cor, Offset(meio + (x - l / 2) * lado, pe - (y + a / 2) * lado), Size(l * lado, a * lado))
    withTransform({ rotate(sin(balanco) * 7f, Offset(meio, pe)) }) {
        bola(escuro, .3f, .52f, .46f, .74f)
        bola(pelo, .32f, .7f, .36f, .42f)
        bola(pelo, 0f, .3f, .44f, .6f)
        bola(claro, -.07f, .27f, .24f, .4f)
        bola(pelo, -.06f, .68f, .44f, .38f)
        bola(pelo, .02f, .91f, .13f, .2f)
        bola(claro, -.17f, .62f, .2f, .16f)
        bola(Color(0xFF3A2415), -.13f, .73f, .075f, .09f)
        bola(Color.White, -.145f, .75f, .025f, .03f)
        bola(Color(0xFF3A2415), -.27f, .66f, .06f, .05f)
        bola(escuro, -.1f, .34f, .2f, .09f)
        bola(escuro, -.08f, .03f, .26f, .08f)
        bola(escuro, .12f, .03f, .22f, .08f)
    }
}
