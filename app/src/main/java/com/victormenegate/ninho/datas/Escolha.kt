package com.victormenegate.ninho.datas

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.Tecla

/** Pastilha de um toque dos formulários: fica na cor da pessoa quando escolhida. */
@Composable
fun Escolha(
    texto: String,
    escolhida: Boolean,
    aoTocar: () -> Unit,
    modifier: Modifier = Modifier,
    figura: Int? = null,
    tom: Tom = if (escolhida) paleta.forte else Tom(paleta.fundo, paleta.macio, paleta.tinta),
) = Tecla(
    aoTocar,
    modifier.defaultMinSize(minWidth = 64.dp, minHeight = 52.dp).semantics { selected = escolhida },
    tom,
    altura = 4.dp,
) {
    Row(
        Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (figura != null) Image(painterResource(figura), null, Modifier.size(26.dp))
        Text(texto, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
