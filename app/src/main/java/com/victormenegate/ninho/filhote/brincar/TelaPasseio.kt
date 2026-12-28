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
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.runtime.produceState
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.ComFilhote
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
import com.victormenegate.ninho.filhote.casa.Particulas
import com.victormenegate.ninho.filhote.casa.alvoDaFesta
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.filhote.casa.lembrarFesta
import com.victormenegate.ninho.filhote.casa.minutos
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Creme
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.Cartao
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.lembrarTarefa
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.sombra
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun TelaPasseio(s: Sessao.Juntos, nav: Navegador) {
    val contexto = LocalContext.current
    var semente by remember { mutableIntStateOf(Random.nextInt()) }
    val camadas by produceState<Camadas?>(null) { value = withContext(Dispatchers.Default) { Camadas(contexto) } }
    val recorde = lembrarRecorde("passeio")
    ComFilhote(s) { ele, contrato ->
        val mundo = camadas ?: return@ComFilhote Spacer(Modifier.fillMaxSize().background(CEU))
        key(semente) {
            PasseioConteudo(
                ele, contrato, semente, mundo,
                cuidar = { CuidadorDaNuvem.cuidar(Acao.PASSEIO) },
                voltar = nav::voltar,
                outraVez = { semente = Random.nextInt() },
                recorde = recorde,
            )
        }
    }
}

/** A cor do alto do céu, enquanto o resto não abre. */
private val CEU = Color(0xFF4FB2F7)

/** Onde a lama pega: barriga e pernas, nunca o rosto. */
private val RESPINGOS = listOf(Triple(.33f, .69f, .036f), Triple(.5f, .71f, .042f), Triple(.34f, .81f, .028f))

@Composable
internal fun PasseioConteudo(
    filhote: Filhote,
    contrato: Contrato,
    semente: Int,
    camadas: Camadas,
    cuidar: suspend () -> Premio,
    voltar: () -> Unit,
    outraVez: () -> Unit,
    recorde: Recorde = remember { Recorde(0) {} },
) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val trilha = remember(semente) { gerarTrilha(semente) }
    var estado by remember { mutableStateOf(Caminhada()) }
    var saiu by remember { mutableStateOf(false) }
    var bateu by remember { mutableStateOf(false) }
    // Lidos pelo relógio do jogo, não pela tela.
    val dedo = remember { booleanArrayOf(false, false) }
    /** A que horas do passeio cada coisa aconteceu. */
    val quando = remember { HashMap<Int, Float>() }
    val soltas = remember { Particulas() }
    val efeito = lembrarEfeitos(soltas)
    val densidade = LocalDensity.current
    val lado = min(maxWidth * .56f, 230.dp)
    val meio = with(densidade) { (maxWidth * .27f).toPx() }
    val pe = constraints.maxHeight * PISTA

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
                    val coisa = trilha.coisas[i]
                    efeito(coisa.tipo, Offset(meio + (coisa.x - novo.x) * densidade.density, pe - coisa.h * densidade.density), Offset(meio, pe))
                }
                c = novo
            }
            estado = c
        }
        bateu = recorde.bater(estado.pegas(trilha))
    }
    val chegou by remember { derivedStateOf { estado.chegou } }

    Mundo(camadas, trilha, { estado }, quando, meio, lado)
    Box(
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
    )
    if (chegou) ConfeteNoFundo()

    // ---- ele ----
    Box(
        Modifier
            .offset { IntOffset((meio - lado.toPx() / 2).toInt(), (pe - lado.toPx() * CHAO - estado.h * density).toInt()) }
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
                if (forca > 0) for ((x, y, raio) in RESPINGOS) respingo(Offset(size.width * x, size.height * y), size.width * raio, forca)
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
                for ((tipo, figura) in listOf(Achado.BOLINHA to R.drawable.obj_bolinha, Achado.CORACAO to R.drawable.obj_coracao)) {
                    val quantos by remember { derivedStateOf { estado.quantos(trilha, tipo) } }
                    Contador(figura, quantos)
                }
            }
        }
    }

    AnimatedVisibility(!saiu, enter = fadeIn(), exit = fadeOut(tween(120))) { AntesDeSair(filhote, contrato) { saiu = true } }
    // Em tela baixa o cartão encolhe para não cobrir o filhote.
    Chegada(filhote, contrato, trilha, if (chegou) estado else null, bateu, recorde.valor, maxHeight < 720.dp, cuidar, voltar, outraVez)
}

/** O que cada achado faz na tela: [onde] ele está e em que ponto o filhote pisa. */
@Composable
private fun lembrarEfeitos(soltas: Particulas): (Achado, onde: Offset, dele: Offset) -> Unit {
    val bolinha = pintura(R.drawable.obj_bolinha)
    val coracao = pintura(R.drawable.obj_coracao)
    val letras = rememberTextMeasurer()
    val letraDoSplash = MaterialTheme.typography.displaySmall
    val tremor = LocalHapticFeedback.current
    return { tipo, onde, dele ->
        when (tipo) {
            Achado.BOLINHA, Achado.CORACAO -> {
                tremor.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                Sons.tocar(Som.OSSINHO, volume = .5f)
                val figura = if (tipo == Achado.BOLINHA) bolinha else coracao
                soltas.soltar(380) { t -> desenharFigura(figura, onde - Offset(0f, t * 60.dp.toPx()), (40 + 26 * t).dp.toPx(), alfa = 1 - t) }
            }
            Achado.POCA -> {
                tremor.performHapticFeedback(HapticFeedbackType.LongPress)
                Sons.tocar(Som.MERGULHO)
                val pingos = List(16) { Triple(Random.nextFloat() * 2 - 1, .4f + Random.nextFloat(), 3 + Random.nextInt(6)) }
                val palavra = letras.measure("Splash!", letraDoSplash)
                soltas.soltar(800) { t ->
                    for ((rumo, forca, raio) in pingos) drawCircle(
                        LAMA, raio.dp.toPx() * (1 - t * .4f),
                        dele + Offset(rumo * 110.dp.toPx() * t, -(forca * 190 * t - 210 * t * t).dp.toPx()),
                    )
                    val canto = dele - Offset(palavra.size.width / 2 - 40.dp.toPx(), (210 + 30 * t).dp.toPx())
                    val some = ((1 - t) * 2).coerceAtMost(1f)
                    val folga = 14.dp.toPx()
                    drawRoundRect(
                        Color.White, canto - Offset(folga, 0f),
                        Size(palavra.size.width + 2 * folga, palavra.size.height.toFloat()), CornerRadius(palavra.size.height / 2f), alpha = some,
                    )
                    drawText(palavra, LAMA, canto, alpha = some)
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
}

/** A rua rolando, com o que há no caminho, a casa no fim e a sombra dele. */
@Composable
private fun Mundo(camadas: Camadas, trilha: Trilha, estado: () -> Caminhada, quando: Map<Int, Float>, meio: Float, lado: Dp) {
    val bolinha = pintura(R.drawable.obj_bolinha)
    val coracao = pintura(R.drawable.obj_coracao)
    val borboleta = pintura(R.drawable.obj_borboleta)
    val flor = pintura(R.drawable.obj_flor)
    val casinha = pintura(R.drawable.obj_casinha)
    Canvas(Modifier.fillMaxSize()) {
        val c = estado()
        val andou = c.x * density
        val pe = size.height * PISTA
        val sobra = 120.dp.toPx()
        fun naTela(x: Float) = meio + x * density - andou
        paisagem(camadas, andou)
        val casa = 330.dp.toPx()
        // Passa da borda da tela: é uma casa em que ele cabe, e não uma de boneca.
        val chegada = naTela(trilha.comprimento) + lado.toPx() * .36f + casa * .4f
        if (chegada < size.width + casa / 2) {
            sombra(Offset(chegada, pe - 2.dp.toPx()), casa * .8f)
            desenharFigura(casinha, Offset(chegada, pe - casa * .4f), casa)
        }
        trilha.coisas.forEachIndexed { i, coisa ->
            val x = naTela(coisa.x)
            if (x < -sobra || x > size.width + sobra) return@forEachIndexed
            val feita = i in c.feitas
            val desde = if (feita) c.tempo - quando.getValue(i) else 0f
            val balanca = sin(c.tempo * 4 + i)
            val alto = pe - coisa.h * density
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
                Achado.POCA -> poca(x, pe + 4.dp.toPx(), coisa.largura * density)
                Achado.ESQUILO -> {
                    val salto = if (feita) abs(sin(desde * 7)) * 40.dp.toPx() / (1 + desde * 2) else 0f
                    esquilo(x + 20.dp.toPx(), pe - 26.dp.toPx() - salto, 90.dp.toPx(), if (feita) desde * 9 else 0f)
                }
                Achado.FLOR -> desenharFigura(flor, Offset(x + 20.dp.toPx(), pe - 58.dp.toPx()), 74.dp.toPx(), if (feita) sin(desde * 9) * 18 else balanca * 5)
            }
        }
        // A dele encolhe quando ele sobe.
        val aperto = 1 - (c.h / 400).coerceIn(0f, .5f)
        sombra(Offset(meio, pe), lado.toPx() * .6f * aperto)
    }
}

@Composable
private fun AntesDeSair(filhote: Filhote, contrato: Contrato, sair: () -> Unit) = Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.align(Alignment.Center).padding(bottom = 90.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            "Toque e pule",
            Modifier.clip(CircleShape).background(Color.White).padding(horizontal = 24.dp, vertical = 10.dp),
            style = MaterialTheme.typography.headlineSmall, color = paleta.tinta,
        )
        val espera = filhote.esperaMs(Acao.PASSEIO, contrato, remember { System.currentTimeMillis() })
        if (espera > 0) Etiqueta("Prêmio em ${minutos(espera)}", icone = R.drawable.obj_ossinho)
    }
    BotaoGordo(
        "Vamos!", sair, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 14.dp).widthIn(min = 220.dp),
        icone = R.drawable.obj_pata,
    )
}

/** O que ele trouxe, o prêmio e o que fazer agora. [fim] é nulo enquanto ele anda. */
@Composable
private fun BoxScope.Chegada(
    filhote: Filhote, contrato: Contrato, trilha: Trilha, fim: Caminhada?, bateu: Boolean, recorde: Int, baixa: Boolean,
    cuidar: suspend () -> Premio, voltar: () -> Unit, outraVez: () -> Unit,
) {
    val festa = lembrarFesta()
    val tarefa = lembrarTarefa()
    var premio by remember { mutableStateOf<Premio?>(null) }
    var semPremio by remember { mutableStateOf(false) }
    // Só é lido na hora de comemorar.
    val saida = remember { arrayOf(Offset.Unspecified) }
    val nivel by rememberUpdatedState(filhote.nivel(contrato))
    fun receber() = tarefa.fazer({ semPremio = it == "muito-cedo"; null }) {
        // O de agora, e não o da saída: o outro pode ter subido o nível no meio do passeio.
        val nivelAntes = nivel
        val p = cuidar()
        premio = p
        festa.comemorar(p, nivelAntes, saida[0])
    }
    LaunchedEffect(fim != null) {
        if (fim != null) {
            Sons.tocar(Som.CERTO)
            receber()
        }
    }

    AnimatedVisibility(
        fim != null,
        Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = if (baixa) 62.dp else 76.dp, start = 18.dp, end = 18.dp),
        enter = fadeIn(tween(200)) + scaleIn(spring(dampingRatio = .55f, stiffness = 400f), .97f),
    ) {
        if (fim != null) Cartao(
            Modifier.fillMaxWidth().onGloballyPositioned { saida[0] = it.boundsInRoot().center },
            cor = Creme, quina = paleta.macio, recuo = if (baixa) 12.dp else 18.dp,
        ) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (baixa) 6.dp else 10.dp),
            ) {
                Text(if (bateu) "Recorde!" else "Chegamos!", style = MaterialTheme.typography.headlineSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val tile = Modifier.weight(1f)
                    @Composable
                    fun Trouxe(tipo: Achado, nome: String, figura: Int) =
                        Trouxe(fim.quantos(trilha, tipo), nome, tile, baixa) { Image(pintura(figura), null, Modifier.size(42.dp)) }
                    Trouxe(Achado.BOLINHA, "Bolinhas", R.drawable.obj_bolinha)
                    Trouxe(Achado.CORACAO, "Amor", R.drawable.obj_coracao)
                    Trouxe(Achado.BORBOLETA, "Sustos", R.drawable.obj_borboleta)
                    if (trilha.coisas.any { it.tipo == Achado.ESQUILO }) Trouxe(1, "Esquilo", tile, baixa) {
                        Canvas(Modifier.size(42.dp)) { esquilo(size.width * .44f, size.height, size.height) }
                    } else Trouxe(Achado.FLOR, "Flor", R.drawable.obj_flor)
                }
                val p = premio
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    when {
                        p != null -> {
                            Etiqueta("+${p.ossinhos}", Modifier.alvoDaFesta(festa, AlvoDaFesta.OSSINHOS), Color.White, icone = R.drawable.obj_ossinho)
                            Etiqueta("+${p.xp}", Modifier.alvoDaFesta(festa, AlvoDaFesta.NIVEL), Color.White, icone = R.drawable.obj_estrela)
                        }
                        semPremio -> Etiqueta("Prêmio já pego", cor = Color.White)
                        tarefa.erro != null -> BotaoTexto("Pegar prêmio", ::receber)
                        else -> CircularProgressIndicator(Modifier.size(24.dp))
                    }
                    if (!bateu && recorde > 0) Etiqueta("Recorde: $recorde", cor = Color.White)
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
    CamadaDaFesta(festa, Modifier.fillMaxSize(), filhote.vestindo)
}

/** A barra até a casinha, com a patinha andando. */
@Composable
private fun Caminho(quanto: () -> Float, modifier: Modifier) {
    val pata = pintura(R.drawable.obj_pata)
    val casinha = pintura(R.drawable.obj_casinha)
    val trilho = paleta.macio
    val cor = paleta.forte.face
    Spacer(
        modifier.height(52.dp).clip(CircleShape).background(Color.White).drawBehind {
            val de = 24.dp.toPx()
            val ate = size.width - 54.dp.toPx()
            val grosso = 12.dp.toPx()
            val topo = size.height / 2 - grosso / 2
            val x = de + (ate - de) * quanto().coerceIn(0f, 1f)
            drawRoundRect(trilho, Offset(de, topo), Size(ate - de, grosso), CornerRadius(grosso / 2))
            drawRoundRect(cor, Offset(de, topo), Size(x - de, grosso), CornerRadius(grosso / 2))
            desenharFigura(casinha, Offset(size.width - 31.dp.toPx(), size.height / 2), 44.dp.toPx())
            desenharFigura(pata, Offset(x, size.height / 2), 34.dp.toPx())
        },
    )
}

@Composable
private fun Contador(figura: Int, quantos: Int) = Row(
    Modifier.clip(CircleShape).background(Color.White).padding(horizontal = 12.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Image(pintura(figura), null, Modifier.size(28.dp))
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
