package com.victormenegate.ninho.recados

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.BOCA
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.casa.CartaoDoRecado
import com.victormenegate.ninho.filhote.filhoteAoVivo
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Creme
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.aoVivo
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.Cabecalho
import com.victormenegate.ninho.tela.pecas.Cartao
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.Rosto
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.lembrarTarefa
import com.victormenegate.ninho.tela.pecas.pintura
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val MAXIMO = 140

/** Até aqui sobra papel, e o contador seria só mais um número na tela. */
private const val QUASE_CHEIO = 100
private val SUGESTOES = listOf("Cheguei bem", "Saudade", "Te amo")

/** O texto com a sugestão no fim; `null` quando ela não cabe. */
internal fun comSugestao(texto: String, sugestao: String): String? =
    "${texto.trimEnd()} $sugestao".trimStart().takeIf { it.length <= MAXIMO }

@Composable
fun TelaRecado(s: Sessao.Juntos, nav: Navegador) {
    val bilhetes by aoVivo(s, "recados", emptyList()) { recados(s) }
    val filhote by filhoteAoVivo(s)
    val abertos = lembrarAbertos(s, bilhetes)
    RecadoConteudo(
        s, bilhetes, filhote?.vestindo.orEmpty(), ::mandarRecado, nav::voltar,
        rascunho = lembrarRascunho(s), fechados = bilhetes.fechados(s, abertos.ids), aoAbrir = abertos::abrir,
    )
}

/**
 * [bilhetes] vem do mais novo para o mais velho, e os [fechados] aparecem como envelope. [aoSair] fecha a tela,
 * na volta ou depois da entrega.
 */
@Composable
fun RecadoConteudo(
    s: Sessao.Juntos,
    bilhetes: List<Recado>,
    vestindo: Map<Lugar, String>,
    mandar: suspend (id: String, texto: String) -> Unit,
    aoSair: () -> Unit,
    modifier: Modifier = Modifier,
    rascunho: Rascunho = remember { Rascunho() },
    fechados: List<Recado> = emptyList(),
    aoAbrir: (Recado) -> Unit = {},
) = Box(modifier.fillMaxSize()) {
    val texto = rascunho.texto
    var lendo by remember { mutableStateOf<Recado?>(null) }
    var levando by remember { mutableStateOf<String?>(null) }
    val tarefa = lembrarTarefa()
    val foco = LocalFocusManager.current
    val entrega = remember { Entrega() }
    val escopo = rememberCoroutineScope()
    val lista = rememberLazyListState()
    val papel = remember { FocusRequester() }
    val naoLeu = bilhetes.firstOrNull { it.autor == s.uid }?.visto == false

    // Foi, mas a resposta se perdeu no caminho ou a pessoa saiu antes dela: o papel volta em branco.
    LaunchedEffect(bilhetes, levando) {
        if (levando != null || bilhetes.none { it.id == rascunho.id }) return@LaunchedEffect
        rascunho.limpar()
        tarefa.erro = null
    }

    fun enviar() {
        val recado = texto.text.trim()
        if (recado.isEmpty() || levando != null) return
        foco.clearFocus()
        tarefa.fazer {
            levando = recado
            try {
                coroutineScope {
                    // Grava enquanto ele corre; sem rede a chamada não pode prender a tela.
                    val pedido = async { runCatching { withTimeout(15_000) { mandar(rascunho.id, recado) } } }
                    entrega.correr()
                    pedido.await().getOrElse {
                        // O estouro do prazo é um cancelamento e passaria calado pela Tarefa.
                        if (it is kotlinx.coroutines.TimeoutCancellationException) throw java.io.IOException(it)
                        throw it
                    }
                }
                Sons.tocar(Som.ENVIO)
                rascunho.limpar()
                aoSair()
            } catch (e: Exception) {
                levando = null
                entrega.voltar()
                throw e
            }
        }
    }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding(), lista,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Cabecalho("Recado", aoVoltar = aoSair) }
        item {
            Box {
                Papelzinho(s, texto, { rascunho.escrever(it.copy(it.text.take(MAXIMO))) }, papel, Modifier.padding(top = 96.dp))
                // Ele espera sentado na beirada do papel.
                FilhoteAnimado(
                    Animacao.PARADO,
                    Modifier.align(Alignment.TopEnd).padding(end = 14.dp).offset(y = 104.dp - 128.dp * CHAO).size(128.dp),
                    vestindo,
                )
                if (naoLeu) Etiqueta(
                    "Ainda não leu",
                    Modifier.padding(top = 50.dp), cor = Color.White, icone = R.drawable.obj_envelope,
                )
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SUGESTOES.forEach { sugestao ->
                    val junto = comSugestao(texto.text, sugestao)
                    Tecla(
                        { junto?.let { rascunho.escrever(TextFieldValue(it, TextRange(it.length))) } },
                        Modifier.weight(if (sugestao.length > 8) 1.4f else 1f),
                        Papel.copy(texto = paleta.tinta), RoundedCornerShape(18.dp), altura = 4.dp, ligado = junto != null,
                    ) {
                        Box(Modifier.defaultMinSize(minHeight = 48.dp).padding(horizontal = 4.dp), Alignment.Center) {
                            Text(sugestao, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BotaoGordo(
                    "Mandar", ::enviar, Modifier.fillMaxWidth(),
                    icone = R.drawable.obj_envelope, ligado = texto.text.isNotBlank() && levando == null,
                )
                tarefa.erro?.let {
                    Text(it, Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                }
            }
        }
        items(fechados, key = { it.id }) { Envelope(s, it) { aoAbrir(it); lendo = it } }
        items((bilhetes - fechados.toSet()).take(12), key = { it.id }) { Bilhete(s, it) }
    }

    AnimatedContent(
        lendo, Modifier.matchParentSize(),
        transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
        label = "recado",
    ) { aberto ->
        if (aberto != null) CartaoDoRecado(
            aberto.texto, s.outroNome, s.corDoOutro,
            aoResponder = {
                lendo = null
                // Com a lista rolada o papel nem existe, e o foco não teria onde pousar.
                escopo.launch { lista.scrollToItem(0); papel.requestFocus() }
            },
            aoFechar = { lendo = null },
        )
    }
    levando?.let { CenaDaEntrega(s, it, vestindo, entrega) }
}

@Composable
private fun Papelzinho(s: Sessao.Juntos, texto: TextFieldValue, aoMudar: (TextFieldValue) -> Unit, foco: FocusRequester, modifier: Modifier) {
    val linha = paleta.macio
    val estilo = MaterialTheme.typography.headlineSmall.copy(color = paleta.tinta, lineHeight = 34.sp)
    Cartao(modifier.fillMaxWidth(), cor = Creme, quina = paleta.forte.face, recuo = 18.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Rosto(s.outroNome, s.corDoOutro, lado = 34.dp)
            Text("Para ${s.outroNome}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 1)
            if (texto.text.length >= QUASE_CHEIO) Text("${texto.text.length}/$MAXIMO", style = MaterialTheme.typography.labelMedium, color = paleta.tintaFraca)
        }
        BasicTextField(
            texto, aoMudar,
            Modifier.fillMaxWidth().padding(top = 10.dp).focusRequester(foco).semantics { contentDescription = "Seu recado" },
            textStyle = estilo,
            cursorBrush = SolidColor(paleta.forte.face),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            minLines = 3,
            decorationBox = { campo ->
                Box(
                    Modifier.fillMaxWidth().drawBehind {
                        // Pautas, uma por linha escrita.
                        val passo = 34.sp.toPx()
                        var y = passo - 1.dp.toPx()
                        while (y <= size.height + 1) {
                            drawLine(linha, Offset(0f, y), Offset(size.width, y), 2.dp.toPx())
                            y += passo
                        }
                    },
                ) {
                    if (texto.text.isEmpty()) Text("Escreva aqui", style = estilo, color = paleta.tintaFraca.copy(alpha = .6f))
                    campo()
                }
            },
        )
    }
}

@Composable
private fun quando(s: Sessao.Juntos, recado: Recado) = remember(recado.em, s.fuso) {
    Instant.ofEpochMilli(recado.em).atZone(ZoneId.of(s.fuso)).format(DateTimeFormatter.ofPattern("dd/MM HH:mm"))
}

/** O que chegou e ainda não foi lido: abrir é a graça, então a lista não entrega o texto. */
@Composable
private fun Envelope(s: Sessao.Juntos, recado: Recado, aoAbrir: () -> Unit) = Tecla(aoAbrir, Modifier.fillMaxWidth(), s.corDoOutro.forte) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(pintura(R.drawable.obj_envelope), null, Modifier.size(52.dp).graphicsLayer { rotationZ = -8f })
        Column(Modifier.weight(1f)) {
            Text("Recado novo", style = MaterialTheme.typography.titleMedium)
            Text("${s.outroNome} · ${quando(s, recado)}", style = MaterialTheme.typography.labelMedium)
        }
        Text("Abrir", style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun Bilhete(s: Sessao.Juntos, recado: Recado) {
    val meu = recado.autor == s.uid
    val cor = s.corDe(recado.autor)
    Box(Modifier.fillMaxWidth(), if (meu) Alignment.CenterEnd else Alignment.CenterStart) {
        Column(
            Modifier.widthIn(max = 280.dp)
                .graphicsLayer { rotationZ = if (meu) 1.2f else -1.2f }
                .clip(RoundedCornerShape(20.dp)).background(cor.macio).padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = if (meu) Alignment.End else Alignment.Start,
        ) {
            Text(recado.texto, style = MaterialTheme.typography.titleMedium, color = cor.tinta)
            val estado = if (!meu) "" else if (recado.visto) " · lido" else " · não lido"
            Text("${s.nomeDe(recado.autor)} · ${quando(s, recado)}$estado", style = MaterialTheme.typography.labelMedium, color = cor.tintaFraca)
        }
    }
}

/** O tempo da entrega: o papel vira envelope, o envelope vai para a boca e ele sai correndo. */
private class Entrega {
    val dobra = Animatable(0f)
    val voo = Animatable(0f)
    val corrida = Animatable(0f)
    var animacao by mutableStateOf(Animacao.PARADO)
    var naBoca by mutableStateOf(false)

    suspend fun correr() {
        dobra.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        delay(150)
        voo.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        naBoca = true
        delay(350)
        animacao = Animacao.CORRENDO
        delay(250)
        corrida.animateTo(1f, tween(900, easing = FastOutLinearInEasing))
    }

    suspend fun voltar() {
        dobra.snapTo(0f)
        voo.snapTo(0f)
        corrida.snapTo(0f)
        animacao = Animacao.PARADO
        naBoca = false
    }
}

@Composable
private fun CenaDaEntrega(s: Sessao.Juntos, texto: String, vestindo: Map<Lugar, String>, entrega: Entrega) {
    // Enquanto ele leva, voltar e tocar não fazem nada.
    BackHandler {}
    val contexto = LocalContext.current
    BoxWithConstraints(
        Modifier.fillMaxSize().background(paleta.macio).pointerInput(Unit) { detectTapGestures {} }.clipToBounds(),
    ) {
        val lado = min(maxWidth * .86f, maxHeight * .46f)
        val esquerda = (maxWidth - lado) / 2
        val topo = maxHeight * .72f - lado * CHAO
        val papel = min(maxWidth - 64.dp, 300.dp)

        Text(
            if (entrega.corrida.value < 1f) "Ele leva!" else "Entregando...",
            Modifier.fillMaxWidth().padding(top = maxHeight * .80f),
            style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center,
        )
        FilhoteAnimado(
            entrega.animacao,
            Modifier.offset(esquerda, topo).size(lado).graphicsLayer {
                translationX = entrega.corrida.value * (this@BoxWithConstraints.maxWidth - esquerda).toPx()
            },
            vestindo,
            segurando = if (entrega.naBoca) "envelope" else null,
        )

        // O bilhete encolhe no alto e vira o envelope, que desce até a boca.
        val partida = Offset(.5f, .22f)
        if (entrega.dobra.value < 1f) {
            Box(Modifier.fillMaxWidth().padding(top = maxHeight * partida.y - 60.dp), Alignment.TopCenter) {
                Cartao(
                    Modifier.size(width = papel, height = 150.dp).graphicsLayer {
                        val d = entrega.dobra.value
                        scaleX = 1 - .6f * d
                        scaleY = 1 - .7f * d
                        rotationZ = -8f * d
                        alpha = 1 - ((d - .55f) / .45f).coerceIn(0f, 1f)
                    },
                    cor = Creme, quina = s.minhaCor.forte.face,
                ) {
                    Text(
                        texto, Modifier.fillMaxSize(), color = s.minhaCor.tinta, textAlign = TextAlign.Center,
                        style = if (texto.length <= 60) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        if (!entrega.naBoca && entrega.dobra.value > .5f) {
            val grande = 150.dp
            Image(
                pintura(R.drawable.obj_envelope), null,
                Modifier.size(grande).graphicsLayer {
                    val v = entrega.voo.value
                    val de = Offset(this@BoxWithConstraints.maxWidth.toPx() * partida.x, this@BoxWithConstraints.maxHeight.toPx() * partida.y)
                    val ate = Offset((esquerda + lado * BOCA.x).toPx(), (topo + lado * BOCA.y).toPx())
                    translationX = de.x + (ate.x - de.x) * v - size.width / 2
                    translationY = de.y + (ate.y - de.y) * v - size.height / 2
                    // Chega do tamanho que o envelope tem na boca dele.
                    val escala = 1f + (lado * .22f / grande - 1f) * v
                    scaleX = escala
                    scaleY = escala
                    alpha = ((entrega.dobra.value - .5f) / .5f).coerceIn(0f, 1f)
                },
            )
        }
    }
}
