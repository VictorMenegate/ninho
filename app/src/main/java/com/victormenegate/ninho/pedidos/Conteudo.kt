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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.casa.AlvoDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDaFesta
import com.victormenegate.ninho.filhote.casa.alvoDaFesta
import com.victormenegate.ninho.filhote.casa.lembrarFesta
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Folha
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.Cartao
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.Rosto
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.lembrarTarefa
import kotlinx.coroutines.delay

/** O que a tela manda fazer. As que falam com o servidor lançam `FalhaDeRegra`. */
class Acoes(
    val pedir: suspend (titulo: String, tamanho: Tamanho) -> Unit = { _, _ -> },
    val fazer: suspend (pedido: String) -> Unit = {},
    val confirmar: suspend (pedido: String, ok: Boolean) -> Unit = { _, _ -> },
    val apagar: suspend (pedido: String) -> Unit = {},
    val oferecer: (titulo: String, preco: Int) -> Unit = { _, _ -> },
    val tirarVale: (vale: String) -> Unit = {},
    val comprar: suspend (vale: String) -> Unit = {},
    val usar: suspend (guardado: String) -> Unit = {},
)

private enum class Parte(val nome: String, val figura: Int) {
    PEDIDOS("Pedidos", R.drawable.obj_lista),
    VALES("Vales", R.drawable.obj_presente),
}

/** A folha aberta por cima da tela, uma de cada vez. */
private sealed interface Aberta {
    data object NovoPedido : Aberta
    data object NovoVale : Aberta
    class Pergunta(val titulo: String, val botao: String, val tom: Tom?, val sim: () -> Unit) : Aberta
}

@Composable
fun PedidosConteudo(
    s: Sessao.Juntos,
    pedidos: List<Pedido>,
    vales: List<Vale>,
    guardados: List<Guardado>,
    acoes: Acoes,
    abrirLoja: () -> Unit = {},
) {
    var parte by rememberSaveable { mutableStateOf(Parte.PEDIDOS) }
    var aberta by remember { mutableStateOf<Aberta?>(null) }
    var historico by rememberSaveable { mutableStateOf(false) }
    var devidos by rememberSaveable { mutableStateOf(false) }
    var usados by rememberSaveable { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var comprado by remember { mutableStateOf<Vale?>(null) }
    val tarefa = lembrarTarefa()
    val tremor = LocalHapticFeedback.current
    // Duas festas porque o destino muda: o ganho voa para a outra pessoa, o gasto para o vale.
    val ganho = lembrarFesta()
    val gasto = lembrarFesta()
    val meuContador = remember { arrayOf(Offset.Unspecified) }

    LaunchedEffect(tarefa.erro) {
        if (tarefa.erro != null) {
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

    fun fazer(p: Pedido) = tentar {
        acoes.fazer(p.id)
        tremor.performHapticFeedback(HapticFeedbackType.Confirm)
        aviso = "Agora é com ${s.outroNome}"
    }

    fun confirmar(p: Pedido, de: Offset) = tentar {
        acoes.confirmar(p.id, true)
        tremor.performHapticFeedback(HapticFeedbackType.Confirm)
        ganho.comemorar(Premio(p.ossinhos, 0, subiu = false, aprendeu = false), 0, de)
        aviso = "+${p.ossinhos} para ${s.outroNome}"
    }

    fun devolver(p: Pedido) = tentar {
        acoes.confirmar(p.id, false)
        aviso = "Voltou para ${s.outroNome}"
    }

    fun apagar(p: Pedido) {
        aberta = Aberta.Pergunta("Desistir desse pedido?", "Desistir", Coral) { tentar { acoes.apagar(p.id) } }
    }

    fun comprar(v: Vale) {
        aberta = Aberta.Pergunta("Trocar ${v.preco} ossinhos?", "Trocar", Mel) {
            tentar {
                acoes.comprar(v.id)
                tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                comprado = v
                gasto.comemorar(Premio(v.preco, 0, subiu = false, aprendeu = false), 0, meuContador[0])
            }
        }
    }

    fun usar(g: Guardado) {
        aberta = Aberta.Pergunta("Usar agora?", "Usar", null) {
            tentar {
                acoes.usar(g.id)
                tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                aviso = "${s.outroNome} já sabe"
            }
        }
    }

    val paraFazer = pedidos.filter { it.para == s.uid && it.estado == Estado.ABERTO }
    val paraConfirmar = pedidos.filter { it.de == s.uid && it.estado == Estado.FEITO }
    val comOutro = pedidos.filter {
        (it.de == s.uid && it.estado == Estado.ABERTO) || (it.para == s.uid && it.estado == Estado.FEITO)
    }
    val feitos = pedidos.filter { it.estado == Estado.CONFIRMADO }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Contadores(s, abrirLoja, Modifier.alvoDaFesta(ganho, AlvoDaFesta.OSSINHOS)) { meuContador[0] = it }
            Seletor(parte, paraFazer.size + paraConfirmar.size) { parte = it }
            AnimatedContent(
                parte, Modifier.weight(1f),
                transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(90)) },
                label = "parte",
            ) { qual ->
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (qual == Parte.PEDIDOS) {
                        if (pedidos.isEmpty()) item { SemPedidos(s) }
                        if (paraFazer.size + paraConfirmar.size > 0) titulo("Para você")
                        else if (pedidos.isNotEmpty()) item { TudoEmDia() }
                        items(paraConfirmar, key = { it.id }) { p ->
                            Conferir(p, s, !tarefa.ocupada, { de -> confirmar(p, de) }, { devolver(p) })
                        }
                        items(paraFazer, key = { it.id }) { p -> Fazer(p, s, !tarefa.ocupada) { fazer(p) } }
                        if (comOutro.isNotEmpty()) titulo("Com ${s.outroNome}")
                        items(comOutro, key = { it.id }) { p ->
                            Esperando(p, s, if (p.de == s.uid) ({ apagar(p) }) else null)
                        }
                        if (feitos.isNotEmpty()) item { Recolhido("Feitos", feitos.size, historico) { historico = !historico } }
                        if (historico) items(feitos, key = { it.id }) { p -> Feito(p, s) }
                    } else {
                        val doOutro = vales.filter { it.de == s.outroUid }
                        val meus = vales.filter { it.de == s.uid }
                        val tenho = guardados.filter { it.para == s.uid && !it.usado }
                        val devo = guardados.filter { it.de == s.uid && !it.usado }
                        val gastos = guardados.filter { it.usado }
                        if (vales.isEmpty() && guardados.isEmpty()) item { SemVales(s) }
                        if (tenho.isNotEmpty()) titulo("Guardados")
                        items(tenho, key = { it.id }) { g ->
                            val cor = s.corDe(g.de)
                            Cupom("De ${s.nomeDe(g.de)}", g.titulo, cor.forte.face, cor.forte.quina) {
                                BotaoDoCupom("Usar", !tarefa.ocupada) { usar(g) }
                            }
                        }
                        if (doOutro.isNotEmpty()) titulo("De ${s.outroNome}")
                        items(doOutro, key = { it.id }) { v ->
                            val cor = s.corDe(v.de)
                            val jaTem = tenho.any { it.vale == v.id }
                            val falta = v.preco - s.ossinhos
                            Cupom(
                                if (jaTem) "Já está guardado" else if (falta > 0) "Faltam $falta" else "Para trocar",
                                v.titulo, cor.forte.face, cor.forte.quina,
                            ) {
                                if (jaTem) Image(painterResource(R.drawable.ic_certo), "Guardado", Modifier.size(34.dp), colorFilter = ColorFilter.tint(Color.White))
                                else Preco(v.preco, falta <= 0 && !tarefa.ocupada) { comprar(v) }
                            }
                        }
                        if (meus.isNotEmpty()) titulo("Você oferece")
                        else if (doOutro.isNotEmpty() || guardados.isNotEmpty()) item { Dica("Ofereça um vale para ${s.outroNome}.") }
                        items(meus, key = { it.id }) { v ->
                            val cor = s.minhaCor
                            Cupom("${v.preco} ossinhos", v.titulo, cor.macio, cor.forte.face, cor.tinta) {
                                BotaoRedondo(R.drawable.ic_lixo, "Tirar ${v.titulo}", {
                                    aberta = Aberta.Pergunta("Tirar esse vale?", "Tirar", Coral) { acoes.tirarVale(v.id) }
                                }, lado = 48.dp)
                            }
                        }
                        if (devo.isNotEmpty()) item {
                            Recolhido("${s.outroNome} guardou", devo.size, devidos) { devidos = !devidos }
                        }
                        if (devidos) items(devo, key = { "devo" + it.id }) { g -> Linha(g.titulo, "Ainda não usou", s.corDoOutro, s.outroNome) }
                        if (gastos.isNotEmpty()) item { Recolhido("Usados", gastos.size, usados) { usados = !usados } }
                        if (usados) items(gastos, key = { "usado" + it.id }) { g ->
                            Linha(g.titulo, "${s.nomeDe(g.para)} usou", s.corDe(g.para), s.nomeDe(g.para))
                        }
                    }
                }
            }
            BotaoGordo(
                if (parte == Parte.PEDIDOS) "Pedir" else "Criar vale",
                { aberta = if (parte == Parte.PEDIDOS) Aberta.NovoPedido else Aberta.NovoVale },
                Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp, bottom = 10.dp).widthIn(min = 220.dp),
                icone = R.drawable.obj_ossinho.takeIf { parte == Parte.PEDIDOS } ?: R.drawable.obj_presente,
            )
        }

        AnimatedContent(
            tarefa.erro ?: aviso,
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

        CamadaDaFesta(ganho, Modifier.matchParentSize())
        comprado?.let { v ->
            SeuVale(v, s.nomeDe(v.de), s.corDe(v.de), Modifier.alvoDaFesta(gasto, AlvoDaFesta.OSSINHOS)) { comprado = null }
        }
        CamadaDaFesta(gasto, Modifier.matchParentSize())
    }

    val fechar = { aberta = null }
    when (val folha = aberta) {
        Aberta.NovoPedido -> FolhaDoPedido(s.outroNome, fechar) { titulo, tamanho ->
            fechar()
            tentar {
                acoes.pedir(titulo, tamanho)
                tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                aviso = "Pedido enviado"
            }
        }
        Aberta.NovoVale -> FolhaDoVale(fechar) { titulo, preco ->
            fechar()
            acoes.oferecer(titulo, preco)
        }
        is Aberta.Pergunta -> FolhaDaPergunta(folha.titulo, folha.botao, folha.tom ?: paleta.forte, fechar) {
            fechar()
            folha.sim()
        }
        null -> Unit
    }
}

private fun LazyListScope.titulo(texto: String) = item(key = texto) {
    Text(texto, Modifier.padding(start = 6.dp, top = 6.dp), style = MaterialTheme.typography.titleMedium)
}

/** Os meus ossinhos abrem a loja. Os da outra pessoa são para onde o prêmio voa. */
@Composable
private fun Contadores(s: Sessao.Juntos, abrirLoja: () -> Unit, doOutro: Modifier, ondeEstaOMeu: (Offset) -> Unit) = Row(
    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
) {
    val meus by animateIntAsState(s.ossinhos, spring(stiffness = 120f), label = "meus")
    val dele by animateIntAsState(s.ossinhosDoOutro, spring(stiffness = 120f), label = "dele")
    Tecla(
        abrirLoja,
        Modifier.height(60.dp).onGloballyPositioned { ondeEstaOMeu(it.boundsInRoot().center) }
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
            .clearAndSetSemantics { contentDescription = "${s.outroNome} tem ${s.ossinhosDoOutro} ossinhos" },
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
            { escolher(parte) }, Modifier.weight(1f).height(62.dp),
            if (aqui) paleta.forte else Papel, presa = aqui,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(parte.figura), null, Modifier.size(32.dp))
                Text(parte.nome, style = MaterialTheme.typography.titleMedium)
                if (parte == Parte.PEDIDOS && pendentes > 0) Box(
                    Modifier.size(26.dp).clip(CircleShape).background(Coral.face),
                    contentAlignment = Alignment.Center,
                ) { Text("$pendentes", style = MaterialTheme.typography.labelMedium, color = Color.White) }
            }
        }
    }
}

@Composable
private fun Ganho(ossinhos: Int, modifier: Modifier = Modifier) = Etiqueta(
    "+$ossinhos", modifier, cor = Color.White, corDoTexto = Papel.texto, icone = R.drawable.obj_ossinho,
)

@Composable
private fun Fazer(p: Pedido, s: Sessao.Juntos, ligado: Boolean, aoFazer: () -> Unit) {
    val cor = s.corDe(p.de)
    Cartao(cor = cor.forte.face, corDoTexto = Color.White, quina = cor.forte.quina) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${s.nomeDe(p.de)} pediu", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Ganho(p.ossinhos)
        }
        Text(p.titulo, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.headlineSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
        if (p.devolvido) Text("Quase! Falta um tiquinho.", style = MaterialTheme.typography.bodyMedium)
        BotaoGordo("Fiz!", aoFazer, Modifier.fillMaxWidth().padding(top = 14.dp), Mel, R.drawable.obj_pata, ligado)
    }
}

@Composable
private fun Conferir(p: Pedido, s: Sessao.Juntos, ligado: Boolean, aoConfirmar: (de: Offset) -> Unit, aoDevolver: () -> Unit) {
    val cor = s.corDe(p.para)
    val botao = remember { arrayOf(Offset.Unspecified) }
    Cartao(cor = cor.macio, corDoTexto = cor.tinta, quina = cor.forte.face) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Rosto(s.nomeDe(p.para), cor, lado = 34.dp)
            Text("${s.nomeDe(p.para)} fez!", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Ganho(p.ossinhos)
        }
        Text(p.titulo, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.headlineSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
        BotaoGordo(
            "Confirmar", { aoConfirmar(botao[0]) },
            Modifier.fillMaxWidth().padding(top = 14.dp).onGloballyPositioned { botao[0] = it.boundsInRoot().center },
            Folha, ligado = ligado,
        )
        BotaoTexto("Ainda não", { if (ligado) aoDevolver() }, Modifier.align(Alignment.CenterHorizontally), cor = cor.tinta)
    }
}

@Composable
private fun Esperando(p: Pedido, s: Sessao.Juntos, aoApagar: (() -> Unit)?) = Cartao(recuo = 12.dp) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Rosto(s.outroNome, s.corDoOutro, lado = 44.dp)
        Column(Modifier.weight(1f)) {
            Text(p.titulo, style = MaterialTheme.typography.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Image(painterResource(R.drawable.obj_ossinho), "Ossinhos", Modifier.size(20.dp))
                Text("${p.ossinhos}", style = MaterialTheme.typography.labelMedium)
                Text(
                    when {
                        p.estado == Estado.FEITO -> "${s.outroNome} vai conferir"
                        p.devolvido -> "Voltou para ${s.outroNome}"
                        else -> "${s.outroNome} vai fazer"
                    },
                    Modifier.padding(start = 6.dp),
                    style = MaterialTheme.typography.bodyMedium, color = paleta.tintaFraca, maxLines = 1,
                )
            }
        }
        if (aoApagar != null) BotaoRedondo(R.drawable.ic_lixo, "Desistir de ${p.titulo}", aoApagar, lado = 48.dp)
    }
}

@Composable
private fun Feito(p: Pedido, s: Sessao.Juntos) =
    Linha(p.titulo, "${s.nomeDe(p.para)} ganhou ${p.ossinhos}", s.corDe(p.para), s.nomeDe(p.para))

@Composable
private fun Linha(titulo: String, texto: String, cor: Paleta, nome: String) = Row(
    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(Color.White.copy(alpha = .65f)).padding(12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
) {
    Rosto(nome, cor, lado = 34.dp)
    Column(Modifier.weight(1f)) {
        Text(titulo, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(texto, style = MaterialTheme.typography.bodyMedium, color = paleta.tintaFraca, maxLines = 1)
    }
}

@Composable
private fun Recolhido(nome: String, quantos: Int, aberto: Boolean, alternar: () -> Unit) =
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        BotaoTexto(if (aberto) "Esconder" else "$nome ($quantos)", alternar, cor = paleta.tintaFraca)
    }

@Composable
private fun Dica(texto: String) =
    Text(texto, Modifier.fillMaxWidth().padding(12.dp), color = paleta.tintaFraca, textAlign = TextAlign.Center)

@Composable
private fun TudoEmDia() = Row(
    Modifier.fillMaxWidth().padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
    verticalAlignment = Alignment.CenterVertically,
) {
    FilhoteAnimado(Animacao.FELIZ, Modifier.size(84.dp))
    Text("Tudo em dia!", style = MaterialTheme.typography.titleMedium)
}

/** O vazio ensina mostrando: um exemplo do que aparece aqui. */
@Composable
private fun Exemplo(frase: String, amostra: @Composable () -> Unit) = Column(
    Modifier.fillMaxWidth().padding(top = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(10.dp),
) {
    FilhoteAnimado(Animacao.SENTAR, Modifier.size(150.dp))
    Text(frase, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    Spacer(Modifier.height(4.dp))
    Text("Exemplo", style = MaterialTheme.typography.labelMedium, color = paleta.tintaFraca)
    amostra()
}

@Composable
private fun SemPedidos(s: Sessao.Juntos) = Exemplo("Peça algo.\n${s.outroNome} faz e ganha ossinhos.") {
    Cartao(cor = Color.White.copy(alpha = .75f), recuo = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Buscar o bolo", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Etiqueta("+10", icone = R.drawable.obj_ossinho)
        }
    }
}

@Composable
private fun SemVales(s: Sessao.Juntos) = Exemplo("Ofereça um mimo.\n${s.outroNome} troca por ossinhos.") {
    val cor = s.minhaCor
    Cupom("30 ossinhos", "Massagem", cor.macio, cor.forte.face, cor.tinta) {
        Image(painterResource(R.drawable.obj_coracao), null, Modifier.size(44.dp))
    }
}
