package com.victormenegate.ninho.ajustes

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.tela.Folha
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.pintura

/** O cartão inteiro é a chave: um toque em qualquer lugar liga ou desliga. */
@Composable
private fun CartaoDeChave(
    nome: String, ligada: Boolean, aoLigar: (Boolean) -> Unit, embaixo: String? = null, figura: @Composable () -> Unit,
) = Tecla(
    { aoLigar(!ligada) },
    Modifier.fillMaxWidth().semantics {
        contentDescription = listOfNotNull(nome, embaixo).joinToString(", ")
        role = Role.Switch
        toggleableState = ToggleableState(ligada)
    },
    Papel.copy(texto = paleta.tinta), MaterialTheme.shapes.large,
) {
    Row(
        Modifier.padding(start = 14.dp, end = 18.dp, top = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        figura()
        Column(Modifier.weight(1f)) {
            Text(nome, style = MaterialTheme.typography.titleMedium)
            if (embaixo != null) Text(embaixo, style = MaterialTheme.typography.bodyMedium, color = paleta.tintaFraca)
        }
        Chave(ligada)
    }
}

@Composable
internal fun CartaoDosSons(ligados: Boolean, mudo: Boolean, aoLigar: (Boolean) -> Unit) =
    // Ligado aqui e calado pelo celular: sem dizer, parece defeito.
    CartaoDeChave("Sons", ligados, aoLigar, "Celular no mudo".takeIf { ligados && mudo }) { AltoFalante(ligados) }

@Composable
internal fun CartaoDaMusica(ligada: Boolean, mudo: Boolean, aoLigar: (Boolean) -> Unit) =
    CartaoDeChave("Música", ligada, aoLigar, "Celular no mudo".takeIf { ligada && mudo }) { Figura(R.drawable.obj_nota, ligada) }

/** Sem permissão para avisar, a chave não mudaria nada: quem chama não a mostra. */
@Composable
internal fun CartaoDosPresos(ligados: Boolean, aoLigar: (Boolean) -> Unit) =
    CartaoDeChave("Pedidos à vista", ligados, aoLigar, "Fixos nos avisos") { Figura(R.drawable.obj_lista, ligados) }

/** Quem liga e desliga é o Android, na tela dele. */
@Composable
internal fun CartaoDaVersao(sozinho: Boolean, aoLigar: () -> Unit) =
    CartaoDeChave("Atualizar sozinho", sozinho, { aoLigar() }) { Figura(R.drawable.obj_presente, sozinho) }

/** Desligada, ela desbota. */
@Composable
private fun Figura(@DrawableRes figura: Int, ligada: Boolean) {
    val alfa by animateFloatAsState(if (ligada) 1f else .45f, label = "figura")
    Box(Modifier.size(64.dp).clip(CircleShape).background(paleta.macio), Alignment.Center) {
        Image(pintura(figura), null, Modifier.size(44.dp), alpha = alfa)
    }
}

@Composable
private fun Chave(ligada: Boolean) {
    val vai by animateFloatAsState(if (ligada) 1f else 0f, spring(dampingRatio = .6f, stiffness = 700f), label = "chave")
    val trilho by animateColorAsState(if (ligada) Folha.face else Papel.quina, label = "trilho")
    Box(
        Modifier.size(width = 72.dp, height = 42.dp).clip(CircleShape).background(trilho).drawBehind {
            val folga = 5.dp.toPx()
            val raio = size.height / 2 - folga
            val meio = Offset(size.height / 2 + (size.width - size.height) * vai, size.height / 2)
            drawCircle(Color.Black.copy(alpha = .16f), raio, meio + Offset(0f, 2.dp.toPx()))
            drawCircle(Color.White, raio, meio)
        },
    )
}

/** As ondas saem da caixa quando liga; desligado, ela fica apagada e com um x. */
@Composable
private fun AltoFalante(ligado: Boolean) {
    val sai by animateFloatAsState(if (ligado) 1f else 0f, spring(dampingRatio = .45f, stiffness = 420f), label = "ondas")
    val cor by animateColorAsState(if (ligado) paleta.forte.face else paleta.tintaFraca, label = "caixa")
    val fundo = paleta.macio
    Canvas(Modifier.size(64.dp)) {
        val l = size.width
        fun ponto(x: Float, y: Float) = Offset(l * x, l * y)
        drawCircle(fundo.copy(alpha = if (ligado) 1f else .5f))
        val caixa = Path().apply {
            moveTo(l * .36f, l * .41f)
            lineTo(l * .5f, l * .29f)
            lineTo(l * .5f, l * .71f)
            lineTo(l * .36f, l * .59f)
            close()
        }
        drawRoundRect(cor, ponto(.2f, .39f), Size(l * .2f, l * .22f), CornerRadius(l * .05f))
        drawPath(caixa, cor)
        // O contorno arredonda as pontas do cone.
        drawPath(caixa, cor, style = Stroke(l * .06f, join = StrokeJoin.Round))
        val traco = Stroke(l * .065f, cap = StrokeCap.Round)
        for ((i, raio) in listOf(.13f, .25f).withIndex()) {
            val alfa = ((sai - i * .25f) / .6f).coerceIn(0f, 1f)
            if (alfa > 0f) (l * raio * (.6f + .4f * sai)).let { r ->
                drawArc(cor, -48f, 96f, false, ponto(.53f, .5f) - Offset(r, r), Size(r * 2, r * 2), alfa, traco)
            }
        }
        val x = (1 - sai * 2).coerceIn(0f, 1f)
        if (x > 0f) for (s in listOf(-1, 1)) {
            val meio = ponto(.7f, .5f)
            val braco = Offset(l * .075f, l * .075f * s) * x
            drawLine(cor, meio - braco, meio + braco, l * .065f, StrokeCap.Round, alpha = x)
        }
    }
}
