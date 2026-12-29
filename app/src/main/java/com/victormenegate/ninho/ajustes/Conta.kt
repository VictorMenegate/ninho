package com.victormenegate.ninho.ajustes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.datas.Escolha
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.Campo
import com.victormenegate.ninho.tela.pecas.FolhaDeBaixo
import com.victormenegate.ninho.tela.pecas.Miolo
import com.victormenegate.ninho.tela.pecas.Pergunta
import com.victormenegate.ninho.tela.pecas.Tarefa
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.lembrarTarefa
import kotlinx.coroutines.launch

private const val PAGINAS = "https://victormenegate.github.io/ninho"
internal const val TERMOS = "$PAGINAS/termos/"
internal const val PRIVACIDADE = "$PAGINAS/privacidade/"

/** Com quem a pessoa estava ao abrir a folha: no meio de desconectar, a sessão já não sabe. */
data class ContaDe(val par: String?, val temNinhoGuardado: Boolean = false)

/** Fora das telas: sair, desconectar e apagar trocam a de trás no meio, e a folha precisa chegar ao fim. */
internal var contaAberta by mutableStateOf<ContaDe?>(null)

enum class NaConta { MENU, SAIR, DESCONECTAR, DENUNCIAR, DENUNCIADO, APAGAR }

private enum class Motivo(val id: String, val texto: String) {
    OFENSA("ofensa", "Ofensa ou ameaça"),
    SEXUAL("sexual", "Conteúdo sexual"),
    CRIANCA("crianca", "Envolve criança"),
    OUTRO("outro", "Outra coisa"),
}

@Composable
fun FolhaDaConta() {
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    val tarefa = lembrarTarefa()
    val conta = contaAberta
    var onde by remember(conta) { mutableStateOf(NaConta.MENU) }
    if (conta == null) return
    val fechar = {
        contaAberta = null
        tarefa.erro = null
    }
    FolhaDeBaixo(fechar, tituloDa(onde, conta)) {
        ContaConteudo(
            conta, onde, tarefa,
            aoIr = { onde = it },
            aoFechar = fechar,
            aoSair = {
                fechar()
                escopo.launch { Nuvem.sair(contexto) }
            },
            aoDesconectar = {
                tarefa.fazer {
                    Nuvem.separar(contexto)
                    fechar()
                }
            },
            aoDenunciar = { motivo, texto ->
                tarefa.fazer {
                    Nuvem.denunciar(motivo, texto)
                    onde = NaConta.DENUNCIADO
                }
            },
            aoApagar = {
                tarefa.fazer {
                    Nuvem.apagarConta()
                    fechar()
                    Nuvem.sair(contexto)
                }
            },
        )
    }
}

private val ContaDe.quem get() = par ?: "seu par"

internal fun tituloDa(onde: NaConta, conta: ContaDe) = when (onde) {
    NaConta.MENU -> "Conta"
    NaConta.SAIR -> "Sair mesmo?"
    NaConta.DESCONECTAR -> "Desconectar de ${conta.quem}?"
    NaConta.DENUNCIAR -> "Denunciar ${conta.quem}"
    NaConta.DENUNCIADO -> "Denúncia enviada"
    NaConta.APAGAR -> "Apagar a conta?"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColumnScope.ContaConteudo(
    conta: ContaDe,
    onde: NaConta,
    tarefa: Tarefa,
    aoIr: (NaConta) -> Unit,
    aoFechar: () -> Unit,
    aoSair: () -> Unit,
    aoDesconectar: () -> Unit,
    aoDenunciar: (motivo: String, texto: String) -> Unit,
    aoApagar: () -> Unit,
) = when (onde) {
    NaConta.MENU -> {
        Opcao("Sair da conta") { aoIr(NaConta.SAIR) }
        if (conta.par != null) Opcao("Desconectar de ${conta.par}") { aoIr(NaConta.DESCONECTAR) }
        if (conta.par != null || conta.temNinhoGuardado) Opcao("Denunciar ${conta.quem}") { aoIr(NaConta.DENUNCIAR) }
        Opcao("Apagar conta") { aoIr(NaConta.APAGAR) }
        val paginas = LocalUriHandler.current
        Row(Modifier.align(Alignment.CenterHorizontally)) {
            BotaoTexto("Termos", { paginas.openUri(TERMOS) }, cor = paleta.tintaFraca)
            BotaoTexto("Privacidade", { paginas.openUri(PRIVACIDADE) }, cor = paleta.tintaFraca)
        }
    }

    NaConta.SAIR -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        BotaoGordo("Ficar", aoFechar, Modifier.weight(1f))
        BotaoGordo("Sair", aoSair, Modifier.weight(1f), Coral)
    }

    NaConta.DESCONECTAR -> {
        Text("O ninho fica guardado por 30 dias. Se vocês dois se juntarem de novo, ele volta.")
        Pergunta("Desconectar", Coral, tarefa, aoFechar, sim = aoDesconectar)
    }

    NaConta.DENUNCIAR -> {
        var motivo by rememberSaveable { mutableStateOf<Motivo?>(null) }
        var texto by rememberSaveable { mutableStateOf("") }
        Miolo {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (m in Motivo.entries) Escolha(m.texto, m == motivo, { motivo = m })
            }
            Campo(
                texto, { texto = it }, "Conte, se quiser", maximo = 500, linhas = 4,
                teclado = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            Text("Quem cuida do Ninho vai ver os recados e desenhos de vocês. ${conta.par ?: "Seu par"} não fica sabendo.")
            Text("Em perigo, ligue 190. Violência em casa, 180.", style = MaterialTheme.typography.titleMedium)
        }
        Pergunta("Denunciar", Coral, tarefa, aoFechar, ligado = motivo != null) { motivo?.let { aoDenunciar(it.id, texto) } }
    }

    NaConta.DENUNCIADO -> {
        if (conta.par == null) {
            Text("Vamos olhar.")
            BotaoGordo("Certo", aoFechar, Modifier.fillMaxWidth())
        } else {
            Text("Vamos olhar. Se desconectar agora, ${conta.par} não te manda mais nada.")
            Pergunta("Desconectar", Coral, tarefa, aoFechar, sim = aoDesconectar)
        }
    }

    NaConta.APAGAR -> {
        var escrito by rememberSaveable { mutableStateOf("") }
        val tudo = when {
            conta.par != null -> "Some tudo, para você e para ${conta.par}: o filhote, os desenhos e os recados."
            conta.temNinhoGuardado -> "Some tudo, e o ninho guardado vai junto."
            else -> "Some tudo o que é seu aqui."
        }
        Text("$tudo Não dá para desfazer.")
        Campo(
            escrito, { escrito = it }, "Escreva “$PALAVRA”", maximo = 20,
            teclado = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Done),
        )
        Pergunta("Apagar tudo", Coral, tarefa, aoFechar, ligado = escrito.trim().equals(PALAVRA, ignoreCase = true), sim = aoApagar)
    }
}

/** Um esbarrão não apaga o que é de duas pessoas. */
private const val PALAVRA = "apagar"

@Composable
private fun Opcao(texto: String, aoTocar: () -> Unit) =
    Tecla(aoTocar, Modifier.fillMaxWidth(), Tom(paleta.fundo, paleta.macio, paleta.tinta), altura = 4.dp) {
        Box(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 20.dp, vertical = 12.dp), Alignment.CenterStart) {
            Text(texto, style = MaterialTheme.typography.labelLarge)
        }
    }
