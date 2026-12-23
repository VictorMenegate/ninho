package com.victormenegate.ninho.afazeres

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.datas.curto
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import java.time.LocalDate

/** Um toque na linha marca; o lápis edita. O risco anda na cor de quem marcou. [aoMarcar] recebe o meio da bolinha, na raiz. */
@Composable
fun LinhaDoAfazer(
    s: Sessao.Juntos,
    afazer: Afazer,
    hoje: LocalDate,
    aoMarcar: (feito: Boolean, de: Offset) -> Unit,
    aoEditar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cor = s.corDe(afazer.feitoPor ?: s.uid).forte.face
    val risco by animateFloatAsState(if (afazer.feito) 1f else 0f, spring(dampingRatio = 1f, stiffness = 180f), label = "risco")
    val bola by animateFloatAsState(if (afazer.feito) 1f else .97f, spring(dampingRatio = .3f, stiffness = 500f), label = "bola")
    var linhas by remember { mutableStateOf<TextLayoutResult?>(null) }
    val tremor = LocalHapticFeedback.current
    val meio = remember { arrayOf(Offset.Zero) }

    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White).padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f)
                .toggleable(afazer.feito, role = Role.Checkbox) {
                    tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
                    Sons.tocar(if (it) Som.CERTO else Som.TOQUE)
                    aoMarcar(it, meio[0])
                }
                .heightIn(min = 68.dp)
                .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(38.dp).onGloballyPositioned { meio[0] = it.boundsInRoot().center }.graphicsLayer { scaleX = bola; scaleY = bola }.clip(CircleShape)
                    .then(if (afazer.feito) Modifier.background(cor) else Modifier.border(3.dp, paleta.macio, CircleShape)),
                contentAlignment = Alignment.Center,
            ) {
                if (afazer.feito) Image(painterResource(R.drawable.ic_certo), null, Modifier.size(26.dp), colorFilter = ColorFilter.tint(Color.White))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    afazer.texto,
                    Modifier.drawWithContent {
                        drawContent()
                        val t = linhas ?: return@drawWithContent
                        // Uma linha de cada vez, como quem risca no papel.
                        val total = (0 until t.lineCount).sumOf { (t.getLineRight(it) - t.getLineLeft(it)).toDouble() }.toFloat()
                        var falta = total * risco
                        for (i in 0 until t.lineCount) {
                            if (falta <= 0f) break
                            val largura = t.getLineRight(i) - t.getLineLeft(i)
                            val y = (t.getLineTop(i) + t.getLineBottom(i)) / 2
                            val x = t.getLineLeft(i)
                            drawLine(cor, Offset(x, y), Offset(x + minOf(falta, largura), y), 3.dp.toPx(), StrokeCap.Round)
                            falta -= largura
                        }
                    },
                    color = if (afazer.feito) paleta.tintaFraca else paleta.tinta,
                    onTextLayout = { linhas = it },
                )
                val dia = afazer.dia
                if (dia != null && !afazer.feito) {
                    val atrasado = dia.isBefore(hoje)
                    Etiqueta(
                        when (dia) {
                            hoje -> "Hoje"
                            hoje.plusDays(1) -> "Amanhã"
                            else -> dia.curto()
                        },
                        cor = if (atrasado || dia == hoje) Coral.face else paleta.fundo,
                        corDoTexto = if (atrasado || dia == hoje) Color.White else paleta.tinta,
                    )
                }
            }
        }
        BotaoRedondo(R.drawable.obj_lapis, "Editar ${afazer.texto}", aoEditar, lado = 48.dp)
    }
}
