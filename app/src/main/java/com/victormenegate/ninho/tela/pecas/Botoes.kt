package com.victormenegate.ninho.tela.pecas

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta

/** Superfície de brinquedo: afunda até a quina quando apertada. É a base de tudo que se toca. */
@Composable
fun Tecla(
    aoTocar: () -> Unit,
    modifier: Modifier = Modifier,
    tom: Tom = paleta.forte,
    forma: Shape = RoundedCornerShape(22.dp),
    altura: Dp = 6.dp,
    ligado: Boolean = true,
    /** Fica afundada: aba ou opção escolhida. */
    presa: Boolean = false,
    /** De quem quer saber enquanto o dedo está nela. */
    toque: MutableInteractionSource = remember { MutableInteractionSource() },
    conteudo: @Composable BoxScope.() -> Unit,
) {
    val apertada by toque.collectIsPressedAsState()
    val tremor = LocalHapticFeedback.current
    val desce by animateDpAsState(
        if (apertada || presa) altura - 1.dp else 0.dp,
        spring(dampingRatio = .55f, stiffness = 1400f),
        label = "tecla",
    )
    val cores = if (ligado) tom else tom.apagado()
    Box(
        modifier
            .clip(forma)
            .background(cores.quina)
            .clickable(toque, null, ligado, role = Role.Button) {
                tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
                Sons.noBotao(aoTocar)
            },
        propagateMinConstraints = true,
    ) {
        Box(
            Modifier.offset { androidx.compose.ui.unit.IntOffset(0, desce.roundToPx()) }
                .padding(bottom = altura)
                .clip(forma)
                .background(cores.face)
                .granulado(),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides cores.texto) {
                if (ligado) conteudo() else Box(Modifier.alpha(.7f), Alignment.Center, content = conteudo)
            }
        }
    }
}

/** Opaco de propósito: transparente, o botão desligado pegava a cor do cartão de trás. */
private fun Tom.apagado() = Tom(lerp(face, Color.White, .6f), lerp(quina, Color.White, .6f), if (texto == Color.White) quina else texto)

@Composable
fun BotaoGordo(
    texto: String,
    aoTocar: () -> Unit,
    modifier: Modifier = Modifier,
    tom: Tom = paleta.forte,
    @DrawableRes icone: Int? = null,
    ligado: Boolean = true,
) = Tecla(aoTocar, modifier.defaultMinSize(minHeight = 62.dp), tom, ligado = ligado) {
    Row(
        Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icone != null) Image(pintura(icone), null, Modifier.size(32.dp))
        Text(texto, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Quadrado com desenho e nome embaixo: atividade do filhote, item da loja, humor. */
@Composable
fun BotaoFigura(
    @DrawableRes figura: Int,
    nome: String,
    aoTocar: () -> Unit,
    modifier: Modifier = Modifier,
    tom: Tom = Papel,
    figuraDp: Dp = 52.dp,
    ligado: Boolean = true,
    escolhido: Boolean = false,
    /** O que o leitor de tela diz depois do nome, quando o [rodape] conta algo que importa. */
    estado: String? = null,
    rodape: (@Composable () -> Unit)? = null,
) = Tecla(
    aoTocar,
    modifier.semantics {
        contentDescription = nome
        if (escolhido) selected = true
        if (estado != null) stateDescription = estado
    },
    tom, ligado = ligado, presa = escolhido,
) {
    Column(
        Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Image(pintura(figura), null, Modifier.size(figuraDp))
        Text(
            nome,
            style = MaterialTheme.typography.labelMedium,
            autoSize = TextAutoSize.StepBased(8.sp, MaterialTheme.typography.labelMedium.fontSize),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        rodape?.invoke()
    }
}

/** Botão redondo só com figura: voltar, fechar, ajustes. */
@Composable
fun BotaoRedondo(
    @DrawableRes figura: Int,
    descricao: String,
    aoTocar: () -> Unit,
    modifier: Modifier = Modifier,
    tom: Tom = Papel,
    lado: Dp = 52.dp,
    ligado: Boolean = true,
) = Tecla(
    aoTocar,
    modifier.size(width = lado, height = lado + 4.dp).semantics { contentDescription = descricao },
    tom,
    androidx.compose.foundation.shape.CircleShape,
    altura = 4.dp,
    ligado = ligado,
) {
    Image(pintura(figura), null, Modifier.size(lado * .56f))
}

/** Ação discreta, sem fundo. */
@Composable
fun BotaoTexto(texto: String, aoTocar: () -> Unit, modifier: Modifier = Modifier, cor: Color = paleta.forte.quina) = Text(
    texto,
    modifier.clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = aoTocar)
        .defaultMinSize(minHeight = 48.dp).padding(PaddingValues(horizontal = 14.dp, vertical = 13.dp)),
    style = LocalTextStyle.current.merge(MaterialTheme.typography.labelLarge),
    color = cor,
)
