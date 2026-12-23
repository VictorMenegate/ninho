package com.victormenegate.ninho.widget

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.victormenegate.ninho.MainActivity
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.aviso.Recebido

class WidgetDesenho : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        val versao by Recebido.versao.collectAsState()
        val recebido = remember(versao) { Recebido.ler(context) }
        Box(
            modifier = GlanceModifier.fillMaxSize()
                .cornerRadius(28.dp)
                .background(recebido?.let { Color(it.papel) } ?: Color(0xFFE3EFFF))
                .clickable(actionStartActivity(MainActivity.abrir(context, Rota.DESENHAR))),
            contentAlignment = Alignment.Center,
        ) {
            if (recebido == null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(ImageProvider(R.drawable.filhote), null, GlanceModifier.size(88.dp))
                    Text("Toque para desenhar", style = texto(14))
                }
            } else {
                Image(
                    ImageProvider(recebido.imagem),
                    contentDescription = "Desenho de ${recebido.nome}",
                    modifier = GlanceModifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
                Box(GlanceModifier.fillMaxSize().padding(10.dp), contentAlignment = Alignment.BottomStart) {
                    Text(
                        recebido.nome,
                        GlanceModifier.background(Color(0xE6FFFFFF)).cornerRadius(12.dp).padding(horizontal = 10.dp, vertical = 3.dp),
                        style = texto(12),
                    )
                }
            }
        }
    }

    private fun texto(tamanho: Int) =
        TextStyle(color = ColorProvider(Color(0xFF24304D)), fontSize = tamanho.sp, fontWeight = FontWeight.Medium)
}

class ReceptorDoWidget : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WidgetDesenho()
}
