package com.victormenegate.ninho.filhote.brincar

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.CuidadorDaNuvem
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.Truque
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.BOCA
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.casa.AlvoDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.Cenario
import com.victormenegate.ninho.filhote.casa.Confete
import com.victormenegate.ninho.filhote.casa.Particulas
import com.victormenegate.ninho.filhote.casa.alvoDaFesta
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.filhote.casa.escuroEmCima
import com.victormenegate.ninho.filhote.casa.lembrarFesta
import com.victormenegate.ninho.filhote.casa.luva
import com.victormenegate.ninho.filhote.filhoteDe
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.Esperando
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.RelogioClaro
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.figura
import com.victormenegate.ninho.tela.pecas.lembrarTarefa
import com.victormenegate.ninho.tela.pecas.tomSubindo
import kotlinx.coroutines.delay

@Composable
fun TelaTruques(s: Sessao.Juntos, nav: Navegador) {
    val contexto = LocalContext.current
    val contrato = remember { Contrato.de(contexto) }
    val filhote by remember(s.casalId) { filhoteDe(s) }.collectAsStateWithLifecycle(null)
    val ele = filhote
    if (ele == null) {
        Esperando()
        return
    }
    TruquesConteudo(ele, contrato, cuidar = { CuidadorDaNuvem.cuidar(Acao.TRUQUE, it) }, voltar = nav::voltar)
}

private val DICAS = mapOf(
    "sentar" to "Arraste para baixo",
    "pata" to "Toque na patinha",
    "latir" to "Toque no focinho",
    "deitar" to "Desça e segure",
    "rolar" to "Faça um círculo",
)

/** Sentar e deitar não se veem em quem já está sentado: por eles, ele espera em pé. */
private fun pedeEmPe(truque: String?) = truque == "sentar" || truque == "deitar"

private fun animacaoDo(truque: String, dePe: Boolean) = when (truque) {
    "sentar" -> if (dePe) Animacao.SENTAR_DE_PE else Animacao.SENTAR
    "pata" -> Animacao.PATA
    "latir" -> Animacao.LATIR
    "deitar" -> Animacao.DEITAR
    else -> Animacao.ROLAR
}

/** Quanto cada animação leva, para o petisco chegar quando ele termina. */
private fun duracaoMs(truque: String) = when (truque) {
    "pata" -> 2_000L
    "deitar" -> 2_600L
    "rolar" -> 2_200L
    else -> 1_200L
}

@Composable
fun TruquesConteudo(
    filhote: Filhote,
    contrato: Contrato,
    cuidar: suspend (String) -> Premio,
    voltar: () -> Unit,
    relogio: () -> Long = System::currentTimeMillis,
) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val nivel = filhote.nivel(contrato)
    fun liberado(t: Truque) = nivel >= t.nivel
    fun vezes(id: String) = (filhote.truques[id] ?: 0).coerceAtMost(contrato.vezesParaAprender)

    // Abre já no que falta aprender; sabendo tudo, no modo livre.
    var escolhido by remember {
        mutableStateOf(contrato.truques.firstOrNull { liberado(it) && !filhote.sabe(it.id, contrato) }?.id)
    }
    var fazendo by remember { mutableStateOf<String?>(null) }
    var emPe by remember { mutableStateOf(pedeEmPe(escolhido)) }
    var estavaEmPe by remember { mutableStateOf(false) }
    var petiscoNoAr by remember { mutableStateOf(false) }
    var vez by remember { mutableIntStateOf(0) }
    var fala by remember { mutableStateOf<String?>(null) }
    var aprendido by remember { mutableStateOf<String?>(null) }
    var tocando by remember { mutableStateOf(false) }
    var treinadoEm by remember { mutableStateOf<Long?>(null) }
    var agora by remember { mutableLongStateOf(relogio()) }
    val rastro = remember { mutableStateOf(emptyList<Ponto>()) }

    val festa = lembrarFesta()
    val tarefa = lembrarTarefa()
    val soltas = remember { Particulas() }
    val biscoito = painterResource(R.drawable.obj_biscoito)
    val coracao = painterResource(R.drawable.obj_coracao)
    val tremor = LocalHapticFeedback.current
    val densidade = LocalDensity.current

    val truque = contrato.truques.firstOrNull { it.id == escolhido }
    val treinando = truque != null && !filhote.sabe(truque.id, contrato)
    /** Só o truque já sabido tem espera; o nosso último conta antes de o banco avisar. */
    fun esperaEm(quando: Long) = if (treinando) 0L else maxOf(
        filhote.esperaMs(Acao.TRUQUE, contrato, quando),
        treinadoEm?.let { it + contrato.acoes.getValue(Acao.TRUQUE).esperaMin * 60_000L - quando } ?: 0,
    )
    val descanso = esperaEm(agora)

    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            agora = relogio()
        }
    }
    LaunchedEffect(fala) {
        if (fala != null) {
            delay(1_800)
            fala = null
        }
    }
    LaunchedEffect(vez) {
        // Folga para o caso de a animação não avisar que acabou.
        delay(3_500)
        fazendo = null
    }
    LaunchedEffect(aprendido) {
        if (aprendido != null) {
            delay(3_200)
            aprendido = null
        }
    }
    LaunchedEffect(tarefa.erro) { tarefa.erro?.let { fala = it } }
    val ocupado = fazendo != null || tarefa.ocupada || petiscoNoAr
    LaunchedEffect(escolhido, ocupado) {
        if (ocupado || !pedeEmPe(escolhido)) return@LaunchedEffect
        // Tempo de ver que ele sentou, antes de levantar para o próximo.
        delay(1_500)
        emPe = true
    }

    // ---- medidas ----
    var alturaDoTopo by remember { mutableStateOf(150.dp) }
    var alturaDeBaixo by remember { mutableStateOf(230.dp) }
    val pe = maxHeight - alturaDeBaixo - 10.dp
    val lado = min(maxWidth, (pe - alturaDoTopo) * 1.08f)
    val esquerda = (maxWidth - lado) / 2
    val alto = pe - lado * CHAO
    val ladoPx = with(densidade) { lado.toPx() }
    val cantoPx = with(densidade) { Offset(esquerda.toPx(), alto.toPx()) }

    fun fazer(id: String) {
        fala = if (id == "latir") "Au au!" else null
        fazendo = id
        estavaEmPe = emPe
        emPe = false
        vez++
        tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
        Sons.tocar(if (id == "latir") Som.LATIDO else Som.TOQUE)
        agora = relogio()
        if (esperaEm(agora) > 0 || tarefa.ocupada) return
        val ganhaEstrela = treinando
        val estrelas = vezes(id)
        tarefa.fazer({ if (it == "muito-cedo") "Ele está descansando" else null }) {
            val premio = cuidar(id)
            treinadoEm = relogio()
            agora = relogio()
            if (ganhaEstrela) Sons.tocar(Som.ESTRELA, tomSubindo(estrelas, contrato.vezesParaAprender), .7f)
            // O petisco voa até a boca quando ele acaba de se mostrar.
            val boca = cantoPx + Offset(BOCA.x * ladoPx, BOCA.y * ladoPx)
            petiscoNoAr = true
            soltas.soltar(600, duracaoMs(id), aoAcabar = {
                petiscoNoAr = false
                Sons.tocar(if (premio.aprendeu) Som.PREMIO else Som.MORDIDA)
                repeat(3) { i ->
                    soltas.soltar(900, i * 90L) { t ->
                        desenharFigura(coracao, boca + Offset((i - 1) * 44.dp.toPx() * t, -110.dp.toPx() * t), 34.dp.toPx(), alfa = (1 - t) * 2)
                    }
                }
                festa.comemorar(premio, nivel, boca)
                if (premio.aprendeu) aprendido = id
            }) { t ->
                val de = Offset(size.width / 2, pe.toPx() + 70.dp.toPx())
                val arco = Offset(0f, -90.dp.toPx() * 4 * t * (1 - t))
                desenharFigura(biscoito, de + (boca - de) * t + arco, (64 - 20 * t).dp.toPx(), t * 300)
            }
        }
    }

    fun recusar(texto: String) {
        fala = texto
        Sons.tocar(Som.NAO, volume = .7f)
    }

    fun entendeu(id: String?) {
        if (fazendo != null) return
        val feito = contrato.truques.firstOrNull { it.id == id }
        when {
            treinando -> if (id == escolhido) fazer(id!!) else recusar("Quase!")
            feito == null -> recusar("Hein?")
            !liberado(feito) -> recusar("No nível ${feito.nivel}")
            !filhote.sabe(feito.id, contrato) -> recusar("Treine ${feito.nome}")
            else -> fazer(feito.id)
        }
    }

    // O gesto chega por estado: assim quem o julga enxerga o filhote como está agora, e não como no primeiro toque.
    var pedido by remember { mutableStateOf<Pedido?>(null) }
    LaunchedEffect(pedido) { pedido?.let { entendeu(it.truque) } }

    val cenario = ImageBitmap.imageResource(figura("cenario_" + filhote.cenario))
    RelogioClaro(remember(cenario) { cenario.escuroEmCima() })
    Cenario(cenario, pe, Modifier.fillMaxSize())

    // ---- ele ----
    Box(Modifier.offset(esquerda, alto).size(lado)) {
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                val sombra = Size(size.width * .72f, size.width * .1f)
                drawOval(Color.Black.copy(alpha = .22f), Offset((size.width - sombra.width) / 2, size.height * CHAO - sombra.height / 2), sombra)
            },
        )
        FilhoteAnimado(
            fazendo?.let { animacaoDo(it, estavaEmPe) } ?: if (emPe) Animacao.EM_PE else Animacao.PARADO,
            Modifier.fillMaxSize(), filhote.vestindo, vez,
        ) { fazendo = null }
    }

    // ---- dedo ----
    val canto by rememberUpdatedState(cantoPx)
    val tamanho by rememberUpdatedState(ladoPx)
    Spacer(
        Modifier.fillMaxSize()
            .semantics {
                contentDescription = "Fazer um gesto em ${filhote.nome}"
                // Quem não enxerga a luva treina com um toque.
                if (treinando) {
                    stateDescription = DICAS.getValue(truque.id)
                    onClick("Treinar ${truque.nome}") { pedido = Pedido(truque.id); true }
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val dedo = awaitFirstDown()
                    fun ponto(onde: Offset, ms: Long) = Ponto((onde.x - canto.x) / tamanho, (onde.y - canto.y) / tamanho, ms)
                    val pontos = mutableListOf(ponto(dedo.position, dedo.uptimeMillis))
                    var onde = dedo.position
                    var feito = false
                    tocando = true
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
                                if (!feito) pedido = Pedido(reconhecer(pontos))
                                break
                            }
                            // "Deita" acontece com o dedo ainda lá: quem segura espera ver.
                            if (!feito && evento == null && reconhecer(pontos) == "deitar") {
                                feito = true
                                pedido = Pedido("deitar")
                            }
                        }
                    } finally {
                        tocando = false
                        rastro.value = emptyList()
                    }
                }
            }
            .drawBehind {
                val pontos = rastro.value
                if (pontos.size > 1) {
                    val caminho = Path()
                    pontos.forEachIndexed { i, p ->
                        val x = cantoPx.x + p.x * ladoPx
                        val y = cantoPx.y + p.y * ladoPx
                        if (i == 0) caminho.moveTo(x, y) else caminho.lineTo(x, y)
                    }
                    drawPath(caminho, Color.White.copy(alpha = .8f), style = Stroke(14.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            },
    )

    CamadaDe(soltas, Modifier.fillMaxSize())

    // ---- topo ----
    Column(
        Modifier.fillMaxWidth().onSizeChanged { alturaDoTopo = with(densidade) { it.height.toDp() } }
            .statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BotaoRedondo(R.drawable.ic_voltar, "Voltar", voltar)
            Box(Modifier.weight(1f)) {
                Etiqueta("Truques", cor = Color.White)
            }
            Etiqueta(
                "Nível $nivel", Modifier.alvoDaFesta(festa, AlvoDaFesta.NIVEL),
                cor = Mel.face, corDoTexto = Mel.texto, icone = R.drawable.obj_estrela,
            )
        }
        Row(
            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(Color.White).heightIn(min = 92.dp)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val mostrar = truque != null && !treinando
            Column(
                Modifier.weight(1f),
                horizontalAlignment = if (mostrar) Alignment.Start else Alignment.CenterHorizontally,
            ) {
                // A fala entra no lugar da dica: num balão solto, em tela baixa, ela tapava o rosto dele.
                AnimatedContent(
                    fala,
                    transitionSpec = { (fadeIn(tween(140)) + scaleIn(spring(dampingRatio = .5f, stiffness = 500f), .9f)) togetherWith fadeOut(tween(90)) },
                    label = "fala",
                ) { dita ->
                    Text(
                        dita ?: when {
                            truque == null -> "Faça um gesto"
                            treinando -> DICAS.getValue(truque.id)
                            else -> truque.nome
                        },
                        style = MaterialTheme.typography.titleMedium, color = if (dita != null) paleta.forte.quina else paleta.tinta,
                        textAlign = if (mostrar) TextAlign.Start else TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
                when {
                    descanso > 0 -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Image(biscoito, null, Modifier.size(26.dp))
                        Text("em ${(descanso + 999) / 1000} s", style = MaterialTheme.typography.labelLarge, color = paleta.tintaFraca)
                    }
                    truque != null -> Estrelas(vezes(truque.id), contrato.vezesParaAprender, 34.dp)
                    else -> Text(
                        "${contrato.truques.count { filhote.sabe(it.id, contrato) }} de ${contrato.truques.size} aprendidos",
                        style = MaterialTheme.typography.bodyMedium, color = paleta.tintaFraca,
                    )
                }
            }
            if (mostrar) BotaoGordo("Mostrar", { pedido = Pedido(escolhido) })
        }
    }

    // ---- fichas ----
    Column(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            .onSizeChanged { alturaDeBaixo = with(densidade) { it.height.toDp() } }
            .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)).background(paleta.fundo)
            .navigationBarsPadding().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // `null` é o modo livre, a sexta ficha.
        for (linha in (contrato.truques + null).chunked(3)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (t in linha) Ficha(
                t,
                escolhida = t?.id == escolhido,
                travada = t != null && !liberado(t),
                estrelas = t?.let { vezes(it.id) } ?: 0,
                total = contrato.vezesParaAprender,
                Modifier.weight(1f),
            ) {
                if (t != null && !liberado(t)) recusar("No nível ${t.nivel}")
                else {
                    escolhido = t?.id
                    emPe = !ocupado && pedeEmPe(escolhido)
                    fala = null
                }
            }
        }
    }

    // Por cima das fichas: na patinha, a luva passa da borda delas.
    if (treinando && fazendo == null && !tocando && aprendido == null && emPe == pedeEmPe(escolhido)) Licao(truque.id, cantoPx, ladoPx)

    CamadaDaFesta(festa, Modifier.fillMaxSize(), filhote.vestindo)

    aprendido?.let { id ->
        Confete(Modifier.fillMaxSize())
        Etiqueta(
            "Aprendeu ${contrato.truques.first { it.id == id }.nome}!",
            Modifier.align(Alignment.TopCenter).offset(y = alturaDoTopo + 56.dp),
            cor = Mel.face, corDoTexto = Mel.texto, icone = R.drawable.obj_estrela,
        )
    }
}

/** Um gesto feito. Sem `data`: o mesmo truque duas vezes são dois pedidos. */
private class Pedido(val truque: String?)

/** A mão que mostra o gesto, com o risco por onde passar. */
@Composable
private fun Licao(truque: String, canto: Offset, lado: Float) {
    val caminho = remember(truque) { demonstracao(truque) }
    val volta = maxOf(caminho.last().ms + 700, 1_500L).toInt()
    val tempo = remember(truque) { Animatable(0f) }
    LaunchedEffect(truque) {
        while (true) {
            tempo.snapTo(0f)
            tempo.animateTo(volta.toFloat(), tween(volta, easing = LinearEasing))
        }
    }
    Spacer(
        Modifier.fillMaxSize().drawBehind {
            fun tela(p: Offset) = canto + p * lado
            val ms = tempo.value.toLong()
            val ponta = tela(maoEm(caminho, ms))
            val arrasta = caminho.any { it.x != caminho[0].x || it.y != caminho[0].y }
            if (arrasta) {
                val risco = Path()
                caminho.forEachIndexed { i, p ->
                    val q = tela(Offset(p.x, p.y))
                    if (i == 0) risco.moveTo(q.x, q.y) else risco.lineTo(q.x, q.y)
                }
                drawPath(risco, Color.White.copy(alpha = .7f), style = Stroke(16.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            } else {
                // Toque: onda saindo de onde encostar.
                val onda = (ms % 750) / 750f
                drawCircle(Color.White.copy(alpha = .5f), 22.dp.toPx(), ponta)
                drawCircle(Color.White.copy(alpha = 1 - onda), (22 + 30 * onda).dp.toPx(), ponta, style = Stroke(5.dp.toPx()))
            }
            // Segurando no fim: o anel enche.
            val chegou = caminho.getOrNull(caminho.size - 2)?.ms ?: 0
            if (truque == "deitar" && ms > chegou) {
                val cheio = ((ms - chegou) / 1_000f).coerceAtMost(1f)
                val raio = 34.dp.toPx()
                drawArc(Mel.face, -90f, 360 * cheio, false, ponta - Offset(raio, raio), Size(raio * 2, raio * 2), style = Stroke(9.dp.toPx(), cap = StrokeCap.Round))
            }
            luva(ponta, apertando = arrasta || (ms % 750) < 300)
        },
    )
}

@Composable
private fun Ficha(
    truque: Truque?,
    escolhida: Boolean,
    travada: Boolean,
    estrelas: Int,
    total: Int,
    modifier: Modifier,
    aoTocar: () -> Unit,
) {
    val tom = if (escolhida) paleta.forte else Papel
    val nome = truque?.nome ?: "Livre"
    Tecla(
        aoTocar,
        modifier.height(108.dp).semantics { contentDescription = if (travada) "$nome, travado" else nome },
        tom,
    ) {
        Column(
            Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            when {
                travada -> Cadeado(paleta.tintaFraca, 40.dp)
                truque == null -> Image(painterResource(R.drawable.obj_bolinha), null, Modifier.size(40.dp))
                else -> IconeDoTruque(truque.id, if (escolhida) Color.White else paleta.forte.face, 40.dp)
            }
            Text(
                nome, style = MaterialTheme.typography.labelMedium,
                color = if (travada) paleta.tintaFraca else tom.texto, maxLines = 1,
            )
            when {
                travada -> Text("Nível ${truque!!.nivel}", style = MaterialTheme.typography.labelMedium, color = paleta.tintaFraca, maxLines = 1)
                truque != null -> Estrelas(estrelas, total, 15.dp, if (escolhida) Color.White.copy(alpha = .35f) else paleta.macio)
            }
        }
    }
}
