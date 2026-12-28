package com.victormenegate.ninho.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.victormenegate.ninho.R
import com.victormenegate.ninho.datas.Epoca
import com.victormenegate.ninho.filhote.Jeito
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Necessidade
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.altoDele
import com.victormenegate.ninho.filhote.arte.retratoDoFilhote
import com.victormenegate.ninho.filhote.casa.HORIZONTE
import com.victormenegate.ninho.filhote.casa.Ideia
import com.victormenegate.ninho.filhote.casa.pedido
import com.victormenegate.ninho.tela.pecas.figuraDe
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** A memória de imagem de um widget é curta. */
internal const val MAIOR_LADO = 400

internal fun ideiaDoJeito(jeito: Jeito): Ideia = when (jeito) {
    Jeito.FELIZ -> Ideia(R.drawable.obj_sol, "Feliz")
    Jeito.BEM -> Ideia(R.drawable.obj_bolinha, "Quer brincar")
    Jeito.FAMINTO -> pedido(Necessidade.BARRIGA)
    Jeito.SUJO -> pedido(Necessidade.BANHO)
    Jeito.CARENTE -> pedido(Necessidade.CARINHO)
    Jeito.COM_SONO -> pedido(Necessidade.ENERGIA)
}

internal fun animacaoNoWidget(jeito: Jeito) = when (jeito) {
    Jeito.FELIZ -> Animacao.FELIZ
    Jeito.BEM -> Animacao.PARADO
    Jeito.FAMINTO, Jeito.SUJO, Jeito.CARENTE -> Animacao.TRISTE
    Jeito.COM_SONO -> Animacao.DORMINDO
}

/**
 * O fundo do widget inteiro numa imagem só: o cenário com o filhote pisando logo acima dos botões.
 * [larguraDp] e [alturaDp] são os do widget; [emCima] e [embaixo], o que o balão e os botões ocupam.
 */
internal fun cena(
    contexto: Context,
    cenario: String,
    animacao: Animacao,
    vestindo: Map<Lugar, String>,
    larguraDp: Float,
    alturaDp: Float,
    emCima: Float,
    embaixo: Float,
    epoca: Epoca? = null,
): Bitmap {
    val k = min(MAIOR_LADO / max(larguraDp, alturaDp), contexto.resources.displayMetrics.density)
    val largura = (larguraDp * k).roundToInt().coerceAtLeast(1)
    val altura = (alturaDp * k).roundToInt().coerceAtLeast(1)
    val saida = Bitmap.createBitmap(largura, altura, Bitmap.Config.ARGB_8888)
    val tela = Canvas(saida)

    val pe = altura - embaixo * k
    val fundo = BitmapFactory.decodeResource(
        contexto.resources,
        figuraDe(contexto, "cenario_$cenario"),
        BitmapFactory.Options().apply {
            inScaled = false
            inSampleSize = 2
        },
    )
    val horizonte = pe - 12 * k
    val escala = maxOf(
        largura / fundo.width.toFloat(),
        horizonte / (fundo.height * HORIZONTE),
        (altura - horizonte) / (fundo.height * (1 - HORIZONTE)),
    )
    val x = (largura - fundo.width * escala) / 2
    val y = horizonte - fundo.height * escala * HORIZONTE
    // Os cantos saem recortados já na imagem, para valer em qualquer Android.
    tela.clipPath(Path().apply { addRoundRect(0f, 0f, largura.toFloat(), altura.toFloat(), 28 * k, 28 * k, Path.Direction.CW) })
    tela.drawBitmap(fundo, null, RectF(x, y, x + fundo.width * escala, y + fundo.height * escala), Paint(Paint.FILTER_BITMAP_FLAG))

    // Deitado ele ocupa só a metade de baixo do quadro: o balão não precisa de folga.
    val folga = if (animacao == Animacao.DORMINDO) 0f else emCima * k
    val lado = min(largura * 1f, (pe - folga) / (CHAO - altoDele(vestindo))).roundToInt().coerceIn(1, MAIOR_LADO)
    if (epoca != null) {
        val enfeite = lado * .36f
        val aoLado = max(0f, largura / 2f - lado * .5f)
        val figura = BitmapFactory.decodeResource(contexto.resources, epoca.noChao, BitmapFactory.Options().apply { inScaled = false })
        tela.drawBitmap(figura, null, RectF(aoLado, pe - 5 * k - enfeite, aoLado + enfeite, pe - 5 * k), Paint(Paint.FILTER_BITMAP_FLAG))
    }
    val filhote = retratoDoFilhote(contexto, animacao, vestindo, lado, sombra = true)
    tela.drawBitmap(filhote, (largura - lado) / 2f, pe - lado * CHAO, null)
    return saida
}
