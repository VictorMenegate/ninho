package com.victormenegate.ninho.filhote.brincar

import android.animation.ValueAnimator
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.ComFilhote
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.CuidadorDaNuvem
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.Truque
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.BOCA
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.Manias
import com.victormenegate.ninho.filhote.arte.encenar
import com.victormenegate.ninho.filhote.arte.imagemDoTruque
import com.victormenegate.ninho.filhote.casa.AlvoDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.CenaDeFesta
import com.victormenegate.ninho.filhote.casa.Particulas
import com.victormenegate.ninho.filhote.casa.alvoDaFesta
import com.victormenegate.ninho.filhote.casa.contar
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.filhote.casa.lembrarFesta
import com.victormenegate.ninho.filhote.casa.luva
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.Cadeado
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.lembrarTarefa
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.tomSubindo
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@Composable
fun TelaTruques(s: Sessao.Juntos, nav: Navegador) {
    val agora = lembrarAgora()
    val recorde = lembrarRecorde("show")
    ComFilhote(s) { ele, contrato -> TruquesEShow(s, ele, contrato, agora, { CuidadorDaNuvem.cuidar(Acao.TRUQUE, it) }, nav::voltar, recorde) }
}

/** Os truques e, por cima deles, o show. Voltar de lá cai aqui, com o show ainda escolhido. */
@Composable
internal fun TruquesEShow(
    s: Sessao.Juntos, filhote: Filhote, contrato: Contrato, agora: Long, cuidar: suspend (String) -> Premio, voltar: () -> Unit, recorde: Recorde,
) {
    // `null` é antes do primeiro show.
    var noShow by remember { mutableStateOf<Boolean?>(null) }
    // Uma vez para os dois: desenhá-las de novo engasgaria a passagem.
    val poses = lembrarPoses(filhote, contrato)
    BackHandler(noShow == true) { noShow = false }
    AnimatedContent(
        noShow == true,
        transitionSpec = { (fadeIn(tween(160)) + scaleIn(spring(dampingRatio = .8f, stiffness = 700f), .97f)) togetherWith fadeOut(tween(90)) },
        label = "show",
    ) { comecou ->
        if (comecou) ShowConteudo(s, filhote, contrato, agora, { noShow = false }, cuidar, recorde = recorde, poses = poses)
        else TruquesConteudo(s, filhote, contrato, agora, cuidar, voltar, poses, recordeDoShow = recorde.valor, veioDoShow = noShow == false) { noShow = true }
    }
}

private val DICAS = mapOf(
    "sentar" to "Arraste para baixo",
    "pata" to "Toque na patinha",
    "latir" to "Toque no focinho",
    "deitar" to "Desça e segure",
    "rolar" to "Faça um círculo",
    "pular" to "Arraste para cima",
    "girar" to "Arraste de lado",
    "beijo" to "Segure no focinho",
    "reverencia" to "Desça e suba",
    "toca" to "Segure a patinha",
    "dancar" to "Faça ziguezague",
    "desfilar" to "Vá e volte",
)

/** Sentar e deitar não se veem em quem já está sentado: por eles, ele espera em pé. */
private fun pedeEmPe(truque: String?) = truque == "sentar" || truque == "deitar"

internal fun animacaoDo(truque: String, dePe: Boolean) = when (truque) {
    "sentar" -> if (dePe) Animacao.SENTAR_DE_PE else Animacao.SENTAR
    "pata" -> Animacao.PATA
    "latir" -> Animacao.LATIR
    "deitar" -> Animacao.DEITAR
    "pular" -> Animacao.PULO
    "girar" -> Animacao.RODAR
    "beijo" -> Animacao.BEIJO
    "reverencia" -> Animacao.REVERENCIA
    "toca" -> Animacao.TOCA
    "dancar" -> Animacao.BAILAR
    "desfilar" -> Animacao.PASSARELA
    else -> Animacao.ROLAR
}

/** Quanto cada animação leva, para o petisco chegar quando ele termina. */
private fun duracaoMs(truque: String, dePe: Boolean) = (encenar(animacaoDo(truque, dePe)).segundos * 1_000).toLong()

/** O truque aprendido e a comemoração que espera a cena dele fechar. */
private class Aprendido(val truque: Truque, val comemorar: () -> Unit)

@Composable
fun TruquesConteudo(
    s: Sessao.Juntos,
    filhote: Filhote,
    contrato: Contrato,
    agora: Long,
    cuidar: suspend (String) -> Premio,
    voltar: () -> Unit,
    poses: Map<String, ImageBitmap> = lembrarPoses(filhote, contrato),
    recordeDoShow: Int = 0,
    veioDoShow: Boolean = false,
    aoComecar: (() -> Unit)? = null,
) {
    val nivel = filhote.nivel(contrato)
    fun liberado(t: Truque) = nivel >= t.nivel
    // O que falta aprender; sabendo tudo, o show.
    fun proximo() = contrato.truques.firstOrNull { liberado(it) && !filhote.sabe(it) }?.id

    var escolhido by remember { mutableStateOf(if (veioDoShow) null else proximo()) }
    var fazendo by remember { mutableStateOf<String?>(null) }
    var emPe by remember { mutableStateOf(pedeEmPe(escolhido)) }
    var estavaEmPe by remember { mutableStateOf(false) }
    var petiscoNoAr by remember { mutableStateOf(false) }
    var vez by remember { mutableIntStateOf(0) }
    var dita by remember { mutableStateOf<String?>(null) }
    var aprendido by remember { mutableStateOf<Aprendido?>(null) }
    var tocando by remember { mutableStateOf(false) }

    val festa = lembrarFesta()
    val tarefa = lembrarTarefa()
    val soltas = remember { Particulas() }
    val biscoito = pintura(R.drawable.obj_biscoito)
    val coracao = pintura(R.drawable.obj_coracao)
    val tremor = LocalHapticFeedback.current

    val truque = contrato.truques.firstOrNull { it.id == escolhido }
    val treinando = truque != null && !filhote.sabe(truque)
    val sabidos = contrato.truques.filter(filhote::sabe)
    val dia = s.diaEm(agora)
    /** Os que ainda rendem hoje: ensinar é uma conta, mostrar o que ele já sabe é outra. Depois ele faz só pela graça. */
    val petiscos = if (treinando) filhote.treinos(s.uid, contrato, dia) else filhote.sobram(Acao.TRUQUE, s.uid, contrato, dia)

    LaunchedEffect(dita) {
        if (dita != null) {
            delay(1_800)
            dita = null
        }
    }
    LaunchedEffect(vez) {
        // Folga para o caso de a animação não avisar que acabou.
        delay(5_500)
        fazendo = null
    }
    LaunchedEffect(tarefa.erro) { tarefa.erro?.let { dita = it } }
    val ocupado = fazendo != null || tarefa.ocupada || petiscoNoAr
    LaunchedEffect(escolhido, ocupado) {
        if (ocupado || !pedeEmPe(escolhido)) return@LaunchedEffect
        // Tempo de ver que ele sentou, antes de levantar para o próximo.
        delay(1_500)
        emPe = true
    }

    fun fazer(id: String, palco: Palco) {
        dita = null
        fazendo = id
        estavaEmPe = emPe
        emPe = false
        vez++
        tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
        Sons.tocar(if (id == "latir") Som.LATIDO else Som.TOQUE)
        if (petiscos <= 0 || tarefa.ocupada) return
        val feito = contrato.truques.first { it.id == id }
        val ganhaEstrela = treinando
        val treinos = filhote.truques[id] ?: 0
        tarefa.fazer {
            val premio = cuidar(id)
            if (ganhaEstrela) Sons.tocar(Som.ESTRELA, tomSubindo(treinos, feito.vezes), .7f)
            // O petisco voa até a boca quando ele acaba de se mostrar.
            val boca = palco.naTela(BOCA.x, BOCA.y)
            fun comemorar() {
                repeat(3) { i ->
                    soltas.soltar(900, i * 90L) { t ->
                        desenharFigura(coracao, boca + Offset((i - 1) * 44.dp.toPx() * t, -110.dp.toPx() * t), 34.dp.toPx(), alfa = (1 - t) * 2)
                    }
                }
                festa.comemorar(premio, nivel, boca)
            }
            petiscoNoAr = true
            soltas.soltar(600, duracaoMs(id, estavaEmPe), aoAcabar = {
                petiscoNoAr = false
                Sons.tocar(if (premio.aprendeu) Som.PREMIO else Som.MORDIDA)
                if (premio.aprendeu) aprendido = Aprendido(feito, ::comemorar) else comemorar()
            }) { t ->
                val de = palco.naTela(.5f, CHAO) + Offset(0f, 80.dp.toPx())
                val arco = Offset(0f, -90.dp.toPx() * 4 * t * (1 - t))
                desenharFigura(biscoito, de + (boca - de) * t + arco, (64 - 20 * t).dp.toPx(), t * 300)
            }
        }
    }

    fun recusar(texto: String) {
        dita = texto
        Sons.tocar(Som.NAO, volume = .7f)
    }

    fun entendeu(id: String?, palco: Palco) {
        if (fazendo != null) return
        val feito = contrato.truques.firstOrNull { it.id == id }
        when {
            treinando -> if (id == escolhido) fazer(id!!, palco) else recusar("Quase!")
            feito == null -> recusar("Tente outro")
            !liberado(feito) -> recusar("${feito.nome} no nível ${feito.nivel}")
            !filhote.sabe(feito) -> recusar("Treine ${feito.nome}")
            else -> fazer(feito.id, palco)
        }
    }

    fun escolher(id: String?) {
        escolhido = id
        emPe = !ocupado && pedeEmPe(id)
        dita = null
    }

    PalcoDoCuidado(
        filhote, contrato, cresce = 1.2f,
        topo = { palco ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BotaoRedondo(R.drawable.ic_voltar, "Voltar", voltar)
                    Box(Modifier.weight(1f)) { Etiqueta("Truques", cor = Color.White) }
                    Etiqueta(
                        "Nível $nivel", Modifier.alvoDaFesta(festa, AlvoDaFesta.NIVEL),
                        cor = Color.White, icone = R.drawable.obj_estrela,
                    )
                }
                Placa(
                    filhote, contrato, truque, treinando, dita, petiscos, recordeDoShow,
                    // Com um truque só não há sequência a pedir.
                    aoComecar.takeIf { sabidos.size > 1 },
                ) { entendeu(escolhido, palco) }
            }
        },
        embaixo = {
            Fichas(filhote, contrato, poses, escolhido, ::liberado, ::recusar, ::escolher)
        },
        meio = { palco ->
            FilhoteNoPalco(
                palco, fazendo?.let { animacaoDo(it, estavaEmPe) } ?: if (emPe) Animacao.EM_PE else Animacao.PARADO,
                filhote.nome, filhote.vestindo, vez = vez, manias = if (treinando) emptyMap() else Manias.SENTADO,
            ) { fazendo = null }
            CamadaDoGesto(palco, filhote.nome, truque.takeIf { treinando }, { tocando = it }, if (treinando) emptyList() else sabidos) { entendeu(it, palco) }
            CamadaDe(soltas, Modifier.fillMaxSize())
        },
        frente = { palco ->
            // Por cima das fichas: na patinha, a luva passa da borda delas.
            if (treinando && fazendo == null && !tocando && emPe == pedeEmPe(escolhido)) Licao(truque.id, palco)
            CamadaDaFesta(festa, Modifier.fillMaxSize(), filhote.vestindo)
            aprendido?.let {
                Aprendeu(it.truque, filhote.vestindo) {
                    aprendido = null
                    it.comemorar()
                    escolher(proximo())
                }
            }
        },
    )
}

/** A maior conquista dele toma a tela: o truque novo em laço e as estrelas acendendo. */
@Composable
private fun Aprendeu(truque: Truque, vestindo: Map<Lugar, String>, aoFechar: () -> Unit) =
    CenaDeFesta(animacaoDo(truque.id, dePe = false), vestindo, aoFechar, pausaMs = 500) {
        var acesas by remember { mutableIntStateOf(0) }
        LaunchedEffect(Unit) {
            delay(400)
            repeat(ESTRELAS) {
                acesas++
                Sons.tocar(Som.ESTRELA, tomSubindo(it, ESTRELAS), .4f)
                delay(170)
            }
        }
        Text("Ele aprendeu!", style = MaterialTheme.typography.headlineSmall, color = Color.White)
        Text(truque.nome, style = MaterialTheme.typography.displayLarge, color = Color.White, textAlign = TextAlign.Center)
        Estrelas(acesas, ESTRELAS, 44.dp, Color.White.copy(alpha = .3f))
    }

/** O gesto da vez, ou por que não deu certo, as estrelas, as do truque ou as do show, e os [petiscos] que ele ainda ganha hoje. */
@Composable
private fun Placa(
    filhote: Filhote, contrato: Contrato, truque: Truque?, treinando: Boolean, dita: String?, petiscos: Int, recordeDoShow: Int, aoComecar: (() -> Unit)?, aoMostrar: () -> Unit,
) = Row(
    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(Color.White).heightIn(min = 92.dp)
        .padding(horizontal = 18.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
) {
    val comecar = aoComecar.takeIf { truque == null }
    val comBotao = comecar != null || truque != null && !treinando
    Column(
        Modifier.weight(1f),
        horizontalAlignment = if (truque != null || comBotao) Alignment.Start else Alignment.CenterHorizontally,
    ) {
        AnimatedContent(
            dita,
            transitionSpec = { (fadeIn(tween(140)) + scaleIn(spring(dampingRatio = .5f, stiffness = 500f), .9f)) togetherWith fadeOut(tween(90)) },
            label = "dita",
        ) { agora ->
            Text(
                agora ?: when {
                    truque == null -> "Peça um truque"
                    treinando && petiscos <= 0 -> "Amanhã tem mais"
                    treinando -> DICAS.getValue(truque.id)
                    else -> truque.nome
                },
                style = MaterialTheme.typography.titleMedium, color = if (agora != null) paleta.forte.quina else paleta.tinta,
                textAlign = if (truque != null || comBotao) TextAlign.Start else TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
        when {
            comecar != null -> Estrelas(METAS.getValue("show").estrelas(recordeDoShow), 3, 34.dp)
            truque != null -> filhote.Estrelas(truque, 32.dp)
            else -> Text(
                "${contrato.truques.count(filhote::sabe)} de ${contrato.truques.size} aprendidos",
                style = MaterialTheme.typography.bodyMedium, color = paleta.tintaFraca,
            )
        }
    }
    if (truque != null) Petiscos(petiscos)
    if (comecar != null) BotaoGordo("Começar", comecar) else if (comBotao) BotaoGordo("Mostrar", aoMostrar)
}

/** Quantos ainda tem para hoje. */
@Composable
private fun Petiscos(quantos: Int) = Row(
    Modifier.semantics(mergeDescendants = true) { contentDescription = contar(quantos.coerceAtLeast(0), "petisco hoje", "petiscos hoje") },
    horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Image(pintura(R.drawable.obj_biscoito), null, Modifier.size(34.dp), alpha = if (quantos > 0) 1f else .35f)
    Text("${quantos.coerceAtLeast(0)}", style = MaterialTheme.typography.titleMedium, color = if (quantos > 0) paleta.tinta else paleta.tintaFraca)
}

/** Cada truque enche cinco estrelas, uns mais devagar do que os outros. */
@Composable
private fun Filhote.Estrelas(t: Truque, lado: Dp, apagada: Color = paleta.macio) {
    val treinos = (truques[t.id] ?: 0).coerceAtMost(t.vezes)
    Estrelas(treinos * ESTRELAS / t.vezes.toFloat(), ESTRELAS, lado, "$treinos de ${t.vezes} treinos", apagada)
}

/** As fichas em colunas de duas, que rolam de lado: os cinco primeiros truques e o show, que é a nula, enchem a primeira página. */
private fun colunas(truques: List<Truque>): List<List<Truque?>> {
    val (cima, baixo) = (truques.take(5) + null).chunked(3)
    return cima.zip(baixo) { a, b -> listOf(a, b) } + truques.drop(5).chunked(2)
}

/** Quantas colunas cabem na largura: a que aparece pela beirada conta que há mais. */
private const val COLUNAS_A_VISTA = 3.28f

/** Os truques, cada um com ele na pose, e o show, que só abre quando ele tem o que mostrar. */
@Composable
private fun Fichas(
    filhote: Filhote, contrato: Contrato, poses: Map<String, ImageBitmap>, escolhido: String?,
    liberado: (Truque) -> Boolean, recusar: (String) -> Unit, escolher: (String?) -> Unit,
) = BoxWithConstraints(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)).background(paleta.fundo).navigationBarsPadding(),
) {
    val colunas = remember(contrato) { colunas(contrato.truques) }
    val vao = 8.dp
    val largura = (maxWidth - 10.dp - vao * 3) / COLUNAS_A_VISTA
    val passo = with(LocalDensity.current) { (largura + vao).toPx() }
    val rolagem = rememberScrollState()
    LaunchedEffect(escolhido, passo) {
        // A primeira página inteira é uma coisa só; dali em diante a coluna do escolhido fica no meio.
        val coluna = colunas.indexOfFirst { fichas -> fichas.any { it?.id == escolhido } }
        rolagem.animateScrollTo(if (coluna < 3) 0 else ((coluna - 1) * passo).roundToInt())
    }
    Row(
        Modifier.horizontalScroll(rolagem).padding(10.dp).height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(vao),
    ) {
        for (coluna in colunas) Column(Modifier.width(largura).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(vao)) {
            for (t in coluna) {
                val falta = when {
                    t != null && !liberado(t) -> "Nível ${t.nivel}"
                    t == null && contrato.truques.none(filhote::sabe) -> "Aprenda 1"
                    else -> null
                }
                Ficha(t?.nome ?: "Show", t?.let { poses.getValue(it.id) }, escolhida = t?.id == escolhido, falta, t?.id == "latir", Modifier.fillMaxWidth().weight(1f), rodape = { apagada ->
                    if (t != null) filhote.Estrelas(t, 15.dp, apagada)
                }) { if (falta == null) escolher(t?.id) else recusar(if (t != null) "${t.nome} no nível ${t.nivel}" else "Aprenda um truque") }
            }
            // Sozinha na coluna, ela não cresce para o lugar da outra.
            if (coluna.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

/** Ele fazendo cada truque, vestido como está. */
@Composable
internal fun lembrarPoses(filhote: Filhote, contrato: Contrato): Map<String, ImageBitmap> {
    val contexto = LocalContext.current
    return remember(filhote.vestindo) { contrato.truques.associate { it.id to imagemDoTruque(contexto, it.id, filhote.vestindo) } }
}

/** [pose] nula é o show. [falta] diz o que abre a ficha travada, e [late], a do latido. */
@Composable
private fun Ficha(
    nome: String, pose: ImageBitmap?, escolhida: Boolean, falta: String?, late: Boolean, modifier: Modifier, rodape: @Composable (apagada: Color) -> Unit, aoTocar: () -> Unit,
) {
    val tom = if (escolhida) paleta.forte else Papel
    val travada = falta != null
    Tecla(
        aoTocar,
        // Com a letra do aparelho grande, a ficha cresce.
        modifier.heightIn(min = 112.dp).semantics {
            contentDescription = if (travada) "$nome, travado" else nome
            selected = escolhida
            if (falta != null) stateDescription = falta
        },
        tom,
    ) {
        Column(
            Modifier.padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                val quadro = Modifier.size(82.dp, 54.dp)
                // Travada, ele aparece apagado: dá para ver o que vem e que ainda não é dele.
                val forca = if (travada) .38f else 1f
                if (pose != null) Image(pose, null, quadro, alpha = forca) else Image(pintura(R.drawable.obj_estrela), null, quadro, alpha = forca)
                if (travada) Cadeado(paleta.tintaFraca, 24.dp)
                // Sentado e latindo são quase a mesma pose.
                else if (late) Latido(tom.texto, Modifier.align(Alignment.TopEnd))
            }
            Text(
                nome, style = MaterialTheme.typography.labelMedium,
                color = if (travada) paleta.tintaFraca else tom.texto, maxLines = 1,
            )
            if (falta != null) Text(falta, style = MaterialTheme.typography.labelMedium, color = paleta.tintaFraca, maxLines = 1)
            else rodape(if (escolhida) Color.White.copy(alpha = .35f) else paleta.macio)
        }
    }
}

/** As ondas do som saindo da boca dele. */
@Composable
internal fun Latido(cor: Color, modifier: Modifier) = Spacer(
    modifier.size(20.dp, 26.dp).drawBehind {
        val traco = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
        for (raio in listOf(8.dp, 15.dp)) raio.toPx().let { r ->
            drawArc(cor, -62f, 62f, false, Offset(-r, size.height * .8f - r), Size(r * 2, r * 2), style = traco)
        }
    },
)

/**
 * A tela inteira lê o gesto, e risca por onde o dedo passa. [treinando] é o truque da vez, se ele ainda não sabe; [sabidos],
 * os que o leitor de tela oferece pelo nome.
 */
@Composable
internal fun CamadaDoGesto(
    palco: Palco, nome: String, treinando: Truque?, aoEncostar: (Boolean) -> Unit, sabidos: List<Truque>, boca: () -> Offset = { BOCA }, aoFazer: (String?) -> Unit,
) {
    val rastro = remember { mutableStateOf(emptyList<Ponto>()) }
    val quadro by rememberUpdatedState(palco)
    // Quem julga o gesto tem de ver o filhote como está agora, e não como no primeiro toque.
    val fazer by rememberUpdatedState(aoFazer)
    val encostar by rememberUpdatedState(aoEncostar)
    Spacer(
        Modifier.fillMaxSize()
            .semantics {
                contentDescription = "Fazer um gesto em $nome"
                // Quem não enxerga a luva treina com um toque.
                if (treinando != null) {
                    stateDescription = DICAS.getValue(treinando.id)
                    onClick("Treinar ${treinando.nome}") { fazer(treinando.id); true }
                }
                customActions = sabidos.map { CustomAccessibilityAction(it.nome) { fazer(it.id); true } }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val dedo = awaitFirstDown()
                    fun ponto(onde: Offset, ms: Long) = quadro.noQuadro(onde).let { Ponto(it.x, it.y, ms) }
                    val pontos = mutableListOf(ponto(dedo.position, dedo.uptimeMillis))
                    var onde = dedo.position
                    var feito = false
                    // Onde a boca estava quando o dedo encostou: ele não para de se mexer.
                    val focinho = boca()
                    encostar(true)
                    try {
                        while (true) {
                            val evento = withTimeoutOrNull(100) { awaitPointerEvent() }
                            val agoraNele = evento?.changes?.firstOrNull { it.id == dedo.id }
                            if (evento != null && agoraNele == null) break
                            if (agoraNele != null) {
                                onde = agoraNele.position
                                agoraNele.consume()
                            }
                            // Parado não chega evento: o tempo anda por conta própria.
                            pontos += ponto(onde, agoraNele?.uptimeMillis ?: (pontos.last().ms + 100))
                            rastro.value = pontos.toList()
                            if (agoraNele != null && !agoraNele.pressed) {
                                if (!feito) fazer(reconhecer(pontos, focinho))
                                break
                            }
                            val segurando = if (feito || evento != null) null else reconhecer(pontos, focinho)?.takeIf { it in DE_SEGURAR }
                            if (segurando != null) {
                                feito = true
                                fazer(segurando)
                            }
                        }
                    } finally {
                        encostar(false)
                        rastro.value = emptyList()
                    }
                }
            }
            .drawBehind {
                val pontos = rastro.value
                if (pontos.size > 1) risco(pontos.map { palco.naTela(it.x, it.y) }, 14.dp.toPx(), .8f)
            },
    )
}

private fun DrawScope.risco(por: List<Offset>, grosso: Float, forca: Float) {
    val caminho = Path().apply {
        moveTo(por[0].x, por[0].y)
        por.forEach { lineTo(it.x, it.y) }
    }
    drawPath(caminho, Color.White.copy(alpha = forca), style = Stroke(grosso, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** A mão que mostra o gesto, com o risco por onde passar. */
@Composable
internal fun Licao(truque: String, palco: Palco) {
    val caminho = remember(truque) { demonstracao(truque) }
    val volta = maxOf(caminho.last().ms + 700, 1_500L).toInt()
    val tempo = remember(truque) { Animatable(0f) }
    LaunchedEffect(truque) {
        // Com as animações do aparelho desligadas a mão pararia no fim, a cada quadro: fica no meio do gesto.
        if (!ValueAnimator.areAnimatorsEnabled()) return@LaunchedEffect tempo.snapTo(caminho.last().ms / 2f)
        while (true) {
            tempo.snapTo(0f)
            tempo.animateTo(volta.toFloat(), tween(volta, easing = LinearEasing))
        }
    }
    Spacer(
        Modifier.fillMaxSize().drawBehind {
            val ms = tempo.value.toLong()
            val ponta = maoEm(caminho, ms).let { palco.naTela(it.x, it.y) }
            val arrasta = caminho.any { it.x != caminho[0].x || it.y != caminho[0].y }
            val segura = truque in DE_SEGURAR
            if (arrasta) risco(caminho.map { palco.naTela(it.x, it.y) }, 16.dp.toPx(), .7f)
            else if (segura) drawCircle(Color.White.copy(alpha = .5f), 34.dp.toPx(), ponta)
            else {
                // Toque: onda saindo de onde encostar.
                val onda = (ms % 750) / 750f
                drawCircle(Color.White.copy(alpha = .5f), 22.dp.toPx(), ponta)
                drawCircle(Color.White.copy(alpha = 1 - onda), (22 + 30 * onda).dp.toPx(), ponta, style = Stroke(5.dp.toPx()))
            }
            // Segurando no fim: o anel enche.
            val chegou = caminho.getOrNull(caminho.size - 2)?.ms ?: 0
            if (segura && ms > chegou) {
                val cheio = ((ms - chegou) / (caminho.last().ms - chegou).toFloat()).coerceAtMost(1f)
                val raio = 34.dp.toPx()
                drawArc(Mel.face, -90f, 360 * cheio, false, ponta - Offset(raio, raio), Size(raio * 2, raio * 2), style = Stroke(9.dp.toPx(), cap = StrokeCap.Round))
            }
            luva(ponta, apertando = arrasta || segura || (ms % 750) < 300)
        },
    )
}
