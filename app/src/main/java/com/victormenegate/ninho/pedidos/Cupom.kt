package com.victormenegate.ninho.pedidos

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.casa.Confete
import com.victormenegate.ninho.filhote.casa.contar
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.granulado

private val CANHOTO = 108.dp

/** Cupom com um picote em cima e outro embaixo, onde o canhoto se destaca. */
private object Picotado : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = with(density) {
        val corpo = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(24.dp.toPx()))) }
        val x = size.width - CANHOTO.toPx()
        val raio = 11.dp.toPx()
        val mordidas = Path().apply {
            addOval(Rect(Offset(x, 0f), raio))
            addOval(Rect(Offset(x, size.height), raio))
        }
        Outline.Generic(Path.combine(PathOperation.Difference, corpo, mordidas))
    }
}

/** [progresso] desenha quanto já se juntou, ao lado do [rotulo]. */
@Composable
fun Cupom(
    rotulo: String,
    titulo: String,
    cor: Color,
    quina: Color,
    texto: Color = Color.White,
    modifier: Modifier = Modifier,
    progresso: Float? = null,
    canhoto: @Composable BoxScope.() -> Unit,
) = Box(modifier.fillMaxWidth().clip(Picotado).background(quina).padding(bottom = 6.dp)) {
    DentroDoCupom(rotulo, titulo, texto, Modifier.clip(Picotado).background(cor).granulado(), progresso, canhoto)
}

/** Só o contorno: um vale que ainda não existe. Tocar leva a criar. */
@Composable
internal fun IdeiaDeVale(ideia: ValePronto, aoTocar: () -> Unit) {
    val cor = paleta
    DentroDoCupom(
        contar(ideia.preco, "ossinho", "ossinhos"), ideia.titulo, cor.tinta,
        Modifier.clip(Picotado).background(Color.White.copy(alpha = .5f)).clickable(role = Role.Button, onClick = aoTocar).drawBehind {
            drawOutline(
                Picotado.createOutline(size, layoutDirection, this), cor.forte.face.copy(alpha = .55f),
                // Metade do traço cai fora do recorte.
                style = Stroke(5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 7.dp.toPx()))),
            )
        },
    ) { Image(painterResource(R.drawable.ic_mais), null, Modifier.size(34.dp), colorFilter = ColorFilter.tint(cor.forte.face)) }
}

@Composable
private fun DentroDoCupom(
    rotulo: String,
    titulo: String,
    texto: Color,
    modifier: Modifier,
    progresso: Float? = null,
    canhoto: @Composable BoxScope.() -> Unit,
) = Row(
    modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = 92.dp)
        .drawBehind {
            val x = size.width - CANHOTO.toPx()
            drawLine(
                texto.copy(alpha = .55f), Offset(x, 18.dp.toPx()), Offset(x, size.height - 18.dp.toPx()),
                strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 9.dp.toPx())),
            )
        },
    verticalAlignment = Alignment.CenterVertically,
) {
    Image(painterResource(figuraDoVale(titulo)), null, Modifier.padding(start = 14.dp).size(46.dp))
    Column(Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(titulo, style = MaterialTheme.typography.titleMedium, color = texto, maxLines = 3, overflow = TextOverflow.Ellipsis)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (progresso != null) Box(Modifier.weight(1f).height(12.dp).clip(CircleShape).background(texto.copy(alpha = .28f))) {
                Box(Modifier.fillMaxWidth(progresso.coerceIn(0f, 1f)).fillMaxHeight().clip(CircleShape).background(Mel.face))
            }
            Text(rotulo, style = MaterialTheme.typography.labelMedium, color = texto, maxLines = 1)
        }
    }
    Box(Modifier.width(CANHOTO).fillMaxHeight(), contentAlignment = Alignment.Center, content = canhoto)
}

@Composable
fun Preco(preco: Int, aoTocar: () -> Unit) = Tecla(
    aoTocar,
    Modifier.width(84.dp).height(56.dp).semantics { contentDescription = "Trocar por " + contar(preco, "ossinho", "ossinhos") },
    Papel, altura = 5.dp,
) { Valor(preco) }

/** Ainda não dá para comprar: o preço fica legível, sem cara de botão. */
@Composable
fun PrecoLonge(preco: Int, falta: Int, cor: Paleta) = Box(
    Modifier.width(84.dp).height(50.dp).clip(RoundedCornerShape(22.dp)).background(cor.macio)
        .clearAndSetSemantics { contentDescription = contar(preco, "ossinho", "ossinhos") + ", faltam $falta" },
    Alignment.Center,
) { Valor(preco, cor.tinta) }

@Composable
private fun Valor(preco: Int, cor: Color = Papel.texto) =
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("$preco", style = MaterialTheme.typography.titleMedium, color = cor)
        Image(painterResource(R.drawable.obj_ossinho), null, Modifier.size(26.dp))
    }

@Composable
fun BotaoDoCupom(texto: String, aoTocar: () -> Unit) =
    Tecla(aoTocar, Modifier.width(84.dp).height(56.dp), Mel, altura = 5.dp) {
        Text(texto, style = MaterialTheme.typography.labelLarge)
    }

/** Comprar e usar um vale: ele grande no meio e o filhote pulando. */
internal class FestaDoVale(val grito: String, val titulo: String, val rotulo: String, val cor: Paleta)

@Composable
internal fun FestaDoVale(festa: FestaDoVale, doCupom: Modifier, aoFechar: () -> Unit) {
    val entrada = remember { Animatable(.9f) }
    LaunchedEffect(Unit) { entrada.animateTo(1f, spring(dampingRatio = .45f, stiffness = 320f)) }
    BackHandler(onBack = aoFechar)
    Box(
        // Segura os toques: a tela de baixo não pode reagir durante a festa.
        Modifier.fillMaxSize().background(festa.cor.macio).pointerInput(Unit) { detectTapGestures {} },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(24.dp).graphicsLayer { scaleX = entrada.value; scaleY = entrada.value },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            var vez by remember { mutableIntStateOf(0) }
            FilhoteAnimado(Animacao.PULO, Modifier.size(240.dp), vez = vez) { vez++ }
            Text(festa.grito, style = MaterialTheme.typography.displayLarge, color = festa.cor.tinta, textAlign = TextAlign.Center)
            Cupom(festa.rotulo, festa.titulo, festa.cor.forte.face, festa.cor.forte.quina, modifier = doCupom) {
                Image(painterResource(R.drawable.ic_certo), null, Modifier.size(34.dp), colorFilter = ColorFilter.tint(Color.White))
            }
            BotaoGordo("Oba!", aoFechar, Modifier.padding(top = 18.dp).widthIn(min = 200.dp), Mel)
        }
        Confete(Modifier.fillMaxSize())
    }
}
