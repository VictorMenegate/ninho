package com.victormenegate.ninho.filhote.brincar

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.victormenegate.ninho.filhote.arte.CABECA_DELE
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.Particulas
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.filhote.casa.luva
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.sombra
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun TelaBolhas(s: Sessao.Juntos, nav: Navegador) {
    val recorde = lembrarRecorde("bolhas")
    TelaDeBrincar(s, "bolhas", Acao.BOLHAS) { filhote, contrato, agora, cuidar, ensinar, aoAprender ->
        BolhasConteudo(s, filhote, contrato, agora, nav::voltar, cuidar, recorde = recorde, ensinar = ensinar, aoAprender = aoAprender)
    }
}

private const val CAO = .54f
private const val PE_Y = .84f

/** Do galope, o pedaço em que ele está todo esticado: é a pose do salto. */
private val NO_SALTO = 0.18f..0.26f

@Composable
internal fun BolhasConteudo(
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
    var jogo by remember { mutableStateOf(Bolhas(semente, alto = 1.8f)) }
    var bateu by remember { mutableStateOf(false) }

    Patio(
        s, filhote, contrato, agora, Acao.BOLHAS, voltar, cuidar, modifier, R.drawable.cenario_praia,
        placar = { patio ->
            val pontos by remember { derivedStateOf { jogo.pontos } }
            PontosNoTempo(patio, R.drawable.obj_bolha, pontos) { jogo.resta }
        },
    ) { patio ->
        val tremor = LocalHapticFeedback.current
        val densidade = LocalDensity.current
        val tela = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val bolha = pintura(R.drawable.obj_bolha)
        val biscoito = pintura(R.drawable.obj_biscoito)
        val medidor = rememberTextMeasurer()
        val letra = MaterialTheme.typography.headlineSmall
        val tinta = paleta.tinta
        var relogio by remember { mutableFloatStateOf(0f) }

        val alto = tela.height * PE_Y / tela.width
        LaunchedEffect(alto) { jogo = jogo.copy(alto = alto) }
        fun naTela(x: Float, h: Float) = Offset(tela.width * x, tela.height * PE_Y - tela.width * h)

        Laco { dt ->
            relogio += dt
            val antes = jogo
            val passo = avancar(antes, dt)
            jogo = passo.jogo
            passo.estouro?.let { e ->
                val onde = naTela(e.bolha.ondeX, e.bolha.h)
                patio.soltas.estourar(onde, tela.width * e.bolha.raio)
                if (e.bolha.comPetisco) patio.soltas.migalhas(onde)
                patio.soltas.numero(onde - Offset(0f, tela.width * e.bolha.raio), medidor.measure("+${e.pontos}", letra), tinta)
                // Sobe um tom a cada bolha sem pousar.
                Sons.tocar(Som.BOLHA, .85f + .12f * e.noAr.coerceAtMost(8), espera = 0)
                if (e.bolha.comPetisco) Sons.tocar(Som.MORDIDA)
                if (e.noAr == MAIOR_SALTO) Sons.tocar(Som.ESTRELA, volume = .7f)
                tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
            }
            if (passo.pousou) {
                patio.soltas.poeira(naTela(jogo.x, 0f))
                Sons.tocar(Som.QUIQUE, .7f, .4f)
            }
            if (jogo.acabou && !antes.acabou) {
                bateu = recorde.bater(jogo.pontos)
                Sons.tocar(if (bateu) Som.NIVEL else Som.CERTO)
                tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                patio.premiar()
            }
        }

        // ---- sombra: encolhe quando ele sobe ----
        val acabou by remember { derivedStateOf { jogo.acabou } }
        if (acabou && bateu) ConfeteNoFundo()
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                val perto = (1 - jogo.h * .55f).coerceIn(.35f, 1f)
                sombra(naTela(jogo.x, jogo.h.coerceAtMost(0f)) - Offset(0f, size.width * CAO * .01f), size.width * CAO * .62f * perto, perto)
            },
        )

        // ---- ele: por trás das bolhas, que são o que o dedo procura ----
        CamadaDe(patio.atras, Modifier.fillMaxSize())
        val voando by remember { derivedStateOf { jogo.voando } }
        FilhoteAnimado(
            if (acabou) Animacao.FELIZ else if (voando) Animacao.CORRENDO else Animacao.PARADO,
            Modifier.pisando(with(densidade) { (tela.width * CAO).toDp() }, { naTela(jogo.x, jogo.h) }) {
                if (!voando) return@pisando
                val lado = if (jogo.paraDireita) 1 else -1
                scaleX = lado.toFloat()
                // Focinho para onde ele vai: para cima na subida, para baixo na queda.
                rotationZ = -lado * (jogo.vh * 13).coerceIn(-26f, 40f)
            },
            filhote.vestindo,
            olhar = {
                val b = jogo.maisPerto
                if (b == null || voando) Offset.Zero
                else (naTela(b.ondeX, b.h) - naTela(jogo.x, (CHAO - CABECA_DELE) * CAO)).let { it / it.getDistance().coerceAtLeast(tela.width * .3f) }
            },
            trecho = if (voando && !acabou) NO_SALTO else null,
        )

        Spacer(
            Modifier.fillMaxSize().drawBehind {
                for (b in jogo.bolhas) {
                    // Respira como sabão: ora mais larga, ora mais alta.
                    val r = .035f * sin(b.idade * 4 + b.fase)
                    val centro = naTela(b.ondeX, b.h)
                    if (b.comPetisco) desenharFigura(biscoito, centro, size.width * b.raio * 1.15f, 14 * sin(b.idade * 1.3f + b.fase))
                    drawContext.canvas.save()
                    drawContext.transform.scale(1 + r, 1 - r, centro)
                    desenharFigura(bolha, centro, size.width * b.raio * 2.3f)
                    drawContext.canvas.restore()
                }
            },
        )
        CamadaDe(patio.soltas, Modifier.fillMaxSize())

        // ---- letreiro e dica ----
        val cabeca = tela.ponto(.5f, .3f)
        val comecou by remember { derivedStateOf { jogo.comecou } }
        Correndo(patio, comecou && !acabou)
        if (!comecou) Box(Modifier.apontando(cabeca)) { Letreiro("Estoure!") }
        if (ensinar && !comecou) Spacer(
            Modifier.fillMaxSize().drawBehind {
                val b = jogo.maisPerto ?: return@drawBehind
                val batida = abs(sin(relogio * 3.4f))
                val alvo = naTela(b.ondeX, b.h)
                drawCircle(Color.White.copy(alpha = .5f * (1 - batida)), (14 + 26 * (1 - batida)).dp.toPx(), alvo)
                luva(alvo + Offset(0f, 16.dp.toPx() * batida), apertando = batida < .3f)
            },
        )
        if (acabou) Resultado("bolhas", jogo.pontos, bateu, recorde.valor, Modifier.apontando(naTela(jogo.x, CAO)))

        // ---- dedo ----
        val aprendeu by rememberUpdatedState(aoAprender)
        fun mirar(b: Voadora) {
            if (jogo.resta == 0f) return
            if (jogo.h == 0f) {
                Sons.tocar(Som.PULO, volume = .6f)
                patio.soltas.poeira(naTela(jogo.x, 0f), .8f)
            }
            jogo = pular(jogo, b)
            aprendeu()
        }
        if (!acabou) Box(
            Modifier.fillMaxSize()
                .semantics {
                    contentDescription = "Estourar bolhas"
                    onClick("Pular na mais perto") { jogo.maisPerto?.let(::mirar); true }
                }
                .pointerInput(tela) {
                    awaitEachGesture {
                        val dedo = awaitFirstDown()
                        dedo.consume()
                        bolhaEm(jogo, dedo.position.x / tela.width, (tela.height * PE_Y - dedo.position.y) / tela.width)?.let(::mirar)
                    }
                },
        )

        val mostra by remember { derivedStateOf { jogo.acabou && jogo.desdeOFim > .9f } }
        DeNovo(mostra, R.drawable.obj_bolha) {
            jogo = Bolhas(Random.nextInt(100_000), alto)
            bateu = false
        }
    }
}

/** O sabão se rasga num anel e em gotas. */
private fun Particulas.estourar(onde: Offset, raio: Float) = soltar(380) { t ->
    val saiu = 1 - (1 - t) * (1 - t)
    val alfa = 1 - t
    drawCircle(Color.White.copy(alpha = .8f * alfa), raio * (1 + .35f * saiu), onde, style = Stroke(5.dp.toPx() * alfa))
    for (i in 0..<10) {
        val rumo = (i / 10f * 2 * PI).toFloat()
        val p = onde + Offset(cos(rumo), sin(rumo)) * (raio * (1 + .8f * saiu)) + Offset(0f, 26.dp.toPx() * t * t)
        drawCircle(if (i % 2 == 0) Color.White else GOTA, (if (i % 2 == 0) 5 else 4).dp.toPx() * alfa, p, alfa)
    }
}

private val GOTA = Color(0xFFBDEBFF)
