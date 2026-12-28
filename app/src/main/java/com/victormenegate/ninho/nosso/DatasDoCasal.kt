package com.victormenegate.ninho.nosso

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.victormenegate.ninho.datas.Data
import com.victormenegate.ninho.datas.curto
import com.victormenegate.ninho.datas.porExtenso
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.casa.Confete
import com.victormenegate.ninho.humor.hoje
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.Cartao
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.figura
import com.victormenegate.ninho.tela.pecas.pintura
import java.time.LocalDate

/** Quantas vezes ele pula ao abrir a tela. Sem fim, a festa gastaria bateria até fora da vista. */
private const val PULOS = 4

/** A próxima data, grande. No dia tem festa, e tocar nele faz de novo. */
@Composable
internal fun Destaque(data: Data, hoje: LocalDate, aoTocar: () -> Unit) {
    val faltam = data.faltam(hoje) ?: return
    val eHoje = faltam == 0
    val anos = data.anos(hoje)?.let(::emAnos)
    var pulos by remember { mutableIntStateOf(PULOS) }
    var festas by remember { mutableIntStateOf(0) }
    // Uma vez por visita à aba, e nunca na abertura do app.
    LaunchedEffect(eHoje) { if (eHoje && Sons.teveDedo) Sons.tocar(Som.PREMIO, espera = 60_000) }
    Tecla(aoTocar, Modifier.fillMaxWidth(), if (eHoje) Coral else Mel, MaterialTheme.shapes.large) {
        if (!eHoje) Image(pintura(figura("obj_" + data.icone)), null, Modifier.align(Alignment.TopStart).padding(14.dp).size(64.dp))
        else AnimatedVisibility(pulos > 0, Modifier.matchParentSize(), enter = fadeIn(), exit = fadeOut(tween(900))) {
            // Cada festa joga o confete de novo, do alto.
            key(festas) { Confete(Modifier.fillMaxSize(), 24) }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (eHoje) {
                FilhoteAnimado(
                    Animacao.PULO, Modifier.size(140.dp).clickable(null, null, onClickLabel = "Festejar") {
                        pulos = PULOS
                        festas++
                        Sons.tocar(Som.LATIDO, volume = .8f)
                    }, vez = pulos,
                ) { if (pulos > 0) pulos-- }
                Gigante(anos?.plus("!") ?: "Hoje!", 76)
            } else {
                Gigante("$faltam", if (faltam < 100) 136 else 88)
                Text(if (faltam == 1) "dia" else "dias", style = MaterialTheme.typography.headlineSmall)
            }
            Text(
                data.titulo, Modifier.padding(top = 6.dp),
                style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            if (!eHoje) Text(
                listOfNotNull(data.proxima(hoje)!!.porExtenso(hoje), anos).joinToString(", "),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** A linha da Baloo sobra muito em cima e embaixo de um número desse tamanho: a caixa é só a do desenho. */
@Composable
private fun Gigante(texto: String, tamanho: Int) = Text(
    texto,
    Modifier.height((tamanho * .86f).dp).wrapContentHeight(unbounded = true),
    style = MaterialTheme.typography.displayLarge.copy(fontSize = tamanho.sp, lineHeight = tamanho.sp),
    maxLines = 1,
)

@Composable
internal fun OutrasDatas(datas: List<Data>, hoje: LocalDate, aoTocar: (Data) -> Unit) = Cartao(Modifier.fillMaxWidth(), recuo = 6.dp) {
    for (data in datas) {
        val faltam = data.faltam(hoje)
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button) { aoTocar(data) }.heightIn(min = 64.dp).padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(pintura(figura("obj_" + data.icone)), null, Modifier.size(44.dp))
            Column(Modifier.weight(1f)) {
                Text(data.titulo, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    if (faltam == null) data.dia.porExtenso()
                    else listOfNotNull(data.proxima(hoje)!!.curto(), data.anos(hoje)?.let(::emAnos)).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = paleta.tintaFraca,
                )
            }
            when (faltam) {
                null -> Etiqueta("Passou", cor = paleta.fundo, corDoTexto = paleta.tintaFraca)
                0 -> Etiqueta("Hoje!", cor = Coral.face, corDoTexto = Color.White)
                else -> Etiqueta(if (faltam == 1) "1 dia" else "$faltam dias")
            }
        }
    }
}

private fun emAnos(anos: Int) = if (anos == 1) "1 ano" else "$anos anos"
