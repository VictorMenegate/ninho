package com.victormenegate.ninho.loja

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.casa.Brincadeiras
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.pedidos.Pedido
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.Rosto
import com.victormenegate.ninho.tela.pecas.Tecla
import java.time.LocalDate

/** O que vai na folha do "Ganhar mais": só o que dá ossinho a quem está com o celular. O [pedido] é o que o outro espera. */
@Composable
fun GanharMais(s: Sessao.Juntos, filhote: Filhote, contrato: Contrato, agora: Long, hoje: LocalDate, pedido: Pedido?, abrir: (Rota) -> Unit) {
    if (pedido != null) Tecla(
        { abrir(Rota.PEDIDOS) }, Modifier.fillMaxWidth(),
        Tom(s.corDoOutro.macio, s.corDoOutro.forte.face, s.corDoOutro.tinta),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Rosto(s.outroNome, s.corDoOutro)
            Column(Modifier.weight(1f)) {
                Text("${s.outroNome} pediu", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                Text(pedido.titulo, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Etiqueta("+${pedido.ossinhos}", cor = Color.White, icone = R.drawable.obj_ossinho)
        }
    }
    Brincadeiras(filhote, contrato, agora, filhote.temTesouro(hoje), paraGanhar = true, abrir)
}
