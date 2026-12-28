package com.victormenegate.ninho.filhote.casa

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.Necessidade
import com.victormenegate.ninho.humor.Humor
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.Rosto
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.pintura
import kotlin.math.min
import kotlin.math.roundToInt

/** O que ele está pensando ou dizendo. */
data class Fala(val texto: String, @DrawableRes val figura: Int? = null)

fun pedido(n: Necessidade) = Fala(
    when (n) {
        Necessidade.BARRIGA -> "Tô com fome"
        Necessidade.BANHO -> "Quero banho"
        Necessidade.ENERGIA -> "Tô com sono"
        Necessidade.CARINHO -> "Quero carinho"
    },
    n.figura,
)

/** O que ele diz do foguinho: [dias] seguidos, e se o de hoje já conta. */
fun falaDosDias(dias: Int, acesa: Boolean) = when {
    !acesa -> "Cuida de mim hoje?"
    dias == 1 -> "1 dia! Amanhã tem mais"
    else -> "$dias dias seguidos!"
}

/** "Beto deu banho", para o que o outro fez por ele há pouco. */
fun oQueFez(acao: String): Pair<String, Int>? = when (Acao.entries.firstOrNull { it.id == acao }) {
    Acao.CARINHO -> "fez carinho" to R.drawable.obj_coracao
    Acao.COMER -> "deu comida" to R.drawable.obj_tigela
    Acao.BANHO -> "deu banho" to R.drawable.obj_esponja
    Acao.DORMIR -> "pôs para dormir" to R.drawable.obj_lua
    Acao.BOLINHA -> "jogou bolinha" to R.drawable.obj_bolinha
    Acao.CABO -> "brincou de cabo" to R.drawable.obj_corda
    Acao.PASSEIO -> "foi passear" to R.drawable.obj_coleira
    Acao.TRUQUE -> "treinou truques" to R.drawable.obj_estrela
    Acao.ESCONDE -> "brincou de esconde" to R.drawable.obj_esconde
    Acao.TESOURO -> "achou o tesouro" to R.drawable.obj_bau
    null -> null
}

/**
 * Balão de pensamento, com as bolinhas descendo para a cabeça dele, à esquerda. [curto] mostra só a figura,
 * se houver; o texto quebra de linha em [largura].
 */
@Composable
fun Pensamento(fala: Fala, aoTocar: (() -> Unit)?, modifier: Modifier = Modifier, curto: Boolean = false, largura: Dp = 170.dp) {
    val boia by rememberInfiniteTransition(label = "pensamento").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(1_500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "boia",
    )
    Column(modifier.graphicsLayer { translationY = boia * 3.dp.toPx() }) {
        val dentro = @Composable {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (fala.figura != null) Image(pintura(fala.figura), fala.texto.takeIf { curto }, Modifier.size(32.dp))
                if (fala.figura == null || !curto) Text(
                    fala.texto, Modifier.widthIn(max = largura), style = MaterialTheme.typography.labelLarge, color = paleta.tinta,
                    // Em duas linhas, a sobra se divide: encostado na esquerda, o balão parecia torto.
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (aoTocar != null) Tecla(aoTocar, tom = Papel, altura = 4.dp) { dentro() }
        else Box(Modifier.clip(RoundedCornerShape(22.dp)).background(Color.White)) { dentro() }
        Spacer(
            Modifier.size(30.dp, 26.dp).drawBehind {
                drawCircle(Color.White, 7.dp.toPx(), Offset(20.dp.toPx(), 10.dp.toPx()))
                drawCircle(Color.White, 4.dp.toPx(), Offset(8.dp.toPx(), 21.dp.toPx()))
            },
        )
    }
}

/** Põe a ponta do balão em [ponta], em pixels da tela, e puxa para a esquerda o que passaria da borda. */
fun Modifier.saindoDe(ponta: Offset): Modifier = layout { medivel, limites ->
    val balao = medivel.measure(limites.copy(minWidth = 0, minHeight = 0))
    layout(balao.width, balao.height) {
        balao.place(min(ponta.x.roundToInt(), limites.maxWidth - balao.width - 12.dp.roundToPx()), ponta.y.roundToInt() - balao.height)
    }
}

/** O humor de hoje do outro. Se eu ainda não contei o meu, o mesmo balão convida. [curto] fica sem as palavras. */
@Composable
fun HumorDeHoje(s: Sessao.Juntos, doOutro: Humor?, conteiMeu: Boolean, aoTocar: () -> Unit, modifier: Modifier = Modifier, curto: Boolean = false) {
    val convite = doOutro == null && !conteiMeu
    val conta = when {
        doOutro != null -> "${s.outroNome}, ${doOutro.nome}" + if (conteiMeu) "" else ". E você?"
        convite -> "Contar meu humor"
        else -> "${s.outroNome} ainda não contou o humor"
    }
    Box(modifier) {
        Tecla(
            aoTocar,
            Modifier.padding(start = 26.dp, bottom = 10.dp).semantics { contentDescription = conta },
            Papel, RoundedCornerShape(22.dp, 22.dp, 22.dp, 8.dp), altura = 4.dp,
        ) {
            Row(
                Modifier.padding(start = 18.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (doOutro != null) Image(pintura(doOutro.figura), null, Modifier.size(46.dp))
                if (convite) Image(pintura(R.drawable.ic_mais), null, Modifier.padding(vertical = 9.dp).size(22.dp))
                if (!convite && doOutro == null) Reticencias(s.corDoOutro)
                if (convite && !curto) Text("Meu humor", style = MaterialTheme.typography.labelMedium, color = paleta.tinta)
                if (doOutro != null && !conteiMeu && !curto) Text("E você?", style = MaterialTheme.typography.labelMedium, color = paleta.forte.quina)
            }
        }
        Rosto(
            if (convite) s.meuNome else s.outroNome, if (convite) s.minhaCor else s.corDoOutro,
            Modifier.align(Alignment.BottomStart).border(3.dp, Color.White, CircleShape), 40.dp,
        )
    }
}

@Composable
private fun Reticencias(cor: Paleta) = Spacer(
    Modifier.offset(x = 4.dp).size(44.dp, 40.dp).drawBehind {
        repeat(3) { drawCircle(cor.macio, 4.dp.toPx(), Offset((10 + it * 12).dp.toPx(), center.y)) }
    },
)
