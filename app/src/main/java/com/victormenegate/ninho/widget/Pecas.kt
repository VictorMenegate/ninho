package com.victormenegate.ninho.widget

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ColorFilter
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.victormenegate.ninho.MainActivity
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.aviso.buscarAssimQueDer
import com.victormenegate.ninho.tela.Tom

internal fun letra(tamanho: Int, cor: Color) = TextStyle(
    color = ColorProvider(cor), fontSize = tamanho.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
)

@Composable
internal fun abre(rota: Rota) = actionStartActivity(MainActivity.abrir(LocalContext.current, rota))

/** Canto redondo em qualquer Android: o `cornerRadius` do Glance só vale do 12 em diante. */
internal fun GlanceModifier.redondo(cor: Color, raio: Int) = background(
    ImageProvider(
        when (raio) {
            16 -> R.drawable.forma_16
            18 -> R.drawable.forma_18
            22 -> R.drawable.forma_22
            else -> R.drawable.forma_28
        },
    ),
    colorFilter = ColorFilter.tint(ColorProvider(cor)),
)

/** Pílula colorida com uma frase curta. */
@Composable
internal fun Balao(texto: String, fundo: Color, cor: Color, tamanho: Int = 14) = Box(
    GlanceModifier.redondo(fundo, 16).padding(horizontal = 12.dp, vertical = 4.dp),
    contentAlignment = Alignment.Center,
) { Text(texto, style = letra(tamanho, cor), maxLines = 1) }

/** O botão de brinquedo do app, com a quina embaixo. Sem [rotulo] fica só a figura. */
@Composable
internal fun Botao(
    rota: Rota,
    tom: Tom,
    @DrawableRes figura: Int,
    descricao: String,
    modifier: GlanceModifier,
    rotulo: String? = descricao,
    altura: Dp = 48.dp,
) = Box(
    modifier.redondo(tom.quina, 18).padding(bottom = 4.dp).clickable(abre(rota))
        .semantics { contentDescription = descricao },
) {
    Box(
        GlanceModifier.fillMaxWidth().height(altura).redondo(tom.face, 18),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(ImageProvider(figura), null, GlanceModifier.size(if (rotulo == null) 34.dp else 26.dp))
            if (rotulo != null) {
                Spacer(GlanceModifier.width(5.dp))
                Text(rotulo, style = letra(14, tom.texto), maxLines = 1)
            }
        }
    }
}

/** Ao pôr o widget na tela, busca já: a passada de hora em hora pode demorar. */
abstract class ReceptorDeRetrato : GlanceAppWidgetReceiver() {
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        buscarAssimQueDer(context)
    }
}
