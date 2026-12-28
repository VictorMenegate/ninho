package com.victormenegate.ninho.filhote.casa

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.pintura

/** "1 dia", "2 dias": o que o leitor de tela diz. */
fun contar(quantos: Int, um: String, varios: String): String = "$quantos " + if (quantos == 1) um else varios

/** Quanto falta, com o número preso ao "min" quando a linha quebra. */
fun minutos(ms: Long): String = "${(ms + 59_999) / 60_000}\u00A0min"

/** Plaquinha chata é só para ler; com quina embaixo, dá para tocar. */
@Composable
fun Topo(
    nome: String,
    nivel: Int,
    progresso: Float,
    ossinhos: Int,
    sequencia: Int,
    /** Alguém já cuidou dele hoje. */
    acesa: Boolean,
    festa: Festa,
    abrir: (Rota) -> Unit,
    aoTocarNoFogo: () -> Unit,
    modifier: Modifier = Modifier,
) = Row(
    modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(7.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Row(
        Modifier.weight(1f).height(48.dp).clip(CircleShape).background(Color.White).padding(horizontal = 5.dp)
            .clearAndSetSemantics { contentDescription = "$nome, nível $nivel" },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.alvoDaFesta(festa, AlvoDaFesta.NIVEL).size(38.dp).clip(CircleShape).background(Mel.face),
            contentAlignment = Alignment.Center,
        ) { Text("$nivel", style = MaterialTheme.typography.titleMedium, color = Mel.texto) }
        Column(Modifier.weight(1f).padding(end = 9.dp)) {
            val letra = MaterialTheme.typography.labelLarge
            Text(
                nome, style = letra, color = paleta.tinta, autoSize = TextAutoSize.StepBased(10.sp, letra.fontSize),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Progresso(progresso, Modifier.fillMaxWidth().padding(bottom = 3.dp).height(8.dp))
        }
    }
    if (sequencia > 0) Contador(
        R.drawable.obj_fogo, sequencia, contar(sequencia, "dia seguido", "dias seguidos") + if (acesa) "" else ", falta hoje",
        aoTocarNoFogo, forca = if (acesa) 1f else .4f,
    )
    val contados by animateIntAsState(ossinhos, spring(stiffness = 120f), label = "ossinhos")
    Contador(
        R.drawable.obj_ossinho, contados, contar(ossinhos, "ossinho", "ossinhos") + ", abrir a loja",
        { abrir(Rota.LOJA) }, Modifier.alvoDaFesta(festa, AlvoDaFesta.OSSINHOS),
    )
    BotaoRedondo(R.drawable.obj_engrenagem, "Ajustes", { abrir(Rota.AJUSTES) }, lado = 48.dp)
}

@Composable
private fun Contador(
    @DrawableRes figura: Int,
    quanto: Int,
    descricao: String,
    aoTocar: () -> Unit,
    modifier: Modifier = Modifier,
    forca: Float = 1f,
) = Tecla(aoTocar, modifier.height(52.dp).semantics { contentDescription = descricao }, Papel, CircleShape, altura = 4.dp) {
    Row(
        Modifier.fillMaxHeight().padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(pintura(figura), null, Modifier.size(26.dp).alpha(forca))
        Text("$quanto", style = MaterialTheme.typography.labelLarge, color = paleta.tinta, maxLines = 1)
    }
}

@Composable
private fun Progresso(quanto: Float, modifier: Modifier) {
    val cheio by animateFloatAsState(quanto, spring(dampingRatio = .7f, stiffness = 200f), label = "progresso")
    val trilho = paleta.macio
    val cor = paleta.forte.face
    Spacer(
        modifier.drawBehind {
            val canto = CornerRadius(size.height / 2)
            drawRoundRect(trilho, cornerRadius = canto)
            // Nunca menor que a própria altura, para a ponta continuar redonda.
            if (cheio > 0) drawRoundRect(cor, size = Size((size.width * cheio.coerceAtMost(1f)).coerceAtLeast(size.height), size.height), cornerRadius = canto)
        },
    )
}
