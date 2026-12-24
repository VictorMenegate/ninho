package com.victormenegate.ninho.filhote.brincar

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.tela.pecas.abrirImagem
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.sin

/** As camadas pintadas do passeio. São grandes: abra fora da linha da tela. */
internal class Camadas(contexto: Context) {
    val ceu = abrirImagem(contexto, R.drawable.passeio_ceu)
    val longe = abrirImagem(contexto, R.drawable.passeio_longe)
    val perto = abrirImagem(contexto, R.drawable.passeio_perto)
    val chao = abrirImagem(contexto, R.drawable.passeio_chao)
}

/** Fração da altura da tela que é chão. */
private const val CHAO_DA_TELA = .3f

/** Onde as patas pisam, na altura da tela: no meio da calçada. */
internal const val PISTA = 1 - CHAO_DA_TELA * .6f

/** O mundo atrás das coisas. [andou] é quanto o filhote já correu, em px. */
internal fun DrawScope.paisagem(camadas: Camadas, andou: Float) {
    val alturaDoChao = size.height * CHAO_DA_TELA
    val topoDoChao = size.height - alturaDoChao
    // Px de tela por px das imagens, que têm 640 de altura no chão.
    val escala = alturaDoChao / 640f

    fun faixa(imagem: ImageBitmap, topo: Float, passo: Float) = ladrilhar(imagem, imagem.width * escala, imagem.height * escala, topo, andou * passo)
    val ceu = camadas.ceu
    ladrilhar(ceu, size.height * ceu.width / ceu.height, size.height, 0f, andou * .03f)
    faixa(camadas.longe, topoDoChao + (90 - camadas.longe.height) * escala, .15f)
    faixa(camadas.perto, topoDoChao + (50 - camadas.perto.height) * escala, .5f)
    faixa(camadas.chao, topoDoChao, 1f)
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

internal val LAMA = Color(0xFF7A4B2B)
private val LAMA_CLARA = Color(0xFFA9744A)

/** Poça de lama, achatada no chão, com a borda mais alta e o céu brilhando nela. */
internal fun DrawScope.poca(meio: Float, pe: Float, largura: Float) {
    val alto = 24.dp.toPx()
    val l = largura + 22.dp.toPx()
    fun oval(cor: Color, x: Float, y: Float, w: Float, h: Float) = drawOval(cor, Offset(meio + (x - w / 2) * l, pe + (y - h / 2) * alto), Size(w * l, h * alto))
    // Bordas de várias bolotas: oval perfeito é buraco, não é poça.
    for ((x, y, w) in listOf(Triple(0f, 0f, 1f), Triple(-.36f, .16f, .42f), Triple(.34f, .2f, .46f), Triple(.3f, -.24f, .38f))) {
        oval(Color.Black.copy(alpha = .12f), x, y + .14f, w, w.coerceAtLeast(.6f))
        oval(LAMA, x, y, w, w.coerceAtLeast(.6f))
    }
    oval(LAMA_CLARA, 0f, .02f, .8f, .66f)
    oval(LAMA, .02f, .1f, .74f, .56f)
    oval(Color.White.copy(alpha = .55f), -.18f, -.12f, .26f, .14f)
    oval(Color.White.copy(alpha = .4f), .1f, -.16f, .1f, .09f)
}

/** Um respingo de lama: uma bolota grande e outras em volta, com um ponto de luz. */
internal fun DrawScope.respingo(onde: Offset, raio: Float, forca: Float) {
    for ((x, y, r) in listOf(Triple(0f, 0f, 1f), Triple(.8f, .3f, .55f), Triple(-.7f, .5f, .5f), Triple(-.2f, 1.1f, .42f), Triple(1.5f, -.5f, .24f), Triple(-1.4f, -.3f, .2f))) {
        drawCircle(LAMA, raio * r, onde + Offset(x, y) * raio, alpha = forca)
    }
    drawCircle(LAMA_CLARA, raio * .34f, onde - Offset(raio * .3f, raio * .34f), alpha = forca)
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
