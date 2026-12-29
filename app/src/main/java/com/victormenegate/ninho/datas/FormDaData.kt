package com.victormenegate.ninho.datas

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.datas.Data
import com.victormenegate.ninho.datas.Escolha
import com.victormenegate.ninho.datas.EscolherDia
import com.victormenegate.ninho.datas.FormDaData
import com.victormenegate.ninho.datas.porExtenso
import com.victormenegate.ninho.humor.hoje
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.Campo
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.continuaEmbaixo
import com.victormenegate.ninho.tela.pecas.figura
import com.victormenegate.ninho.tela.pecas.pintura
import java.time.LocalDate

private val ICONES = listOf(
    "coracao" to "Coração", "bolo" to "Bolo", "alianca" to "Aliança", "mala" to "Mala",
    "presente" to "Presente", "estrela" to "Estrela", "balao" to "Balão", "sol" to "Sol",
)

/** Sugestões de um toque: título e ícone. */
val SUGESTOES = listOf("Nosso namoro" to "coracao", "Aniversário" to "bolo")

/**
 * Editar [inicial] ou criar uma data. A nova começa sem dia: com o de hoje preenchido, dois toques
 * gravavam um namoro que não é hoje. Vindo de uma [ideia], o calendário já abre e o resto se resolve sozinho.
 */
@Composable
fun ColumnScope.FormDaData(inicial: Data?, ideia: String, aoSalvar: (Data) -> Unit, aoApagar: () -> Unit) {
    var titulo by rememberSaveable { mutableStateOf(inicial?.titulo ?: ideia) }
    var dia by rememberSaveable { mutableStateOf(inicial?.dia?.toString()) }
    var todoAno by rememberSaveable { mutableStateOf(inicial?.todoAno ?: true) }
    var icone by rememberSaveable { mutableStateOf(inicial?.icone ?: SUGESTOES.toMap()[ideia] ?: "coracao") }
    var escolhendo by rememberSaveable { mutableStateOf(ideia.isNotEmpty()) }
    val escolhido = dia?.let(LocalDate::parse)

    val rolagem = rememberScrollState()
    Column(
        Modifier.weight(1f, fill = false).continuaEmbaixo(rolagem, Color.White).verticalScroll(rolagem),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (inicial == null && ideia.isEmpty()) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            for ((nome, figura) in SUGESTOES) {
                Escolha(nome, titulo == nome, { titulo = nome; icone = figura }, Modifier.weight(1f), figura("obj_$figura"))
            }
        }
        Campo(titulo, { titulo = it }, "Nome da data", maximo = 60)
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            if (escolhido == null) Escolha("Escolher o dia", false, { escolhendo = true }, Modifier.weight(1f), R.drawable.obj_calendario, Mel)
            else Escolha(escolhido.porExtenso(), false, { escolhendo = true }, Modifier.weight(1f), R.drawable.obj_calendario)
            Escolha("Todo ano", todoAno, { todoAno = !todoAno })
        }
        if (ideia.isEmpty()) ICONES.chunked(4).forEach { linha ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                for ((id, nome) in linha) {
                    Tecla(
                        { icone = id },
                        Modifier.weight(1f).height(62.dp).semantics { contentDescription = nome; selected = icone == id },
                        if (icone == id) paleta.forte else Tom(paleta.fundo, paleta.macio, paleta.tinta),
                        altura = 4.dp,
                        presa = icone == id,
                    ) { Image(pintura(figura("obj_$id")), null, Modifier.size(40.dp)) }
                }
            }
        }
    }
    BotaoGordo(
        "Salvar",
        { escolhido?.let { aoSalvar(Data(inicial?.id.orEmpty(), titulo.trim(), it, todoAno, icone, inicial?.autor.orEmpty())) } },
        Modifier.fillMaxWidth(),
        ligado = titulo.isNotBlank() && escolhido != null,
    )
    if (inicial != null) BotaoTexto("Apagar", aoApagar, Modifier.align(Alignment.CenterHorizontally), Coral.quina)

    if (escolhendo) EscolherDia(escolhido, { dia = it.toString() }, { escolhendo = false })
}
