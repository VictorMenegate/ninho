package com.victormenegate.ninho.nosso

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.figura

/** Os dois lado a lado, cada um na sua cor. O meu abre o humor; o da outra pessoa, um recado para ela. */
@Composable
internal fun HumoresDeHoje(s: Sessao.Juntos, meu: HumorDoDia?, dele: HumorDoDia?, aoTocarNoMeu: () -> Unit, aoTocarNoDele: () -> Unit) =
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), Arrangement.spacedBy(12.dp)) {
        Cara("Você", meu, s.minhaCor.forte, "Meu humor: ${meu.falado() ?: "contar"}", aoTocarNoMeu) {
            Box(Modifier.size(64.dp).clip(CircleShape).background(Color.White), Alignment.Center) {
                Image(painterResource(R.drawable.ic_mais), null, Modifier.size(34.dp))
            }
            Text("Como está?", style = MaterialTheme.typography.titleMedium)
        }
        val fala = dele.falado()?.let { "${s.outroNome}: $it. " }.orEmpty() + "Mandar recado para ${s.outroNome}"
        Cara(s.outroNome, dele, s.corDoOutro.forte, fala, aoTocarNoDele, carta = true) {
            Image(painterResource(R.drawable.obj_envelope), null, Modifier.size(64.dp))
            Text("Dar um oi", style = MaterialTheme.typography.titleMedium)
        }
    }

private fun HumorDoDia?.falado() = this?.let { it.humor.nome + if (it.frase.isBlank()) "" else ", ${it.frase}" }

/** [carta] põe o envelope no canto: tocar responde. */
@Composable
private fun RowScope.Cara(
    nome: String,
    humor: HumorDoDia?,
    tom: Tom,
    fala: String,
    aoTocar: () -> Unit,
    carta: Boolean = false,
    vazio: @Composable () -> Unit,
) = Tecla(aoTocar, Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = fala }, tom) {
    // O nome fica no alto: com frase só de um lado, os dois continuam alinhados.
    Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(nome, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Column(
            Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            if (humor == null) vazio() else {
                Image(painterResource(humor.humor.figura), null, Modifier.size(84.dp))
                Text(humor.humor.nome, style = MaterialTheme.typography.titleMedium)
                if (humor.frase.isNotBlank()) Text(
                    "“${humor.frase}”", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                    maxLines = 3, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    if (carta && humor != null) Image(
        painterResource(R.drawable.obj_envelope), null, Modifier.align(Alignment.TopEnd).padding(10.dp).size(28.dp),
    )
}
