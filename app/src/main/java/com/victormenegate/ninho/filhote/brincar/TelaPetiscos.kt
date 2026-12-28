package com.victormenegate.ninho.filhote.brincar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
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
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.sombra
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
            PontosNoTempo(patio, R.drawable.obj_biscoito, pontos) { jogo.resta }
        },
    ) { patio ->
        val tremor = LocalHapticFeedback.current
        val densidade = LocalDensity.current
        val escopo = rememberCoroutineScope()
        val tela = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val figuras = mapOf(
            Petisco.BISCOITO to pintura(R.drawable.obj_biscoito), Petisco.CENOURA to pintura(R.drawable.obj_cenoura),
            Petisco.MELANCIA to pintura(R.drawable.obj_melancia), Petisco.OSSO to pintura(R.drawable.obj_osso),
            Petisco.LIMAO to pintura(R.drawable.obj_limao),
        )
        val estrela = pintura(R.drawable.obj_estrela)
        val medidor = rememberTextMeasurer()
        val letra = MaterialTheme.typography.headlineSmall
        val tinta = paleta.tinta
        val boca = remember { PontoDaBoca() }
        /** O tranco da mordida, que o achata. */
        val nhac = remember { Animatable(0f) }
        var poeiraEm by remember { mutableFloatStateOf(0f) }
        var caretas by remember { mutableIntStateOf(0) }

        val alto = tela.height * PE_Y / tela.width + PETISCO
        LaunchedEffect(alto) { jogo = jogo.copy(alto = alto) }

        fun peDele() = Offset(tela.width * jogo.x, tela.height * PE_Y)
        fun naTela(x: Float, h: Float) = Offset(tela.width * x, tela.height * PE_Y - tela.width * h)
        fun bocaX() = jogo.x + (boca.onde.x - .5f) * CAO * if (jogo.correndo && !jogo.paraDireita) -1 else 1
        fun bocaH() = (CHAO - boca.onde.y) * CAO

        fun mordeu(pegou: Pegou) {
            val c = pegou.o
            val de = naTela(c.x, c.h(jogo.alto))
            val figura = figuras.getValue(c.qual)
            val giro = giroDe(c)
            patio.soltas.soltar(130) { t -> desenharFigura(figura, de + (naTela(bocaX(), bocaH()) - de) * t, size.width * PETISCO * (1 - .65f * t), giro) }
            patio.soltas.numero(de - Offset(0f, tela.width * .1f), medidor.measure("%+d".format(pegou.pontos), letra), tinta)
            if (c.qual == Petisco.LIMAO) {
                caretas++
                Sons.tocar(Som.NAO)
                tremor.performHapticFeedback(HapticFeedbackType.Reject)
                return
            }
            // Quanto mais em seguida, mais agudo.
            Sons.tocar(Som.MORDIDA, 1f + .06f * jogo.seguidos.coerceAtMost(9), .8f)
            tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
            patio.soltas.migalhas(naTela(bocaX(), bocaH()))
            if (c.qual == Petisco.OSSO || jogo.seguidos == SEGUIDOS_PARA_DOBRAR) {
                Sons.tocar(Som.ESTRELA, volume = .7f)
                patio.atras.explosao(peDele() - Offset(0f, tela.width * CAO * (CHAO - CABECA_DELE)), tela.width * CAO * .2f, estrela)
            }
            escopo.launch {
                nhac.snapTo(1f)
                nhac.animateTo(0f, spring(dampingRatio = .45f, stiffness = 420f))
            }
        }

        Laco { dt ->
            val antes = jogo
            val passo = avancar(antes, dt, bocaX(), bocaH())
            jogo = passo.jogo
            passo.pegou.forEach(::mordeu)
            for (c in passo.caiu) {
                Sons.tocar(Som.QUIQUE, 1.5f, .3f)
                patio.soltas.poeira(naTela(c.x, 0f), .5f)
            }
            if (jogo.correndo) {
                poeiraEm += dt
                if (poeiraEm > .13f) {
                    poeiraEm = 0f
                    patio.soltas.poeira(peDele(), .7f)
                }
            }
            if (jogo.acabou && !antes.acabou) {
                bateu = recorde.bater(jogo.pontos)
                Sons.tocar(if (bateu) Som.NIVEL else Som.CERTO)
                tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                patio.premiar()
            }
        }

        // ---- sombras: a do que cai diz onde ele vai chegar ----
        val acabou by remember { derivedStateOf { jogo.acabou } }
        if (acabou && bateu) ConfeteNoFundo()
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                for (c in jogo.caindo) if (c.noChao == 0f) sombra(naTela(c.x, 0f), size.width * PETISCO * (.4f + .5f * c.andou), .25f + .6f * c.andou)
                sombra(peDele() - Offset(0f, size.width * CAO * .01f), size.width * CAO * .6f)
            },
        )

        // ---- ele ----
        CamadaDe(patio.atras, Modifier.fillMaxSize())
        val animacao by remember {
            derivedStateOf {
                when {
                    jogo.acabou -> Animacao.FELIZ
                    jogo.careta > 0 -> Animacao.CARETA
                    jogo.correndo -> Animacao.CORRENDO
                    else -> Animacao.PARADO
                }
            }
        }
        FilhoteAnimado(
            animacao,
            Modifier.pisando(with(densidade) { (tela.width * CAO).toDp() }, ::peDele) {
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
                else (naTela(c.x, c.h(jogo.alto)) - naTela(jogo.x, (CHAO - CABECA_DELE) * CAO)).let { it / it.getDistance().coerceAtLeast(tela.width * .3f) }
            },
            boca = boca,
        )

        // ---- o que cai, na frente dele ----
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                for (c in jogo.caindo) {
                    val lado = size.width * PETISCO
                    val some = 1 - c.noChao / NO_CHAO_S
                    // No chão ele dá um quique e murcha.
                    val quique = if (c.noChao > 0) lado * .5f * arcoDoQuique(c.noChao) else 0f
                    desenharFigura(figuras.getValue(c.qual), naTela(c.x, c.h(jogo.alto)) - Offset(0f, lado * .4f + quique), lado, giroDe(c), some * 2)
                }
            },
        )
        CamadaDe(patio.soltas, Modifier.fillMaxSize())

        // ---- letreiro e dica ----
        val cabeca = Offset(tela.width / 2, tela.height * PE_Y - tela.width * CAO)
        val comecou by remember { derivedStateOf { jogo.comecou } }
        Correndo(patio, comecou && !acabou)
        if (!comecou) Box(Modifier.apontando(cabeca)) { Letreiro("Pegue tudo!") }
        if (ensinar && !comecou) DedoDaDica(1_900, de = { ponto(.24f, .84f) }, ate = { ponto(.76f, .84f) })
        if (acabou) Resultado("petiscos", jogo.pontos, bateu, recorde.valor, Modifier.apontando(cabeca))

        // ---- dedo: a tela inteira vale ----
        val aprendeu by rememberUpdatedState(aoAprender)
        fun levar(x: Float) {
            if (jogo.acabou) return
            jogo = ir(jogo, x / tela.width - BOCA_AO_LADO)
        }
        if (!acabou) Box(
            Modifier.fillMaxSize()
                .semantics {
                    contentDescription = "Levar ele até o petisco"
                    onClick("Ir até o próximo") { levar((jogo.proximo?.x ?: .5f) * tela.width); aprendeu(); true }
                }
                .pointerInput(tela) {
                    awaitEachGesture {
                        val dedo = awaitFirstDown()
                        levar(dedo.position.x)
                        aprendeu()
                        while (true) {
                            val toque = awaitPointerEvent().changes.firstOrNull { it.id == dedo.id } ?: break
                            toque.consume()
                            if (!toque.pressed) break
                            levar(toque.position.x)
                        }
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

/** Cada um gira para um lado, no seu passo. */
private fun giroDe(c: Caindo) = if (c.numero % 2 == 0) -20 + 70 * c.andou else 20 - 70 * c.andou

private fun arcoDoQuique(desde: Float) = (desde / .3f).coerceAtMost(1f).let { 4 * it * (1 - it) }
