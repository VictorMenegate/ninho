package com.victormenegate.ninho.filhote.casa

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import kotlin.math.PI
import kotlin.math.sin

/** Onde piscam as faíscas em volta da pá, em frações do quadro dela, e o tamanho de cada uma. */
private val FAISCAS = listOf(Offset(.2f, .3f) to .24f, Offset(.84f, .5f) to .2f, Offset(.7f, .08f) to .16f)

private val CLARAO = Color(0xFFFFF6D2)
private val LADO = 84.dp

/** Uma pazinha fincada no chão da casa: há tesouro esperando. */
@Composable
fun SinalDoTesouro(aoTocar: () -> Unit, modifier: Modifier = Modifier) {
    val estrela = painterResource(R.drawable.obj_estrela)
    val t by rememberInfiniteTransition(label = "faíscas").animateFloat(0f, 1f, infiniteRepeatable(tween(2_600, easing = LinearEasing)), label = "faíscas")
    val balanco = lembrarBalanco(true)
    Box(
        modifier.size(LADO)
            .semantics { contentDescription = "Tesouro do dia" }
            .clickable(null, null, onClickLabel = "Procurar", role = Role.Button, onClick = aoTocar)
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
            painterResource(R.drawable.obj_pa), null,
            Modifier.size(LADO).graphicsLayer {
                transformOrigin = TransformOrigin(.5f, .9f)
                rotationZ = balanco()
            },
        )
    }
}
