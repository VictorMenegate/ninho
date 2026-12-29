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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.casa.AlvoDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDaFesta
import com.victormenegate.ninho.filhote.casa.alvoDaFesta
import com.victormenegate.ninho.filhote.casa.contar
import com.victormenegate.ninho.filhote.casa.lembrarFesta
import com.victormenegate.ninho.humor.lembrarHoje
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.FolhaDeBaixo
import com.victormenegate.ninho.tela.pecas.Pergunta
import com.victormenegate.ninho.tela.pecas.Rosto
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.Tarefa
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.lembrarTarefa
import com.victormenegate.ninho.tela.pecas.pintura
import java.io.Serializable
import java.time.LocalDate
import kotlinx.coroutines.delay

/** O que a tela manda fazer. As que falam com o servidor lançam `FalhaDeRegra`. */
class Acoes(
    val pedir: suspend (id: String, titulo: String, tamanho: Tamanho, repete: Repete?) -> Unit = { _, _, _, _ -> },
    val fazer: suspend (pedido: String) -> Unit = {},
    val confirmar: suspend (pedido: String, ok: Boolean) -> Unit = { _, _ -> },
    val apagar: suspend (pedido: String) -> Unit = {},
    val parar: suspend (pedido: String) -> Unit = {},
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

internal enum class Assunto { PEDIR, DESISTIR, PARAR, OFERECER, TIRAR, TROCAR, USAR }

/**
 * A folha aberta por cima da tela, uma de cada vez. [sobre] é o id de que a pergunta fala, ou o título
 * com que o formulário já abre. Só textos, para a folha continuar aberta quando a tela gira.
 */
private data class Aberta(val assunto: Assunto, val sobre: String) : Serializable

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
    hoje: LocalDate = lembrarHoje(s),
) {
    var parte by rememberSaveable { mutableStateOf(Parte.PEDIDOS) }
    var aberta by rememberSaveable { mutableStateOf<Aberta?>(null) }
    val dobras = rememberSaveable { mutableStateOf(emptySet<String>()) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var festaDoVale by remember { mutableStateOf<FestaDoVale?>(null) }
    var ganhei by remember { mutableStateOf(emptyList<Pedido>()) }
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
    val rolagem = rememberLazyListState()

    val novos = ganhosDesde(vistoAte, s.uid, pedidos)
    val chegando = novos.sumOf { it.ossinhos }
    LaunchedEffect(novos.maxOfOrNull { it.confirmadoEm }) {
        if (novos.isEmpty()) return@LaunchedEffect
        ganhei = novos
        delay(100)
        // Quem entra no alto de uma lista com chaves fica escondido acima dela.
        if (parte == Parte.PEDIDOS) rolagem.animateScrollToItem(0)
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
                "ainda-nao" -> "Ainda não é o dia."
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

    val paraVoce = paraVoce(s.uid, pedidos, guardados, hoje)
    val mao = NosCartoes(
        estado = { id -> if (!tarefa.ocupada) Botao.LIGADO else if (tocado == id) Botao.ESPERANDO else Botao.PARADO },
        fazer = { p ->
            noCartao(p.id) {
                acoes.fazer(p.id)
                tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                Sons.tocar(if (p.pagaNaHora) Som.PREMIO else Som.ENVIO)
                aviso = if (p.pagaNaHora) "${s.outroNome} já sabe" else "Agora é com ${s.outroNome}"
            }
        },
        confirmar = { p, de ->
            noCartao(p.id) {
                acoes.confirmar(p.id, true)
                tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                ganhoDoOutro.comemorar(soOssinhos(p.ossinhos), 0, de)
                aviso = "+${p.ossinhos} para ${s.outroNome}"
            }
        },
        devolver = { p ->
            noCartao(p.id) {
                acoes.confirmar(p.id, false)
                aviso = "Voltou para ${s.outroNome}"
            }
        },
        cumprir = { g ->
            noCartao(g.id) {
                acoes.cumprir(g.id)
                tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                Sons.tocar(Som.CERTO)
                aviso = "Mimo entregue!"
            }
        },
        abrir = ::abrir,
    )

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
                        if (qual == Parte.PEDIDOS) rolagem else rememberLazyListState(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (qual == Parte.VALES) listaDeVales(s, vales, guardados, dobras, ::abrir)
                        else listaDePedidos(
                            s, pedidos, paraVoce, hoje, ganhei,
                            Modifier.onGloballyPositioned { cartaoDoGanho[0] = it.boundsInRoot().center }, dobras, mao,
                        )
                    }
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
                icone = parte.figura,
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

    FolhaAberta(
        aberta ?: return, s, pedidos, vales, guardados, tarefa,
        fechar = { aberta = null; tarefa.erro = null },
        pedir = { id, titulo, tamanho, repete ->
            naFolha {
                acoes.pedir(id, titulo, tamanho, repete)
                tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                Sons.tocar(Som.ENVIO)
                aviso = "Pedido enviado"
            }
        },
        desistir = { naFolha { acoes.apagar(it) } },
        parar = {
            naFolha {
                acoes.parar(it)
                aviso = "Não volta mais"
            }
        },
        oferecer = { titulo, preco -> naFolha { acoes.oferecer(titulo, preco) } },
        tirar = { naFolha { acoes.tirarVale(it) } },
        trocar = { v ->
            naFolha {
                acoes.comprar(v.id)
                tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                festaDoVale = FestaDoVale("É seu!", v.titulo, "De ${s.outroNome}", s.corDoOutro)
                gasto.comemorar(soOssinhos(v.preco), 0, meuContador[0])
            }
        },
        usar = { g ->
            naFolha {
                acoes.usar(g.id)
                tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                Sons.tocar(Som.PREMIO)
                festaDoVale = FestaDoVale("Aproveite!", g.titulo, "${s.outroNome} já sabe", s.corDoOutro)
            }
        },
    )
}

@Composable
private fun FolhaAberta(
    folha: Aberta,
    s: Sessao.Juntos,
    pedidos: List<Pedido>,
    vales: List<Vale>,
    guardados: List<Guardado>,
    tarefa: Tarefa,
    fechar: () -> Unit,
    pedir: (id: String, titulo: String, tamanho: Tamanho, repete: Repete?) -> Unit,
    desistir: (pedido: String) -> Unit,
    parar: (pedido: String) -> Unit,
    oferecer: (titulo: String, preco: Int) -> Unit,
    tirar: (vale: String) -> Unit,
    trocar: (Vale) -> Unit,
    usar: (Guardado) -> Unit,
) {
    @Composable
    fun Perguntar(titulo: String, botao: String, tom: Tom, sim: () -> Unit) =
        FolhaDeBaixo(fechar, titulo) { Pergunta(botao, tom, tarefa, fechar, sim = sim) }

    when (folha.assunto) {
        Assunto.PEDIR -> FolhaDeBaixo(fechar, "Pedir a ${s.outroNome}") { NovoPedido(s, folha.sobre, tarefa, pedir) }
        Assunto.DESISTIR -> {
            val volta = pedidos.any { it.id == folha.sobre && it.repete != null }
            Perguntar(if (volta) "Desistir de vez?" else "Desistir desse pedido?", "Desistir", Coral) { desistir(folha.sobre) }
        }
        Assunto.PARAR -> Perguntar("Parar de repetir?", "Parar", Coral) { parar(folha.sobre) }
        Assunto.OFERECER -> FolhaDeBaixo(fechar, "Criar vale") { NovoVale(folha.sobre, tarefa, oferecer) }
        Assunto.TIRAR -> Perguntar("Tirar esse vale?", "Tirar", Coral) { tirar(folha.sobre) }
        // O vale pode sumir com a pergunta aberta: a outra pessoa tirou.
        Assunto.TROCAR -> {
            val v = vales.firstOrNull { it.id == folha.sobre } ?: return LaunchedEffect(folha) { fechar() }
            Perguntar("Trocar ${v.preco} ossinhos?", "Trocar", Mel) { trocar(v) }
        }
        Assunto.USAR -> {
            val g = guardados.firstOrNull { it.id == folha.sobre } ?: return LaunchedEffect(folha) { fechar() }
            Perguntar("Usar agora?", "Usar", paleta.forte) { usar(g) }
        }
    }
}

internal fun soOssinhos(quantos: Int) = Premio(xp = 0, ossinhos = quantos, subiu = false, aprendeu = false)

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
            Image(pintura(R.drawable.obj_ossinho), null, Modifier.size(38.dp))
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
        Image(pintura(R.drawable.obj_ossinho), null, Modifier.size(24.dp))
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
                Image(pintura(parte.figura), null, Modifier.size(32.dp))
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
