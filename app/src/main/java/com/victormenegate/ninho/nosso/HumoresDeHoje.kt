package com.victormenegate.ninho.nosso

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.humor.HumorDoDia
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.pecas.Cartao
import com.victormenegate.ninho.tela.pecas.Tecla

/** Os dois lado a lado, cada um na sua cor. Tocar no meu abre o humor. */
@Composable
internal fun HumoresDeHoje(s: Sessao.Juntos, meu: HumorDoDia?, dele: HumorDoDia?, aoTocarNoMeu: () -> Unit) =
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), Arrangement.spacedBy(12.dp)) {
        Tecla(
            aoTocarNoMeu,
            Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = "Meu humor" },
            s.minhaCor.forte,
        ) { Cara("Você", meu, vazio = "Como está?", mais = true) }
        Cartao(Modifier.weight(1f).fillMaxHeight(), s.corDoOutro.forte.face, Color.White, s.corDoOutro.forte.quina, recuo = 0.dp) {
            Cara(s.outroNome, dele, vazio = "Ainda nada", mais = false)
        }
    }

@Composable
private fun Cara(nome: String, humor: HumorDoDia?, vazio: String, mais: Boolean) = Column(
    Modifier.fillMaxWidth().fillMaxHeight().padding(horizontal = 10.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
) {
    Text(nome, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    if (humor != null) {
        Image(painterResource(humor.humor.figura), null, Modifier.size(84.dp))
    } else {
        Box(Modifier.padding(6.dp).size(72.dp).clip(CircleShape).background(Color.White.copy(alpha = if (mais) 1f else .25f)), Alignment.Center) {
            if (mais) Image(painterResource(R.drawable.ic_mais), null, Modifier.size(40.dp))
            else Text("?", style = MaterialTheme.typography.displaySmall)
        }
    }
    Text(humor?.humor?.nome ?: vazio, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    if (!humor?.frase.isNullOrBlank()) {
        Text("“${humor.frase}”", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}
