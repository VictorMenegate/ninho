package com.victormenegate.ninho.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.datas.epocaEm
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Jeito
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.casa.Ideia
import com.victormenegate.ninho.filhote.ninho.Lar
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.Papel

class WidgetFilhote : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
        val versao by Retrato.versao.collectAsState()
        val retrato = remember(versao) { Retrato.ler(context) }
        ConteudoFilhote(retrato, System.currentTimeMillis())
    }
}

@Composable
internal fun ConteudoFilhote(retrato: Retrato?, agora: Long) {
    val contexto = LocalContext.current
    val tamanho = LocalSize.current
    val ele = retrato?.filhote
    val jeito = ele?.jeito(Contrato.de(contexto), agora)
    val farejou = retrato?.farejou(jeito, agora) == true
    val ideia = if (farejou) FAREJOU else jeito?.let(::ideiaDoJeito) ?: Ideia(R.drawable.obj_pata, "Ver como ele está")
    val cor = retrato?.minhaCor ?: Paleta.AZUL

    val baixo = tamanho.height < 150.dp
    val botao = if (baixo) 40.dp else 48.dp
    val fundo = cena(
        contexto, ele?.lar ?: Lar("sala"), if (farejou) Animacao.FAREJANDO else animacaoNoWidget(jeito ?: Jeito.FELIZ), ele?.vestindo.orEmpty(),
        tamanho.width.value, tamanho.height.value,
        emCima = if (baixo) 6f else 14f,
        embaixo = botao.value + 14,
        epoca = retrato?.let { epocaEm(it.hojeEm(agora)) },
    )

    Box(GlanceModifier.fillMaxSize().clickable(abre(Rota.CASA))) {
        Image(
            ImageProvider(fundo),
            contentDescription = "${ele?.nome ?: "Golden"}. ${ideia.descricao}",
            modifier = GlanceModifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        // Ele não fala: só a figura, no canto, para não tapar a cabeça.
        Box(GlanceModifier.fillMaxSize().padding(if (baixo) 6.dp else 10.dp), contentAlignment = Alignment.TopEnd) {
            Box(GlanceModifier.redondo(Papel.face, if (baixo) 16 else 22).padding(if (baixo) 5.dp else 7.dp)) {
                Image(ImageProvider(ideia.figura), null, GlanceModifier.size(if (baixo) 22.dp else 30.dp))
            }
        }
        Box(GlanceModifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.BottomCenter) {
            val comTexto = tamanho.width >= 200.dp
            Row(GlanceModifier.fillMaxWidth()) {
                val (rota, figura, nome) = oQueElePede(jeito, farejou)
                Botao(rota, Mel, figura, nome, GlanceModifier.defaultWeight(), nome.takeIf { comTexto }, botao)
                Spacer(GlanceModifier.width(8.dp))
                Botao(Rota.CASA, cor.forte, R.drawable.obj_pata, "Brincar", GlanceModifier.defaultWeight(), "Brincar".takeIf { comTexto }, botao)
            }
        }
    }
}

/** Com ele bem, o tesouro do dia ainda enterrado é o que há de mais interessante para contar. */
internal fun Retrato.farejou(jeito: Jeito?, agora: Long): Boolean =
    (jeito == Jeito.FELIZ || jeito == Jeito.BEM) && filhote.temTesouro(hojeEm(agora))

/** O primeiro botão resolve o que o balão diz. Sono e carinho se resolvem na casa. */
internal fun oQueElePede(jeito: Jeito?, farejou: Boolean = false): Triple<Rota, Int, String> = if (farejou) CAVAR else when (jeito) {
    Jeito.SUJO -> Triple(Rota.BANHO, R.drawable.obj_esponja, "Banho")
    Jeito.COM_SONO -> Triple(Rota.CASA, R.drawable.obj_almofada, "Dormir")
    Jeito.CARENTE -> Triple(Rota.CASA, R.drawable.obj_coracao, "Carinho")
    Jeito.FAMINTO, Jeito.BEM, Jeito.FELIZ, null -> Triple(Rota.COMER, R.drawable.obj_racao, "Comida")
}

private val FAREJOU = Ideia(R.drawable.obj_pa, "Farejou um tesouro")
private val CAVAR = Triple(Rota.TESOURO, R.drawable.obj_bau, "Cavar")

class ReceptorDoFilhote : ReceptorDeRetrato() {
    override val glanceAppWidget = WidgetFilhote()
}
