package com.victormenegate.ninho.filhote.brincar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.BOCA
import com.victormenegate.ninho.filhote.arte.CABECA_DELE
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.arte.PontoDaBoca
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.Particulas
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Creme
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.sombra
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.launch

@Composable
fun TelaPetiscos(s: Sessao.Juntos, nav: Navegador) {
    val recorde = lembrarRecorde("petiscos")
    TelaDeBrincar(s, "petiscos", Acao.PETISCOS) { filhote, contrato, agora, cuidar, ensinar, aoAprender ->
        PetiscosConteudo(s, filhote, contrato, agora, nav::voltar, cuidar, recorde = recorde, ensinar = ensinar, aoAprender = aoAprender)
    }
}

private const val CAO = .58f
private const val PE_Y = .78f
private const val PETISCO = .15f

/** Do meio do quadro à boca, com ele sentado: é a boca que vai parar debaixo do dedo. */
private val BOCA_AO_LADO = (BOCA.x - .5f) * CAO

@Composable
internal fun PetiscosConteudo(
    s: Sessao.Juntos,
    filhote: Filhote,
    contrato: Contrato,
    agora: Long,
    voltar: () -> Unit,
    cuidar: suspend () -> Premio,
    modifier: Modifier = Modifier,
    semente: Int = remember { Random.nextInt(100_000) },
    recorde: Recorde = remember { Recorde(0) {} },
    ensinar: Boolean = false,
    aoAprender: () -> Unit = {},
) {
    var jogo by remember { mutableStateOf(Petiscos(semente, alto = 1.7f)) }
    var bateu by remember { mutableStateOf(false) }

    Patio(
        s, filhote, contrato, agora, Acao.PETISCOS, voltar, cuidar, modifier,
        placar = { patio ->
            val pontos by remember { derivedStateOf { jogo.pontos } }
            PontosNoTempo(patio, R.drawable.obj_biscoito, pontos, { jogo.chuva > 0f }) { jogo.resta }
        },
    ) { patio ->
        val tremor = LocalHapticFeedback.current
        val densidade = LocalDensity.current
        val escopo = rememberCoroutineScope()
        val tela = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        // Em tela larga o jogo fica numa faixa no meio: ele não cresce até bater no placar.
        val campo = minOf(tela.width, tela.height * .6f)
        val margem = (tela.width - campo) / 2
        val figuras = mapOf(
            Petisco.BISCOITO to pintura(R.drawable.obj_biscoito), Petisco.CENOURA to pintura(R.drawable.obj_cenoura),
            Petisco.MELANCIA to pintura(R.drawable.obj_melancia), Petisco.OSSO to pintura(R.drawable.obj_osso),
            Petisco.LIMAO to pintura(R.drawable.obj_limao), Petisco.DOURADO to pintura(R.drawable.obj_osso),
        )
        val estrela = pintura(R.drawable.obj_estrela)
        val medidor = rememberTextMeasurer()
        val letra = MaterialTheme.typography.headlineSmall
        val letrona = MaterialTheme.typography.displaySmall
        val tinta = paleta.tinta
        val boca = remember { PontoDaBoca() }
        val anuncios = remember { Anuncios() }
        /** O tranco da mordida, que o achata. */
        val nhac = remember { Animatable(0f) }
        var relogio by remember { mutableFloatStateOf(0f) }
        var poeiraEm by remember { mutableFloatStateOf(0f) }
        var caretas by remember { mutableIntStateOf(0) }
        /** No fim ele rola de barriga cheia, uma vez. */
        var rolou by remember { mutableStateOf(false) }

        val alto = tela.height * PE_Y / campo + PETISCO
        LaunchedEffect(alto) { jogo = jogo.copy(alto = alto) }

        fun naTela(x: Float, h: Float) = Offset(margem + campo * x, tela.height * PE_Y - campo * h)
        fun peDele() = naTela(jogo.x, 0f)
        fun bocaX() = jogo.x + (boca.onde.x - .5f) * CAO * if (jogo.correndo && !jogo.paraDireita) -1 else 1
        fun bocaH() = (CHAO - boca.onde.y) * CAO
        fun DrawScope.petisco(c: Caindo, onde: Offset, lado: Float, graus: Float, alfa: Float = 1f) = when (c.qual) {
            Petisco.MACA -> maca(onde, lado, graus, alfa)
            Petisco.DOURADO -> dourado(figuras.getValue(c.qual), onde, lado, graus, alfa, relogio)
            else -> desenharFigura(figuras.getValue(c.qual), onde, lado, graus, alfa)
        }

        fun mordeu(pegou: Pegou) {
            val c = pegou.o
            val de = naTela(c.ondeX, c.h(jogo.alto))
            val giro = giroDe(c)
            val lado = campo * PETISCO * c.qual.tamanho
            patio.soltas.soltar(130) { t -> petisco(c, de + (naTela(bocaX(), bocaH()) - de) * t, lado * (1 - .65f * t), giro) }
            // Na chuva eles chegam colados: um número para cada lado.
            val aoLado = if (jogo.chuva > 0f) campo * .13f * (if (c.numero % 2 == 0) 1 else -1) else 0f
            patio.soltas.numero(de + Offset(aoLado, -campo * .1f), medidor.measure("%+d".format(pegou.pontos), if (pegou.pontos > 4) letrona else letra), tinta)
            if (c.qual == Petisco.LIMAO) {
                caretas++
                Sons.tocar(Som.NAO)
                tremor.performHapticFeedback(HapticFeedbackType.Reject)
                return
            }
            // Quanto mais em seguida, mais agudo; o pesado faz um som mais grosso.
            Sons.tocar(Som.MORDIDA, (1f + .06f * jogo.seguidos.coerceAtMost(9)) / c.qual.peso, .8f, espera = 90)
            tremor.performHapticFeedback(if (c.qual.pontos > 2) HapticFeedbackType.Confirm else HapticFeedbackType.ContextClick)
            patio.soltas.migalhas(naTela(bocaX(), bocaH()))
            val abriu = c.qual == Petisco.DOURADO
            if (abriu || c.qual == Petisco.OSSO || jogo.seguidos == SEGUIDOS_PARA_DOBRAR) {
                Sons.tocar(if (abriu) Som.PREMIO else Som.ESTRELA, volume = .7f)
                patio.atras.explosao(peDele() - Offset(0f, campo * CAO * (CHAO - CABECA_DELE)), campo * CAO * .2f, estrela)
            }
            escopo.launch {
                nhac.snapTo(c.qual.tamanho.coerceAtLeast(1f))
                nhac.animateTo(0f, spring(dampingRatio = .45f, stiffness = 420f))
            }
        }

        Laco { dt ->
            relogio += dt
            val antes = jogo
            val passo = avancar(antes, dt, bocaX(), bocaH())
            jogo = passo.jogo
            passo.pegou.forEach(::mordeu)
            for (c in passo.caiu) {
                Sons.tocar(Som.QUIQUE, 1.5f / c.qual.peso, .3f)
                patio.soltas.poeira(naTela(c.x, 0f), .5f * c.qual.tamanho)
            }
            when (passo.momento) {
                Momento.MACAS -> {
                    anuncios.dizer("Maçãs!")
                    Sons.tocar(Som.SACODE, 1.2f, .5f)
                    for (c in jogo.caindo) if (c.qual == Petisco.MACA && c.espera > 0) patio.soltas.folhas(naTela(c.ondeX, c.h(alto)))
                }
                Momento.DOURADO -> Sons.tocar(Som.ESTRELA, 1.3f)
                Momento.CHUVA -> anuncios.dizer("Chuva!")
                Momento.FINAL -> {
                    anuncios.dizer("Tudo em dobro!")
                    Sons.tocar(Som.AU)
                }
                Momento.FILA, null -> {}
            }
            if (recorde.valor in 1..<jogo.pontos && antes.pontos <= recorde.valor) {
                anuncios.dizer("Recorde!")
                Sons.tocar(Som.CERTO)
            }
            tiqueDoFim(antes.resta * PETISCOS_S, jogo.resta * PETISCOS_S)
            if (jogo.correndo) {
                poeiraEm += dt
                if (poeiraEm > .13f) {
                    poeiraEm = 0f
                    patio.soltas.poeira(peDele(), .7f)
                }
            }
            if (jogo.acabou && !antes.acabou) {
                bateu = recorde.bater(jogo.pontos)
                rolou = false
                anuncios.calar()
                Sons.tocar(if (bateu) Som.NIVEL else Som.CERTO)
                tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                patio.premiar()
            }
        }

        // ---- a luz da chuva e as sombras: a do que cai diz onde ele vai chegar ----
        val fim by remember { derivedStateOf { jogo.pontos.takeIf { jogo.acabou } } }
        val acabou = fim != null
        if (acabou && bateu) ConfeteNoFundo()
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                val luz = (jogo.chuva / .5f).coerceAtMost(1f) * ((CHUVA_S - jogo.chuva) / .25f).coerceAtMost(1f)
                val meio = peDele() - Offset(0f, campo * CAO * .5f)
                if (jogo.noFinal && !jogo.acabou) feixes(meio, relogio * 45, .13f)
                if (luz > 0) {
                    feixes(meio, relogio * 22, .24f * luz)
                    drawCircle(Brush.radialGradient(0f to Creme, .4f to Mel.face.copy(alpha = .75f), 1f to Mel.face.copy(alpha = 0f), center = meio, radius = campo * .62f), campo * .62f, meio, luz)
                }
                for (c in jogo.caindo) if (c.noChao == 0f && c.espera == 0f) {
                    sombra(naTela(c.x, 0f), campo * PETISCO * c.qual.tamanho * (.4f + .5f * c.andou), .25f + .6f * c.andou)
                }
                sombra(peDele() - Offset(0f, campo * CAO * .01f), campo * CAO * .6f)
            },
        )

        // ---- ele ----
        CamadaDe(patio.atras, Modifier.fillMaxSize())
        val animacao by remember {
            derivedStateOf {
                when {
                    jogo.correndo -> Animacao.CORRENDO
                    jogo.acabou -> if (rolou) Animacao.FELIZ else Animacao.ROLAR
                    jogo.careta > 0 -> Animacao.CARETA
                    jogo.chuva > 0 -> Animacao.FELIZ
                    else -> Animacao.PARADO
                }
            }
        }
        FilhoteAnimado(
            animacao,
            Modifier.pisando(with(densidade) { (campo * CAO).toDp() }, ::peDele) {
                val espelho = if (animacao == Animacao.CORRENDO && !jogo.paraDireita) -1 else 1
                scaleX = espelho * (1 + .09f * nhac.value)
                scaleY = 1 - .11f * nhac.value
            },
            filhote.vestindo,
            caretas,
            // De olho no próximo que vai chegar.
            olhar = {
                val c = jogo.proximo
                if (c == null) Offset.Zero
                else (naTela(c.ondeX, c.h(jogo.alto)) - naTela(jogo.x, (CHAO - CABECA_DELE) * CAO)).let { it / it.getDistance().coerceAtLeast(campo * .3f) }
            },
            boca = boca,
            aoAcabar = { if (jogo.acabou) rolou = true },
        )

        // ---- o que cai, na frente dele ----
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                for (c in jogo.caindo) {
                    // Quem espera está fora da tela; só a maçã espera à vista, tremendo no galho.
                    if (c.espera > 0 && c.qual != Petisco.MACA) continue
                    val lado = campo * PETISCO * c.qual.tamanho
                    val some = 1 - c.noChao / NO_CHAO_S
                    // No chão ele dá um quique e murcha. O pesado quase não quica.
                    val quique = if (c.noChao > 0) lado * .5f / c.qual.peso * arcoDoQuique(c.noChao) else 0f
                    val graus = if (c.espera > 0) 13 * sin(relogio * 22 + c.numero) else giroDe(c)
                    petisco(c, naTela(c.ondeX, c.h(jogo.alto)) - Offset(0f, lado * .4f + quique), lado, graus, some * 2)
                }
            },
        )
        CamadaDe(patio.soltas, Modifier.fillMaxSize())

        // ---- letreiros e dica ----
        val cabeca = naTela(.5f, CAO)
        val comecou by remember { derivedStateOf { jogo.comecou } }
        val seguidos by remember { derivedStateOf { if (jogo.acabou || jogo.seguidos < SEGUIDOS_PARA_DOBRAR) 0 else jogo.seguidos } }
        Correndo(patio, comecou && !acabou)
        if (!comecou) Box(Modifier.apontando(cabeca)) { Letreiro("Pegue tudo!") }
        if (ensinar && !comecou) DedoDaDica(1_900, de = { ponto(.24f, .84f) }, ate = { ponto(.76f, .84f) })
        Anunciando(anuncios, tela.ponto(.5f, .27f)) { if (seguidos > 0) Seguidos("$seguidos seguidos") }
        fim?.let { Resultado("petiscos", it, bateu, recorde.valor, Modifier.apontando(cabeca)) }

        // ---- dedo: a tela inteira vale ----
        val aprendeu by rememberUpdatedState(aoAprender)
        fun levar(x: Float) {
            if (jogo.acabou) return
            jogo = ir(jogo, (x - margem) / campo - BOCA_AO_LADO)
        }
        if (!acabou) Box(
            Modifier.fillMaxSize()
                .semantics {
                    contentDescription = "Levar ele até o petisco"
                    onClick("Ir até o próximo") { levar(margem + campo * (jogo.proximo?.x ?: .5f)); aprendeu(); true }
                }
                .pointerInput(tela) {
                    seguirUltimoDedo { onde, desceu ->
                        levar(onde.x)
                        if (desceu) aprendeu()
                    }
                },
        )

        val mostra by remember { derivedStateOf { jogo.acabou && jogo.desdeOFim > .9f } }
        DeNovo(mostra, R.drawable.obj_biscoito) {
            jogo = Petiscos(Random.nextInt(100_000), alto)
            bateu = false
        }
    }
}

/** Cada um gira para um lado, no seu passo: a cenoura dá voltas, a melancia só balança. */
private fun giroDe(c: Caindo): Float {
    val lado = if (c.numero % 2 == 0) 1 else -1
    return lado * when (c.qual) {
        Petisco.CENOURA -> 620 * c.andou
        Petisco.MELANCIA -> 14 * sin(c.andou * 7)
        Petisco.DOURADO -> 10 * sin(c.andou * 14)
        else -> -20 + 70 * c.andou
    }
}

private fun arcoDoQuique(desde: Float) = (desde / .3f).coerceAtMost(1f).let { 4 * it * (1 - it) }

private val CASCA = Brush.radialGradient(
    0f to Color(0xFFFF8B78), .4f to Color(0xFFF04A3E), 1f to Color(0xFFB1201F), center = Offset(-14f, -10f), radius = 60f,
)

/** Não há figura de maçã: ela é feita aqui, com a luz do mesmo lado das outras. */
private fun DrawScope.maca(centro: Offset, lado: Float, graus: Float, alfa: Float) = withTransform({
    translate(centro.x, centro.y)
    rotate(graus, Offset.Zero)
    scale(lado / 100, lado / 100, Offset.Zero)
}) {
    val a = alfa.coerceIn(0f, 1f)
    val corpo = Path().apply {
        moveTo(0f, -22f)
        cubicTo(8f, -36f, 42f, -34f, 42f, -2f)
        cubicTo(42f, 24f, 22f, 44f, 9f, 42f)
        quadraticTo(0f, 38f, -9f, 42f)
        cubicTo(-22f, 44f, -42f, 24f, -42f, -2f)
        cubicTo(-42f, -34f, -8f, -36f, 0f, -22f)
        close()
    }
    drawPath(corpo, CASCA, a)
    drawOval(Color.White, Offset(-30f, -22f), Size(15f, 20f), .5f * a)
    drawLine(Color(0xFF7A4A25), Offset(0f, -20f), Offset(5f, -40f), 6f, StrokeCap.Round, alpha = a)
    drawPath(
        Path().apply {
            moveTo(4f, -32f)
            quadraticTo(14f, -52f, 36f, -44f)
            quadraticTo(26f, -26f, 4f, -32f)
        },
        Color(0xFF3FA95C), a,
    )
}

/** Tudo em tons de ouro, do claro ao escuro. */
private val OURO = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            .3f, .59f, .11f, 0f, 112f,
            .3f, .59f, .11f, 0f, 48f,
            .15f, .3f, .05f, 0f, -20f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
)

/** O osso raro: brilha, e deixa claro que não é um qualquer. */
private fun DrawScope.dourado(figura: Painter, centro: Offset, lado: Float, graus: Float, alfa: Float, relogio: Float) {
    val brilho = Brush.radialGradient(0f to Color.White, .35f to Mel.face, 1f to Mel.face.copy(alpha = 0f), center = centro, radius = lado)
    drawCircle(brilho, lado, centro, .9f * alfa.coerceIn(0f, 1f))
    for (i in 0..<8) rotate(relogio * 70 + i * 45, centro) {
        drawLine(Color.White, centro - Offset(0f, lado * .62f), centro - Offset(0f, lado * (.84f + .1f * sin(relogio * 9 + i))), lado * .055f, StrokeCap.Round, alpha = .85f * alfa.coerceIn(0f, 1f))
    }
    withTransform({
        translate(centro.x - lado / 2, centro.y - lado / 2)
        rotate(graus, Offset(lado / 2, lado / 2))
    }) { with(figura) { draw(Size(lado, lado), alfa.coerceIn(0f, 1f), OURO) } }
}

private val FOLHAGEM = listOf(Color(0xFF3FA95C), Color(0xFF2C8A4B), Color(0xFF6CC47C))

/** O galho balançou: caem folhas em volta de [onde]. */
private fun Particulas.folhas(onde: Offset) = repeat(5) { i ->
    val lado = Random.nextFloat() * 2 - 1
    val fase = Random.nextFloat() * 6
    soltar(1_300L + Random.nextInt(500), i * 60L) { t ->
        val p = onde + Offset((lado * 40 + 16 * sin(t * 9 + fase)).dp.toPx(), (170 * t * t + 30 * t).dp.toPx())
        rotate(lado * 60 + 70 * sin(t * 9 + fase), p) {
            drawOval(FOLHAGEM[i % 3], p - Offset(9.dp.toPx(), 4.5.dp.toPx()), Size(18.dp.toPx(), 9.dp.toPx()), ((1 - t) * 3).coerceAtMost(1f))
        }
    }
}
