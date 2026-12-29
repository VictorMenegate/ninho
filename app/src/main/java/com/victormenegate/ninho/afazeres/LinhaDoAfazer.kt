package com.victormenegate.ninho.afazeres

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.datas.curto
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.LinhaDeMarcar
import com.victormenegate.ninho.tela.pecas.pintura
import java.time.LocalDate

/** Um toque na linha marca; o lápis edita. */
@Composable
fun LinhaDoAfazer(
    s: Sessao.Juntos,
    afazer: Afazer,
    hoje: LocalDate,
    aoMarcar: (feito: Boolean, de: Offset) -> Unit,
    aoEditar: () -> Unit,
    modifier: Modifier = Modifier,
) = LinhaDeMarcar(
    afazer.texto, afazer.feito, s.corDe(afazer.feitoPor ?: s.uid).forte.face, aoMarcar, modifier,
    embaixo = {
        val dia = afazer.dia
        if (dia != null && !afazer.feito) {
            val agora = !dia.isAfter(hoje)
            Etiqueta(
                when (dia) {
                    hoje -> "Hoje"
                    hoje.plusDays(1) -> "Amanhã"
                    else -> dia.curto()
                },
                cor = if (agora) Coral.face else paleta.fundo,
                corDoTexto = if (agora) Color.White else paleta.tinta,
            )
        }
    },
    acao = {
        if (afazer.tipo != Tipo.OUTRO) Image(pintura(afazer.tipo.figura), afazer.tipo.nome, Modifier.padding(end = 8.dp).size(32.dp))
        BotaoRedondo(R.drawable.obj_lapis, "Editar ${afazer.texto}", aoEditar, lado = 48.dp)
    },
)
