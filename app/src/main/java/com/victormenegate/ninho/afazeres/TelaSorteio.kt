package com.victormenegate.ninho.afazeres

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.text.TextAutoSize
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.casa.Confete
import com.victormenegate.ninho.filhote.filhoteAoVivo
import com.victormenegate.ninho.humor.lembrarHoje
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Folha
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.aoVivo
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoFigura
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.Cabecalho
import com.victormenegate.ninho.tela.pecas.Esperando
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.pintura
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

/** O tempo de uma volta dele pelo tapete, cheirando. */
private const val FAREJA_MS = 2_000

/** A festa de quem topou, antes de voltar para a lista. */
private const val FESTA_MS = 1_800L

@Composable
fun TelaSorteio(s: Sessao.Juntos, nav: Navegador) {
    val hoje = lembrarHoje(s)
    val planos by aoVivo<List<Afazer>?>(s, "afazeres", null) { afazeres(s) }
    val filhote by filhoteAoVivo(s)
    SorteioConteudo(planos ?: return Esperando(), hoje, filhote?.vestindo.orEmpty(), nav::voltar, { salvarAfazer(s, it.copy(dia = hoje)) }, nav::voltar)
}

/** Ele cheira tudo e volta com um plano na boca. [aoTopar] recebe o escolhido, e [aoAcabar] vem depois da festa. */
@Composable
fun SorteioConteudo(
    planos: List<Afazer>,
    hoje: LocalDate,
    vestindo: Map<Lugar, String> = emptyMap(),
    aoVoltar: () -> Unit = {},
    aoTopar: (Afazer) -> Unit = {},
    aoAcabar: () -> Unit = {},
    acaso: Random = Random,
) {
    var tipo by rememberSaveable { mutableStateOf<Tipo?>(null) }
    var sairam by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var farejando by rememberSaveable { mutableStateOf(true) }
    var topou by rememberSaveable { mutableStateOf(false) }
    var vez by remember { mutableIntStateOf(0) }
    val tremor = LocalHapticFeedback.current

    val opcoes = planos.sorteaveis(hoje, tipo)
    val plano = opcoes.firstOrNull { it.id == sairam.lastOrNull() }

    fun trazer(de: Tipo? = tipo) {
        tipo = de
        sairam = ArrayList(sortear(planos.sorteaveis(hoje, de), sairam, acaso))
        farejando = true
        vez++
    }

    // Também quando a outra pessoa apaga ou faz o que ele acabou de trazer.
    LaunchedEffect(plano?.id) { if (plano == null && opcoes.isNotEmpty() && !topou) trazer() }
    LaunchedEffect(vez) {
        if (!farejando) return@LaunchedEffect
        delay(FAREJA_MS.toLong())
        farejando = false
        tremor.performHapticFeedback(HapticFeedbackType.Confirm)
        Sons.tocar(Som.LATIDO, volume = .8f)
    }
    LaunchedEffect(topou) {
        if (!topou) return@LaunchedEffect
        delay(FESTA_MS)
        aoAcabar()
    }

    Box(Modifier.fillMaxSize()) {
        if (topou) Confete(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Cabecalho("O que a gente faz?", aoVoltar = aoVoltar)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                for (um in listOf(null) + Tipo.entries) BotaoFigura(
                    um?.figura ?: R.drawable.obj_dado, um?.nome ?: "Tudo", { trazer(um) }, Modifier.weight(1f),
                    if (um == tipo) paleta.forte else Papel, figuraDp = 38.dp,
                    ligado = !topou && planos.sorteaveis(hoje, um).isNotEmpty(), escolhido = um == tipo,
                )
            }
            Nome(if (farejando) null else plano, topou, Modifier.weight(.42f))
            Tapete(farejando, topou, plano, opcoes.map { it.tipo }.distinct(), vez, vestindo, Modifier.weight(.58f))
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(10.dp)) {
                val podeEscolher = !farejando && plano != null && !topou
                BotaoGordo("Outro", { trazer() }, Modifier.weight(1f), Papel.copy(texto = paleta.tinta), ligado = podeEscolher && opcoes.size > 1)
                BotaoGordo(
                    "Bora!",
                    {
                        topou = true
                        Sons.tocar(Som.PREMIO)
                        aoTopar(plano!!)
                    },
                    Modifier.weight(1.5f), Folha, ligado = podeEscolher,
                )
            }
        }
    }
}

/** O plano em letras grandes. O lugar dele não muda de tamanho, para nada pular quando chega. */
@Composable
private fun Nome(plano: Afazer?, topou: Boolean, modifier: Modifier) = AnimatedContent(
    plano,
    modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    transitionSpec = { (fadeIn(tween(120)) + scaleIn(spring(dampingRatio = .5f, stiffness = 500f), .7f)) togetherWith fadeOut(tween(90)) },
    contentKey = { it?.id },
    label = "nome",
) { um ->
    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        if (um == null) Text("Hmm…", style = MaterialTheme.typography.headlineSmall, color = paleta.tintaFraca)
        else {
            Text(if (topou) "Hoje tem!" else "Que tal…", style = MaterialTheme.typography.titleMedium, color = paleta.tintaFraca)
            Text(
                um.texto, Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.displaySmall.copy(lineHeight = 1.06.em),
                autoSize = TextAutoSize.StepBased(20.sp, MaterialTheme.typography.displaySmall.fontSize),
                textAlign = TextAlign.Center, maxLines = 4, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Enquanto fareja ele anda entre o que há para escolher; depois vem de frente com um na boca. */
@Composable
private fun Tapete(
    farejando: Boolean,
    topou: Boolean,
    plano: Afazer?,
    tipos: List<Tipo>,
    vez: Int,
    vestindo: Map<Lugar, String>,
    modifier: Modifier,
) = BoxWithConstraints(modifier.fillMaxWidth(), Alignment.BottomCenter) {
    val volta = remember { Animatable(0f) }
    val chega = remember { Animatable(1f) }
    val rabo = remember { Animatable(0f) }
    LaunchedEffect(vez, farejando) {
        if (farejando) {
            volta.snapTo(0f)
            volta.animateTo(1f, tween(FAREJA_MS, easing = LinearEasing))
        } else {
            chega.snapTo(.72f)
            chega.animateTo(1f, spring(dampingRatio = .55f, stiffness = 260f))
        }
    }
    LaunchedEffect(farejando) {
        while (!farejando) {
            rabo.snapTo(0f)
            rabo.animateTo(1f, tween(420, easing = LinearEasing))
        }
    }

    val lado = min(maxWidth * 1.04f, maxHeight)
    val chao = maxHeight - lado * (1 - CHAO)
    val tapete = paleta.macio
    Box(
        Modifier.fillMaxSize().drawBehind {
            val alto = size.width * .2f
            drawOval(tapete, Offset(size.width * .02f, chao.toPx() - alto * .62f), Size(size.width * .96f, alto))
        },
    )
    // O que ele cheira fica no fundo do tapete, e cada um balança quando ele passa.
    val passo = 1f / tipos.size.coerceAtLeast(1)
    if (farejando) tipos.forEachIndexed { i, tipo ->
        val x = passo * (i + .5f)
        Image(
            pintura(tipo.figura), null,
            Modifier.align(Alignment.TopStart)
                .offset { IntOffset((maxWidth * (.08f + .84f * x) - 27.dp).roundToPx(), (chao - 74.dp).roundToPx()) }
                .size(54.dp)
                .graphicsLayer {
                    val perto = (1 - abs(ondeEsta(volta.value) - (.08f + .84f * x)) / .16f).coerceAtLeast(0f)
                    transformOrigin = TransformOrigin(.5f, 1f)
                    rotationZ = perto * 12 * sin(volta.value * 60)
                },
        )
    }
    FilhoteAnimado(
        when {
            topou -> Animacao.VITORIA
            farejando -> Animacao.FAREJANDO
            else -> Animacao.PARADO
        },
        Modifier.wrapContentSize(Alignment.BottomCenter, unbounded = true).size(lado).graphicsLayer {
            transformOrigin = TransformOrigin(.5f, CHAO)
            if (farejando) {
                translationX = (ondeEsta(volta.value) - .5f) * maxWidth.toPx()
                // Na ponta ele se vira num passo, em vez de trocar de lado de uma vez.
                scaleX = FAREJANDO * (cos(volta.value * 2 * PI) * 5).coerceIn(-1.0, 1.0).toFloat()
                scaleY = FAREJANDO
            } else {
                scaleX = chega.value
                scaleY = chega.value
            }
        },
        vestindo,
        segurando = plano?.tipo?.objeto?.takeUnless { farejando },
        rabo = { if (farejando) 0f else (sin(rabo.value * 2 * PI) * 22).toFloat() },
        chao = { 0f },
    )
}

/** De perfil ele é mais comprido: menor, cabe a volta inteira. */
private const val FAREJANDO = .64f

/** Do meio à direita, à esquerda e de volta ao meio, em fração da largura. */
private fun ondeEsta(volta: Float) = .5f + .24f * sin(volta * 2 * PI).toFloat()
