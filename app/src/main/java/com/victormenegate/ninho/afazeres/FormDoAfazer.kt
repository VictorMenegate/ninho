package com.victormenegate.ninho.afazeres

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.datas.EscolherDia
import com.victormenegate.ninho.datas.Escolha
import com.victormenegate.ninho.datas.curto
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoFigura
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.Campo
import java.time.LocalDate

/** Criar ([inicial] sem id) ou editar um afazer. Vai dentro de uma folha. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColumnScope.FormDoAfazer(inicial: Afazer, hoje: LocalDate, aoSalvar: (Afazer) -> Unit, aoApagar: () -> Unit) {
    var texto by rememberSaveable(inicial.id) { mutableStateOf(inicial.texto) }
    var dia by rememberSaveable(inicial.id) { mutableStateOf(inicial.dia?.toString()) }
    var tipo by rememberSaveable(inicial.id) { mutableStateOf(inicial.tipo) }
    var escolhendo by rememberSaveable { mutableStateOf(false) }
    val escolhido = dia?.let(LocalDate::parse)
    val amanha = hoje.plusDays(1)
    val salvar = { if (texto.isNotBlank()) aoSalvar(inicial.copy(texto = texto.trim(), dia = escolhido, tipo = tipo)) }

    Campo(texto, { texto = it }, "O que vamos fazer?", aoConfirmar = salvar)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (um in Tipo.entries) BotaoFigura(
            um.figura, um.nome, { tipo = um }, Modifier.weight(1f).semantics { selected = um == tipo },
            if (um == tipo) paleta.forte else Tom(paleta.fundo, paleta.macio, paleta.tinta), figuraDp = 44.dp, escolhido = um == tipo,
        )
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Escolha("Sem dia", dia == null, { dia = null })
        Escolha("Hoje", escolhido == hoje, { dia = hoje.toString() })
        Escolha("Amanhã", escolhido == amanha, { dia = amanha.toString() })
        val outro = escolhido?.takeIf { it != hoje && it != amanha }
        Escolha(outro?.curto() ?: "Outro", outro != null, { escolhendo = true })
    }
    BotaoGordo("Salvar", salvar, Modifier.fillMaxWidth(), ligado = texto.isNotBlank())
    if (inicial.id.isNotEmpty()) BotaoTexto("Apagar", aoApagar, Modifier.align(Alignment.CenterHorizontally), Coral.quina)

    if (escolhendo) EscolherDia(escolhido, { dia = it.toString() }, { escolhendo = false })
}
