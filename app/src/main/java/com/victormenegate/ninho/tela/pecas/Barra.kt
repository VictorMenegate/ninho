package com.victormenegate.ninho.tela.pecas

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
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

/** As quatro portas do app. Desenhar abre em tela cheia, então a barra some nela. */
@Composable
fun BarraDeBaixo(atual: Rota, abrir: (Rota) -> Unit, modifier: Modifier = Modifier) = Row(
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
        val escala by androidx.compose.animation.core.animateFloatAsState(
            if (aqui) 1.12f else 1f,
            androidx.compose.animation.core.spring(dampingRatio = .45f),
            label = "aba",
        )
        Column(
            Modifier.weight(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(if (aqui) paleta.macio else Color.Transparent)
                .selectable(aqui, role = Role.Tab) { abrir(rota) }
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(painterResource(figura), null, Modifier.size(34.dp).scale(escala))
            Text(nome, style = MaterialTheme.typography.labelMedium, color = if (aqui) paleta.tinta else paleta.tintaFraca, maxLines = 1)
        }
    }
}
