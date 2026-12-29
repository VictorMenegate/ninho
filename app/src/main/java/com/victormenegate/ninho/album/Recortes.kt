package com.victormenegate.ninho.album

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withRotation
import androidx.core.graphics.withTranslation
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.desenharFilhote
import com.victormenegate.ninho.filhote.arte.recorteDoFilhote
import com.victormenegate.ninho.filhote.ninho.Lar
import com.victormenegate.ninho.filhote.ninho.abrirLar
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.pecas.figuraDe
import java.lang.ref.SoftReference
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** As figurinhas já recortadas, feitas fora da linha da tela. A que ainda não ficou pronta é `null`. */
@Stable
class Recortes(private val contexto: Context, private val lado: Int = 256) {
    private val prontos = mutableStateMapOf<Pair<String, Boolean>, ImageBitmap>()

    /** [colada]: colorida e com borda. Sem isso, só o molde, em branco, para tingir. */
    fun de(f: Figurinha, colada: Boolean): ImageBitmap? = prontos[f.id to colada]

    /** A ganha que ainda vai colar precisa dos dois: o molde espera na parede enquanto ela não desce. */
    suspend fun preparar(todas: List<Figurinha>, ganhas: Set<String>, vistas: Set<String>) {
        for (f in todas) for (colada in listOf(false, true)) {
            val usa = if (colada) f.id in ganhas else f.id !in ganhas || f.id !in vistas
            val chave = f.id to colada
            if (usa && chave !in prontos) prontos[chave] = recorte(f, colada, lado)
        }
    }

    /** Para ver de perto. */
    suspend fun grande(f: Figurinha, colada: Boolean): ImageBitmap = recorte(f, colada, 640)

    private suspend fun recorte(f: Figurinha, colada: Boolean, lado: Int) =
        withContext(Dispatchers.Default) { recortar(contexto, f.arte, colada, lado).asImageBitmap() }

    companion object {
        /** Os de antes, para a parede reabrir pronta. Se faltar memória, o sistema os leva. */
        private var guardados = SoftReference<Recortes>(null)

        fun de(contexto: Context): Recortes =
            guardados.get() ?: Recortes(contexto.applicationContext).also { guardados = SoftReference(it) }
    }
}

/** Quanto da figurinha é o desenho; em volta vão a borda e a sombra. */
private const val MIOLO = .84f
private const val BORDA = .045f

/** Recorta [arte] rente ao contorno, com a borda branca, como figurinha de verdade. */
internal fun recortar(contexto: Context, arte: Arte, colada: Boolean, lado: Int): Bitmap {
    val miolo = createBitmap(lado, lado)
    Canvas(miolo).apply {
        val folga = lado * (1 - MIOLO) / 2
        translate(folga, folga)
        imprimir(contexto, arte, lado * MIOLO)
    }
    if (colada) miolo.lustrar()

    // A silhueta carimbada em roda engorda por igual para todo lado.
    val molde = createBitmap(lado, lado)
    val carimbo = Canvas(molde)
    val branco = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = PorterDuffColorFilter(android.graphics.Color.WHITE, PorterDuff.Mode.SRC_IN) }
    repeat(32) {
        val a = it * 2 * PI / 32
        carimbo.drawBitmap(miolo, (lado * BORDA * cos(a)).toFloat(), (lado * BORDA * sin(a)).toFloat(), branco)
    }
    carimbo.drawBitmap(miolo, 0f, 0f, branco)
    if (!colada) return molde

    val sombra = Paint().apply { colorFilter = PorterDuffColorFilter(0x38101A3A, PorterDuff.Mode.SRC_IN) }
    return createBitmap(lado, lado).also {
        Canvas(it).apply {
            drawBitmap(molde, 0f, lado * .022f, sombra)
            drawBitmap(molde, 0f, 0f, null)
            drawBitmap(miolo, 0f, 0f, null)
        }
    }
}

/** Reflexo de vinil, só por cima do que está impresso. */
private fun Bitmap.lustrar() = Canvas(this).drawPaint(
    Paint().apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
        shader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            intArrayOf(0x55FFFFFF, 0x18FFFFFF, 0, 0), floatArrayOf(0f, .36f, .37f, 1f), Shader.TileMode.CLAMP,
        )
    },
)

private fun Canvas.imprimir(contexto: Context, arte: Arte, lado: Float) = when (arte) {
    is Arte.Objeto -> objeto(contexto, arte, lado)
    is Arte.Pose -> drawBitmap(
        recorteDoFilhote(contexto, arte.animacao, arte.vestindo, (lado * 1.4f).roundToInt(), arte.t, arte.segurando).noMeio(),
        null, RectF(0f, 0f, lado, lado), Paint(Paint.FILTER_BITMAP_FLAG),
    )
    is Arte.Lugarzinho -> lugarzinho(contexto, arte.lar, lado)
    is Arte.Estrelada -> estrelada(contexto, arte.arte, lado)
}

/** Onde cai cada estrela, o lado dela e o quanto ela se inclina: em arco, com a do meio maior e na frente. */
private val ESTRELAS = listOf(floatArrayOf(.19f, .77f, .34f, -14f), floatArrayOf(.81f, .77f, .34f, 14f), floatArrayOf(.5f, .82f, .42f, 0f))

private fun Canvas.estrelada(contexto: Context, arte: Arte, lado: Float) {
    withTranslation(lado * .11f, 0f) { imprimir(contexto, arte, lado * .78f) }
    val estrela = BitmapFactory.decodeResource(contexto.resources, R.drawable.obj_estrela, BitmapFactory.Options().apply { inScaled = false; inSampleSize = 2 })
    val tinta = Paint(Paint.FILTER_BITMAP_FLAG)
    val borda = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = PorterDuffColorFilter(android.graphics.Color.WHITE, PorterDuff.Mode.SRC_IN) }
    for ((x, y, tamanho, graus) in ESTRELAS) withRotation(graus, x * lado, y * lado) {
        val meia = tamanho * lado / 2
        fun em(dx: Float, dy: Float) = RectF(x * lado - meia + dx, y * lado - meia + dy, x * lado + meia + dx, y * lado + meia + dy)
        // Amarelo sobre amarelo sumiria.
        repeat(16) {
            val a = it * 2 * PI / 16
            drawBitmap(estrela, null, em((lado * .022f * cos(a)).toFloat(), (lado * .022f * sin(a)).toFloat()), borda)
        }
        drawBitmap(estrela, null, em(0f, 0f), tinta)
    }
}

/** No meio de um quadrado: esticado até os lados, ele sairia torto. */
private fun Bitmap.noMeio(): Bitmap {
    val maior = maxOf(width, height)
    return createBitmap(maior, maior).also { Canvas(it).drawBitmap(this, (maior - width) / 2f, (maior - height) / 2f, null) }
}

private fun Canvas.objeto(contexto: Context, arte: Arte.Objeto, lado: Float) {
    val figura = BitmapFactory.decodeResource(contexto.resources, figuraDe(contexto, arte.figura), BitmapFactory.Options().apply { inScaled = false })
    drawBitmap(figura, null, RectF(0f, 0f, lado, lado), Paint(Paint.FILTER_BITMAP_FLAG))
    val numero = arte.numero?.toString() ?: return
    val letra = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = ResourcesCompat.getFont(contexto, R.font.baloo2)
        fontVariationSettings = "'wght' 800"
        textAlign = Paint.Align.CENTER
        textSize = lado * if (arte.selo) (if (numero.length > 2) .17f else .24f) else if (numero.length > 1) .32f else .38f
        color = Mel.texto.toArgb()
    }
    val x = lado * if (arte.selo) .78f else .5f
    val y = lado * if (arte.selo) .78f else .54f
    if (arte.selo) {
        val disco = Paint(Paint.ANTI_ALIAS_FLAG)
        drawCircle(x, y, lado * .2f, disco.apply { color = android.graphics.Color.WHITE })
        drawCircle(x, y, lado * .165f, disco.apply { color = Coral.face.toArgb() })
        letra.color = android.graphics.Color.WHITE
    }
    // Centro pela altura do algarismo: a métrica da Baloo sobra muito embaixo.
    val caixa = Rect().also { letra.getTextBounds(numero, 0, numero.length, it) }
    drawText(numero, x, y - caixa.exactCenterY(), letra)
}

private fun Canvas.lugarzinho(contexto: Context, lar: Lar, lado: Float) {
    val fundo = abrirLar(contexto, lar, amostra = 2)
    save()
    clipPath(Path().apply { addRoundRect(0f, 0f, lado, lado, lado * .24f, lado * .24f, Path.Direction.CW) })
    // Um quadrado da imagem com o chão a três quartos da altura.
    val topo = (fundo.height * .72f - fundo.width * .8f).roundToInt()
    drawBitmap(fundo, Rect(0, topo, fundo.width, topo + fundo.width), RectF(0f, 0f, lado, lado), Paint(Paint.FILTER_BITMAP_FLAG))
    // No ninho quem se mostra é o que os dois fizeram: ele fica menor, e as peças aparecem em volta.
    val dele = if (lar.mora == null) .66f else .42f
    translate(lado * (.53f - dele / 2), lado * (.907f - dele * CHAO))
    desenharFilhote(contexto, this, Animacao.FELIZ, emptyMap(), lado * dele)
    restore()
}
