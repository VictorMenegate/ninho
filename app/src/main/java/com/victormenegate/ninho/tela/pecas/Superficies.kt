package com.victormenegate.ninho.tela.pecas

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.paleta
import kotlin.random.Random

private const val GRAO = 160

private val grao by lazy {
    val sorte = Random(7)
    val pontos = IntArray(GRAO * GRAO) {
        val forca = sorte.nextInt(12)
        if (sorte.nextBoolean()) forca shl 24 else (forca shl 24) or 0xFFFFFF
    }
    val bitmap = Bitmap.createBitmap(pontos, GRAO, GRAO, Bitmap.Config.ARGB_8888)
    ShaderBrush(ImageShader(bitmap.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
}

/** Grão fino de papel por cima da cor chapada. Tira o ar de plástico sem chamar atenção. */
fun Modifier.granulado(): Modifier = drawWithContent {
    drawRect(grao, blendMode = BlendMode.SrcOver)
    drawContent()
}

/** Bloco de cor. [quina] desenha a mesma borda grossa de baixo dos botões. */
@Composable
fun Cartao(
    modifier: Modifier = Modifier,
    cor: Color = Color.White,
    corDoTexto: Color = paleta.tinta,
    quina: Color? = null,
    forma: Shape = MaterialTheme.shapes.large,
    recuo: Dp = 18.dp,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    val face = @Composable { m: Modifier ->
        Column(m.clip(forma).background(cor).granulado().padding(recuo)) {
            CompositionLocalProvider(LocalContentColor provides corDoTexto) { conteudo() }
        }
    }
    if (quina == null) face(modifier)
    else Box(modifier.clip(forma).background(quina).padding(bottom = 6.dp), propagateMinConstraints = true) { face(Modifier) }
}

/** O que ficou atrás de uma camada de tela cheia: sem isto, o leitor de tela continua lendo os botões de lá. */
fun Modifier.coberto(sim: Boolean): Modifier = if (sim) clearAndSetSemantics {} else this

/** Título de tela, com voltar à esquerda e uma ação opcional à direita. */
@Composable
fun Cabecalho(titulo: String, modifier: Modifier = Modifier, aoVoltar: (() -> Unit)? = null, acao: @Composable () -> Unit = {}) = Row(
    modifier.fillMaxWidth().heightIn(min = 64.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
) {
    if (aoVoltar != null) BotaoRedondo(R.drawable.ic_voltar, "Voltar", aoVoltar)
    Text(
        titulo,
        Modifier.weight(1f).semantics { heading() },
        style = MaterialTheme.typography.headlineSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    acao()
}

/** Bolinha com a inicial, na cor da pessoa. */
@Composable
fun Rosto(nome: String, cor: Paleta, modifier: Modifier = Modifier, lado: Dp = 40.dp) = Box(
    modifier.size(lado).clip(CircleShape).background(cor.forte.face).granulado(),
    contentAlignment = Alignment.Center,
) {
    Text(nome.take(1).uppercase(), color = Color.White, style = MaterialTheme.typography.titleMedium)
}

@Composable
fun Etiqueta(texto: String, modifier: Modifier = Modifier, cor: Color = paleta.macio, corDoTexto: Color = paleta.tinta, @DrawableRes icone: Int? = null) = Row(
    modifier.clip(CircleShape).background(cor).padding(horizontal = 12.dp, vertical = 5.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    if (icone != null) Image(pintura(icone), null, Modifier.size(20.dp))
    Text(texto, color = corDoTexto, style = MaterialTheme.typography.labelMedium, maxLines = 1)
}

/** O que cabe em [maximo] letras, sem partir um emoji ao meio. */
internal fun String.caber(maximo: Int): String = take(maximo).let { if (length > maximo && it.last().isHighSurrogate()) it.dropLast(1) else it }

@Composable
fun Campo(
    valor: String,
    aoMudar: (String) -> Unit,
    rotulo: String,
    modifier: Modifier = Modifier,
    maximo: Int = 120,
    linhas: Int = 1,
    teclado: KeyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
    aoConfirmar: (() -> Unit)? = null,
) = TextField(
    valor,
    // Colado de outro lugar, o texto traz quebras que uma linha só não mostra e o servidor recusa.
    { aoMudar((if (linhas == 1) it.replace(Regex("\\s*\n\\s*"), " ") else it).caber(maximo)) },
    modifier.fillMaxWidth(),
    placeholder = { Text(rotulo) },
    singleLine = linhas == 1,
    maxLines = linhas,
    shape = RoundedCornerShape(20.dp),
    textStyle = MaterialTheme.typography.bodyLarge,
    keyboardOptions = teclado,
    keyboardActions = KeyboardActions(onDone = { aoConfirmar?.invoke() ?: defaultKeyboardAction(ImeAction.Done) }),
    colors = TextFieldDefaults.colors(
        focusedContainerColor = paleta.fundo,
        unfocusedContainerColor = paleta.fundo,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        focusedPlaceholderColor = paleta.tintaFraca,
        unfocusedPlaceholderColor = paleta.tintaFraca,
    ),
)

/** A beirada de baixo some no [fundo] enquanto há o que rolar: cortada seca, parece que a lista acabou. */
@Composable
fun Modifier.continuaEmbaixo(lista: ScrollableState, fundo: Color): Modifier {
    val forca by animateFloatAsState(if (lista.canScrollForward) 1f else 0f, label = "continua")
    return drawWithContent {
        drawContent()
        val alto = 40.dp.toPx()
        val topo = size.height - alto
        if (forca > 0f) drawRect(Brush.verticalGradient(listOf(fundo.copy(alpha = 0f), fundo), topo, size.height), Offset(0f, topo), Size(size.width, alto), forca)
    }
}

/** Folha que sobe de baixo para criar ou escolher algo sem sair da tela. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolhaDeBaixo(aoFechar: () -> Unit, titulo: String, conteudo: @Composable ColumnScope.() -> Unit) = ModalBottomSheet(
    aoFechar,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    containerColor = Color.White,
    contentColor = paleta.tinta,
) {
    ConteudoDaFolha(titulo, conteudo)
}

/** Separado da folha para poder ser fotografado nos testes. */
@Composable
fun ConteudoDaFolha(titulo: String, conteudo: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 20.dp).navigationBarsPadding().imePadding(),
    verticalArrangement = Arrangement.spacedBy(14.dp),
) {
    Text(titulo, style = MaterialTheme.typography.headlineSmall)
    conteudo()
}

@Composable
fun Vazio(@DrawableRes figura: Int, titulo: String, modifier: Modifier = Modifier, texto: String? = null, acao: @Composable BoxScope.() -> Unit = {}) = Column(
    modifier.fillMaxWidth().padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
) {
    Image(pintura(figura), null, Modifier.size(120.dp))
    Text(titulo, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    if (texto != null) Text(texto, color = paleta.tintaFraca, textAlign = TextAlign.Center)
    Box { acao() }
}
