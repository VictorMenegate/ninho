package com.victormenegate.ninho.filhote.casa

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Necessidade
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.Cartao
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.pintura

private val CUIDADOS = listOf(
    Necessidade.BARRIGA to "Comer", Necessidade.BANHO to "Banho", Necessidade.ENERGIA to "Dormir", Necessidade.CARINHO to "Carinho",
)

/** O que abre no cartão do nível: os quatro medidores, cada um com o seu cuidado, os dias cuidados e os ajustes. */
@Composable
fun Ficha(
    nivel: Int,
    progresso: Float,
    quanto: Map<Necessidade, Int>,
    diasCuidados: Int,
    aoCuidar: (Necessidade) -> Unit,
    aoAjustar: () -> Unit,
) = Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(18.dp)) {
    val calmo = Tom(paleta.fundo, paleta.macio, paleta.tinta)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Nivel(nivel)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Nível $nivel", style = MaterialTheme.typography.titleMedium)
            Progresso(progresso, Modifier.fillMaxWidth().height(12.dp))
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((n, cuidado) in CUIDADOS) Column(
            Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val valor = quanto.getValue(n)
            Anel(
                n, valor,
                Modifier.fillMaxWidth().aspectRatio(1f).clip(CircleShape)
                    .clickable(null, null, onClickLabel = cuidado) { Sons.noBotao { aoCuidar(n) } }
                    .padding(3.dp).semantics { contentDescription = "${n.nome}, $valor de 100" },
            )
            Tecla({ aoCuidar(n) }, Modifier.fillMaxWidth().height(52.dp), if (valor < POUCO) paleta.forte else calmo) {
                val letra = MaterialTheme.typography.labelLarge
                Text(cuidado, Modifier.padding(horizontal = 4.dp), style = letra, autoSize = TextAutoSize.StepBased(8.sp, letra.fontSize), maxLines = 1, softWrap = false)
            }
        }
    }
    Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Cartao(Modifier.weight(1f).fillMaxHeight(), cor = paleta.fundo, forma = RoundedCornerShape(22.dp), recuo = 12.dp) {
            Row(Modifier.heightIn(min = 36.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(pintura(R.drawable.obj_pata), null, Modifier.size(32.dp))
                Text(contar(diasCuidados, "dia cuidado", "dias cuidados"), style = MaterialTheme.typography.labelLarge)
            }
        }
        Tecla(aoAjustar, Modifier.fillMaxHeight(), calmo) {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(pintura(R.drawable.obj_engrenagem), null, Modifier.size(32.dp))
                Text("Ajustes", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
