package com.victormenegate.ninho.filhote.casa

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.Necessidade
import com.victormenegate.ninho.humor.Humor
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.Rosto
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.pintura
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * O que ele quer ou sente. Ele não fala: no balão vai só a [figura], cortada quando é um [nao]. A [descricao] é
 * para quem usa o leitor de tela.
 */
data class Ideia(@param:DrawableRes val figura: Int, val descricao: String, val nao: Boolean = false)

fun pedido(n: Necessidade) = Ideia(
    n.figura,
    when (n) {
        Necessidade.BARRIGA -> "Com fome"
        Necessidade.BANHO -> "Quer banho"
        Necessidade.ENERGIA -> "Com sono"
        Necessidade.CARINHO -> "Quer carinho"
    },
)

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
    Acao.PETISCOS -> "jogou petiscos" to R.drawable.obj_biscoito
    Acao.COPINHOS -> "brincou de copinhos" to R.drawable.obj_copo
    Acao.BOLHAS -> "fez bolhas" to R.drawable.obj_bolha
    Acao.DANCA -> "dançou com ele" to R.drawable.obj_nota
    Acao.TESOURO -> "achou o tesouro" to R.drawable.obj_bau
    null -> null
}

/** O desenho de uma ideia, com o corte vermelho no canto quando ela é um não. */
@Composable
private fun FiguraDaIdeia(ideia: Ideia, lado: Dp) = Box(Modifier.size(lado)) {
    Image(pintura(ideia.figura), ideia.descricao, Modifier.fillMaxSize(), alpha = if (ideia.nao) .75f else 1f)
    if (ideia.nao) Image(
        pintura(R.drawable.ic_fechar), null,
        Modifier.align(Alignment.BottomEnd).offset(6.dp, 5.dp).size(lado * .52f)
            .border(2.dp, Color.White, CircleShape).padding(1.dp).background(Coral.face, CircleShape).padding(lado * .11f),
        colorFilter = ColorFilter.tint(Coral.texto),
    )
}

/** Balão de pensamento, com as bolinhas descendo para a cabeça dele, que fica à esquerda ou, com [daDireita], do outro lado. */
@Composable
fun Pensamento(ideia: Ideia, aoTocar: (() -> Unit)?, modifier: Modifier = Modifier, daDireita: Boolean = false) {
    val boia by rememberInfiniteTransition(label = "pensamento").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(1_500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "boia",
    )
    Column(modifier.graphicsLayer { translationY = boia * 3.dp.toPx() }, horizontalAlignment = if (daDireita) Alignment.End else Alignment.Start) {
        val dentro = @Composable { Box(Modifier.padding(horizontal = 13.dp, vertical = 10.dp)) { FiguraDaIdeia(ideia, 42.dp) } }
        if (aoTocar != null) Tecla(aoTocar, tom = Papel, altura = 4.dp) { dentro() }
        else Box(Modifier.clip(RoundedCornerShape(24.dp)).background(Color.White).border(2.dp, paleta.macio, RoundedCornerShape(24.dp))) { dentro() }
        Spacer(
            Modifier.size(30.dp, 26.dp).graphicsLayer { scaleX = if (daDireita) -1f else 1f }.drawBehind {
                drawCircle(Color.White, 7.dp.toPx(), Offset(20.dp.toPx(), 10.dp.toPx()))
                drawCircle(Color.White, 4.dp.toPx(), Offset(8.dp.toPx(), 21.dp.toPx()))
            },
        )
    }
}

/** O mesmo sem as bolinhas, com o bico para baixo, para apontar um lugar no meio do jogo. */
@Composable
fun Balao(ideia: Ideia, modifier: Modifier = Modifier) {
    val cresce = remember { Animatable(.6f) }
    LaunchedEffect(ideia) { cresce.animateTo(1f, spring(dampingRatio = .45f, stiffness = 600f)) }
    Box(
        modifier.graphicsLayer {
            transformOrigin = TransformOrigin(.5f, 1f)
            scaleX = cresce.value
            scaleY = cresce.value
        }.drawBehind {
            val bico = 9.dp.toPx()
            val corpo = Size(size.width, size.height - bico)
            drawRoundRect(Color.White, size = corpo, cornerRadius = CornerRadius(24.dp.toPx()))
            drawPath(
                Path().apply {
                    moveTo(size.width / 2 - bico, corpo.height - 1)
                    lineTo(size.width / 2 + bico, corpo.height - 1)
                    lineTo(size.width / 2, size.height)
                    close()
                },
                Color.White,
            )
        }.padding(start = 13.dp, end = 13.dp, top = 9.dp, bottom = 18.dp),
    ) { FiguraDaIdeia(ideia, 40.dp) }
}

/** Põe a ponta do balão em [ponta], em pixels da tela, e puxa para a esquerda o que passaria da borda. */
fun Modifier.saindoDe(ponta: Offset): Modifier = layout { medivel, limites ->
    val balao = medivel.measure(limites.copy(minWidth = 0, minHeight = 0))
    layout(balao.width, balao.height) {
        balao.place(min(ponta.x.roundToInt(), limites.maxWidth - balao.width - 12.dp.roundToPx()), ponta.y.roundToInt() - balao.height)
    }
}

/** O balão da casa: o que ele traz na boca é pensamento dele; o resto vem de quem fez ou sentiu. [curto] fica só com as figuras. */
@Composable
fun BalaoDaCasa(s: Sessao.Juntos, novidade: Novidade, aoTocar: () -> Unit, modifier: Modifier = Modifier, curto: Boolean = false) = when (novidade) {
    is Novidade.Chegou -> Pensamento(
        if (novidade.recado.foto != null) Ideia(R.drawable.obj_camera, "Trouxe uma foto") else Ideia(R.drawable.obj_envelope, "Trouxe um recado"),
        aoTocar, modifier, daDireita = true,
    )
    is Novidade.Cuidou -> {
        val (fez, figura) = oQueFez(novidade.cuidado.acao) ?: ("" to R.drawable.obj_pata)
        Fala(s.outroNome, s.corDoOutro, "${s.outroNome} $fez", aoTocar, modifier) {
            Image(pintura(figura), null, Modifier.size(42.dp))
            if (!curto) Palavras(fez.replaceFirstChar { it.uppercase() })
        }
    }
    is Novidade.Sente -> Fala(s.outroNome, s.corDoOutro, "${s.outroNome}, ${novidade.humor.nome}", aoTocar, modifier) {
        Image(pintura(novidade.humor.figura), null, Modifier.size(46.dp))
    }
    Novidade.Convida -> Fala(s.meuNome, s.minhaCor, "Contar meu humor", aoTocar, modifier) {
        Box {
            Image(pintura(Humor.FELIZ.figura), null, Modifier.size(46.dp), alpha = .55f)
            Image(
                pintura(R.drawable.ic_mais), null,
                Modifier.align(Alignment.BottomEnd).offset(5.dp, 2.dp).size(22.dp).background(Color.White, CircleShape).padding(3.dp),
            )
        }
        if (!curto) Palavras("Meu humor")
    }
}

/** Balão de uma pessoa, com o rosto dela no canto. */
@Composable
private fun Fala(nome: String, cor: Paleta, descricao: String, aoTocar: () -> Unit, modifier: Modifier, conteudo: @Composable RowScope.() -> Unit) = Box(modifier) {
    Tecla(
        aoTocar,
        Modifier.padding(start = 26.dp, bottom = 10.dp).semantics { contentDescription = descricao },
        Papel, RoundedCornerShape(22.dp, 22.dp, 22.dp, 8.dp), altura = 4.dp,
    ) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(start = 18.dp, end = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = conteudo,
        )
    }
    Rosto(nome, cor, Modifier.align(Alignment.BottomStart).border(3.dp, Color.White, CircleShape), 40.dp)
}

@Composable
private fun Palavras(texto: String) = Text(texto, style = MaterialTheme.typography.labelMedium, color = paleta.tinta, maxLines = 1, softWrap = false)
