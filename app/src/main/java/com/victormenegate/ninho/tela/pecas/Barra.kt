package com.victormenegate.ninho.tela.pecas

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.paleta

private val ABAS = listOf(
    Triple(Rota.CASA, "Casa", R.drawable.obj_pata),
    Triple(Rota.DESENHAR, "Desenhar", R.drawable.obj_lapis),
    Triple(Rota.PEDIDOS, "Pedidos", R.drawable.obj_ossinho),
    Triple(Rota.NOSSO, "Nosso", R.drawable.obj_calendario),
)

/** Fora o recuo dos botões do sistema. */
val ALTURA_DA_BARRA = 84.dp

val Rota.temBarra: Boolean get() = aba && this != Rota.DESENHAR

/** As quatro portas do app. Desenhar abre em tela cheia, então a barra some nela. [pendentes] conta os pedidos à espera. */
@Composable
fun BarraDeBaixo(atual: Rota, abrir: (Rota) -> Unit, modifier: Modifier = Modifier, pendentes: Int = 0) = Row(
    modifier.fillMaxWidth()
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
