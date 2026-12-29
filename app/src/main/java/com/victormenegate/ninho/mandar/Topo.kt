package com.victormenegate.ninho.mandar

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.pintura

private val OPCOES = listOf(
    Triple(Rota.DESENHAR, "Desenho", R.drawable.obj_lapis),
    Triple(Rota.RECADO, "Recado", R.drawable.obj_envelope),
    Triple(Rota.FOTO, "Foto", R.drawable.obj_camera),
)

/** As telas da aba Mandar. Cada uma segue com a sua rota: avisos, widgets e atalhos a pedem pelo nome. */
val MANDAR: Set<Rota> = OPCOES.map { it.first }.toSet()

/** A partir de quantas vezes mais larga que alta a janela põe a folha e os botões lado a lado. */
const val LARGA = 1.2f

/** O alto das três, no mesmo lugar em todas: ao trocar, só o miolo muda. */
@Composable
fun TopoDeMandar(atual: Rota, trocar: (Rota) -> Unit, aoVoltar: () -> Unit, modifier: Modifier = Modifier) = Row(
    modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).height(56.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
) {
    BotaoRedondo(R.drawable.ic_voltar, "Voltar", aoVoltar)
    for ((rota, nome, figura) in OPCOES) {
        val aqui = rota == atual
        Tecla(
            { if (!aqui) trocar(rota) }, Modifier.weight(1f).fillMaxHeight().semantics { selected = aqui },
            if (aqui) paleta.forte else Papel, RoundedCornerShape(18.dp), altura = 4.dp, presa = aqui,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(pintura(figura), null, Modifier.size(26.dp))
                Text(
                    nome, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false,
                    autoSize = TextAutoSize.StepBased(8.sp, MaterialTheme.typography.labelMedium.fontSize),
                )
            }
        }
    }
}
