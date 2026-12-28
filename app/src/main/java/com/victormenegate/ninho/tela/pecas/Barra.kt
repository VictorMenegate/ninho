package com.victormenegate.ninho.tela.pecas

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.datas.Epoca
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.paleta
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private val ABAS = listOf(
    Triple(Rota.CASA, "Casa", R.drawable.obj_pata),
    Triple(Rota.DESENHAR, "Mandar", R.drawable.obj_aviao),
    Triple(Rota.PEDIDOS, "Pedidos", R.drawable.obj_lista),
    Triple(Rota.NOSSO, "Nosso", R.drawable.obj_calendario),
)

/** Fora o recuo dos botões do sistema. */
val ALTURA_DA_BARRA = 84.dp

val Rota.temBarra: Boolean get() = aba && this != Rota.DESENHAR

/**
 * As quatro portas do app. Mandar abre em tela cheia, então a barra some nela. [pendentes] conta os pedidos à espera.
 * Numa [epoca] de festa, luzinhas correm pela beirada de cima.
 */
@Composable
fun BarraDeBaixo(atual: Rota, abrir: (Rota) -> Unit, modifier: Modifier = Modifier, pendentes: Int = 0, epoca: Epoca? = null) = Box(modifier) {
    Abas(atual, abrir, pendentes)
    if (epoca != null) Luzinhas(epoca.luzes, Modifier.fillMaxWidth().height(20.dp))
}

@Composable
private fun Abas(atual: Rota, abrir: (Rota) -> Unit, pendentes: Int) = Row(
    Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
        .background(Color.White)
        .navigationBarsPadding()
        .height(ALTURA_DA_BARRA)
        .padding(horizontal = 10.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
) {
    for ((rota, nome, figura) in ABAS) {
        val aqui = rota == atual
        val escala by animateFloatAsState(
            if (aqui) 1.12f else 1f,
            spring(dampingRatio = .45f),
            label = "aba",
        )
        val esperam = if (rota == Rota.PEDIDOS) pendentes else 0
        Column(
            Modifier.weight(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(if (aqui) paleta.macio else Color.Transparent)
                .selectable(aqui, role = Role.Tab) { abrir(rota) }
                .semantics { if (esperam > 0) stateDescription = "$esperam para você" }
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box {
                Image(pintura(figura), null, Modifier.size(34.dp).scale(escala))
                if (esperam > 0) Bolinha(esperam, Modifier.align(Alignment.TopEnd).offset(x = 10.dp, y = (-4).dp))
            }
            Text(
                nome, style = MaterialTheme.typography.labelMedium, color = if (aqui) paleta.tinta else paleta.tintaFraca,
                autoSize = TextAutoSize.StepBased(8.sp, MaterialTheme.typography.labelMedium.fontSize), maxLines = 1, softWrap = false,
            )
        }
    }
}

private val FIO_DE_LUZ = Color(0xFF3F7A56)

/** Um fio de lâmpadas coloridas preso na beirada, acendendo uma sim, uma não. */
@Composable
private fun Luzinhas(cores: List<Color>, modifier: Modifier) {
    val pisca by rememberInfiniteTransition(label = "luzinhas")
        .animateFloat(0f, 2 * PI.toFloat(), infiniteRepeatable(tween(2_800, easing = LinearEasing)), label = "pisca")
    Spacer(modifier.graphicsLayer().drawBehind {
        // Entre uma quina arredondada e a outra.
        val canto = 24.dp.toPx()
        val vaos = ((size.width - 2 * canto) / 30.dp.toPx()).roundToInt()
        val vao = (size.width - 2 * canto) / vaos
        val prende = 2.dp.toPx()
        val fio = Path().apply {
            moveTo(canto, prende)
            for (i in 0 until vaos) quadraticTo(canto + vao * (i + .5f), prende + 11.dp.toPx(), canto + vao * (i + 1), prende)
        }
        drawPath(fio, FIO_DE_LUZ, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
        for (i in 0 until vaos) {
            val meio = Offset(canto + vao * (i + .5f), prende + 8.5.dp.toPx())
            val cor = cores[i % cores.size]
            val acesa = .5f + .5f * sin(pisca + i * PI.toFloat())
            drawCircle(cor, 7.5.dp.toPx(), meio, .28f * acesa)
            drawCircle(cor, 3.6.dp.toPx(), meio)
            drawCircle(Color.White, 1.3.dp.toPx(), meio - Offset(1.1.dp.toPx(), 1.1.dp.toPx()), .5f + .5f * acesa)
        }
    })
}

/** Conta o que espera a pessoa. O contorno branco a separa da figura de trás. */
@Composable
private fun Bolinha(quantos: Int, modifier: Modifier) = Text(
    if (quantos > 9) "9+" else "$quantos",
    modifier.clearAndSetSemantics {}
        .border(2.dp, Color.White, CircleShape).padding(2.dp)
        .background(Coral.face, CircleShape)
        .defaultMinSize(18.dp, 18.dp).padding(horizontal = 4.dp),
    style = MaterialTheme.typography.labelSmall, color = Coral.texto, textAlign = TextAlign.Center,
)
