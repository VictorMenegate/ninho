package com.victormenegate.ninho.filhote.casa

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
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
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.datas.Data
import com.victormenegate.ninho.desenho.Desenho
import com.victormenegate.ninho.desenho.Folha
import com.victormenegate.ninho.tela.Creme
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.Rosto
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.figura
import com.victormenegate.ninho.tela.pecas.pintura
import java.time.LocalDate

/**
 * Pendurado por um barbante que desce do alto da tela: assim serve na sala, na praia e na neve.
 * Balança de leve, cada um no seu [ritmoMs].
 */
@Composable
fun Pendurado(barbante: Dp, largura: Dp, ritmoMs: Int, modifier: Modifier = Modifier, conteudo: @Composable () -> Unit) {
    val balanco by rememberInfiniteTransition(label = "pendurado").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(ritmoMs, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "balanco",
    )
    Column(
        modifier.width(largura)
            .graphicsLayer { transformOrigin = TransformOrigin(.5f, 0f); rotationZ = balanco }
            .drawBehind {
                val no = Offset(size.width / 2, barbante.toPx() - 20.dp.toPx())
                val fio = Path().apply {
                    moveTo(no.x, 0f); lineTo(no.x, no.y)
                    moveTo(size.width * .2f, barbante.toPx() + 6.dp.toPx())
                    lineTo(no.x, no.y)
                    lineTo(size.width * .8f, barbante.toPx() + 6.dp.toPx())
                }
                drawPath(fio, Mel.quina, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(Mel.face, 5.dp.toPx(), no)
            }
            .padding(top = barbante),
    ) { conteudo() }
}

/** O último desenho do outro; sem nenhum, um papel em branco com um lápis. */
@Composable
fun PortaRetrato(desenho: Desenho?, nome: String, cor: Paleta, aoTocar: () -> Unit, modifier: Modifier = Modifier) = Box(modifier) {
    Tecla(
        aoTocar,
        Modifier.semantics { contentDescription = if (desenho == null) "Desenhar" else "Desenho de $nome" },
        Mel, RoundedCornerShape(20.dp),
    ) {
        val dentro = Modifier.fillMaxWidth().aspectRatio(1f).padding(9.dp).clip(RoundedCornerShape(12.dp))
        // Camada própria: balançando, a placa repete a imagem pronta em vez de pintar cada traço de novo a cada quadro.
        if (desenho != null) Folha(desenho, dentro.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen })
        else Box(dentro.background(Creme), Alignment.Center) {
            Image(pintura(R.drawable.obj_lapis), null, Modifier.size(50.dp))
        }
    }
    if (desenho != null) Rosto(
        nome, cor,
        Modifier.align(Alignment.BottomEnd).offset(8.dp, 4.dp).border(3.dp, Color.White, CircleShape), 32.dp,
    )
}

/** Quantos dias faltam para a data mais perto. [apertado] encolhe a conta e deixa o nome em uma linha, para caber em tela baixa. */
@Composable
fun Calendario(data: Data?, hoje: LocalDate, aoTocar: () -> Unit, modifier: Modifier = Modifier, apertado: Boolean = false) {
    val faltam = data?.faltam(hoje)
    val linhas = if (apertado) 1 else 2
    val conta = when (faltam) {
        null -> "Marcar uma data"
        0 -> "${data.titulo}, é hoje"
        1 -> "${data.titulo}, falta 1 dia"
        else -> "${data.titulo}, faltam $faltam dias"
    }
    Box(modifier) {
        Tecla(aoTocar, Modifier.fillMaxWidth().semantics { contentDescription = conta }, Papel, RoundedCornerShape(20.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    Modifier.fillMaxWidth().height(if (apertado) 18.dp else 24.dp).background(paleta.forte.face),
                    horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) { repeat(2) { Box(Modifier.size(9.dp).clip(CircleShape).background(paleta.forte.quina)) } }
                Column(
                    Modifier.fillMaxWidth().height(if (apertado) 60.dp else 86.dp).padding(horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    // Embaixo do número grande sobra o respiro da própria letra.
                    verticalArrangement = Arrangement.spacedBy(if (data != null) (-8).dp else 0.dp, Alignment.CenterVertically),
                ) {
                    when (faltam) {
                        null -> {
                            Image(pintura(R.drawable.ic_mais), null, Modifier.size(34.dp))
                            if (!apertado) Text("Marcar", style = MaterialTheme.typography.labelMedium, color = paleta.tinta)
                        }
                        0 -> {
                            Text("É hoje!", style = MaterialTheme.typography.titleMedium, color = paleta.forte.quina)
                            Titulo(data.titulo, linhas)
                        }
                        else -> {
                            val numero = if (apertado) MaterialTheme.typography.headlineSmall.copy(lineHeight = 28.sp)
                            else MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp, lineHeight = 34.sp)
                            // Um texto só: com três algarismos e letra grande, o número e a palavra encolhem juntos.
                            Text(
                                buildAnnotatedString {
                                    append("$faltam ")
                                    withStyle(MaterialTheme.typography.labelMedium.toSpanStyle().copy(paleta.tintaFraca, .5.em)) { append(dias(faltam)) }
                                },
                                style = numero, color = paleta.tinta, maxLines = 1, softWrap = false,
                                autoSize = TextAutoSize.StepBased(12.sp, numero.fontSize),
                            )
                            Titulo(data.titulo, linhas)
                        }
                    }
                }
            }
        }
        if (data != null) Image(
            pintura(figura("obj_" + data.icone)), null,
            Modifier.align(Alignment.TopEnd).offset(12.dp, (-12).dp).size(42.dp).graphicsLayer { rotationZ = 10f },
        )
    }
}

private fun dias(quantos: Int) = if (quantos == 1) "dia" else "dias"

@Composable
private fun Titulo(texto: String, linhas: Int) = Text(
    texto,
    style = MaterialTheme.typography.labelMedium, color = paleta.tinta,
    textAlign = TextAlign.Center, maxLines = linhas, overflow = TextOverflow.Ellipsis,
    autoSize = TextAutoSize.StepBased(9.sp, MaterialTheme.typography.labelMedium.fontSize),
)
