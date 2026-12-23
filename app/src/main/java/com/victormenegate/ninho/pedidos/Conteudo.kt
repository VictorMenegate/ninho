package com.victormenegate.ninho.pedidos

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.casa.AlvoDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDaFesta
import com.victormenegate.ninho.filhote.casa.alvoDaFesta
import com.victormenegate.ninho.filhote.casa.contar
import com.victormenegate.ninho.filhote.casa.lembrarFesta
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.FolhaDeBaixo
import com.victormenegate.ninho.tela.pecas.Rosto
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.lembrarTarefa
import java.io.Serializable
import kotlinx.coroutines.delay

/** O que a tela manda fazer. As que falam com o servidor lançam `FalhaDeRegra`. */
class Acoes(
    val pedir: suspend (id: String, titulo: String, tamanho: Tamanho) -> Unit = { _, _, _ -> },
    val fazer: suspend (pedido: String) -> Unit = {},
    val confirmar: suspend (pedido: String, ok: Boolean) -> Unit = { _, _ -> },
    val apagar: suspend (pedido: String) -> Unit = {},
    val oferecer: (titulo: String, preco: Int) -> Unit = { _, _ -> },
    val tirarVale: (vale: String) -> Unit = {},
    val comprar: suspend (vale: String) -> Unit = {},
    val usar: suspend (guardado: String) -> Unit = {},
    val cumprir: suspend (guardado: String) -> Unit = {},
)

private enum class Parte(val nome: String, val figura: Int) {
    PEDIDOS("Pedidos", R.drawable.obj_lista),
    VALES("Vales", R.drawable.obj_presente),
}

private enum class Assunto { PEDIR, DESISTIR, OFERECER, TIRAR, TROCAR, USAR }

/**
 * A folha aberta por cima da tela, uma de cada vez. [sobre] é o id de que a pergunta fala, ou o título
 * com que o formulário já abre. Só textos, para a folha continuar aberta quando a tela gira.
 */
private data class Aberta(val assunto: Assunto, val sobre: String) : Serializable

/** Com mais que isso esperando a outra pessoa, as ideias só empurrariam a lista. */
private const val POUCOS = 2

/** Ganhos confirmados depois de [vistoAte] fazem festa; [aoVerGanhos] recebe até onde já se viu. */
@Composable
fun PedidosConteudo(
    s: Sessao.Juntos,
    pedidos: List<Pedido>,
    vales: List<Vale>,
    guardados: List<Guardado>,
    acoes: Acoes,
    vistoAte: Long = Long.MAX_VALUE,
    aoVerGanhos: (Long) -> Unit = {},
    abrirLoja: () -> Unit = {},
) {
    var parte by rememberSaveable { mutableStateOf(Parte.PEDIDOS) }
    var aberta by rememberSaveable { mutableStateOf<Aberta?>(null) }
    var historico by rememberSaveable { mutableStateOf(false) }
    var devidos by rememberSaveable { mutableStateOf(false) }
    var usados by rememberSaveable { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var festaDoVale by remember { mutableStateOf<FestaDoVale?>(null) }
    var ganhei by remember { mutableIntStateOf(0) }
    // O id do cartão que espera o servidor.
    var tocado by remember { mutableStateOf<String?>(null) }
    val tarefa = lembrarTarefa()
    val tremor = LocalHapticFeedback.current
    // Uma festa por destino: o meu contador, o da outra pessoa e o vale comprado.
    val meuGanho = lembrarFesta()
    val ganhoDoOutro = lembrarFesta()
    val gasto = lembrarFesta()
    val meuContador = remember { arrayOf(Offset.Unspecified) }
    val cartaoDoGanho = remember { arrayOf(Offset.Unspecified) }
    val listaDePedidos = rememberLazyListState()

    val novos = ganhosDesde(vistoAte, s.uid, pedidos)
    val chegando = novos.sumOf { it.ossinhos }
    LaunchedEffect(novos.maxOfOrNull { it.confirmadoEm }) {
        if (novos.isEmpty()) return@LaunchedEffect
        ganhei = chegando
        delay(100)
        // Quem entra no alto de uma lista com chaves fica escondido acima dela.
        if (parte == Parte.PEDIDOS) listaDePedidos.animateScrollToItem(0)
        meuGanho.comemorar(soOssinhos(chegando), 0, cartaoDoGanho[0], calada = true)
        // O contador só sobe quando os ossinhos chegam nele.
        delay(900)
        tremor.performHapticFeedback(HapticFeedbackType.Confirm)
        aoVerGanhos(novos.maxOf { it.confirmadoEm })
    }
    LaunchedEffect(tarefa.erro, aberta == null) {
        if (tarefa.erro != null && aberta == null) {
            delay(2_600)
            tarefa.erro = null
        }
    }
    LaunchedEffect(aviso) {
        if (aviso != null) {
            delay(2_200)
            aviso = null
        }
    }

    fun tentar(acao: suspend () -> Unit) = tarefa.fazer(
        { motivo ->
            when (motivo) {
                "ja-foi" -> "Esse já foi."
                "ja-tem" -> "Você já tem um guardado."
                "nao-tem" -> "Esse sumiu."
                else -> null
            }
        },
        acao,
    )

    fun noCartao(id: String, acao: suspend () -> Unit) {
        if (tarefa.ocupada) return
        tocado = id
        tentar(acao)
    }

    fun botao(id: String) = if (!tarefa.ocupada) Botao.LIGADO else if (tocado == id) Botao.ESPERANDO else Botao.PARADO

    fun abrir(assunto: Assunto, sobre: String = "") {
        tarefa.erro = null
        aberta = Aberta(assunto, sobre)
    }

    // A folha só fecha quando dá certo: sem internet, o que a pessoa escreveu continua nela.
    fun naFolha(acao: suspend () -> Unit) {
        val esta = aberta
        tocado = null
        tentar {
            acao()
            if (aberta == esta) aberta = null
        }
    }

    fun confirmar(p: Pedido, de: Offset) = noCartao(p.id) {
        acoes.confirmar(p.id, true)
        tremor.performHapticFeedback(HapticFeedbackType.Confirm)
        ganhoDoOutro.comemorar(soOssinhos(p.ossinhos), 0, de)
        aviso = "+${p.ossinhos} para ${s.outroNome}"
    }

    val paraVoce = paraVoce(s.uid, pedidos, guardados)
    val comOutro = pedidos.filter {
        (it.de == s.uid && it.estado == Estado.ABERTO) || (it.para == s.uid && it.estado == Estado.FEITO)
    }

    fun LazyListScope.partePedidos() {
        val feitos = pedidos.filter { it.estado == Estado.CONFIRMADO }
        val sossego = paraVoce.quantos == 0
        if (ganhei > 0) item(key = "ganhei") {
            Ganhei(ganhei, s, Modifier.onGloballyPositioned { cartaoDoGanho[0] = it.boundsInRoot().center })
        }
        if (!sossego) titulo("Para você")
        else if (pedidos.isEmpty()) item { Sossego(Animacao.SENTAR, "Peça algo.\n${s.outroNome} faz e ganha ossinhos.") }
        else if (ganhei == 0) item { Sossego(Animacao.FELIZ, "Tudo em dia!", if (comOutro.size > POUCOS) 84.dp else 150.dp) }

        items(paraVoce.cumprir, key = { it.id }) { g ->
            Fazer("${s.outroNome} quer agora", g.titulo, s.corDoOutro, botao(g.id), {
                noCartao(g.id) {
                    acoes.cumprir(g.id)
                    tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                    Sons.tocar(Som.CERTO)
                    aviso = "Mimo entregue!"
                }
            }) { Etiqueta("Vale", cor = Color.White, corDoTexto = Papel.texto, icone = R.drawable.obj_presente) }
        }
        items(paraVoce.conferir, key = { it.id }) { p ->
            Conferir(p, s, botao(p.id), { de -> confirmar(p, de) }) {
                noCartao(p.id) {
                    acoes.confirmar(p.id, false)
                    aviso = "Voltou para ${s.outroNome}"
                }
            }
        }
        items(paraVoce.fazer, key = { it.id }) { p ->
            Fazer("${s.outroNome} pediu", p.titulo, s.corDoOutro, botao(p.id), {
                noCartao(p.id) {
                    acoes.fazer(p.id)
                    tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                    Sons.tocar(Som.ENVIO)
                    aviso = "Agora é com ${s.outroNome}"
                }
            }, nota = "Quase! Falta um tiquinho.".takeIf { p.devolvido }) { Ganho(p.ossinhos) }
        }

        if (comOutro.isNotEmpty()) titulo("Com ${s.outroNome}")
        items(comOutro, key = { it.id }) { p ->
            Esperando(p, s, if (p.de == s.uid) ({ abrir(Assunto.DESISTIR, p.id) }) else null)
        }
        if (sossego && comOutro.size <= POUCOS) {
            titulo("Que tal pedir?")
            val ideias = PEDIDOS_PRONTOS.filter { i -> i.figura != null && comOutro.none { it.titulo == i.titulo } }
            items(ideias.take(if (comOutro.isEmpty()) 3 else 2), key = { it.titulo }) { IdeiaDePedido(it) { abrir(Assunto.PEDIR, it.titulo) } }
        }
        if (feitos.isNotEmpty()) item { Recolhido("Feitos", feitos.size, historico) { historico = !historico } }
        if (historico) items(feitos, key = { it.id }) { p -> Feito(p.titulo, "${s.nomeDe(p.para)} ganhou ${p.ossinhos}", p.para, s) }
    }

    fun LazyListScope.parteVales() {
        val doOutro = vales.filter { it.de == s.outroUid }
        val meus = vales.filter { it.de == s.uid }
        val tenho = guardados.filter { it.para == s.uid && it.uso == Uso.GUARDADO }
        val cobrei = guardados.filter { it.para == s.uid && it.uso == Uso.COBRADO }
        val devo = guardados.filter { it.de == s.uid && it.uso == Uso.GUARDADO }
        val gastos = guardados.filter { it.uso == Uso.CUMPRIDO }
        val dele = s.corDoOutro.forte

        if (vales.isEmpty() && guardados.isEmpty()) item { Sossego(Animacao.SENTAR, "Ofereça um mimo.\n${s.outroNome} troca por ossinhos.") }
        if (tenho.isNotEmpty() || cobrei.isNotEmpty()) titulo("Guardados")
        items(cobrei, key = { it.id }) { g ->
            Cupom("${s.outroNome} já sabe", g.titulo, dele.face, dele.quina) { Rosto(s.outroNome, s.corDoOutro, lado = 44.dp) }
        }
        items(tenho, key = { it.id }) { g ->
            Cupom("De ${s.outroNome}", g.titulo, dele.face, dele.quina) { BotaoDoCupom("Usar") { abrir(Assunto.USAR, g.id) } }
        }
        if (doOutro.isNotEmpty()) titulo("De ${s.outroNome}")
        items(doOutro, key = { it.id }) { v ->
            val falta = v.preco - s.ossinhos
            when {
                tenho.any { it.vale == v.id } -> Cupom("Já está guardado", v.titulo, dele.face, dele.quina) {
                    Image(painterResource(R.drawable.ic_certo), null, Modifier.size(34.dp), colorFilter = ColorFilter.tint(Color.White))
                }
                falta > 0 -> Cupom(
                    "${s.ossinhos} de ${v.preco}", v.titulo, dele.face, dele.quina, progresso = s.ossinhos / v.preco.toFloat(),
                ) { PrecoLonge(v.preco, falta, s.corDoOutro) }
                else -> Cupom("Para trocar", v.titulo, dele.face, dele.quina) { Preco(v.preco) { abrir(Assunto.TROCAR, v.id) } }
            }
        }
        if (meus.isNotEmpty()) titulo("Você oferece")
        items(meus, key = { it.id }) { v ->
            val cor = s.minhaCor
            Cupom(contar(v.preco, "ossinho", "ossinhos"), v.titulo, cor.macio, cor.forte.face, cor.tinta) {
                BotaoRedondo(R.drawable.ic_lixo, "Tirar ${v.titulo}", { abrir(Assunto.TIRAR, v.id) }, lado = 48.dp)
            }
        }
        if (meus.isEmpty()) {
            titulo("Que tal oferecer?")
            items(VALES_PRONTOS.take(3), key = { it.titulo }) { IdeiaDeVale(it) { abrir(Assunto.OFERECER, it.titulo) } }
        }
        if (devo.isNotEmpty()) item { Recolhido("${s.outroNome} guardou", devo.size, devidos) { devidos = !devidos } }
        if (devidos) items(devo, key = { it.id }) { g -> Feito(g.titulo, "Ainda não usou", s.outroUid, s) }
        if (gastos.isNotEmpty()) item { Recolhido("Usados", gastos.size, usados) { usados = !usados } }
        if (usados) items(gastos, key = { it.id }) { g -> Feito(g.titulo, "${s.nomeDe(g.para)} usou", g.para, s) }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Contadores(
                // O que chegou pode já ter sido gasto na loja, antes de passar por aqui.
                s, (s.ossinhos - chegando).coerceAtLeast(0), abrirLoja, Modifier.alvoDaFesta(meuGanho, AlvoDaFesta.OSSINHOS),
                Modifier.alvoDaFesta(ganhoDoOutro, AlvoDaFesta.OSSINHOS),
            ) { meuContador[0] = it }
            Seletor(parte, paraVoce.quantos) { parte = it }
            AnimatedContent(
                parte, Modifier.weight(1f),
                transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(90)) },
                label = "parte",
            ) { qual ->
                Box {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        if (qual == Parte.PEDIDOS) listaDePedidos else rememberLazyListState(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) { if (qual == Parte.PEDIDOS) partePedidos() else parteVales() }
                    // A lista some aos poucos atrás do botão, em vez de parar numa linha reta.
                    Spacer(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(28.dp)
                            .background(Brush.verticalGradient(listOf(paleta.fundo.copy(alpha = 0f), paleta.fundo))),
                    )
                }
            }
            BotaoGordo(
                if (parte == Parte.PEDIDOS) "Pedir" else "Criar vale",
                { abrir(if (parte == Parte.PEDIDOS) Assunto.PEDIR else Assunto.OFERECER) },
                Modifier.align(Alignment.CenterHorizontally).padding(top = 2.dp, bottom = 10.dp).widthIn(min = 220.dp),
                icone = R.drawable.obj_ossinho.takeIf { parte == Parte.PEDIDOS } ?: R.drawable.obj_presente,
            )
        }

        AnimatedContent(
            tarefa.erro.takeIf { aberta == null } ?: aviso,
            Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp),
            transitionSpec = { (fadeIn(tween(140)) + scaleIn(spring(dampingRatio = .5f), .97f)) togetherWith fadeOut(tween(120)) },
            label = "aviso",
        ) { texto ->
            if (texto != null) Text(
                texto,
                Modifier.padding(horizontal = 24.dp).clip(CircleShape).background(paleta.tinta)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                color = Color.White, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center,
            )
        }

        CamadaDaFesta(meuGanho, Modifier.matchParentSize())
        CamadaDaFesta(ganhoDoOutro, Modifier.matchParentSize())
        festaDoVale?.let { FestaDoVale(it, Modifier.alvoDaFesta(gasto, AlvoDaFesta.OSSINHOS)) { festaDoVale = null } }
        CamadaDaFesta(gasto, Modifier.matchParentSize())
    }

    val folha = aberta ?: return
    val fechar = {
        aberta = null
        tarefa.erro = null
    }

    @Composable
    fun FolhaDaPergunta(titulo: String, botao: String, tom: Tom, sim: suspend () -> Unit) =
        FolhaDeBaixo(fechar, titulo) { Pergunta(botao, tom, tarefa, fechar) { naFolha(sim) } }

    when (folha.assunto) {
        Assunto.PEDIR -> FolhaDeBaixo(fechar, "Pedir a ${s.outroNome}") {
            NovoPedido(folha.sobre, tarefa) { id, titulo, tamanho ->
                naFolha {
                    acoes.pedir(id, titulo, tamanho)
                    tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                    Sons.tocar(Som.ENVIO)
                    aviso = "Pedido enviado"
                }
            }
        }
        Assunto.DESISTIR -> FolhaDaPergunta("Desistir desse pedido?", "Desistir", Coral) { acoes.apagar(folha.sobre) }
        Assunto.OFERECER -> FolhaDeBaixo(fechar, "Criar vale") {
            NovoVale(folha.sobre, tarefa) { titulo, preco -> naFolha { acoes.oferecer(titulo, preco) } }
        }
        Assunto.TIRAR -> FolhaDaPergunta("Tirar esse vale?", "Tirar", Coral) { acoes.tirarVale(folha.sobre) }
        Assunto.TROCAR -> {
            val v = vales.firstOrNull { it.id == folha.sobre } ?: return LaunchedEffect(folha) { fechar() }
            FolhaDaPergunta("Trocar ${v.preco} ossinhos?", "Trocar", Mel) {
                acoes.comprar(v.id)
                tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                festaDoVale = FestaDoVale("É seu!", v.titulo, "De ${s.outroNome}", s.corDoOutro)
                gasto.comemorar(soOssinhos(v.preco), 0, meuContador[0])
            }
        }
        Assunto.USAR -> {
            val g = guardados.firstOrNull { it.id == folha.sobre } ?: return LaunchedEffect(folha) { fechar() }
            FolhaDaPergunta("Usar agora?", "Usar", paleta.forte) {
                acoes.usar(g.id)
                tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                Sons.tocar(Som.PREMIO)
                festaDoVale = FestaDoVale("Aproveite!", g.titulo, "${s.outroNome} já sabe", s.corDoOutro)
            }
        }
    }
}

internal fun soOssinhos(quantos: Int) = Premio(xp = 0, ossinhos = quantos, subiu = false, aprendeu = false)

private fun LazyListScope.titulo(texto: String) = item(key = texto) {
    Text(texto, Modifier.padding(start = 6.dp, top = 6.dp), style = MaterialTheme.typography.titleMedium)
}

/** Os meus ossinhos abrem a loja. Os da outra pessoa são para onde o prêmio dela voa. */
@Composable
private fun Contadores(
    s: Sessao.Juntos,
    meusAgora: Int,
    abrirLoja: () -> Unit,
    meu: Modifier,
    doOutro: Modifier,
    ondeEstaOMeu: (Offset) -> Unit,
) = Row(
    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
) {
    val meus by animateIntAsState(meusAgora, spring(stiffness = 120f), label = "meus")
    val dele by animateIntAsState(s.ossinhosDoOutro, spring(stiffness = 120f), label = "dele")
    Tecla(
        abrirLoja,
        meu.height(60.dp).onGloballyPositioned { ondeEstaOMeu(it.boundsInRoot().center) }
            .semantics { contentDescription = "${s.ossinhos} ossinhos, abrir a loja" },
        Papel, CircleShape, altura = 4.dp,
    ) {
        Row(
            Modifier.fillMaxHeight().padding(start = 12.dp, end = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(painterResource(R.drawable.obj_ossinho), null, Modifier.size(38.dp))
            Text("$meus", style = MaterialTheme.typography.headlineSmall, color = paleta.tinta)
        }
    }
    Row(
        doOutro.height(48.dp).clip(CircleShape).background(s.corDoOutro.macio).padding(start = 5.dp, end = 14.dp)
            .clearAndSetSemantics { contentDescription = "${s.outroNome} tem " + contar(s.ossinhosDoOutro, "ossinho", "ossinhos") },
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Rosto(s.outroNome, s.corDoOutro, lado = 38.dp)
        Text("$dele", style = MaterialTheme.typography.titleMedium, color = s.corDoOutro.tinta)
        Image(painterResource(R.drawable.obj_ossinho), null, Modifier.size(24.dp))
    }
}

@Composable
private fun Seletor(atual: Parte, pendentes: Int, escolher: (Parte) -> Unit) = Row(
    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
) {
    for (parte in Parte.entries) {
        val aqui = parte == atual
        Tecla(
            { escolher(parte) }, Modifier.weight(1f).height(62.dp).semantics { selected = aqui },
            if (aqui) paleta.forte else Papel, presa = aqui,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(parte.figura), null, Modifier.size(32.dp))
                Text(parte.nome, style = MaterialTheme.typography.titleMedium)
                if (parte == Parte.PEDIDOS && pendentes > 0) Box(
                    Modifier.size(26.dp).clip(CircleShape).background(Coral.face)
                        .clearAndSetSemantics { contentDescription = "$pendentes para você" },
                    contentAlignment = Alignment.Center,
                ) { Text("$pendentes", style = MaterialTheme.typography.labelMedium, color = Color.White) }
            }
        }
    }
}
