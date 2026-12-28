package com.victormenegate.ninho.widget

import android.content.Context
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
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.aviso.Recebido
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.retratoDoFilhote
import com.victormenegate.ninho.tela.Creme
import com.victormenegate.ninho.tela.Paleta

class WidgetDesenho : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        val versao by Recebido.versao.collectAsState()
        val versaoDoRetrato by Retrato.versao.collectAsState()
        val recebido = remember(versao) { Recebido.ler(context) }
        val cor = remember(versaoDoRetrato) { Retrato.ler(context)?.corDoOutro }
        ConteudoDesenho(recebido, cor ?: Paleta.ROXO)
    }
}

/** Moldura grossa na [cor] de quem desenha. Tocar no desenho o abre grande, com o responder logo ali. */
@Composable
internal fun ConteudoDesenho(recebido: Recebido.Atual?, cor: Paleta) = Box(
    GlanceModifier.fillMaxSize().redondo(cor.forte.face, 28).padding(7.dp)
        .clickable(abre(if (recebido != null) Rota.DESENHO else Rota.DESENHAR)),
) {
    Box(
        GlanceModifier.fillMaxSize().redondo(recebido?.let { Color(it.papel) } ?: Creme, 22),
        contentAlignment = Alignment.Center,
    ) {
        if (recebido == null) {
            val contexto = LocalContext.current
            val tamanho = LocalSize.current
            val lado = (minOf(tamanho.width, tamanho.height) - 68.dp).coerceIn(48.dp, 180.dp)
            val filhote = remember { retratoDoFilhote(contexto, Animacao.FELIZ, emptyMap(), 320, segurando = "envelope") }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(ImageProvider(filhote), null, GlanceModifier.size(lado))
                Spacer(GlanceModifier.height(2.dp))
                Balao(if (tamanho.width < 170.dp) "Desenha!" else "Desenha pra mim!", cor.forte.face, Color.White, 13)
            }
        } else {
            Image(
                ImageProvider(recebido.imagem),
                contentDescription = "Desenho de ${recebido.nome}",
                // O respiro esconde os cantos retos do papel dentro da moldura redonda.
                modifier = GlanceModifier.fillMaxSize().padding(7.dp),
                contentScale = ContentScale.Fit,
            )
            Box(GlanceModifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.BottomStart) {
                Balao(recebido.nome, cor.forte.face, Color.White, 13)
            }
        }
    }
}

class ReceptorDoWidget : ReceptorDeRetrato() {
    override val glanceAppWidget = WidgetDesenho()
}
