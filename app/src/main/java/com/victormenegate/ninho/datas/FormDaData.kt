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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.Campo
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.figura
import java.time.LocalDate

private val ICONES = listOf(
    "coracao" to "Coração", "bolo" to "Bolo", "alianca" to "Aliança", "mala" to "Mala",
    "presente" to "Presente", "estrela" to "Estrela", "balao" to "Balão", "sol" to "Sol",
)

/** Sugestões de um toque: título e ícone. */
val SUGESTOES = listOf("Nosso namoro" to "coracao", "Aniversário" to "bolo")

/** Criar ([inicial] sem id) ou editar uma data. Vai dentro de uma folha. */
@Composable
fun ColumnScope.FormDaData(inicial: Data, aoSalvar: (Data) -> Unit, aoApagar: () -> Unit) {
    var titulo by rememberSaveable(inicial.id) { mutableStateOf(inicial.titulo) }
    var dia by rememberSaveable(inicial.id) { mutableStateOf(inicial.dia.toString()) }
    var todoAno by rememberSaveable(inicial.id) { mutableStateOf(inicial.todoAno) }
    var icone by rememberSaveable(inicial.id) { mutableStateOf(inicial.icone) }
    var escolhendo by remember { mutableStateOf(false) }

    Column(
        Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (inicial.id.isEmpty()) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            for ((nome, figura) in SUGESTOES) {
                Escolha(nome, titulo == nome, { titulo = nome; icone = figura }, Modifier.weight(1f), figura("obj_$figura"))
            }
        }
        Campo(titulo, { titulo = it }, "Nome da data", maximo = 60)
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            Escolha(LocalDate.parse(dia).porExtenso(), false, { escolhendo = true }, Modifier.weight(1f), R.drawable.obj_calendario)
            Escolha("Todo ano", todoAno, { todoAno = !todoAno })
        }
        ICONES.chunked(4).forEach { linha ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                for ((id, nome) in linha) {
                    Tecla(
                        { icone = id },
                        Modifier.weight(1f).height(62.dp).semantics { contentDescription = nome; selected = icone == id },
                        if (icone == id) paleta.forte else Tom(paleta.fundo, paleta.macio, paleta.tinta),
                        altura = 4.dp,
                        presa = icone == id,
                    ) { Image(painterResource(figura("obj_$id")), null, Modifier.size(40.dp)) }
                }
            }
        }
    }
    BotaoGordo(
        "Salvar",
        { aoSalvar(inicial.copy(titulo = titulo.trim(), dia = LocalDate.parse(dia), todoAno = todoAno, icone = icone)) },
        Modifier.fillMaxWidth(),
        ligado = titulo.isNotBlank(),
    )
    if (inicial.id.isNotEmpty()) BotaoTexto("Apagar", aoApagar, Modifier.align(Alignment.CenterHorizontally), Coral.quina)

    if (escolhendo) EscolherDia(LocalDate.parse(dia), { dia = it.toString() }, { escolhendo = false })
}
