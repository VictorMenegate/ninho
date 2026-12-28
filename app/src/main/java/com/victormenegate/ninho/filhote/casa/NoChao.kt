package com.victormenegate.ninho.filhote.casa

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.sombra
import kotlin.math.PI
import kotlin.math.sin

/** Coisa do cenário que se toca: sem cara de botão, encolhe no dedo e responde com o som e o tremor deles. */
@Composable
private fun Modifier.tocavel(descricao: String, faz: String, aoTocar: () -> Unit): Modifier {
    val toque = remember { MutableInteractionSource() }
    val apertada by toque.collectIsPressedAsState()
    val tremor = LocalHapticFeedback.current
    val tamanho by animateFloatAsState(if (apertada) .88f else 1f, spring(dampingRatio = .45f, stiffness = 900f), label = "aperto")
    return semantics { contentDescription = descricao }
        .clickable(toque, null, onClickLabel = faz, role = Role.Button) {
            tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
            Sons.noBotao(aoTocar)
        }
        .graphicsLayer {
            transformOrigin = TransformOrigin(.5f, .9f)
            scaleX = tamanho
            scaleY = tamanho
        }
}

/** O álbum, largado no chão ao lado dele. O pontinho diz que há figurinha para colar. */
@Composable
fun LivroDoAlbum(figurinhaNova: Boolean, aoTocar: () -> Unit, modifier: Modifier = Modifier, lado: Dp = 78.dp) {
    val balanco = lembrarBalanco(figurinhaNova)
    Box(modifier.size(lado).tocavel(if (figurinhaNova) "Álbum, figurinha nova" else "Álbum", "Abrir", aoTocar)) {
        Image(
            pintura(R.drawable.obj_livro), null,
            Modifier.fillMaxSize().drawBehind { sombra(Offset(size.width * .5f, size.height * .74f), size.width * .86f) }
                .graphicsLayer { rotationZ = balanco() },
        )
        if (figurinhaNova) Box(
            Modifier.align(Alignment.TopEnd).offset((-9).dp, 13.dp).size(20.dp).clip(CircleShape).background(Coral.face).border(3.dp, Color.White, CircleShape),
        )
    }
}

/** Onde piscam as faíscas em volta da pá, em frações do quadro dela, e o tamanho de cada uma. */
private val FAISCAS = listOf(Offset(.2f, .3f) to .24f, Offset(.84f, .5f) to .2f, Offset(.7f, .08f) to .16f)

private val CLARAO = Color(0xFFFFF6D2)
private val LADO = 94.dp

/** Uma pazinha fincada no chão da casa: há tesouro esperando. */
@Composable
fun SinalDoTesouro(aoTocar: () -> Unit, modifier: Modifier = Modifier) {
    val estrela = pintura(R.drawable.obj_estrela)
    val t by rememberInfiniteTransition(label = "faíscas").animateFloat(0f, 1f, infiniteRepeatable(tween(2_600, easing = LinearEasing)), label = "faíscas")
    val balanco = lembrarBalanco(true)
    Box(
        modifier.size(LADO).tocavel("Tesouro do dia", "Procurar", aoTocar)
            .drawWithContent {
                // Sem uma luz atrás a pá some no que houver no cenário.
                val meio = Offset(size.width * .5f, size.height * .56f)
                val raio = size.width * (.5f + .04f * sin(4 * PI.toFloat() * t))
                drawCircle(Brush.radialGradient(0f to CLARAO, .45f to CLARAO.copy(alpha = .7f), 1f to CLARAO.copy(alpha = 0f), center = meio, radius = raio), raio, meio)
                drawContent()
                FAISCAS.forEachIndexed { i, (onde, lado) ->
                    val brilho = sin(2 * PI.toFloat() * (t + i / 3f)).coerceAtLeast(0f)
                    desenharFigura(estrela, Offset(onde.x * size.width, onde.y * size.height), size.width * lado * brilho, 40 * t, brilho)
                }
            },
    ) {
        Image(
            pintura(R.drawable.obj_pa), null,
            Modifier.size(LADO).graphicsLayer {
                transformOrigin = TransformOrigin(.5f, .9f)
                rotationZ = balanco()
            },
        )
    }
}
