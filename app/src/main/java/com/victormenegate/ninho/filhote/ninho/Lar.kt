package com.victormenegate.ninho.filhote.ninho

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.withSave
import com.victormenegate.ninho.tela.pecas.figuraDe
import com.victormenegate.ninho.tela.pecas.guardada

/** Onde ele mora: um [cenario] da loja ou, com [mora], um lugar do ninho, com as [pecas] que os dois já puseram lá. */
data class Lar(val cenario: String, val mora: String? = null, val pecas: Set<String> = emptySet()) {
    /** Um só para cada fundo: `praia`, `ninho-lago`. */
    val nome: String get() = if (mora == null) cenario else "ninho-$mora"

    /** A figura do fundo, sem as peças. */
    val fundo: String get() = if (mora == "jardim") "cenario_jardim" else "cenario_" + nome.replace('-', '_')
}

/**
 * O lugar de uma peça, em fração da imagem de fundo: o meio dela em [x], onde ela pisa em [v], e o [lado] do quadro, em larguras.
 * [pe] é de onde até onde ela encosta no chão, em fração do quadro; no ar e na água não há sombra. [placa] é quanto o preço dela
 * desce do alto do desenho, para cair em cima dele.
 */
class Vaga(
    val peca: String, val x: Float, val v: Float, val lado: Float, private val pe: ClosedFloatingPointRange<Float>? = null,
    val placa: Float = 0f,
) {
    val figura: String get() = "obj_" + peca.replace('-', '_')

    /** O quadro dela, com o fundo inteiro em [onde]. */
    fun quadro(onde: RectF): RectF {
        val largura = lado * onde.width()
        val esquerda = onde.left + x * onde.width() - largura / 2
        val chao = onde.top + v * onde.height()
        return RectF(esquerda, chao - largura, esquerda + largura, chao)
    }

    /** [forca] vai de 0 a 1. */
    fun sombra(tela: Canvas, onde: RectF, forca: Float = 1f) {
        if (pe == null) return
        val quadro = quadro(onde)
        val meia = (pe.endInclusive - pe.start) / 2 * quadro.width() * 1.16f
        tela.withSave {
            // A luz vem da esquerda.
            translate(quadro.left + (pe.start + pe.endInclusive) / 2 * quadro.width() + meia * .06f, quadro.bottom - meia * .07f)
            scale(meia, meia * .2f)
            drawCircle(0f, 0f, 1f, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = SOMBRA; alpha = (255 * forca).toInt() })
        }
    }
}

private val SOMBRA = RadialGradient(0f, 0f, 1f, intArrayOf(0x73141A3C, 0x5C141A3C, 0x00141A3C), floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP)

/** Do fundo para a frente, em cada lugar. O meio fica livre: é onde ele se senta. */
val VAGAS: Map<String, List<Vaga>> = mapOf(
    "jardim" to listOf(
        Vaga("balanco", .75f, .66f, .66f, .15f..(.81f)),
        // A figura é a do esconde-esconde, que não encosta no pé do quadro.
        Vaga("casinha", .16f, .69f, .36f, .16f..(.80f)),
        Vaga("banco", .572f, .67f, .28f, .07f..(.93f)),
        Vaga("correios", .38f, .712f, .25f, .34f..(.65f)),
        Vaga("horta", .165f, .79f, .32f, .07f..(.85f)),
        Vaga("canteiro", .84f, .785f, .31f, .06f..(.93f)),
    ),
    "lago" to listOf(
        Vaga("moinho", .86f, .565f, .40f, .27f..(.81f)),
        Vaga("barquinho", .525f, .603f, .30f),
        Vaga("patinhos", .387f, .634f, .23f),
        Vaga("ponte", .80f, .672f, .48f, .08f..(.93f)),
        Vaga("pescaria", .15f, .68f, .36f, .08f..(.94f)),
        Vaga("piquenique", .17f, .79f, .36f, .06f..(.88f)),
    ),
    "praca" to listOf(
        // Grande para virar moldura dele, que se senta no meio.
        Vaga("arco-flores", .50f, .64f, .90f, .07f..(.93f)),
        Vaga("carrossel", .152f, .655f, .50f, .13f..(.87f)),
        Vaga("escorregador", .84f, .642f, .42f, .06f..(.93f)),
        Vaga("fonte", .875f, .718f, .29f, .11f..(.89f)),
        Vaga("trenzinho", .14f, .785f, .32f, .10f..(.94f)),
        Vaga("sorveteria", .885f, .80f, .26f, .21f..(.73f)),
    ),
    "noite" to listOf(
        Vaga("varal-luzes", .60f, .655f, 1.32f, placa = .22f),
        Vaga("casa-arvore", .86f, .665f, .72f, .15f..(.61f)),
        Vaga("acampamento", .18f, .675f, .42f, .06f..(.85f)),
        Vaga("fogueira", .15f, .785f, .27f, .20f..(.85f)),
        Vaga("telescopio", .87f, .785f, .30f, .28f..(.70f)),
        Vaga("balao-ar", .52f, .325f, .42f),
    ),
)

/** O fundo com o que já está lá, numa imagem só. [amostra] divide o lado dela, para quem a mostra pequena. */
fun abrirLar(contexto: Context, lar: Lar, amostra: Int = 1): Bitmap {
    val opcoes = BitmapFactory.Options().apply {
        inScaled = false
        inSampleSize = amostra
        inMutable = true
    }
    fun abrir(figura: String) = BitmapFactory.decodeResource(contexto.resources, figuraDe(contexto, figura), opcoes)
    val fundo = abrir(lar.fundo)
    if (lar.pecas.isEmpty()) return fundo
    val onde = RectF(0f, 0f, fundo.width.toFloat(), fundo.height.toFloat())
    val tela = Canvas(fundo)
    val tinta = Paint(Paint.FILTER_BITMAP_FLAG)
    for (vaga in VAGAS.getValue(lar.mora!!)) if (vaga.peca in lar.pecas) {
        vaga.sombra(tela, onde)
        tela.drawBitmap(abrir(vaga.figura), null, vaga.quadro(onde), tinta)
    }
    return fundo
}

/** O mesmo, guardado entre uma tela e outra. */
@Composable
fun imagemDo(lar: Lar): ImageBitmap {
    val contexto = LocalContext.current
    return remember(lar) { guardada(lar) { abrirLar(contexto, lar).asImageBitmap() } }
}
