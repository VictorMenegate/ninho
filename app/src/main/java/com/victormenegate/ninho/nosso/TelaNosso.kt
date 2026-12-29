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
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.afazeres.Afazer
import com.victormenegate.ninho.afazeres.FormDoAfazer
import com.victormenegate.ninho.afazeres.LinhaDoAfazer
import com.victormenegate.ninho.afazeres.Tipo
import com.victormenegate.ninho.afazeres.afazeres
import com.victormenegate.ninho.afazeres.apagarAfazer
import com.victormenegate.ninho.afazeres.marcarAfazer
import com.victormenegate.ninho.afazeres.naOrdem
import com.victormenegate.ninho.afazeres.salvarAfazer
import com.victormenegate.ninho.afazeres.sorteaveis
import com.victormenegate.ninho.datas.Data
import com.victormenegate.ninho.datas.FormDaData
import com.victormenegate.ninho.datas.SUGESTOES
import com.victormenegate.ninho.datas.apagarData
import com.victormenegate.ninho.datas.datasDe
import com.victormenegate.ninho.datas.porPerto
import com.victormenegate.ninho.datas.salvarData
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.casa.AlvoDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.Festa
import com.victormenegate.ninho.filhote.casa.Particulas
import com.victormenegate.ninho.filhote.casa.alvoDaFesta
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.filhote.casa.lembrarFesta
import com.victormenegate.ninho.humor.HumorDoDia
import com.victormenegate.ninho.humor.humores
import com.victormenegate.ninho.humor.lembrarHoje
import com.victormenegate.ninho.mercado.CartaoDoMercado
import com.victormenegate.ninho.mercado.Item
import com.victormenegate.ninho.mercado.faltando
import com.victormenegate.ninho.mercado.itensDe
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.aoVivo
import com.victormenegate.ninho.tela.pecas.BarraDeDesfazer
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.Cabecalho
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.FolhaDeBaixo
import com.victormenegate.ninho.tela.pecas.figura
import com.victormenegate.ninho.tela.pecas.lembrarApagando
import com.victormenegate.ninho.tela.pecas.pintura
import java.io.Serializable
import java.time.LocalDate
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Composable
fun TelaNosso(s: Sessao.Juntos, nav: Navegador) {
    val hoje = lembrarHoje(s)
    val humores by aoVivo(s, "humores $hoje", emptyList()) { humores(s, dias = 1) }
    // `null` enquanto não chegou, para o vazio não piscar em quem já tem coisa.
    val datas by aoVivo<List<Data>?>(s, "datas", null) { datasDe(s) }
    val afazeres by aoVivo<List<Afazer>?>(s, "afazeres", null) { afazeres(s) }
    val mercado by aoVivo<List<Item>?>(s, "mercado", null) { itensDe(s) }

    NossoConteudo(
        s, hoje, humores, datas, afazeres, mercado?.faltando()?.size,
        aoMercado = { nav.abrir(Rota.MERCADO) },
        aoSortear = { nav.abrir(Rota.SORTEIO) },
        aoHumor = { nav.abrir(Rota.HUMOR) },
        aoRecado = { nav.abrir(Rota.RECADO) },
        aoSalvarData = { salvarData(s, it) },
        aoApagarData = { apagarData(s, it) },
        aoSalvarAfazer = { salvarAfazer(s, it) },
        aoApagarAfazer = { apagarAfazer(s, it) },
        aoMarcar = { id, feito -> marcarAfazer(s, id, feito) },
    )
}

/** O que saiu da tela e ainda pode voltar: um plano ou uma data. */
private data class Apagado(val plano: Boolean, val id: String) : Serializable

/** A folha aberta: o [id] do que se edita, ou vazio com a [ideia] de que se partiu. Só textos, para girar a tela não fechar. */
private data class Editando(val plano: Boolean, val id: String = "", val ideia: String = "") : Serializable

private val PLANOS = listOf(Afazer("", "Ver filme", tipo = Tipo.FILME), Afazer("", "Cozinhar", tipo = Tipo.COMER), Afazer("", "Passear", tipo = Tipo.PASSEIO))

@Composable
fun NossoConteudo(
    s: Sessao.Juntos,
    hoje: LocalDate,
    humores: List<HumorDoDia>,
    datas: List<Data>?,
    afazeres: List<Afazer>?,
    faltamNoMercado: Int? = null,
    aoMercado: () -> Unit = {},
    aoSortear: () -> Unit = {},
    aoHumor: () -> Unit = {},
    aoRecado: () -> Unit = {},
    aoSalvarData: (Data) -> Unit = {},
    aoApagarData: (String) -> Unit = {},
    aoSalvarAfazer: (Afazer) -> Unit = {},
    aoApagarAfazer: (String) -> Unit = {},
    aoMarcar: (String, Boolean) -> Unit = { _, _ -> },
) {
    var editando by rememberSaveable { mutableStateOf<Editando?>(null) }
    val apagando = lembrarApagando<Apagado> { if (it.plano) aoApagarAfazer(it.id) else aoApagarData(it.id) }
    val coracoes = remember { Particulas() }
    var camada by remember { mutableStateOf(Offset.Zero) }
    val festa = lembrarFesta()
    var marquei by remember { mutableStateOf<Offset?>(null) }

    Box(Modifier.fillMaxSize().onGloballyPositioned { camada = it.positionInRoot() }) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Cabecalho("Nosso") { CartaoDoMercado(faltamNoMercado, aoMercado) }
            HumoresDeHoje(
                s,
                humores.firstOrNull { it.autor == s.uid && it.dia == hoje },
                humores.firstOrNull { it.autor == s.outroUid && it.dia == hoje },
                aoHumor, aoRecado,
            )

            if (datas != null) {
                val ordem = datas.filter { it.id != apagando.um?.id }.porPerto(hoje)
                val proxima = ordem.firstOrNull { it.proxima(hoje) != null }
                val outras = ordem.filter { it.id != proxima?.id }
                Secao("Datas", "Nova data") { editando = Editando(plano = false) }
                if (ordem.isEmpty()) Comecar("Que dia é especial?", SUGESTOES.map { (nome, icone) -> nome to figura("obj_$icone") }) {
                    editando = Editando(plano = false, ideia = it)
                }
                if (proxima != null) Destaque(proxima, hoje) { editando = Editando(plano = false, proxima.id) }
                if (outras.isNotEmpty()) OutrasDatas(outras, hoje) { editando = Editando(plano = false, it.id) }
            }

            if (afazeres != null) {
                val coracao = pintura(R.drawable.obj_coracao)
                FazerJuntos(
                    s, hoje, afazeres.filter { it.id != apagando.um?.id },
                    rende = { RendeHoje(s, hoje, festa, marquei) },
                    aoNovo = { editando = Editando(plano = true) },
                    aoIdeia = aoSalvarAfazer,
                    aoSortear = aoSortear,
                    aoEditar = { editando = Editando(plano = true, it.id) },
                    aoMarcar = { id, feito, de ->
                        if (feito) {
                            coracoes.festejar(coracao, de - camada)
                            marquei = de
                        }
                        aoMarcar(id, feito)
                    },
                )
            }
        }
        CamadaDe(coracoes, Modifier.matchParentSize())
        CamadaDaFesta(festa)
        if (apagando.um != null) BarraDeDesfazer(apagando::desfazer, Modifier.align(Alignment.BottomCenter))
    }

    val folha = editando ?: return
    val fechar = { editando = null }
    val nova = folha.id.isEmpty()
    fun apagar() {
        apagando.pedir(Apagado(folha.plano, folha.id))
        fechar()
    }
    if (folha.plano) {
        val afazer = if (nova) Afazer("", folha.ideia) else afazeres.orEmpty().firstOrNull { it.id == folha.id } ?: return
        FolhaDeBaixo(fechar, if (nova) "Fazer juntos" else "Editar") {
            FormDoAfazer(afazer, hoje, { aoSalvarAfazer(it); fechar() }, ::apagar)
        }
    } else {
        val data = if (nova) null else datas.orEmpty().firstOrNull { it.id == folha.id } ?: return
        FolhaDeBaixo(fechar, if (nova) "Nova data" else "Editar data") {
            FormDaData(data, folha.ideia, { aoSalvarData(it); fechar() }, ::apagar)
        }
    }
}

/** Corações que sobem de onde a pessoa marcou. */
private fun Particulas.festejar(coracao: Painter, de: Offset) = repeat(9) { i ->
    val lado = Random.nextInt(24, 44).dp
    val vai = Offset(Random.nextInt(-70, 110).toFloat(), Random.nextInt(-190, -90).toFloat())
    soltar(1_000, i * 45L) { t ->
        val solta = 1 - (1 - t) * (1 - t)
        desenharFigura(coracao, de + vai * density * solta, lado.toPx() * (.5f + .5f * solta), vai.x * .25f * solta, 1.6f * (1 - t))
    }
}

/** Os ossinhos que o programa de hoje ainda rende. Quando o servidor paga, eles voam até aqui [de] onde eu marquei, e só então isto sai. */
@Composable
private fun RendeHoje(s: Sessao.Juntos, hoje: LocalDate, festa: Festa, de: Offset?) {
    val contexto = LocalContext.current
    val quanto = remember { Contrato.de(contexto).programa }
    var visto by rememberSaveable { mutableStateOf(s.ultimoPrograma) }
    LaunchedEffect(s.ultimoPrograma) {
        if (s.ultimoPrograma != visto && s.ultimoPrograma == hoje) {
            // Sem ter marcado aqui, quem marcou foi o outro.
            festa.comemorar(Premio(0, quanto, subiu = false, aprendeu = false), 0, de ?: Offset.Unspecified, calada = de == null)
            delay(2_000)
        }
        visto = s.ultimoPrograma
    }
    if (visto != hoje) Etiqueta(
        "+$quanto",
        Modifier.alvoDaFesta(festa, AlvoDaFesta.OSSINHOS).clearAndSetSemantics { contentDescription = "Um por dia rende $quanto ossinhos para cada" },
        cor = Color.White, icone = R.drawable.obj_ossinho,
    )
}

@Composable
private fun Secao(titulo: String, descricaoDoMais: String, rende: @Composable () -> Unit = {}, aoMais: () -> Unit) = Row(
    Modifier.fillMaxWidth().padding(top = 4.dp),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Text(titulo, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
    rende()
    BotaoRedondo(R.drawable.ic_mais, descricaoDoMais, aoMais, lado = 52.dp)
}

@Composable
private fun FazerJuntos(
    s: Sessao.Juntos,
    hoje: LocalDate,
    todos: List<Afazer>,
    rende: @Composable () -> Unit,
    aoNovo: () -> Unit,
    aoIdeia: (Afazer) -> Unit,
    aoSortear: () -> Unit,
    aoEditar: (Afazer) -> Unit,
    aoMarcar: (id: String, feito: Boolean, de: Offset) -> Unit,
) = Column(Modifier.fillMaxWidth().animateContentSize(spring(stiffness = 600f)), Arrangement.spacedBy(8.dp)) {
    // O recém-marcado fica no lugar até o risco terminar.
    var riscando by remember { mutableStateOf(emptySet<String>()) }
    var verFeitos by rememberSaveable { mutableStateOf(false) }
    val escopo = rememberCoroutineScope()
    val marcar = { id: String, feito: Boolean, de: Offset ->
        if (feito) {
            riscando = riscando + id
            escopo.launch { delay(1_100); riscando = riscando - id }
        }
        aoMarcar(id, feito, de)
    }
    val abertos = todos.filter { !it.feito || it.id in riscando }.naOrdem()
    val feitos = todos.filter { it.feito && it.id !in riscando }.sortedByDescending { it.em }

    val ideias = @Composable { frase: String -> Comecar(frase, PLANOS.map { it.texto to it.tipo.figura }) { nome -> aoIdeia(PLANOS.first { it.texto == nome }) } }

    Secao("Fazer juntos", "Novo plano", rende, aoNovo)
    if (abertos.map { it.copy(feito = false) }.sorteaveis(hoje).size >= 2) BotaoGordo("Escolhe pra gente", aoSortear, Modifier.fillMaxWidth(), Mel, R.drawable.obj_dado)
    for (um in abertos) key(um.id) {
        LinhaDoAfazer(s, um, hoje, { feito, de -> marcar(um.id, feito, de) }, { aoEditar(um) })
    }
    if (abertos.isEmpty()) ideias(if (todos.isEmpty()) "O que vamos fazer?" else "Tudo feito! E agora?")
    if (feitos.isNotEmpty()) {
        BotaoTexto(if (verFeitos) "Esconder feitos" else "Feitos (${feitos.size})", { verFeitos = !verFeitos })
        if (verFeitos) for (um in feitos) key(um.id) {
            LinhaDoAfazer(s, um, hoje, { feito, de -> marcar(um.id, feito, de) }, { aoEditar(um) })
        }
    }
}
