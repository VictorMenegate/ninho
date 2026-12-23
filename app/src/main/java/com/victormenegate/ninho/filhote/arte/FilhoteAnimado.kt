package com.victormenegate.ninho.filhote.arte

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.tela.pecas.figuraDe
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** As que não voltam ([Pelicula.volta] falso) começam e terminam na pose do [PARADO]. */
enum class Animacao(val id: String) {
    PARADO("parado"), FELIZ("feliz"), TRISTE("triste"), DORMINDO("dormindo"), COMENDO("comendo"),
    CARINHO("carinho"), CORRENDO("correndo"), PULO("pulo"), SACUDIR("sacudir"), SENTAR("sentar"),
    PATA("pata"), DEITAR("deitar"), ROLAR("rolar"), LATIR("latir"), PUXAR("puxar"),
}

/**
 * O golden, em qualquer tamanho. O quadro é quadrado e ele pisa a [CHAO] da altura.
 * [aoAcabar] só vale para as animações que não se repetem; mude [vez] para tocar a mesma de novo.
 */
@Composable
fun FilhoteAnimado(
    animacao: Animacao,
    modifier: Modifier = Modifier,
    vestindo: Map<Lugar, String> = emptyMap(),
    vez: Int = 0,
    aoAcabar: () -> Unit = {},
) {
    val contexto = LocalContext.current
    val pelicula = remember(animacao) { Pelicula.de(contexto.assets, animacao) ?: Pelicula.de(contexto.assets, Animacao.PARADO) }
    if (pelicula == null) {
        Image(painterResource(R.drawable.filhote), null, modifier.aspectRatio(1f))
        return
    }

    // O primeiro quadro sai na hora, para trocar de animação sem piscar.
    var quadro by remember(animacao, vez) { mutableStateOf(pelicula.quadro(0)) }
    var indice by remember(animacao, vez) { mutableIntStateOf(0) }
    val acabou by rememberUpdatedState(aoAcabar)
    LaunchedEffect(animacao, vez) {
        val passo = 1_000_000_000L / pelicula.fps
        var proxima = withFrameNanos { it } + passo
        var i = 1
        while (true) {
            if (i == pelicula.quadros) {
                if (!pelicula.volta) break
                i = 0
            }
            val imagem = withContext(Dispatchers.Default) { pelicula.quadro(i) }
            var agora = withFrameNanos { it }
            while (agora < proxima) agora = withFrameNanos { it }
            quadro = imagem
            indice = i
            // Atrasou mais de um passo (app travado ou voltando do fundo): segue daqui, sem correr atrás.
            proxima = if (agora - proxima > passo) agora + passo else proxima + passo
            i++
        }
        acabou()
    }

    val resources = contexto.resources
    val roupas = remember(vestindo) {
        vestindo.map { (lugar, item) ->
            lugar to ImageBitmap.imageResource(resources, figuraDe(contexto, "obj_" + item.replace('-', '_')))
        }.sortedByDescending { it.first }
    }
    Spacer(
        modifier.aspectRatio(1f).drawBehind {
            drawImage(
                quadro,
                dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                filterQuality = FilterQuality.Medium,
            )
            for ((lugar, imagem) in roupas) pelicula.ancora(lugar, indice)?.let { vestir(imagem, it) }
        },
    )
}

const val CHAO = .92f

/** Meio da boca, em fração do quadro, com ele sentado de frente. */
val BOCA = Offset(.54f, .38f)

private fun DrawScope.vestir(imagem: ImageBitmap, a: Ancora) {
    val largura = a.escala * size.width
    val altura = largura * imagem.height / imagem.width
    withTransform({
        translate(a.x * size.width - largura / 2, a.y * size.height - altura / 2)
        rotate(a.graus, Offset(largura / 2, altura / 2))
    }) {
        drawImage(
            imagem,
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(largura.roundToInt(), altura.roundToInt()),
            filterQuality = FilterQuality.Medium,
        )
    }
}
