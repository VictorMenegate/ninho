package com.victormenegate.ninho.foto

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withClip
import androidx.core.graphics.withRotation
import androidx.core.graphics.withTranslation
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.desenharFilhote
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.pecas.figuraDe
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/*
 * Tudo aqui é desenhado nas medidas da foto pronta, de 1080 por 1350. A tela usa as mesmas funções com o
 * Canvas encolhido: o que a pessoa vê é o que sai.
 */

const val LARGURA = 1080
const val ALTURA = 1350

/** Por onde se vê a cena; o resto é a moldura, com a faixa da legenda embaixo. */
internal val JANELA = RectF(54f, 54f, 1026f, 1134f)
private const val CANTO = 30f

/** A foto pronta, com moldura e legenda, na [largura] em pixels em que ela vai aparecer. */
fun revelar(contexto: Context, cena: Cena, largura: Int = LARGURA): Bitmap {
    val fundo = BitmapFactory.decodeResource(
        contexto.resources,
        figuraDe(contexto, "cenario_" + cena.cenario),
        BitmapFactory.Options().apply {
            inScaled = false
            if (largura <= LARGURA / 2) inSampleSize = 2
        },
    )
    return createBitmap(largura, largura * ALTURA / LARGURA).also { foto ->
        Canvas(foto).apply {
            scale(largura / LARGURA.toFloat(), largura / LARGURA.toFloat())
            withClip(JANELA) {
                desenharFundo(fundo, cena.pose, cena.enquadre)
                val lado = JANELA.width() * LADO * cena.enquadre.zoom
                val pe = pisa(cena.enquadre)
                withTranslation(pe.first - lado / 2, pe.second - lado * CHAO) {
                    desenharFilhote(contexto, this, cena.pose.animacao, cena.vestindo, lado, cena.pose.t)
                }
            }
            desenharMoldura(cena.moldura, cena.minha, cena.outra)
            escrever(letra(contexto), cena.moldura, cena.legenda, cena.dia, cena.minha)
        }
    }
}

internal fun letra(contexto: Context): Typeface? = ResourcesCompat.getFont(contexto, R.font.baloo2)

internal fun pisa(e: Enquadre): Pair<Float, Float> = JANELA.left + JANELA.width() * e.x to JANELA.top + JANELA.height() * e.y

/** O cenário, com o tapete ou a toalha onde ele começa sentado, e a sombra dele. */
internal fun Canvas.desenharFundo(fundo: Bitmap, pose: PoseDaFoto, enquadre: Enquadre) {
    val escala = JANELA.width() / fundo.width
    val topo = JANELA.top + JANELA.height() * .87f - fundo.height * .75f * escala
    drawBitmap(fundo, null, RectF(JANELA.left, topo, JANELA.right, topo + fundo.height * escala), Paint(Paint.FILTER_BITMAP_FLAG))
    val (x, y) = pisa(enquadre)
    val largo = JANELA.width() * LADO * enquadre.zoom * pose.sombra
    val sombra = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(46, 0, 0, 0) }
    drawOval(RectF(x - largo / 2, y - largo * .08f, x + largo / 2, y + largo * .08f), sombra)
}

internal fun Canvas.desenharMoldura(moldura: Moldura, minha: Paleta, outra: Paleta) {
    // Tudo menos a janela.
    val borda = Path().apply {
        fillType = Path.FillType.EVEN_ODD
        addRect(0f, 0f, LARGURA.toFloat(), ALTURA.toFloat(), Path.Direction.CW)
        addRoundRect(JANELA, CANTO, CANTO, Path.Direction.CW)
    }
    val tinta = Paint(Paint.ANTI_ALIAS_FLAG)
    val uma = minha.forte.face.toArgb()
    val duas = outra.forte.face.toArgb()
    when (moldura) {
        Moldura.BRANCA -> {
            drawPath(borda, tinta.apply { color = Color.WHITE })
            coracao(944f, 1236f, 62f, -14f, tinta.apply { color = uma })
            coracao(986f, 1262f, 50f, 12f, tinta.apply { color = duas })
        }
        Moldura.CORACOES -> {
            drawPath(borda, tinta.apply { color = androidx.compose.ui.graphics.lerp(minha.macio, outra.macio, .5f).toArgb() })
            CORACOES.forEachIndexed { i, (x, y, lado) ->
                coracao(x, y, lado, if (i % 3 == 0) -18f else if (i % 3 == 1) 14f else 4f, tinta.apply { color = if (i % 2 == 0) uma else duas })
            }
        }
        Moldura.LISTRAS -> {
            withClip(borda) {
                drawColor(uma)
                val passo = 108f
                var x = -ALTURA.toFloat()
                while (x < LARGURA) {
                    val listra = Path().apply {
                        moveTo(x, ALTURA.toFloat()); rLineTo(passo / 2, 0f); rLineTo(ALTURA.toFloat(), -ALTURA.toFloat()); rLineTo(-passo / 2, 0f); close()
                    }
                    drawPath(listra, tinta.apply { color = duas })
                    x += passo
                }
            }
            contorno(tinta, 14f)
        }
        Moldura.METADES -> {
            withClip(borda) {
                drawColor(uma)
                drawRect(LARGURA / 2f, 0f, LARGURA.toFloat(), ALTURA.toFloat(), tinta.apply { color = duas })
            }
            // Um festão de renda em volta da janela, com voltas inteiras em cada lado.
            tinta.color = Color.WHITE
            for ((de, ate, em) in listOf(Triple(JANELA.left, JANELA.right, true), Triple(JANELA.top, JANELA.bottom, false))) {
                val voltas = ((ate - de) / 54f).roundToInt()
                val passo = (ate - de) / voltas
                for (i in 0..voltas) {
                    val p = de + i * passo
                    if (em) { drawCircle(p, JANELA.top, 25f, tinta); drawCircle(p, JANELA.bottom, 25f, tinta) }
                    else { drawCircle(JANELA.left, p, 25f, tinta); drawCircle(JANELA.right, p, 25f, tinta) }
                }
            }
        }
    }
}

private fun Canvas.contorno(tinta: Paint, grosso: Float) = drawRoundRect(
    JANELA, CANTO, CANTO,
    tinta.apply { color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = grosso },
)

/** Centro e lado de cada coração: espalhados na borda, com o miolo da faixa livre para a legenda. */
private val CORACOES = listOf(
    Triple(40f, 30f, 62f), Triple(190f, 26f, 40f), Triple(330f, 34f, 54f), Triple(480f, 24f, 38f), Triple(622f, 32f, 56f),
    Triple(770f, 26f, 40f), Triple(910f, 34f, 54f), Triple(1044f, 40f, 48f),
    Triple(1056f, 190f, 40f), Triple(1050f, 340f, 58f), Triple(1058f, 490f, 38f), Triple(1050f, 640f, 56f), Triple(1058f, 790f, 40f),
    Triple(1050f, 940f, 58f), Triple(1056f, 1090f, 40f),
    Triple(24f, 170f, 40f), Triple(32f, 320f, 56f), Triple(22f, 470f, 38f), Triple(32f, 620f, 58f), Triple(22f, 770f, 40f),
    Triple(32f, 920f, 54f), Triple(24f, 1070f, 40f),
    Triple(74f, 1186f, 64f), Triple(44f, 1306f, 44f), Triple(150f, 1290f, 52f),
    Triple(1006f, 1192f, 60f), Triple(1040f, 1308f, 46f), Triple(930f, 1292f, 54f),
)

private fun Canvas.coracao(x: Float, y: Float, lado: Float, graus: Float, tinta: Paint) = withRotation(graus, x, y) {
    val r = lado / 2
    val forma = Path().apply {
        moveTo(x, y + r)
        cubicTo(x - r * 1.5f, y + r * .05f, x - r * 1.05f, y - r * 1.1f, x, y - r * .35f)
        cubicTo(x + r * 1.05f, y - r * 1.1f, x + r * 1.5f, y + r * .05f, x, y + r)
        close()
    }
    drawPath(forma, tinta)
}

private val NO_PE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("pt-BR"))

/** A legenda encolhe até caber; embaixo vai o dia, pequeno. */
internal fun Canvas.escrever(letra: Typeface?, moldura: Moldura, legenda: String, dia: LocalDate, minha: Paleta) {
    val tinta = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = letra
        textAlign = Paint.Align.CENTER
        fontVariationSettings = "'wght' 800"
        textSize = 76f
        color = if (moldura == Moldura.METADES) Color.WHITE else minha.tinta.toArgb()
    }
    val cabe = when (moldura) {
        Moldura.METADES -> 940f
        Moldura.BRANCA -> 660f
        Moldura.CORACOES -> 730f
        Moldura.LISTRAS -> 780f
    }
    val largo = tinta.measureText(legenda)
    if (largo > cabe) tinta.textSize *= cabe / largo
    if (moldura == Moldura.LISTRAS) {
        val meia = maxOf(tinta.measureText(legenda), 260f) / 2 + 56
        val chapa = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        drawRoundRect(RectF(540 - meia, 1162f, 540 + meia, 1326f), 82f, 82f, chapa)
    }
    // Pela altura da maiúscula, para a linha não descer com a métrica folgada da fonte.
    val maiuscula = Rect().also { tinta.getTextBounds("A", 0, 1, it) }
    drawText(legenda, 540f, 1222f - maiuscula.exactCenterY(), tinta)
    tinta.textSize = 36f
    tinta.fontVariationSettings = "'wght' 600"
    if (moldura != Moldura.METADES) tinta.color = minha.tintaFraca.toArgb()
    drawText(dia.format(NO_PE).replace(".", "").replace(" de ", " "), 540f, 1304f, tinta)
}
