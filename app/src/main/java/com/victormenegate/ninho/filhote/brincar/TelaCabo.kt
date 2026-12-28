package com.victormenegate.ninho.filhote.brincar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.drawText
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
import com.victormenegate.ninho.filhote.arte.PontoDaBoca
import com.victormenegate.ninho.filhote.arte.janela
import com.victormenegate.ninho.filhote.arte.onda
import com.victormenegate.ninho.filhote.arte.rampa
import com.victormenegate.ninho.filhote.casa.AlvoDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.Particulas
import com.victormenegate.ninho.filhote.casa.alvoDaFesta
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Creme
import com.victormenegate.ninho.tela.Folha
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.Rosto
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.sombra
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.launch

@Composable
fun TelaCabo(s: Sessao.Juntos, nav: Navegador) {
    val recorde = lembrarRecorde("cabo")
    TelaDeBrincar(s, "cabo", Acao.CABO) { filhote, contrato, agora, cuidar, ensinar, aoAprender ->
        CaboConteudo(s, filhote, contrato, agora, nav::voltar, cuidar, recorde = recorde, ensinar = ensinar, aoAprender = aoAprender)
    }
}

private const val CAO = .72f
private const val PE_Y = .76f
/** Quanto a disputa arrasta os dois, em larguras de tela. */
private const val DESLIZA = .11f
/** A volta da vitória dele, o tempo com neve na cabeça e o de se sacudir. */
private const val VOLTA_S = 1.9f
private const val COM_NEVE_S = 1.1f
private const val SACODE_S = 1.5f

@Composable
internal fun CaboConteudo(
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
    var cabo by remember { mutableStateOf(Cabo(semente)) }
    var bateu by remember { mutableStateOf(false) }

    Patio(
        s, filhote, contrato, agora, Acao.CABO, voltar, cuidar, modifier, fundo = R.drawable.cenario_neve,
        placar = {
            val quedas by remember { derivedStateOf { cabo.quedas } }
            BarraDeForca(
                s, { cabo.posicao }, quedas,
                Modifier.weight(1f).alvoDaFesta(it.festa, AlvoDaFesta.NIVEL).graphicsLayer {
                    // Nos últimos segundos ela pulsa: vai acabar. Só para cima e para baixo, que dos lados há botão.
                    if (cabo.acabando) scaleY = 1 + .12f * abs(sin(cabo.tempo * 9f))
                },
            )
        },
    ) { patio ->
        val tremor = LocalHapticFeedback.current
        val densidade = LocalDensity.current
        val escopo = rememberCoroutineScope()
        val tela = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val u = min(tela.width, tela.height * .56f)
        val coracao = pintura(R.drawable.obj_coracao)
        val estrela = pintura(R.drawable.obj_estrela)
        val passarinho = pintura(R.drawable.obj_passarinho)
        val medidor = rememberTextMeasurer()
        val letra = MaterialTheme.typography.headlineSmall
        val dobro = remember(letra) { medidor.measure("2x", letra) }
        val tinta = paleta.tinta
        /** O tranco que a mão acompanha quando o dedo puxa. */
        val tranco = remember { Animatable(0f) }
        var relogio by remember { mutableFloatStateOf(0f) }
        var vibrouEm by remember { mutableFloatStateOf(0f) }
        val boca = remember { PontoDaBoca() }
        val vencedor by remember { derivedStateOf { cabo.vencedor } }
        val acabou by remember { derivedStateOf { cabo.acabou } }

        /** Em larguras do jogo, com 0,5 no meio da tela. */
        fun lugar(x: Float, y: Float) = Offset(tela.width / 2 + (x - .5f) * u, tela.height * y)
        /** Quanto do intervalo já virou a queda seguinte: a corda, a mão e ele voltam ao lugar. */
        fun volta() = if (cabo.vencedor == null || cabo.acabou) 0f else rampa(cabo.desdeOFim, ENTRE_QUEDAS_S - .5f, ENTRE_QUEDAS_S - .05f)
        fun entre(a: Float, b: Float, k: Float) = a + (b - a) * k

        // A volta da vitória: sai pela direita e reaparece pela esquerda.
        fun corrida(): Float? {
            if (cabo.vencedor != Vencedor.ELE || cabo.desdeOFim >= VOLTA_S) return null
            val t = cabo.desdeOFim / VOLTA_S
            val fora = tela.width / u / 2 + .4f
            val fim = if (cabo.acabou) .5f else .34f
            return if (t < .45f) entre(.34f, .5f + fora, t / .45f) else entre(.5f - fora, fim, (t - .45f) / .55f)
        }

        /** Onde ele pisa. */
        fun peDele(): Offset {
            val x = corrida() ?: when (cabo.vencedor) {
                null -> .34f + cabo.posicao * DESLIZA
                Vencedor.PESSOA -> entre(.45f, .34f, volta())
                Vencedor.ELE -> if (cabo.acabou) .5f else .34f
            }
            return lugar(x + if (cabo.rosnando) sin(relogio * 90f) * .008f else 0f, PE_Y)
        }
        fun cabecaDele() = peDele() - Offset(0f, u * CAO * (CHAO - CABECA_DELE))
        fun bocaDele() = peDele() + Offset((boca.onde.x - .5f) * u * CAO, (boca.onde.y - CHAO) * u * CAO)

        /** A mão quando se disputa. Escorregando, ela corre pela corda. */
        fun maoPuxando(): Offset {
            val corre = .07f * cabo.escorregando / ESCORREGA_S
            return lugar(.8f + tranco.value + corre + cabo.posicao * DESLIZA * if (cabo.vencedor == null) 1 else 0, PE_Y) - Offset(0f, u * CAO * .38f)
        }

        fun trocou(antes: Cabo) {
            if (cabo.aguentou > antes.aguentou) {
                Sons.tocar(Som.ESTRELA, volume = .7f)
                tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                patio.soltas.numero(maoPuxando() - Offset(0f, u * .16f), medidor.measure("Boa!", letra), tinta)
                patio.soltas.nevar(peDele() + Offset(u * .16f, 0f), .8f)
            }
            when (cabo.momento) {
                MomentoDoCabo.AVISANDO -> {
                    Sons.tocar(Som.ROSNADO)
                    tremor.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                MomentoDoCabo.DISTRAIDO -> Sons.tocar(Som.AU, volume = .6f)
                else -> {}
            }
        }

        fun caiu() {
            val dele = cabo.vencedor == Vencedor.ELE
            tremor.performHapticFeedback(HapticFeedbackType.Confirm)
            Sons.tocar(Som.TERRA, volume = .8f)
            patio.soltas.nevar(if (dele) lugar(.8f, PE_Y) else peDele(), 1.6f)
            if (cabo.acabou) {
                bateu = recorde.bater(cabo.pontos)
                Sons.tocar(if (bateu) Som.NIVEL else Som.CERTO)
                patio.premiar()
            } else Sons.tocar(if (dele) Som.LATIDO else Som.CERTO, volume = .8f)
            patio.soltas.numero(lugar(.78f, PE_Y) - Offset(0f, u * .56f), medidor.measure("+${cabo.quedas.last().pontos}", letra), tinta)
            patio.atras.explosao(cabecaDele(), u * CAO * .2f, if (dele) estrela else coracao)
        }

        Laco { dt ->
            relogio += dt
            val antes = cabo
            cabo = avancar(antes, dt)
            if (cabo.rosnando) {
                vibrouEm += dt
                if (vibrouEm > .12f) {
                    vibrouEm = 0f
                    tremor.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    patio.soltas.nevar(peDele() - Offset(u * .14f, 0f), .35f)
                }
            }
            fun passou(s: Float) = antes.desdeOFim < s && cabo.desdeOFim >= s
            val noTrecho = cabo.tempo - cabo.trecho.de
            if (cabo.momento == MomentoDoCabo.ESPIRRANDO && noTrecho >= ATCHIM_S && noTrecho - dt < ATCHIM_S) {
                Sons.tocar(Som.ESPIRRO)
                tremor.performHapticFeedback(HapticFeedbackType.LongPress)
                patio.soltas.nevar(bocaDele() + Offset(0f, u * .07f), 1.2f)
            }
            if (cabo.trecho != antes.trecho && cabo.comecou) trocou(antes)
            if (antes.vencedor == null && cabo.vencedor != null) caiu()
            if (cabo.vencedor == Vencedor.PESSOA && passou(COM_NEVE_S)) Sons.tocar(Som.SACODE, volume = .6f)
            if (cabo.vencedor == Vencedor.PESSOA && cabo.desdeOFim in COM_NEVE_S + .15f..COM_NEVE_S + 1f && (cabo.desdeOFim / .12f).toInt() != (antes.desdeOFim / .12f).toInt()) {
                patio.soltas.nevar(cabecaDele(), .7f)
            }
        }

        // ---- neve caindo e sombra ----
        if (acabou && bateu) ConfeteNoFundo()
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                for (i in 0..<26) {
                    val f = i * .618f % 1
                    val y = (relogio * (.05f + .05f * f) + f * 7) % 1
                    drawCircle(Color.White, (2 + 3 * f).dp.toPx(), Offset(((i * .381f) % 1 + .02f * sin(relogio + i)) * size.width, y * size.height), alpha = .8f)
                }
                sombra(peDele() - Offset(0f, u * CAO * .008f), u * CAO * .66f)
            },
        )

        // ---- ele ----
        CamadaDe(patio.atras, Modifier.fillMaxSize())
        val animacao by remember {
            derivedStateOf {
                when (cabo.vencedor) {
                    null -> when (cabo.momento) {
                        MomentoDoCabo.DISTRAIDO -> Animacao.EM_PE
                        MomentoDoCabo.ESPIRRANDO -> Animacao.ESPIRRAR
                        else -> Animacao.PUXAR
                    }
                    Vencedor.PESSOA -> when {
                        cabo.desdeOFim < COM_NEVE_S -> Animacao.CARETA
                        cabo.desdeOFim < COM_NEVE_S + SACODE_S -> Animacao.SACUDIR
                        else -> Animacao.FELIZ
                    }
                    Vencedor.ELE -> if (cabo.desdeOFim < VOLTA_S) Animacao.CORRENDO else Animacao.FELIZ
                }
            }
        }
        val livre by remember { derivedStateOf { cabo.pontos.takeIf { cabo.acabou && animacao == Animacao.FELIZ } } }
        val noFim = comemorando("cabo", livre, bateu)
        val quantas by remember { derivedStateOf { cabo.quedas.size } }
        fun passaro(): Offset {
            val k = (cabo.tempo - cabo.trecho.de) / (cabo.trecho.ate - cabo.trecho.de)
            return Offset(tela.width * (-.1f + 1.2f * k), tela.height * PE_Y - u * CAO * (.9f + .06f * sin(k * 13)))
        }
        FilhoteAnimado(
            if (livre != null) noFim else animacao,
            Modifier.pisando(with(densidade) { (u * CAO).toDp() }, ::peDele) {
                if (corrida() != null) translationY -= abs(sin(cabo.desdeOFim * 13f)) * size.height * .06f
                // Cai sentado: achata e volta.
                val tombo = if (cabo.vencedor == Vencedor.PESSOA) (1 - cabo.desdeOFim / .35f).coerceAtLeast(0f) else 0f
                scaleX = 1 + .16f * tombo
                scaleY = 1 - .22f * tombo
                rotationZ = if (cabo.vencedor == null && cabo.comecou) -cabo.posicao * 4f else 0f
            },
            filhote.vestindo,
            quantas,
            olhar = { if (cabo.momento == MomentoDoCabo.DISTRAIDO) (passaro() - cabecaDele()).let { it / it.getDistance().coerceAtLeast(1f) * 1.4f } else Offset.Zero },
            boca = boca,
        )

        // ---- corda, mão, passarinho e a neve em que se cai ----
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                val focinho = bocaDele()
                val mao = maoPuxando()
                val chao = tela.height * PE_Y
                when (cabo.vencedor) {
                    null -> {
                        val espirrou = cabo.momento == MomentoDoCabo.ESPIRRANDO && cabo.tempo - cabo.trecho.de > ATCHIM_S
                        val k = if (espirrou) ((cabo.tempo - cabo.trecho.de - ATCHIM_S) / .22f).coerceAtMost(1f) else 0f
                        // No espirro ele a solta, e a ponta cai na neve.
                        val ponta = focinho + (Offset(focinho.x + u * .1f, chao - 8.dp.toPx()) - focinho) * k
                        // Mordida: a corda some dentro da boca, com nó e tudo.
                        if (!espirrou) drawCircle(DENTRO_DA_BOCA, 13.dp.toPx(), focinho)
                        val treme = if (cabo.rosnando) 4.dp.toPx() * sin(relogio * 80) else 0f
                        val folga = if (cabo.momento == MomentoDoCabo.DISTRAIDO) 14.dp.toPx() else if (cabo.comecou) 6.dp.toPx() else 22.dp.toPx()
                        corda(ponta, mao, folga * (1 - k) + treme, noDe = espirrou)
                        mao(mao, s)
                        when (cabo.momento) {
                            MomentoDoCabo.AVISANDO, MomentoDoCabo.ROSNANDO -> {
                                // Enquanto o dedo segura, o anel enche. Cheio, quem cansou foi ele.
                                val raio = 54.dp.toPx() + if (cabo.segurando) 0f else 5.dp.toPx() * abs(sin(relogio * 9))
                                val cheio = if (cabo.rosnando) (cabo.firme / (cabo.trecho.ate - cabo.trecho.de)).coerceAtMost(1f) else 0f
                                drawCircle(tinta, raio, mao, alpha = .35f, style = Stroke(11.dp.toPx()))
                                drawCircle(if (cabo.segurando && cabo.escorregando == 0f) Color.White else Coral.face, raio, mao, style = Stroke(7.dp.toPx()))
                                drawArc(Folha.face, -90f, 360 * cheio, false, mao - Offset(raio, raio), Size(raio * 2, raio * 2), style = Stroke(7.dp.toPx(), cap = StrokeCap.Round))
                            }
                            MomentoDoCabo.DISTRAIDO, MomentoDoCabo.ESPIRRANDO -> {
                                val texto = mao - Offset(dobro.size.width * .5f, 44.dp.toPx() + dobro.size.height * (1 + .12f * sin(relogio * 14)))
                                if (cabo.momento == MomentoDoCabo.DISTRAIDO) {
                                    drawText(dobro, tinta, texto, drawStyle = Stroke(7.dp.toPx(), join = StrokeJoin.Round))
                                    drawText(dobro, Mel.face, texto, drawStyle = Fill)
                                }
                            }
                            else -> {}
                        }
                        if (cabo.momento == MomentoDoCabo.DISTRAIDO) {
                            val onde = passaro()
                            scale(1f, 1 + .1f * sin(relogio * 30), onde) { desenharFigura(passarinho, onde, u * .19f, 9 * sin(relogio * 6)) }
                        }
                    }
                    Vencedor.PESSOA -> {
                        // Sobrou na mão, balançando; no fim do intervalo a ponta volta para a boca dele.
                        val k = volta()
                        val alto = lugar(.82f, PE_Y - .16f)
                        val sobe = alto + (mao - alto) * k
                        val balanca = sin(cabo.desdeOFim * 5f) / (1 + cabo.desdeOFim) * 40.dp.toPx()
                        val solta = sobe + Offset(-u * .1f + balanca, u * .3f)
                        corda(solta + (focinho - solta) * k, sobe, 12.dp.toPx(), noDe = k < .9f)
                        mao(sobe, s)
                        // Ele no monte, com neve na cabeça até se sacudir.
                        val pe = peDele()
                        val lado = u * CAO
                        monte(pe + Offset(0f, lado * .05f), lado * .84f, lado * .2f * (cabo.desdeOFim / .12f).coerceAtMost(1f) * (1 - k))
                        if (cabo.desdeOFim < COM_NEVE_S) {
                            val t = cabo.desdeOFim
                            // Balança com a cabeça, que na careta sacode.
                            rotate(13 * onda(t, 5) * janela(t, 0f, 1f, .14f), pe + Offset(lado * .03f, -lado * .4f)) {
                                monte(pe + Offset(lado * .035f, -lado * .655f), lado * .34f, lado * .14f)
                            }
                        }
                    }
                    // Ele leva o brinquedo atravessado na boca, e a mão ficou na neve.
                    Vencedor.ELE -> {
                        val k = volta()
                        val cai = Offset(0f, u * .05f)
                        val fora = focinho + cai + Offset(u * .17f, 0f)
                        val afunda = lugar(.8f, PE_Y) + Offset(0f, -u * .1f * (cabo.desdeOFim / .2f).coerceAtMost(1f))
                        val onde = afunda + (mao - afunda) * k
                        if (k < .98f) corda(focinho + (cai - Offset(u * .17f, 0f)) * (1 - k), fora + (mao - fora) * k, -cai.y * (1 - k), noDe = k < .5f, noAte = k < .5f)
                        // Só o punho fica de fora, balançando.
                        val pede = if (cabo.desdeOFim < 1.6f) 9 * sin(relogio * 22) else 0f
                        clipRect(bottom = if (k < .5f) chao + u * .03f else size.height) { rotate((78 + pede) * (1 - k), onde) { mao(onde, s) } }
                        monte(lugar(.8f, PE_Y) + Offset(0f, u * .05f), u * .46f, u * .15f * (cabo.desdeOFim / .12f).coerceAtMost(1f) * (1 - k))
                    }
                }
            },
        )
        CamadaDe(patio.soltas, Modifier.fillMaxSize())

        // ---- o que o jogo diz ----
        val alto = Offset(tela.width / 2, tela.height * PE_Y - u * CAO * 1.12f)
        val letreiro by remember {
            derivedStateOf {
                when (cabo.vencedor) {
                    Vencedor.PESSOA -> "Você ganhou!"
                    Vencedor.ELE -> "Ele ganhou!"
                    null -> when (cabo.momento) {
                        null -> listOf("Puxe!", "Mais forte!", "Última!")[cabo.quedas.size]
                        MomentoDoCabo.AVISANDO, MomentoDoCabo.ROSNANDO -> "Segure!"
                        MomentoDoCabo.DISTRAIDO -> "Agora!"
                        MomentoDoCabo.ESPIRRANDO -> if (cabo.tempo - cabo.trecho.de > ATCHIM_S) "Saúde!" else null
                        MomentoDoCabo.PUXANDO -> null
                    }
                }
            }
        }
        val mostraFim by remember { derivedStateOf { cabo.acabou && cabo.desdeOFim > 1.3f } }
        Correndo(patio, !acabou && quantas + cabo.comecou.compareTo(false) > 0)
        if (mostraFim) Resultado("cabo", cabo.pontos, bateu, recorde.valor, Modifier.apontando(alto))
        else letreiro?.let { key(it) { Box(Modifier.apontando(alto).semantics { liveRegion = LiveRegionMode.Assertive }) { Letreiro(it) } } }

        // ---- dica ----
        if (ensinar && vencedor == null) DedoDaDica(1_200, de = { ponto(.42f, .86f) }, ate = { ponto(.86f, .86f) })

        // ---- dedos: a tela inteira vale, e os dois polegares podem se revezar ----
        val aprendeu by rememberUpdatedState(aoAprender)
        fun puxar(quanto: Float): Boolean {
            val puxa = cabo.vencedor == null && cabo.trecho.momento.let { it != MomentoDoCabo.AVISANDO && it != MomentoDoCabo.ROSNANDO }
            val firme = cabo.escorregando == 0f
            cabo = cabo.puxar(quanto)
            if (firme && cabo.escorregando > 0) {
                tremor.performHapticFeedback(HapticFeedbackType.Reject)
                Sons.tocar(Som.NAO, volume = .5f)
                patio.soltas.nevar(maoPuxando(), .6f)
            }
            if (puxa) escopo.launch {
                tranco.snapTo((tranco.value + quanto * .4f).coerceAtMost(.09f))
                tranco.animateTo(0f, spring(dampingRatio = .4f, stiffness = 300f))
            }
            return puxa
        }
        if (!acabou) Box(
            Modifier.fillMaxSize()
                .semantics {
                    contentDescription = "Puxar a corda"
                    onClick("Puxar") {
                        if (puxar(.3f)) Sons.tocar(Som.PUXAO)
                        aprendeu()
                        true
                    }
                }
                .pointerInput(u) {
                    awaitPointerEventScope {
                        var andou = 0f
                        var acumulado = 0f
                        while (true) {
                            val mudancas = awaitPointerEvent().changes
                            val dedos = mudancas.any { it.pressed }
                            if (dedos != cabo.segurando) cabo = cabo.copy(segurando = dedos)
                            var puxou = 0f
                            for (m in mudancas) {
                                if (m.changedToDownIgnoreConsumed()) andou = 0f
                                if (m.previousPressed) {
                                    val passo = m.position - m.previousPosition
                                    andou += passo.getDistance()
                                    // Para trás é para a direita ou para baixo; a volta do dedo não atrapalha.
                                    puxou += (passo.x.coerceAtLeast(0f) + passo.y.coerceAtLeast(0f)) / u
                                }
                                // Só tocou: vale um puxãozinho.
                                if (m.changedToUpIgnoreConsumed() && andou < viewConfiguration.touchSlop && puxar(.1f)) Sons.tocar(Som.PUXAO, volume = .7f)
                                m.consume()
                            }
                            if (puxou <= 0) continue
                            if (!puxar(puxou)) continue
                            aprendeu()
                            acumulado += puxou
                            if (acumulado > .2f) {
                                acumulado = 0f
                                tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
                                Sons.tocar(Som.PUXAO)
                                patio.soltas.nevar(peDele(), .5f)
                            }
                        }
                    }
                },
        )

        val mostra by remember { derivedStateOf { cabo.acabou && cabo.desdeOFim > 2.2f } }
        DeNovo(mostra, R.drawable.obj_corda) {
            cabo = Cabo(Random.nextInt(100_000))
            bateu = false
        }
    }
}

/** Do meio para quem está ganhando: a pata dele de um lado, você do outro. Embaixo, de quem foi cada queda. */
@Composable
private fun BarraDeForca(s: Sessao.Juntos, posicao: () -> Float, quedas: List<Queda>, modifier: Modifier) {
    val quem by remember { derivedStateOf { naFrente(posicao()) } }
    val placar = "${quedas.count { it.vencedor == Vencedor.PESSOA }} a ${quedas.count { it.vencedor == Vencedor.ELE }}"
    Pilula(modifier.semantics { contentDescription = "Força, $placar"; stateDescription = quem; liveRegion = LiveRegionMode.Polite }) { Forca(s, posicao, quedas) }
}

/** Quem está ganhando, para o leitor de tela. No meio é empate: senão ele falaria a cada tranco. */
internal fun naFrente(posicao: Float) = if (posicao > .15f) "Você na frente" else if (posicao < -.15f) "Ele na frente" else "Empatados"

@Composable
private fun RowScope.Forca(s: Sessao.Juntos, posicao: () -> Float, quedas: List<Queda>) {
    Image(pintura(R.drawable.obj_pata), null, Modifier.size(28.dp))
    val trilho = paleta.fundo
    val vazia = paleta.macio
    val minha = paleta.forte.face
    val tinta = paleta.tinta
    Spacer(
        Modifier.weight(1f).height(32.dp).drawBehind {
            val barra = 16.dp.toPx()
            val canto = CornerRadius(barra / 2)
            drawRoundRect(trilho, size = Size(size.width, barra), cornerRadius = canto)
            val p = posicao()
            val meio = size.width / 2
            val ponta = meio + p * (meio - barra / 2)
            drawRoundRect(if (p >= 0) minha else Mel.face, Offset(minOf(meio, ponta), 0f), Size(abs(ponta - meio), barra))
            drawLine(tinta.copy(alpha = .35f), Offset(meio, -2.dp.toPx()), Offset(meio, barra + 2.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
            drawCircle(Color.White, barra * .72f, Offset(ponta, barra / 2))
            drawCircle(if (p >= 0) minha else Mel.quina, barra * .5f, Offset(ponta, barra / 2))
            for (i in 0..<QUEDAS) {
                val onde = Offset(meio + (i - 1) * 15.dp.toPx(), size.height - 5.dp.toPx())
                val de = quedas.getOrNull(i)?.vencedor
                drawCircle(if (de == Vencedor.PESSOA) minha else if (de == Vencedor.ELE) Mel.quina else vazia, 5.dp.toPx(), onde)
            }
        },
    )
    Rosto(s.meuNome, s.minhaCor, lado = 30.dp)
}

private val SOMBRA_DA_NEVE = Color(0xFF8FA8DC)
private val NEVE_NO_ESCURO = Color(0xFFC7D6F6)

/** Um monte de neve com o meio do pé em [pe]. */
private fun DrawScope.monte(pe: Offset, largura: Float, altura: Float) {
    if (altura <= 0f) return
    fun p(x: Float, y: Float) = Offset(pe.x + x * largura, pe.y - y * altura)
    val forma = Path().apply {
        fun curva(a: Offset, b: Offset, c: Offset) = cubicTo(a.x, a.y, b.x, b.y, c.x, c.y)
        p(-.5f, 0f).let { moveTo(it.x, it.y) }
        curva(p(-.54f, .6f), p(-.32f, .9f), p(-.2f, .66f))
        curva(p(-.14f, 1.16f), p(.16f, 1.2f), p(.2f, .72f))
        curva(p(.34f, .92f), p(.54f, .5f), p(.5f, 0f))
        curva(p(.3f, -.24f), p(-.3f, -.24f), p(-.5f, 0f))
        close()
    }
    drawPath(forma, SOMBRA_DA_NEVE, alpha = .7f, style = Stroke(4.dp.toPx(), join = StrokeJoin.Round))
    drawPath(forma, Brush.verticalGradient(0f to Color.White, .5f to Color.White, 1f to NEVE_NO_ESCURO, startY = pe.y - altura * 1.05f, endY = pe.y + altura * .2f))
}

/** Bolinhas de neve que saltam de [onde] e caem. */
private fun Particulas.nevar(onde: Offset, forca: Float) {
    val flocos = List((5 + 9 * forca).toInt()) { Triple(Random.nextFloat() * 2 - 1, .4f + .6f * Random.nextFloat(), 3 + 4 * Random.nextFloat()) }
    soltar(650) { t ->
        for ((lado, alto, raio) in flocos) {
            val p = onde + Offset(lado * 74.dp.toPx() * t, -130.dp.toPx() * alto * t + 170.dp.toPx() * t * t) * (.5f + .5f * forca)
            val alfa = ((1 - t) * 2.5f).coerceAtMost(1f)
            drawCircle(SOMBRA_DA_NEVE, (raio + 1f).dp.toPx() * (1 - .4f * t), p, alpha = .55f * alfa)
            drawCircle(Color.White, raio.dp.toPx() * (1 - .4f * t), p, alpha = alfa)
        }
    }
}

private val AZUL_DA_CORDA = Tom(Color(0xFF6CC3F5), Color(0xFF3D93CB))
private val DENTRO_DA_BOCA = Color(0xFF4A1A1C)
private val FIOS = listOf(Coral.face, Creme, AZUL_DA_CORDA.face, Creme)

/** O brinquedo: fios trançados de [de] até [ate], com [barriga] de folga e um nó nas pontas soltas. */
private fun DrawScope.corda(de: Offset, ate: Offset, barriga: Float, noDe: Boolean = false, noAte: Boolean = false) {
    val puxa = (de + ate) / 2f + Offset(0f, barriga * 2)
    val passo = 8.dp.toPx()
    val voltas = ((ate - de).getDistance() * 1.08f / passo).roundToInt().coerceAtLeast(2)
    fun onde(t: Float) = de * ((1 - t) * (1 - t)) + puxa * (2 * t * (1 - t)) + ate * (t * t)
    fun rumo(t: Float) = ((puxa - de) * (1 - t) + (ate - puxa) * t).let { it / it.getDistance().coerceAtLeast(1f) }
    val caminho = Path().apply {
        moveTo(de.x, de.y)
        quadraticTo(puxa.x, puxa.y, ate.x, ate.y)
    }
    drawPath(caminho, Coral.quina, style = Stroke(20.dp.toPx(), cap = StrokeCap.Round))
    for (i in 0..voltas) {
        val t = i / voltas.toFloat()
        val r = rumo(t)
        // Cada fio cruza a corda inclinado: é o que faz a trança.
        val cruza = (Offset(-r.y, r.x) - r) * 4.5.dp.toPx()
        drawLine(FIOS[i % FIOS.size], onde(t) - cruza, onde(t) + cruza, passo * 1.05f, StrokeCap.Round)
    }
    translate(0f, 5.dp.toPx()) { drawPath(caminho, Color.Black, alpha = .12f, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round)) }
    translate(0f, -4.dp.toPx()) { drawPath(caminho, Color.White, alpha = .3f, style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round)) }
    if (noDe) no(de, -rumo(0f))
    if (noAte) no(ate, rumo(1f))
}

/** O nó da ponta, com os fios desfiados saindo para [fora]. */
private fun DrawScope.no(onde: Offset, fora: Offset) {
    val u = 1.dp.toPx()
    val lado = Offset(-fora.y, fora.x)
    for (i in -1..1) drawLine(if (i == 0) Creme else Coral.face, onde + lado * (i * 4 * u), onde + fora * (20 * u) + lado * (i * 9 * u), 7 * u, StrokeCap.Round)
    for (volta in 0..1) {
        val meio = onde + fora * ((volta * 9 - 4) * u)
        drawLine(AZUL_DA_CORDA.quina, meio - lado * (8 * u), meio + lado * (8 * u), 12 * u, StrokeCap.Round)
        drawLine(AZUL_DA_CORDA.face, meio - lado * (8 * u), meio + lado * (6.5f * u), 9.5f * u, StrokeCap.Round)
        drawLine(Color.White, meio - lado * (7 * u), meio - lado * (3 * u), 3 * u, StrokeCap.Round, alpha = .55f)
    }
}

private val LUVA = Tom(Color.White, Color(0xFFB9C7E4))

private val CONTORNO = Color(0xFF24304D)

/** A mão da pessoa fechada na corda: a luva branca que ensina os gestos, com a manga na cor dela. */
private fun DrawScope.mao(onde: Offset, s: Sessao.Juntos) {
    val u = 1.dp.toPx()
    var contorno = true
    fun bloco(x: Float, y: Float, w: Float, h: Float, raio: Float, claro: Color, escuro: Color) {
        // Sem o contorno a luva branca some na neve.
        if (contorno) return drawRoundRect(CONTORNO, onde + Offset(x - 3f, y - 3f) * u, Size(w + 6, h + 6) * u, CornerRadius((raio + 3) * u))
        drawRoundRect(
            Brush.verticalGradient(0f to claro, .45f to claro, 1f to escuro, startY = onde.y + y * u, endY = onde.y + (y + h) * u),
            onde + Offset(x, y) * u, Size(w, h) * u, CornerRadius(raio * u),
        )
    }
    fun dedos() {
        bloco(44f, -30f, 400f, 62f, 24f, s.minhaCor.forte.face, s.minhaCor.forte.quina)
        if (!contorno) bloco(52f, -23f, 400f, 9f, 4.5f, Color.White.copy(alpha = .28f), Color.White.copy(alpha = .28f))
        bloco(-24f, -33f, 72f, 66f, 28f, LUVA.face, LUVA.quina)
        bloco(33f, -37f, 22f, 74f, 11f, LUVA.face, LUVA.quina)
        // Quatro dedos por cima da corda, cada um com a sombra que faz no vizinho.
        for (i in 3 downTo 0) {
            val x = -33f + i * 15f
            val desce = if (i == 0 || i == 3) 0f else 3f
            if (!contorno) bloco(x + 2.5f, -17f, 18f, 48f + desce, 9f, LUVA.quina, LUVA.quina)
            bloco(x, -18f, 17f, 46f + desce, 8.5f, LUVA.face, Color(0xFFDCE4F4))
        }
        // O polegar fecha por cima.
        if (!contorno) bloco(-22f, -34f, 50f, 24f, 12f, LUVA.quina, LUVA.quina)
        bloco(-23f, -37f, 50f, 24f, 12f, LUVA.face, Color(0xFFDCE4F4))
    }
    rotate(10f, onde) {
        dedos()
        contorno = false
        dedos()
    }
}
