package com.victormenegate.ninho.filhote.brincar

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.arte.ALTO_DELE
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.arte.lembrarMania
import com.victormenegate.ninho.filhote.casa.AlvoDaFesta
import com.victormenegate.ninho.filhote.casa.Cenario
import com.victormenegate.ninho.filhote.casa.Festa
import com.victormenegate.ninho.filhote.casa.Ideia
import com.victormenegate.ninho.filhote.casa.Pensamento
import com.victormenegate.ninho.filhote.casa.alvoDaFesta
import com.victormenegate.ninho.filhote.casa.contar
import com.victormenegate.ninho.filhote.casa.escuroEmCima
import com.victormenegate.ninho.filhote.casa.saindoDe
import com.victormenegate.ninho.filhote.casa.tamanhoNoNivel
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Folha
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.RelogioClaro
import com.victormenegate.ninho.tela.pecas.figura
import com.victormenegate.ninho.tela.pecas.imagem
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.sombra
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** Onde as coisas caíram na tela, em pixels: o quadro dele é quadrado, com [lado] de largura. */
internal class Palco(val canto: Offset, val lado: Float) {
    fun naTela(x: Float, y: Float) = canto + Offset(x * lado, y * lado)
    fun noQuadro(ponto: Offset) = (ponto - canto) / lado
}

/**
 * A casa dele ao fundo, ele no meio, [topo] em cima e [embaixo] no pé da tela.
 * [meio] fica entre o cenário e esses dois; [frente], por cima de tudo (o que o dedo carrega).
 */
@Composable
internal fun PalcoDoCuidado(
    filhote: Filhote,
    contrato: Contrato,
    topo: @Composable (Palco) -> Unit,
    embaixo: @Composable (Palco) -> Unit,
    /** Quanto ele toma do que sobra entre os dois. Passando de 1, as orelhas vão por trás do topo. */
    cresce: Float = .92f,
    meio: @Composable BoxScope.(Palco) -> Unit,
    frente: @Composable BoxScope.(Palco) -> Unit,
) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val densidade = LocalDensity.current
    var alturaDoTopo by remember { mutableStateOf(80.dp) }
    var alturaDeBaixo by remember { mutableStateOf(230.dp) }
    val pe = maxHeight - alturaDeBaixo - 16.dp
    val lado = minOf(maxWidth * .98f, (pe - alturaDoTopo) * cresce) * tamanhoNoNivel(filhote.nivel(contrato))
    val palco = with(densidade) { Palco(Offset(((maxWidth - lado) / 2).toPx(), (pe - lado * CHAO).toPx()), lado.toPx()) }

    val cenario = imagem(figura("cenario_" + filhote.cenario))
    RelogioClaro(remember(cenario) { cenario.escuroEmCima() })
    Cenario(cenario, pe, Modifier.fillMaxSize())
    meio(palco)
    Box(
        Modifier.align(Alignment.TopCenter).onSizeChanged { alturaDoTopo = with(densidade) { it.height.toDp() } }
            .statusBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp),
    ) { topo(palco) }
    Box(Modifier.align(Alignment.BottomCenter).onSizeChanged { alturaDeBaixo = with(densidade) { it.height.toDp() } }) { embaixo(palco) }
    frente(palco)
}

/** Ele no lugar dele, com a sombra. [modifier] mexe só nele, não na sombra. */
@Composable
internal fun FilhoteNoPalco(
    palco: Palco,
    animacao: Animacao,
    nome: String,
    vestindo: Map<Lugar, String>,
    modifier: Modifier = Modifier,
    vez: Int = 0,
    /** O que ele faz de vez em quando enquanto espera parado. */
    manias: Map<Animacao, Int> = emptyMap(),
    aoAcabar: () -> Unit = {},
) {
    val lado = with(LocalDensity.current) { palco.lado.toDp() }
    val mania by lembrarMania(manias, livre = animacao == Animacao.PARADO)
    Spacer(
        Modifier.fillMaxSize().drawBehind {
            sombra(palco.naTela(.5f, CHAO - .008f), palco.lado * .62f)
        },
    )
    FilhoteAnimado(
        mania ?: animacao,
        Modifier.offset { IntOffset(palco.canto.x.roundToInt(), palco.canto.y.roundToInt()) }.size(lado)
            .then(modifier).clearAndSetSemantics { contentDescription = nome },
        vestindo,
        vez,
        aoAcabar = { if (mania == null) aoAcabar() },
    )
}

/** O que ele quer ou sente, logo acima do alto da cabeça, para nunca tapar o rosto. */
@Composable
internal fun IdeiaNoPalco(palco: Palco, ideia: Ideia) = Pensamento(ideia, null, Modifier.saindoDe(palco.naTela(.57f, ALTO_DELE)))

/** O que deu errado, com palavras: quem conta é o app, e não ele. */
@Composable
internal fun AvisoNoPalco(palco: Palco, texto: String) =
    Box(Modifier.apontando(palco.naTela(.5f, ALTO_DELE))) { Etiqueta(texto, cor = Color.White) }

/** Voltar, o medidor do que está sendo cuidado e os contadores que recebem o prêmio. */
@Composable
internal fun TopoDoCuidado(
    @DrawableRes icone: Int,
    nome: String,
    valor: Int,
    nivel: Int,
    ossinhos: Int,
    festa: Festa,
    aoVoltar: () -> Unit,
) = Row(
    Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    BotaoRedondo(R.drawable.ic_voltar, "Voltar", aoVoltar)
    val cheio by animateFloatAsState(valor / 100f, spring(dampingRatio = .45f, stiffness = 120f), label = "medidor")
    val cor by animateColorAsState(if (valor >= 60) Folha.face else if (valor >= 30) Mel.face else Coral.face, label = "cor")
    val trilho = paleta.fundo
    Row(
        Modifier.weight(1f).height(52.dp).clip(CircleShape).background(Color.White).padding(start = 8.dp, end = 14.dp)
            .clearAndSetSemantics { contentDescription = "$nome, $valor de 100" },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(pintura(icone), null, Modifier.size(36.dp))
        Spacer(
            Modifier.weight(1f).height(18.dp).drawBehind {
                val canto = CornerRadius(size.height / 2)
                drawRoundRect(trilho, cornerRadius = canto)
                val largura = (size.width * cheio.coerceIn(0f, 1f)).coerceAtLeast(size.height)
                drawRoundRect(cor, size = Size(largura, size.height), cornerRadius = canto)
                drawRoundRect(
                    Color.White.copy(alpha = .35f), Offset(size.height * .4f, size.height * .2f),
                    Size((largura - size.height * .8f).coerceAtLeast(0f), size.height * .22f), canto,
                )
            },
        )
    }
    Box(
        Modifier.alvoDaFesta(festa, AlvoDaFesta.NIVEL).size(48.dp).clip(CircleShape).background(Color.White).padding(4.dp)
            .clip(CircleShape).background(Mel.face).clearAndSetSemantics { contentDescription = "Nível $nivel" },
        contentAlignment = Alignment.Center,
    ) { Text("$nivel", style = MaterialTheme.typography.titleMedium, color = Mel.texto) }
    val contados by animateIntAsState(ossinhos, spring(stiffness = 120f), label = "ossinhos")
    Row(
        Modifier.alvoDaFesta(festa, AlvoDaFesta.OSSINHOS).height(48.dp).clip(CircleShape).background(Color.White)
            .padding(horizontal = 11.dp).clearAndSetSemantics { contentDescription = contar(ossinhos, "ossinho", "ossinhos") },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(pintura(R.drawable.obj_ossinho), null, Modifier.size(26.dp))
        Text("$contados", style = MaterialTheme.typography.labelLarge, color = paleta.tinta, maxLines = 1)
    }
}

/** Arrastar, com os pontos em coordenadas da tela. Soltar sem ter andado é um toque. */
internal fun Modifier.arrastavel(
    chave: Any,
    aoTocar: () -> Unit = {},
    aoBaixar: (Offset) -> Unit = {},
    aoArrastar: (Offset) -> Unit,
    aoSoltar: (Offset) -> Unit = {},
): Modifier = composed {
    val onde = remember { arrayOf(Offset.Zero) }
    val tocar by rememberUpdatedState(aoTocar)
    val baixar by rememberUpdatedState(aoBaixar)
    val arrastar by rememberUpdatedState(aoArrastar)
    val soltar by rememberUpdatedState(aoSoltar)
    onGloballyPositioned { onde[0] = it.positionInRoot() }.pointerInput(chave) {
        awaitEachGesture {
            val dedo = awaitFirstDown()
            var arrastando = false
            var ultimo = onde[0] + dedo.position
            baixar(ultimo)
            while (true) {
                val agora = awaitPointerEvent().changes.firstOrNull { it.id == dedo.id }
                if (agora == null) {
                    soltar(ultimo)
                    break
                }
                ultimo = onde[0] + agora.position
                if (!agora.pressed) {
                    soltar(ultimo)
                    if (!arrastando) tocar()
                    break
                }
                if (!arrastando && (agora.position - dedo.position).getDistance() > viewConfiguration.touchSlop) arrastando = true
                if (arrastando) {
                    agora.consume()
                    arrastar(ultimo)
                }
            }
        }
    }
}

/** O relógio da tela, para as esperas andarem enquanto ela está aberta. */
@Composable
internal fun lembrarAgora(): Long {
    var agora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val ciclo = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(ciclo) {
        ciclo.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                agora = System.currentTimeMillis()
                delay(5_000)
            }
        }
    }
    return agora
}
