package com.victormenegate.ninho.filhote.brincar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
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
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.casa.AlvoDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.Confete
import com.victormenegate.ninho.filhote.casa.Particulas
import com.victormenegate.ninho.filhote.casa.alvoDaFesta
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.filhote.casa.lembrarFesta
import com.victormenegate.ninho.filhote.casa.minutos
import com.victormenegate.ninho.filhote.filhoteDe
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Creme
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.Cartao
import com.victormenegate.ninho.tela.pecas.Esperando
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.lembrarTarefa
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun TelaPasseio(s: Sessao.Juntos, nav: Navegador) {
    val contexto = LocalContext.current
    val contrato = remember { Contrato.de(contexto) }
    val filhote by remember(s.casalId) { filhoteDe(s) }.collectAsStateWithLifecycle(null)
    var semente by remember { mutableIntStateOf(Random.nextInt()) }
    val ele = filhote
    if (ele == null) {
        Esperando()
        return
    }
    key(semente) {
        PasseioConteudo(
            ele, contrato, semente,
            cuidar = { CuidadorDaNuvem.cuidar(Acao.PASSEIO) },
            voltar = nav::voltar,
            outraVez = { semente = Random.nextInt() },
        )
    }
}

private val MANCHAS = listOf(.33f to .66f, .44f to .73f, .57f to .64f, .64f to .76f, .38f to .80f, .72f to .52f)

@Composable
fun PasseioConteudo(
    filhote: Filhote,
    contrato: Contrato,
    semente: Int,
    cuidar: suspend () -> Premio,
    voltar: () -> Unit,
    outraVez: () -> Unit,
) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val trilha = remember(semente) { gerarTrilha(semente) }
    var estado by remember { mutableStateOf(Caminhada()) }
    var saiu by remember { mutableStateOf(false) }
    // Lidos pelo relógio do jogo, não pela tela.
    val dedo = remember { booleanArrayOf(false, false) }
    val quando = remember { HashMap<Int, Float>() }

    val camadas = lembrarCamadas()
    val bolinha = painterResource(R.drawable.obj_bolinha)
    val coracao = painterResource(R.drawable.obj_coracao)
    val borboleta = painterResource(R.drawable.obj_borboleta)
    val flor = painterResource(R.drawable.obj_flor)
    val letras = rememberTextMeasurer()
    val letraDoSplash = MaterialTheme.typography.displaySmall
    val soltas = remember { Particulas() }
    val tremor = LocalHapticFeedback.current
    val densidade = LocalDensity.current

    val lado = min(maxWidth * .56f, 230.dp)
    val meio = maxWidth * .27f
    val meioPx = with(densidade) { meio.toPx() }
    val alturaPx = constraints.maxHeight.toFloat()
    val pePx = alturaPx * (1 - .3f * .6f)
    val u = densidade.density

    fun efeito(i: Int, c: Caminhada) {
        val coisa = trilha.coisas[i]
        val onde = Offset(meioPx + (coisa.x - c.x) * u, pePx - coisa.h * u)
        when (coisa.tipo) {
            Achado.BOLINHA, Achado.CORACAO -> {
                tremor.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                Sons.tocar(Som.OSSINHO, volume = .5f)
                val figura = if (coisa.tipo == Achado.BOLINHA) bolinha else coracao
                soltas.soltar(380) { t -> desenharFigura(figura, onde - Offset(0f, t * 60.dp.toPx()), (40 + 26 * t).dp.toPx(), alfa = 1 - t) }
            }
            Achado.POCA -> {
                tremor.performHapticFeedback(HapticFeedbackType.LongPress)
                Sons.tocar(Som.MERGULHO)
                val pingos = List(16) { Triple(Random.nextFloat() * 2 - 1, .4f + Random.nextFloat(), 3 + Random.nextInt(6)) }
                val palavra = letras.measure("Splash!", letraDoSplash)
                soltas.soltar(800) { t ->
                    for ((rumo, forca, raio) in pingos) drawCircle(
                        Color(0xFF7A4B2B), raio.dp.toPx() * (1 - t * .4f),
                        Offset(meioPx + rumo * 110.dp.toPx() * t, pePx - (forca * 190 * t - 210 * t * t).dp.toPx()),
                    )
                    val canto = Offset(meioPx - palavra.size.width / 2 + 40.dp.toPx(), pePx - (210 + 30 * t).dp.toPx())
                    val some = ((1 - t) * 2).coerceAtMost(1f)
                    val folga = 14.dp.toPx()
                    drawRoundRect(
                        Color.White, canto - Offset(folga, 0f),
                        Size(palavra.size.width + 2 * folga, palavra.size.height.toFloat()), CornerRadius(palavra.size.height / 2f), alpha = some,
                    )
                    drawText(palavra, Color(0xFF7A4B2B), canto, alpha = some)
                }
            }
            Achado.ESQUILO, Achado.FLOR -> {
                tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
                Sons.tocar(Som.AU, volume = .8f)
                soltas.soltar(1_400) { t ->
                    desenharFigura(coracao, onde - Offset(0f, (100 + 80 * t).dp.toPx()), 40.dp.toPx(), sin(t * 12) * 10, (1 - t) * 2)
                }
            }
            Achado.BORBOLETA -> {}
        }
    }

    LaunchedEffect(saiu) {
        if (!saiu) return@LaunchedEffect
        var antes = withFrameNanos { it }
        var sobra = 0f
        while (!estado.chegou) {
            val agora = withFrameNanos { it }
            // Voltando de uma ligação o jogo não dispara para recuperar o tempo.
            sobra = (sobra + (agora - antes) / 1e9f).coerceAtMost(.1f)
            antes = agora
            var c = estado
            while (sobra >= PASSO) {
                val novo = andar(c, trilha, apertou = dedo[0], segurando = dedo[1])
                dedo[0] = false
                sobra -= PASSO
                if (c.noChao && !novo.noChao) Sons.tocar(Som.PULO, volume = .6f)
                for (i in novo.feitas - c.feitas) {
                    quando[i] = novo.tempo
                    efeito(i, novo)
                }
                c = novo
            }
            estado = c
        }
    }

    val bolinhas by remember { derivedStateOf { estado.quantos(trilha, Achado.BOLINHA) } }
    val coracoes by remember { derivedStateOf { estado.quantos(trilha, Achado.CORACAO) } }
    val chegou by remember { derivedStateOf { estado.chegou } }

    // ---- mundo ----
    Canvas(
        Modifier.fillMaxSize()
            .semantics {
                contentDescription = "Pular"
                onClick { saiu = true; dedo[0] = true; true }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    dedo[0] = true
                    dedo[1] = true
                    saiu = true
                    waitForUpOrCancellation()
                    dedo[1] = false
                }
            },
    ) {
        val c = estado
        val andou = c.x * u
        paisagem(camadas, andou)
        val pe = pista()
        fun naTela(x: Float) = meioPx + x * u - andou
        val chegada = naTela(trilha.comprimento + 160)
        if (chegada < size.width + 120.dp.toPx()) casinha(chegada, pe + 6.dp.toPx(), 170.dp.toPx())
        trilha.coisas.forEachIndexed { i, coisa ->
            val x = naTela(coisa.x)
            if (x < -120.dp.toPx() || x > size.width + 120.dp.toPx()) return@forEachIndexed
            val feita = i in c.feitas
            val desde = if (feita) c.tempo - quando.getValue(i) else 0f
            val balanca = sin(c.tempo * 4 + i)
            val alto = pe - coisa.h * u
            when (coisa.tipo) {
                Achado.BOLINHA, Achado.CORACAO -> if (!feita) desenharFigura(
                    if (coisa.tipo == Achado.BOLINHA) bolinha else coracao,
                    Offset(x, alto + balanca * 4.dp.toPx()), 38.dp.toPx(), balanca * 8,
                )
                Achado.BORBOLETA -> desenharFigura(
                    borboleta,
                    // Espantada, ela sobe e some para a frente.
                    Offset(x + desde * 190.dp.toPx() + sin(c.tempo * 3) * 8.dp.toPx(), alto - desde * 240.dp.toPx() + balanca * 9.dp.toPx()),
                    46.dp.toPx(), sin(c.tempo * 14) * 12,
                )
                Achado.POCA -> poca(x, pe + 4.dp.toPx(), coisa.largura * u)
                Achado.ESQUILO -> {
                    val salto = if (feita) kotlin.math.abs(sin(desde * 7)) * 40.dp.toPx() / (1 + desde * 2) else 0f
                    esquilo(x + 20.dp.toPx(), pe - 26.dp.toPx() - salto, 90.dp.toPx(), if (feita) desde * 9 else 0f)
                }
                Achado.FLOR -> desenharFigura(flor, Offset(x + 20.dp.toPx(), pe - 58.dp.toPx()), 74.dp.toPx(), if (feita) sin(desde * 9) * 18 else balanca * 5)
            }
        }
        // Sombra: encolhe quando ele sobe.
        val aperto = 1 - (c.h / 400).coerceIn(0f, .5f)
        val sombra = Size(lado.toPx() * .62f * aperto, 18.dp.toPx() * aperto)
        drawOval(Color.Black.copy(alpha = .2f), Offset(meioPx - sombra.width / 2, pe - sombra.height / 2), sombra)
    }

    // ---- ele ----
    Box(
        Modifier
            .offset {
                IntOffset(
                    (meioPx - lado.toPx() / 2).toInt(),
                    (pePx - lado.toPx() * CHAO - estado.h * u).toInt(),
                )
            }
            .size(lado),
    ) {
        FilhoteAnimado(
            when {
                chegou -> Animacao.FELIZ
                saiu -> Animacao.CORRENDO
                else -> Animacao.PARADO
            },
            Modifier.fillMaxSize(), filhote.vestindo,
        )
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                val forca = (estado.sujo / 1.5f).coerceIn(0f, 1f)
                if (forca > 0) MANCHAS.forEachIndexed { i, (x, y) ->
                    val onde = Offset(size.width * x, size.height * y)
                    val raio = (5 + i % 3 * 3).dp.toPx()
                    drawCircle(Color(0xFF7A4B2B), raio, onde, alpha = .85f * forca)
                    drawCircle(Color(0xFF7A4B2B), raio * .45f, onde + Offset(raio * 1.2f, -raio * .7f), alpha = .85f * forca)
                }
            },
        )
    }
    CamadaDe(soltas, Modifier.fillMaxSize())

    // ---- caminho ----
    Column(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            BotaoRedondo(R.drawable.ic_voltar, "Voltar", voltar)
            Caminho({ estado.x / trilha.comprimento }, Modifier.weight(1f))
        }
        AnimatedVisibility(saiu && !chegou, enter = fadeIn(), exit = fadeOut()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Contador(R.drawable.obj_bolinha, bolinhas)
                Contador(R.drawable.obj_coracao, coracoes)
            }
        }
    }

    // ---- antes de sair ----
    AnimatedVisibility(
        !saiu, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 14.dp),
        enter = fadeIn(), exit = fadeOut(tween(120)),
    ) {
        BotaoGordo("Vamos!", { saiu = true }, Modifier.widthIn(min = 220.dp), icone = R.drawable.obj_pata)
    }
    AnimatedVisibility(
        !saiu, Modifier.align(Alignment.Center).padding(bottom = 90.dp),
        enter = fadeIn(), exit = fadeOut(tween(120)),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Toque e pule",
                Modifier.clip(CircleShape).background(Color.White).padding(horizontal = 24.dp, vertical = 10.dp),
                style = MaterialTheme.typography.headlineSmall, color = paleta.tinta,
            )
            val espera = filhote.esperaMs(Acao.PASSEIO, contrato, remember { System.currentTimeMillis() })
            if (espera > 0) Etiqueta("Prêmio em ${minutos(espera)}", icone = R.drawable.obj_ossinho)
        }
    }

    // ---- chegada ----
    // Em tela baixa o cartão encolhe para não cobrir o filhote.
    val baixa = maxHeight < 720.dp
    val festa = lembrarFesta()
    val premiar = lembrarTarefa()
    var premio by remember { mutableStateOf<Premio?>(null) }
    var semPremio by remember { mutableStateOf(false) }
    // Só é lido na hora de comemorar.
    val saida = remember { arrayOf(Offset.Unspecified) }
    val nivel by rememberUpdatedState(filhote.nivel(contrato))
    fun receber() = premiar.fazer({ semPremio = it == "muito-cedo"; null }) {
        // O de agora, e não o da saída: o outro pode ter subido o nível no meio do passeio.
        val nivelAntes = nivel
        val p = cuidar()
        premio = p
        festa.comemorar(p, nivelAntes, saida[0])
    }
    LaunchedEffect(chegou) {
        if (chegou) {
            Sons.tocar(Som.CERTO)
            receber()
        }
    }

    AnimatedVisibility(
        chegou,
        Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = if (baixa) 62.dp else 76.dp, start = 18.dp, end = 18.dp),
        enter = fadeIn(tween(200)) + scaleIn(spring(dampingRatio = .55f, stiffness = 400f), .97f),
    ) {
        Cartao(
            Modifier.fillMaxWidth().onGloballyPositioned { saida[0] = it.boundsInRoot().center },
            cor = Creme, quina = paleta.macio, recuo = if (baixa) 12.dp else 18.dp,
        ) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (baixa) 6.dp else 10.dp),
            ) {
                Text("Chegamos!", style = MaterialTheme.typography.headlineSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val tile = Modifier.weight(1f)
                    Trouxe(bolinhas, "Bolinhas", tile, baixa) { Image(bolinha, null, Modifier.size(42.dp)) }
                    Trouxe(coracoes, "Amor", tile, baixa) { Image(coracao, null, Modifier.size(42.dp)) }
                    Trouxe(estado.quantos(trilha, Achado.BORBOLETA), "Sustos", tile, baixa) { Image(borboleta, null, Modifier.size(42.dp)) }
                    if (trilha.coisas.any { it.tipo == Achado.ESQUILO }) Trouxe(1, "Esquilo", tile, baixa) {
                        Canvas(Modifier.size(42.dp)) { esquilo(size.width * .44f, size.height, size.height) }
                    } else Trouxe(1, "Flor", tile, baixa) { Image(flor, null, Modifier.size(42.dp)) }
                }
                val p = premio
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    when {
                        p != null -> {
                            Etiqueta("+${p.ossinhos}", Modifier.alvoDaFesta(festa, AlvoDaFesta.OSSINHOS), Color.White, icone = R.drawable.obj_ossinho)
                            Etiqueta("+${p.xp} XP", Modifier.alvoDaFesta(festa, AlvoDaFesta.NIVEL), Color.White, icone = R.drawable.obj_estrela)
                        }
                        semPremio -> Etiqueta("Prêmio já pego", cor = Color.White)
                        premiar.erro != null -> BotaoTexto("Pegar prêmio", ::receber)
                        else -> CircularProgressIndicator(Modifier.size(24.dp))
                    }
                }
                if (baixa) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    BotaoTexto("Outra vez", outraVez)
                    BotaoGordo("Pra casa", voltar, Modifier.weight(1f))
                } else {
                    BotaoGordo("Pra casa", voltar, Modifier.fillMaxWidth())
                    BotaoTexto("Outra vez", outraVez)
                }
            }
        }
    }

    if (premio != null) Confete(Modifier.fillMaxSize())
    CamadaDaFesta(festa, Modifier.fillMaxSize(), filhote.vestindo)
}

/** A barra até a casinha, com a patinha andando. */
@Composable
private fun Caminho(quanto: () -> Float, modifier: Modifier) {
    val pata = painterResource(R.drawable.obj_pata)
    val trilho = paleta.macio
    val cor = paleta.forte.face
    Box(modifier.height(52.dp).clip(CircleShape).background(Color.White)) {
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                val de = 24.dp.toPx()
                val ate = size.width - 52.dp.toPx()
                val grosso = 12.dp.toPx()
                val topo = size.height / 2 - grosso / 2
                val x = de + (ate - de) * quanto().coerceIn(0f, 1f)
                drawRoundRect(trilho, Offset(de, topo), Size(ate - de, grosso), CornerRadius(grosso / 2))
                drawRoundRect(cor, Offset(de, topo), Size(x - de, grosso), CornerRadius(grosso / 2))
                casinha(size.width - 30.dp.toPx(), size.height - 9.dp.toPx(), 32.dp.toPx())
                desenharFigura(pata, Offset(x, size.height / 2), 34.dp.toPx())
            },
        )
    }
}

@Composable
private fun Contador(figura: Int, quantos: Int) = Row(
    Modifier.clip(CircleShape).background(Color.White).padding(horizontal = 12.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Image(painterResource(figura), null, Modifier.size(28.dp))
    Text("$quantos", style = MaterialTheme.typography.titleMedium, color = paleta.tinta)
}

@Composable
private fun Trouxe(quantos: Int, nome: String, modifier: Modifier, baixa: Boolean, figura: @Composable () -> Unit) = Column(
    modifier.clip(MaterialTheme.shapes.medium).background(Color.White).padding(vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    figura()
    Text("$quantos", style = MaterialTheme.typography.headlineSmall)
    if (!baixa) Text(nome, style = MaterialTheme.typography.labelMedium, color = paleta.tintaFraca, maxLines = 1)
}
