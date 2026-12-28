package com.victormenegate.ninho.recados

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAToa
import com.victormenegate.ninho.filhote.casa.CartaoDoRecado
import com.victormenegate.ninho.filhote.filhoteAoVivo
import com.victormenegate.ninho.foto.Polaroide
import com.victormenegate.ninho.mandar.TopoDeMandar
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Creme
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.aoVivo
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.Cartao
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.Rosto
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.caber
import com.victormenegate.ninho.tela.pecas.coberto
import com.victormenegate.ninho.tela.pecas.lembrarTarefa
import com.victormenegate.ninho.tela.pecas.pintura
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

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
        rascunho = lembrarRascunho(s), fechados = bilhetes.fechados(s, abertos.ids), aoAbrir = abertos::abrir, trocar = nav::trocar,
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
    trocar: (Rota) -> Unit = {},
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
                entrega.levar { mandar(rascunho.id, recado) }
                rascunho.limpar()
                aoSair()
            } catch (e: Exception) {
                levando = null
                throw e
            }
        }
    }

    Column(Modifier.fillMaxSize().coberto(lendo != null || levando != null).statusBarsPadding().navigationBarsPadding().imePadding()) {
        TopoDeMandar(Rota.RECADO, trocar, aoSair)
        LazyColumn(
            Modifier.weight(1f), lista,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Box {
                    Papelzinho(s, texto, { rascunho.escrever(it.copy(it.text.caber(MAXIMO))) }, papel, Modifier.padding(top = 96.dp))
                    // Ele espera sentado na beirada do papel.
                    FilhoteAToa(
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
            items((bilhetes - fechados.toSet()).take(12), key = { it.id }) { Bilhete(s, it) { lendo = it } }
        }
    }

    AnimatedContent(
        lendo, Modifier.matchParentSize(),
        transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
        label = "recado",
    ) { aberto ->
        if (aberto != null) CartaoDoRecado(
            s, aberto,
            aoResponder = {
                lendo = null
                // Com a lista rolada o papel nem existe, e o foco não teria onde pousar.
                escopo.launch { lista.scrollToItem(0); papel.requestFocus() }
            },
            aoFechar = { lendo = null },
        )
    }
    levando?.let {
        // Enquanto ele leva, voltar não faz nada.
        BackHandler {}
        CenaDaEntrega(s, vestindo, entrega) { Dobravel(s, it) }
    }
}

/** O bilhete escrito, no começo da entrega. */
@Composable
private fun Dobravel(s: Sessao.Juntos, texto: String) = Cartao(
    Modifier.padding(horizontal = 32.dp).widthIn(max = 300.dp).fillMaxWidth().height(150.dp), cor = Creme, quina = s.minhaCor.forte.face,
) {
    Text(
        texto, Modifier.fillMaxSize(), color = s.minhaCor.tinta, textAlign = TextAlign.Center,
        style = if (texto.length <= 60) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
    )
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
            Text(if (recado.foto != null) "Foto nova" else "Recado novo", style = MaterialTheme.typography.titleMedium)
            Text("${s.outroNome} · ${quando(s, recado)}", style = MaterialTheme.typography.labelMedium)
        }
        Text("Abrir", style = MaterialTheme.typography.labelLarge)
    }
}

/** O que já foi lido. A foto é pequena aqui, e tocar nela abre de novo. */
@Composable
private fun Bilhete(s: Sessao.Juntos, recado: Recado, aoVer: () -> Unit) {
    val meu = recado.autor == s.uid
    val cor = s.corDe(recado.autor)
    Box(Modifier.fillMaxWidth(), if (meu) Alignment.CenterEnd else Alignment.CenterStart) {
        Column(
            Modifier.widthIn(max = 280.dp)
                .graphicsLayer { rotationZ = if (meu) 1.2f else -1.2f }
                .clip(RoundedCornerShape(20.dp)).background(cor.macio)
                .then(if (recado.foto != null) Modifier.clickable(onClickLabel = "Ver a foto", onClick = aoVer) else Modifier)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = if (meu) Alignment.End else Alignment.Start,
        ) {
            recado.foto?.let { Polaroide(it, 148.dp, Modifier.padding(top = 4.dp, bottom = 6.dp)) }
            if (recado.texto.isNotEmpty()) Text(recado.texto, style = MaterialTheme.typography.titleMedium, color = cor.tinta)
            val estado = if (!meu) "" else if (recado.visto) " · lido" else " · não lido"
            Text("${s.nomeDe(recado.autor)} · ${quando(s, recado)}$estado", style = MaterialTheme.typography.labelMedium, color = cor.tintaFraca)
        }
    }
}
