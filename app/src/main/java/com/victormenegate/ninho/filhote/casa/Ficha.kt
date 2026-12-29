package com.victormenegate.ninho.filhote.casa

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Abre
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Necessidade
import com.victormenegate.ninho.filhote.abreNo
import com.victormenegate.ninho.filhote.arte.imagemDoTruque
import com.victormenegate.ninho.filhote.proximosNiveis
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.Cartao
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.figura
import com.victormenegate.ninho.tela.pecas.pintura

private val CUIDADOS = listOf(
    Necessidade.BARRIGA to "Comer", Necessidade.BANHO to "Banho", Necessidade.ENERGIA to "Dormir", Necessidade.CARINHO to "Carinho",
)

/** O que abre no cartão do nível: o que vem nos próximos, os quatro medidores, cada um com o seu cuidado, os dias cuidados e os ajustes. */
@Composable
fun Ficha(
    filhote: Filhote,
    contrato: Contrato,
    quanto: Map<Necessidade, Int>,
    diasCuidados: Int,
    aoCuidar: (Necessidade) -> Unit,
    aoAjustar: () -> Unit,
) = Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(18.dp)) {
    val calmo = Tom(paleta.fundo, paleta.macio, paleta.tinta)
    val nivel = filhote.nivel(contrato)
    val (juntou, pede) = filhote.caminho(contrato)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Nivel(nivel)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Nível $nivel", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Text("$juntou de $pede", style = MaterialTheme.typography.labelMedium, color = paleta.tintaFraca)
                }
                Progresso(filhote.progresso(contrato), Modifier.fillMaxWidth().height(12.dp))
            }
        }
        ProximosNiveis(nivel, filhote.vestindo, contrato)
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

/** O que vem pela frente, do mais perto ao mais longe. */
@Composable
private fun ProximosNiveis(nivel: Int, vestindo: Map<Lugar, String>, contrato: Contrato) = LazyRow(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(paleta.fundo),
    contentPadding = PaddingValues(8.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
) {
    items(contrato.proximosNiveis(nivel), { it }) { n ->
        val abre = remember(n) { contrato.abreNo(n) }
        val premio = contrato.nivel.premio(n)
        Column(
            Modifier.clip(RoundedCornerShape(16.dp)).background(Color.White).padding(horizontal = 10.dp, vertical = 8.dp).clearAndSetSemantics {
                contentDescription = "Nível $n: " + (abre.map(Abre::nome) + "$premio ossinhos").joinToString()
            },
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("Nível $n", style = MaterialTheme.typography.labelMedium, color = paleta.tintaFraca)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (a in abre) Traz(a.nome, a.figura(vestindo), a.selo)
                Traz("$premio", pintura(R.drawable.obj_ossinho))
            }
        }
    }
}

private val Abre.nome: String
    get() = when (this) {
        is Abre.UmLugar -> lugar.nome
        is Abre.UmTruque -> truque.nome
        is Abre.UmPresente -> item.nome
        is Abre.NaLoja -> item.nome
    }

/** De onde a roupa vem: sem isso, a que só passa a ser vendida pareceria um presente. */
private val Abre.selo: Int?
    get() = when (this) {
        is Abre.UmPresente -> R.drawable.obj_presente
        is Abre.NaLoja -> R.drawable.obj_sacola
        else -> null
    }

@Composable
private fun Abre.figura(vestindo: Map<Lugar, String>): Painter {
    val contexto = LocalContext.current
    return when (this) {
        is Abre.UmLugar -> pintura(figura(lugar.pecas.last().figura))
        is Abre.UmTruque -> remember(truque, vestindo) { BitmapPainter(imagemDoTruque(contexto, truque.id, vestindo)) }
        is Abre.UmPresente -> pintura(figura(item.figura))
        is Abre.NaLoja -> pintura(figura(item.figura))
    }
}

@Composable
private fun Traz(nome: String, figura: Painter, @DrawableRes selo: Int? = null) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Box(contentAlignment = Alignment.BottomEnd) {
        Image(figura, null, Modifier.size(52.dp))
        if (selo != null) Image(pintura(selo), null, Modifier.offset(6.dp).size(24.dp))
    }
    Text(nome, style = MaterialTheme.typography.labelMedium, maxLines = 1)
}
