package com.victormenegate.ninho.tela

import android.content.Intent
import android.os.SystemClock
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.victormenegate.ninho.R
import com.victormenegate.ninho.ajustes.ContaDe
import com.victormenegate.ninho.ajustes.contaAberta
import com.victormenegate.ninho.datas.porExtenso
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.FilhoteAToa
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.nuvem.Antes
import com.victormenegate.ninho.nuvem.FalhaDeRegra
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.Cabecalho
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.porQueNaoFoi
import java.time.Instant
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Caminho { ESCOLHER, DIGITAR, MANDAR }

/** Quem passou por [TelaConectar] e ganhou um casal merece a [FestaDoEncontro]; quem já entra conectado, não. */
internal var esperandoPar by mutableStateOf(false)

/** O casal que estava guardado. Se é ele que volta, o filhote já tem nome, e a festa não pergunta de novo. */
internal var casalDeAntes: String? = null

/** [antes] é o ninho que a pessoa tinha, se tinha. */
@Composable
fun TelaConectar(antes: Antes?) {
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    var caminho by rememberSaveable { mutableStateOf(Caminho.ESCOLHER) }
    var meuCodigo by rememberSaveable { mutableStateOf<String?>(null) }
    var venceEm by rememberSaveable { mutableLongStateOf(0L) }
    var digitado by rememberSaveable { mutableStateOf("") }
    var erro by remember { mutableStateOf<String?>(null) }
    var ocupado by remember { mutableStateOf(false) }
    var agora by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    LaunchedEffect(antes) {
        esperandoPar = true
        casalDeAntes = (antes as? Antes.Guardado)?.casal
        // Quem saiu foi o outro, e o aviso disso pode não ter chegado: o desenho dele não fica no widget.
        if (antes != null) Nuvem.esquecerPar(contexto)
    }
    LaunchedEffect(venceEm) {
        agora = SystemClock.elapsedRealtime()
        while (agora < venceEm) {
            // De segundo em segundo: com o celular dormindo a espera para, e quem volta no dia seguinte veria valendo um código vencido.
            delay(min(venceEm - agora, 1_000))
            agora = SystemClock.elapsedRealtime()
        }
    }

    fun tentar(acao: suspend () -> Unit) = escopo.launch {
        ocupado = true
        erro = null
        try {
            acao()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FalhaDeRegra) {
            erro = when (e.motivo) {
                "proprio-codigo" -> "Esse código é o seu."
                "muitas-tentativas" -> "Muitas tentativas. Espere 1 hora."
                "ja-tem-casal" -> "Você já tem par."
                "lotado" -> "O Ninho está cheio agora. Tente outro dia."
                else -> "Código errado ou vencido."
            }
        } catch (e: Exception) {
            Log.w("TelaConectar", "convite", e)
            erro = porQueNaoFoi(e)
        } finally {
            ocupado = false
        }
    }

    fun gerar() {
        tentar {
            val c = Nuvem.criarConvite()
            meuCodigo = c.codigo
            venceEm = c.venceEm
        }
    }

    val codigo = meuCodigo?.takeIf { agora < venceEm }
    BackHandler(caminho != Caminho.ESCOLHER) { caminho = Caminho.ESCOLHER; erro = null }
    ConectarConteudo(
        antes = antes,
        caminho = caminho,
        codigo = codigo,
        faltam = venceEm - agora,
        digitado = digitado,
        ocupado = ocupado,
        erro = erro,
        aoEscolher = {
            caminho = it
            erro = null
            if (it == Caminho.MANDAR && codigo == null) gerar()
        },
        aoDigitar = { digitado = it.filter(Char::isDigit).take(6); erro = null },
        aoConectar = { if (digitado.length == 6 && !ocupado) tentar { Nuvem.aceitarConvite(digitado) } },
        aoGerar = ::gerar,
        aoCompartilhar = {
            val texto = Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, convite(codigo.orEmpty()))
            contexto.startActivity(Intent.createChooser(texto, null))
        },
        aoAbrirConta = { contaAberta = ContaDe(par = null, temNinhoGuardado = antes is Antes.Guardado) },
    )
}

private const val TENHO_UM_CODIGO = "Tenho um código"

/** Quem recebe pode nunca ter ouvido falar do app: a mensagem diz o que é e onde pôr o código. */
internal fun convite(codigo: String) =
    "Vem cuidar de um filhote comigo! Instale o Ninho, entre e toque em “$TENHO_UM_CODIGO”: ${codigo.chunked(3).joinToString(" ")}"

internal fun quantoVale(faltam: Long): String {
    val minutos = (faltam + 59_999) / 60_000
    return if (minutos > 60) "Vale por ${(minutos + 59) / 60} horas" else "Vale por $minutos min"
}

/** Em 30 dias o ano não faz diferença. */
internal fun oQueHouve(antes: Antes): String = when (antes) {
    Antes.Apagado -> "Seu par apagou a conta, e o ninho foi junto."
    is Antes.Guardado -> {
        val ate = Instant.ofEpochMilli(antes.ate).atZone(ZoneId.systemDefault()).toLocalDate()
        "O ninho de vocês está guardado até ${ate.porExtenso(hoje = ate)}. Se vocês dois se juntarem de novo, ele volta."
    }
}

@Composable
fun ConectarConteudo(
    antes: Antes?,
    caminho: Caminho,
    codigo: String?,
    /** Até o [codigo] vencer, em ms. */
    faltam: Long,
    digitado: String,
    ocupado: Boolean,
    erro: String?,
    aoEscolher: (Caminho) -> Unit,
    aoDigitar: (String) -> Unit,
    aoConectar: () -> Unit,
    aoGerar: () -> Unit,
    aoCompartilhar: () -> Unit,
    aoAbrirConta: () -> Unit,
) = Column(Modifier.fillMaxSize().safeDrawingPadding()) {
    val titulo = when (caminho) {
        Caminho.ESCOLHER -> "Juntar vocês"
        Caminho.DIGITAR -> "Digite o código"
        Caminho.MANDAR -> "Seu código"
    }
    Cabecalho(titulo, Modifier.padding(horizontal = 20.dp), if (caminho == Caminho.ESCOLHER) null else ({ aoEscolher(Caminho.ESCOLHER) }))

    val escolhendo = caminho == Caminho.ESCOLHER
    if (caminho == Caminho.MANDAR) Mandar(codigo, faltam, ocupado, erro, aoGerar, aoCompartilhar)
    else Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, if (escolhendo) Alignment.CenterVertically else Alignment.Top),
    ) {
        if (escolhendo) {
            var vez by remember { mutableIntStateOf(0) }
            when (antes) {
                null -> FilhoteAnimado(Animacao.FELIZ, Modifier.size(200.dp), vez = vez) { vez++ }
                Antes.Apagado -> FilhoteAnimado(Animacao.PARADO, Modifier.size(200.dp), vez = vez) { vez++ }
                // Dorme até vocês voltarem. Deitado, ele deixa vazia a metade de cima do quadro.
                is Antes.Guardado -> FilhoteAnimado(
                    Animacao.DORMINDO, Modifier.height(130.dp).wrapContentSize(Alignment.BottomCenter, unbounded = true).size(220.dp),
                )
            }
            if (antes != null) Text(oQueHouve(antes), textAlign = TextAlign.Center)
            // Na ordem em que o casal faz, e já na cor que cada um ganha: quem cria o código fica azul.
            Escolha("Criar código", R.drawable.obj_presente, Paleta.AZUL.forte) { aoEscolher(Caminho.MANDAR) }
            Escolha(TENHO_UM_CODIGO, R.drawable.obj_envelope, Paleta.ROXO.forte) { aoEscolher(Caminho.DIGITAR) }
            BotaoTexto("Conta", aoAbrirConta, cor = paleta.tintaFraca)
        } else {
            val foco = remember { FocusRequester() }
            LaunchedEffect(Unit) { foco.requestFocus() }
            BasicTextField(
                digitado,
                aoDigitar,
                Modifier.fillMaxWidth().padding(top = 24.dp).focusRequester(foco).semantics { contentDescription = "Código de 6 dígitos" },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { aoConectar() }),
                decorationBox = { Caixinhas(digitado, comCursor = true) },
            )
            Aviso(erro)
            BotaoGordo(if (ocupado) "Um instante…" else "Conectar", aoConectar, Modifier.fillMaxWidth(), ligado = digitado.length == 6 && !ocupado)
        }
    }
}

/** O código em cima, o botão embaixo e ele no meio, esperando junto. */
@Composable
private fun ColumnScope.Mandar(
    codigo: String?, faltam: Long, ocupado: Boolean, erro: String?, aoGerar: () -> Unit, aoCompartilhar: () -> Unit,
) = Column(
    Modifier.weight(1f).fillMaxWidth().padding(20.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(14.dp),
) {
    Caixinhas(codigo.orEmpty(), comCursor = false)
    if (erro != null) Aviso(erro)
    else Text(
        if (codigo != null) quantoVale(faltam) else if (ocupado) "Um instante…" else "Código vencido",
        style = MaterialTheme.typography.titleMedium,
        color = paleta.tintaFraca,
    )
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
        val lado = min(min(maxWidth, maxHeight - 40.dp), 320.dp).coerceAtLeast(0.dp)
        if (lado >= PEQUENO_DEMAIS) Box(Modifier.padding(top = 40.dp).size(lado)) {
            FilhoteAToa(Modifier.fillMaxSize())
            if (codigo != null) Espera(Modifier.align(Alignment.TopCenter).wrapContentWidth(unbounded = true).offset(y = (-34).dp))
        }
    }
    if (codigo != null || ocupado) BotaoGordo("Compartilhar", aoCompartilhar, Modifier.fillMaxWidth(), Mel, R.drawable.ic_mandar, ligado = codigo != null)
    else BotaoGordo(if (erro != null) "Tentar de novo" else "Novo código", aoGerar, Modifier.fillMaxWidth(), Mel)
}

/** Balão dele, com as reticências pulando uma de cada vez. */
@Composable
private fun Espera(modifier: Modifier) {
    val passo by rememberInfiniteTransition(label = "espera").animateFloat(
        0f, 4f, infiniteRepeatable(tween(1_600, easing = LinearEasing)), label = "passo",
    )
    Row(
        modifier.drawBehind {
            val bico = Path().apply {
                moveTo(center.x - 11.dp.toPx(), size.height - 1)
                lineTo(center.x + 1.dp.toPx(), size.height + 12.dp.toPx())
                lineTo(center.x + 11.dp.toPx(), size.height - 1)
            }
            drawPath(bico, Color.White)
        }.background(Color.White, RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text("Esperando seu amor", Modifier.padding(end = 3.dp), style = MaterialTheme.typography.labelLarge, color = paleta.tinta)
        repeat(3) { i ->
            Box(
                Modifier.graphicsLayer { translationY = -5.dp.toPx() * sin((passo - i * .5f).coerceIn(0f, 1f) * PI.toFloat()) }
                    .size(7.dp).background(paleta.forte.face, CircleShape),
            )
        }
    }
}

@Composable
private fun Escolha(texto: String, figura: Int, tom: Tom, aoTocar: () -> Unit) =
    Tecla(aoTocar, Modifier.fillMaxWidth(), tom, RoundedCornerShape(30.dp), altura = 8.dp) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 26.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Image(pintura(figura), null, Modifier.size(60.dp))
            Text(texto, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
        }
    }

/** Seis caixas, em dois grupos de três: é assim que se dita um código. */
@Composable
private fun Caixinhas(texto: String, comCursor: Boolean) = Row(
    Modifier.fillMaxWidth().wrapContentWidth().widthIn(max = 420.dp).fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
) {
    repeat(6) { i ->
        if (i == 3) Spacer(Modifier.size(6.dp))
        val aqui = comCursor && i == texto.length
        BoxWithConstraints(
            Modifier.weight(1f).aspectRatio(.7f).clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .border(if (aqui) 4.dp else 2.dp, if (aqui) paleta.forte.face else paleta.macio, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            // Do tamanho da caixa, e não do texto do sistema: já é o maior que cabe.
            val numero = with(LocalDensity.current) { (maxWidth * .95f).toSp() }
            Text(
                texto.getOrNull(i)?.toString().orEmpty(),
                style = MaterialTheme.typography.displaySmall.copy(fontSize = numero, lineHeight = numero),
                color = paleta.tinta,
            )
        }
    }
}

@Composable
private fun Aviso(erro: String?) {
    if (erro != null) Text(erro, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
}
