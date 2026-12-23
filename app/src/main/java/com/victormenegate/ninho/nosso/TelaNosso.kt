package com.victormenegate.ninho.nosso

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.afazeres.Afazer
import com.victormenegate.ninho.afazeres.FormDoAfazer
import com.victormenegate.ninho.afazeres.LinhaDoAfazer
import com.victormenegate.ninho.afazeres.afazeres
import com.victormenegate.ninho.afazeres.apagarAfazer
import com.victormenegate.ninho.afazeres.marcarAfazer
import com.victormenegate.ninho.afazeres.naOrdem
import com.victormenegate.ninho.afazeres.salvarAfazer
import com.victormenegate.ninho.datas.Data
import com.victormenegate.ninho.datas.FormDaData
import com.victormenegate.ninho.datas.agendarLembretes
import com.victormenegate.ninho.datas.apagarData
import com.victormenegate.ninho.datas.datasDe
import com.victormenegate.ninho.datas.porPerto
import com.victormenegate.ninho.datas.salvarData
import com.victormenegate.ninho.humor.HumorDoDia
import com.victormenegate.ninho.humor.hoje
import com.victormenegate.ninho.humor.humores
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.Cabecalho
import com.victormenegate.ninho.tela.pecas.FolhaDeBaixo
import com.victormenegate.ninho.tela.pecas.Vazio
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TelaNosso(s: Sessao.Juntos, nav: Navegador) {
    val contexto = LocalContext.current
    LaunchedEffect(Unit) { agendarLembretes(contexto) }
    val hoje = hoje(s)
    val humores by remember(s.casalId, hoje) { humores(s, dias = 1) }.collectAsStateWithLifecycle(emptyList())
    // `null` enquanto não chegou, para o vazio não piscar em quem já tem coisa.
    val datas by remember(s.casalId) { datasDe(s) }.collectAsStateWithLifecycle(null)
    val afazeres by remember(s.casalId) { afazeres(s) }.collectAsStateWithLifecycle(null)

    NossoConteudo(
        s, hoje, humores, datas, afazeres,
        aoHumor = { nav.abrir(Rota.HUMOR) },
        aoSalvarData = { salvarData(s, it) },
        aoApagarData = { apagarData(s, it) },
        aoSalvarAfazer = { salvarAfazer(s, it) },
        aoApagarAfazer = { apagarAfazer(s, it) },
        aoMarcar = { id, feito -> marcarAfazer(s, id, feito) },
    )
}

@Composable
fun NossoConteudo(
    s: Sessao.Juntos,
    hoje: LocalDate,
    humores: List<HumorDoDia>,
    datas: List<Data>?,
    afazeres: List<Afazer>?,
    aoHumor: () -> Unit = {},
    aoSalvarData: (Data) -> Unit = {},
    aoApagarData: (String) -> Unit = {},
    aoSalvarAfazer: (Afazer) -> Unit = {},
    aoApagarAfazer: (String) -> Unit = {},
    aoMarcar: (String, Boolean) -> Unit = { _, _ -> },
) = Box(Modifier.fillMaxSize()) {
    var data by remember { mutableStateOf<Data?>(null) }
    var afazer by remember { mutableStateOf<Afazer?>(null) }
    val apagando = lembrarApagando()
    val novaData = { titulo: String, icone: String -> data = Data("", titulo, hoje, true, icone, s.uid) }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Cabecalho("Nosso")
        HumoresDeHoje(
            s,
            humores.firstOrNull { it.autor == s.uid && it.dia == hoje },
            humores.firstOrNull { it.autor == s.outroUid && it.dia == hoje },
            aoHumor,
        )

        if (datas != null) {
            val ordem = datas.filter { it.id != apagando.um?.id }.porPerto(hoje)
            val proxima = ordem.firstOrNull { it.proxima(hoje) != null }
            val outras = ordem.filter { it.id != proxima?.id }
            Secao("Datas", "Nova data".takeIf { ordem.isNotEmpty() }) { novaData("", "coracao") }
            if (ordem.isEmpty()) SemDatas(novaData)
            if (proxima != null) Destaque(proxima, hoje) { data = proxima }
            if (outras.isNotEmpty()) OutrasDatas(outras, hoje) { data = it }
        }

        if (afazeres != null) {
            FazerJuntos(
                s, hoje, afazeres.filter { it.id != apagando.um?.id },
                aoNovo = { afazer = Afazer("", "") },
                aoEditar = { afazer = it },
                aoMarcar = aoMarcar,
            )
        }
    }

    if (apagando.um != null) BarraDeDesfazer(apagando::desfazer, Modifier.align(Alignment.BottomCenter))

    data?.let { aberta ->
        FolhaDeBaixo({ data = null }, if (aberta.id.isEmpty()) "Nova data" else "Editar data") {
            key(aberta) {
                FormDaData(
                    aberta,
                    aoSalvar = { aoSalvarData(it); data = null },
                    aoApagar = { apagando.pedir(aberta.id) { aoApagarData(aberta.id) }; data = null },
                )
            }
        }
    }
    afazer?.let { aberto ->
        FolhaDeBaixo({ afazer = null }, if (aberto.id.isEmpty()) "Fazer juntos" else "Editar") {
            FormDoAfazer(
                aberto, hoje,
                aoSalvar = { aoSalvarAfazer(it); afazer = null },
                aoApagar = { apagando.pedir(aberto.id) { aoApagarAfazer(aberto.id) }; afazer = null },
            )
        }
    }
}

@Composable
private fun Secao(titulo: String, descricaoDoMais: String?, aoMais: () -> Unit) = Row(
    Modifier.fillMaxWidth().padding(top = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Text(titulo, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
    if (descricaoDoMais != null) BotaoRedondo(R.drawable.ic_mais, descricaoDoMais, aoMais, lado = 52.dp)
}

@Composable
private fun FazerJuntos(
    s: Sessao.Juntos,
    hoje: LocalDate,
    todos: List<Afazer>,
    aoNovo: () -> Unit,
    aoEditar: (Afazer) -> Unit,
    aoMarcar: (String, Boolean) -> Unit,
) = Column(Modifier.fillMaxWidth().animateContentSize(spring(stiffness = 600f)), Arrangement.spacedBy(8.dp)) {
    // O recém-marcado fica no lugar até o risco terminar.
    var riscando by remember { mutableStateOf(emptySet<String>()) }
    var verFeitos by rememberSaveable { mutableStateOf(false) }
    val escopo = rememberCoroutineScope()
    val marcar = { id: String, feito: Boolean ->
        if (feito) {
            riscando = riscando + id
            escopo.launch { delay(1_100); riscando = riscando - id }
        }
        aoMarcar(id, feito)
    }
    val abertos = todos.filter { !it.feito || it.id in riscando }.naOrdem()
    val feitos = todos.filter { it.feito && it.id !in riscando }.sortedByDescending { it.em }

    Secao("Fazer juntos", "Novo plano".takeIf { todos.isNotEmpty() }, aoNovo)
    if (todos.isEmpty()) Vazio(R.drawable.obj_lista, "Nenhum plano ainda") {
        BotaoGordo("Criar plano", aoNovo, Modifier.padding(top = 8.dp))
    }
    for (um in abertos) key(um.id) {
        LinhaDoAfazer(s, um, hoje, { marcar(um.id, it) }, { aoEditar(um) })
    }
    if (todos.isNotEmpty() && abertos.isEmpty()) Text("Tudo feito!", color = paleta.tintaFraca)
    if (feitos.isNotEmpty()) {
        BotaoTexto(if (verFeitos) "Esconder feitos" else "Feitos (${feitos.size})", { verFeitos = !verFeitos })
        if (verFeitos) for (um in feitos) key(um.id) {
            LinhaDoAfazer(s, um, hoje, { marcar(um.id, it) }, { aoEditar(um) })
        }
    }
}
