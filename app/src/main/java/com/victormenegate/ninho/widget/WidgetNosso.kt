package com.victormenegate.ninho.widget

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.Text
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.datas.porPerto
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.pecas.figuraDe

class WidgetNosso : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        val versao by Retrato.versao.collectAsState()
        val retrato = remember(versao) { Retrato.ler(context) }
        ConteudoNosso(retrato, System.currentTimeMillis())
    }
}

/** Dois brinquedos lado a lado: como o outro está hoje e quanto falta para a próxima data. */
@Composable
internal fun ConteudoNosso(retrato: Retrato?, agora: Long) {
    val contexto = LocalContext.current
    val largo = LocalSize.current.width >= 250.dp
    val humor = retrato?.humorDeHoje(agora)
    val nome = retrato?.outroNome ?: "Amor"
    val hoje = retrato?.hojeEm(agora)
    val data = hoje?.let { dia -> retrato.datas.porPerto(dia).firstOrNull { it.faltam(dia) != null } }
    val faltam = hoje?.let { data?.faltam(it) }

    Row(GlanceModifier.fillMaxSize()) {
        Peca(
            Rota.HUMOR,
            (retrato?.corDoOutro ?: Paleta.ROXO).forte,
            figura = humor?.figura,
            titulo = humor?.nome ?: "?",
            legenda = nome,
            descricao = "$nome, ${humor?.nome ?: "sem humor hoje"}",
            largo = largo,
            modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
        )
        Spacer(GlanceModifier.width(8.dp))
        val titulo = when (faltam) {
            null -> "Marcar"
            0 -> "Hoje!"
            1 -> "1 dia"
            else -> "$faltam dias"
        }
        Peca(
            Rota.NOSSO,
            Mel,
            figura = data?.let { figuraDe(contexto, "obj_" + it.icone) } ?: R.drawable.obj_calendario,
            titulo = titulo,
            legenda = data?.titulo ?: "uma data",
            descricao = data?.let { "${it.titulo}: $titulo" } ?: "Marcar uma data",
            largo = largo,
            modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
        )
    }
}

/** Larga: figura ao lado de duas linhas. Estreita: figura em cima do título. Sem figura, o título faz o papel dela. */
@Composable
private fun Peca(
    rota: Rota,
    tom: Tom,
    @DrawableRes figura: Int?,
    titulo: String,
    legenda: String,
    descricao: String,
    largo: Boolean,
    modifier: GlanceModifier,
) = Box(
    modifier.redondo(tom.quina, 22).padding(bottom = 4.dp).clickable(abre(rota))
        .semantics { contentDescription = descricao },
) {
    Box(GlanceModifier.fillMaxSize().redondo(tom.face, 22).padding(4.dp), contentAlignment = Alignment.Center) {
        val desenho = @Composable { lado: Int ->
            if (figura != null) Image(ImageProvider(figura), null, GlanceModifier.size(lado.dp))
            else Box(GlanceModifier.size(lado.dp).redondo(Color.White, 28), contentAlignment = Alignment.Center) {
                Text("?", style = letra(lado / 2, tom.quina))
            }
        }
        val comTitulo = figura != null
        if (largo) Row(verticalAlignment = Alignment.CenterVertically) {
            desenho(44)
            Spacer(GlanceModifier.width(8.dp))
            Column {
                if (comTitulo) Text(titulo, style = letra(18, tom.texto), maxLines = 1)
                Text(legenda, style = letra(if (comTitulo) 12 else 15, tom.texto), maxLines = 1)
            }
        } else Column(horizontalAlignment = Alignment.CenterHorizontally) {
            desenho(34)
            Text(if (comTitulo) titulo else legenda, style = letra(12, tom.texto), maxLines = 1)
        }
    }
}

class ReceptorDoNosso : ReceptorDeRetrato() {
    override val glanceAppWidget = WidgetNosso()
}
