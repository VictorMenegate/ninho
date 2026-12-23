package com.victormenegate.ninho.ajustes

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.victormenegate.ninho.R
import com.victormenegate.ninho.tela.Folha
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.Cartao
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.FolhaDeBaixo
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.widget.ReceptorDoFilhote
import com.victormenegate.ninho.widget.ReceptorDoNosso
import com.victormenegate.ninho.widget.ReceptorDoWidget

enum class WidgetDoApp(val nome: String, @DrawableRes val previa: Int, val receptor: Class<out GlanceAppWidgetReceiver>) {
    DESENHO("Desenho", R.drawable.previa_desenho, ReceptorDoWidget::class.java),
    FILHOTE("Filhote", R.drawable.previa_filhote, ReceptorDoFilhote::class.java),
    NOSSO("Humor e datas", R.drawable.previa_nosso, ReceptorDoNosso::class.java),
}

@Composable
fun FolhaDosWidgets(aparelho: Aparelho, aoFechar: () -> Unit) = FolhaDeBaixo(aoFechar, "Na tela inicial") {
    WidgetsConteudo(aparelho.postos, aparelho.soAMao, aparelho::porWidget)
}

/** Os três como vão ficar: um toque põe. */
@Composable
fun WidgetsConteudo(postos: Set<WidgetDoApp>, soAMao: Boolean, aoPor: (WidgetDoApp) -> Unit) {
    if (soAMao) Cartao(Modifier.fillMaxWidth(), cor = Mel.face, corDoTexto = Mel.texto, recuo = 14.dp) {
        Text("Segure a tela inicial, toque em Widgets e escolha Ninho.", style = MaterialTheme.typography.titleMedium)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Previa(WidgetDoApp.DESENHO, WidgetDoApp.DESENHO in postos, 1f, Modifier.weight(1f), aoPor)
        Previa(WidgetDoApp.FILHOTE, WidgetDoApp.FILHOTE in postos, 1f, Modifier.weight(1f), aoPor)
    }
    Previa(WidgetDoApp.NOSSO, WidgetDoApp.NOSSO in postos, 4f, Modifier.fillMaxWidth(), aoPor)
}

@Composable
private fun Previa(w: WidgetDoApp, posto: Boolean, proporcao: Float, modifier: Modifier, aoPor: (WidgetDoApp) -> Unit) = Tecla(
    { aoPor(w) },
    modifier.semantics {
        contentDescription = "Pôr ${w.nome}"
        stateDescription = if (posto) "Pronto" else "Falta"
    },
    Tom(paleta.fundo, paleta.macio, paleta.tinta),
) {
    Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Image(painterResource(w.previa), null, Modifier.fillMaxWidth().aspectRatio(proporcao))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(w.nome, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            Situacao(if (posto) "Pronto" else "Pôr", posto)
        }
    }
}

/** Verde é o que já está feito; mel é o que um toque resolve. */
@Composable
internal fun Situacao(texto: String, feito: Boolean) =
    (if (feito) Folha else Mel).let { Etiqueta(texto, cor = it.face, corDoTexto = it.texto) }
