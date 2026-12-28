package com.victormenegate.ninho.filhote.brincar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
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
import com.victormenegate.ninho.filhote.arte.arco
import com.victormenegate.ninho.filhote.casa.AlvoDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.alvoDaFesta
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.sombra
import com.victormenegate.ninho.tela.pecas.tomSubindo
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import kotlinx.coroutines.launch

@Composable
fun TelaBolinha(s: Sessao.Juntos, nav: Navegador) {
    val recorde = lembrarRecorde("bolinha")
    TelaDeBrincar(s, "bolinha", Acao.BOLINHA) { filhote, contrato, agora, cuidar, ensinar, aoAprender ->
        BolinhaConteudo(s, filhote, contrato, agora, nav::voltar, cuidar, recorde = recorde, ensinar = ensinar, aoAprender = aoAprender)
    }
}

private const val BOLA = .17f
private const val CAO = .72f
private const val BALDE = .38f
private const val MAO_Y = .87f
/** O quanto ele sobe para pegar no ar, em alturas dele, além do que já pula. */
private const val SALTO = .34f
/** Quanto a bola leva da boca dele para a mão. */
private const val ENTREGA_S = .28f
private val DE_BARRIGA_PARA_CIMA = .43f..0.6f

/** Do chão do jogo para a tela. O ponto é onde a coisa encosta no chão, menos a altura. */
private class Campo(val tela: Size) {
    /** A largura da tela, até o ponto em que ele ainda cabe na altura. */
    val u = min(tela.width, tela.height * .56f)

    fun em(x: Float, z: Float, h: Float = 0f): Offset {
        val e = escalaEm(z)
        return Offset(tela.width / 2 + x * u * e, tela.height * (HORIZONTE_DO_JOGO + (MAO_Y - HORIZONTE_DO_JOGO) * e) - h * u * e)
    }

    fun em(o: Local) = em(o.x, o.z, o.h)

    /** Um círculo pintado na grama. */
    fun circulo(meio: Local, raio: Float) = Path().apply {
        for (i in 0..<40) {
            val a = i * PI.toFloat() / 20
            val p = em(meio.x + raio * cos(a), meio.z + raio * sin(a) / 2)
            if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
        close()
    }
}

@Composable
internal fun BolinhaConteudo(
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
    var jogo by remember { mutableStateOf(Busca(semente)) }
    var bateu by remember { mutableStateOf(false) }
    /** Quanto o dedo tirou a bola do lugar, e o lançamento que sairia se ele soltasse agora. */
    var arrasto by remember { mutableStateOf(Offset.Zero) }
    var mira by remember { mutableStateOf<Bola?>(null) }

    Patio(
        s, filhote, contrato, agora, Acao.BOLINHA, voltar, cuidar, modifier, fundo = R.drawable.cenario_jardim,
        placar = { patio ->
            val marcas by remember { derivedStateOf { jogo.marcas } }
            val pontos by remember { derivedStateOf { jogo.pontos } }
            Placar(patio, marcas, pontos)
        },
    ) { patio ->
        val tremor = LocalHapticFeedback.current
        val densidade = LocalDensity.current
        val escopo = rememberCoroutineScope()
        val campo = remember(constraints) { Campo(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())) }
        val tela = campo.tela
        val bola = pintura(R.drawable.obj_bolinha)
        val balde = pintura(R.drawable.obj_balde)
        val estrela = pintura(R.drawable.obj_estrela)
        val coracao = pintura(R.drawable.obj_coracao)
        val medidor = rememberTextMeasurer()
        val letra = MaterialTheme.typography.headlineSmall
        val tinta = paleta.tinta
        val boca = remember { PontoDaBoca() }
        var poeiraEm by remember { mutableFloatStateOf(0f) }
        /** O círculo em que a bola caiu acende e apaga. */
        val aceso = remember { Animatable(0f) }
        var acesoEm by remember { mutableStateOf<Pair<Local, Float>?>(null) }
        /** O pulinho da bola em que só se tocou. */
        val pulinho = remember { Animatable(1f) }

        fun naMao() = campo.em(0f, 0f) + arrasto
        fun ladoDele() = campo.u * CAO * escalaEm(jogo.caoZ)
        fun salto() = if (jogo.fase == Fase.PULANDO) SALTO * arco(jogo.tempo / PULO_S, .24f, .74f) else 0f
        fun peDele() = campo.em(jogo.caoX, jogo.caoZ) - Offset(0f, salto() * ladoDele())
        fun cabecaDele() = peDele() - Offset(0f, (CHAO - CABECA_DELE) * ladoDele())
        fun bocaDele() = peDele() + Offset((boca.onde.x - .5f) * ladoDele(), (boca.onde.y - CHAO) * ladoDele())

        fun marcou() {
            val quanto = jogo.marcas.last()
            val mosca = jogo.fase == Fase.NO_BALDE
            val onde = if (mosca) jogo.balde().copy(h = ALTO_DO_BALDE) else Local(jogo.bola.x, jogo.bola.z)
            if (mosca) patio.soltas.explosao(campo.em(onde), campo.u * .04f, estrela)
            // Depois das estrelas, para sair por cima delas.
            patio.soltas.numero(campo.em(onde) - Offset(0f, 30 * densidade.density), medidor.measure("+$quanto", letra), tinta)
            val raio = if (mosca) CIRCULOS[0].first else CIRCULOS.firstOrNull { onde.longeDe(jogo.balde().copy(h = 0f)) < it.first }?.first ?: return
            acesoEm = jogo.balde().copy(h = 0f) to raio
            escopo.launch {
                aceso.snapTo(1f)
                aceso.animateTo(0f, tween(650, easing = LinearEasing))
            }
            tremor.performHapticFeedback(HapticFeedbackType.Confirm)
            Sons.tocar(if (mosca) Som.CERTO else Som.ESTRELA, if (mosca) null else tomSubindo(jogo.seguidos - 1, LANCAMENTOS), .7f)
        }

        Laco { dt ->
            val (novo, lances) = avancar(jogo, dt)
            jogo = novo
            if (novo.vista != null) {
                poeiraEm += dt
                if (poeiraEm > .14f) {
                    poeiraEm = 0f
                    patio.soltas.poeira(campo.em(novo.caoX, novo.caoZ), escalaEm(novo.caoZ) * .7f)
                }
            }
            for (lance in lances) when (lance) {
                Lance.QUICOU -> {
                    patio.soltas.poeira(campo.em(novo.bola.x, novo.bola.z), escalaEm(novo.bola.z))
                    tremor.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    Sons.tocar(Som.QUIQUE, volume = forcaDoQuique(novo.bola))
                }
                Lance.MARCOU -> marcou()
                Lance.ESBARROU -> Sons.tocar(Som.TOQUE, volume = .4f)
                Lance.CUSPIU -> {
                    Sons.tocar(Som.PULO, volume = .7f)
                    patio.soltas.poeira(campo.em(novo.balde()), .6f)
                }
                Lance.PEGOU -> {
                    tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
                    Sons.tocar(Som.MORDIDA, volume = .7f)
                    if (novo.fase == Fase.PULANDO) patio.atras.explosao(cabecaDele(), ladoDele() * .2f, estrela)
                }
                Lance.FUGIU -> {
                    tremor.performHapticFeedback(HapticFeedbackType.LongPress)
                    Sons.tocar(Som.LATIDO, volume = .6f)
                }
                Lance.ENTREGOU -> {
                    tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                    patio.atras.explosao(cabecaDele(), ladoDele() * .2f, *if (novo.acabou) arrayOf(estrela, coracao) else arrayOf(coracao))
                    if (novo.acabou) {
                        bateu = recorde.bater(novo.pontos)
                        Sons.tocar(if (bateu) Som.NIVEL else Som.CERTO)
                        patio.premiar()
                    } else Sons.tocar(Som.AU, volume = .7f)
                }
            }
        }

        val acabou by remember { derivedStateOf { jogo.acabou } }
        if (acabou && bateu) ConfeteNoFundo()

        // ---- o alvo pintado na grama, e as sombras ----
        val dobro = remember(letra) { medidor.measure("2x", letra) }
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                val alvo = jogo.balde().copy(h = 0f)
                val e = escalaEm(alvo.z)
                // Enquanto o balde pula para o lugar novo, a pintura some e volta.
                val nitido = if (jogo.acabou) 0f else (jogo.desdeOBalde / MUDA_S).coerceAtMost(1f).let { it * it }
                if (nitido > 0) for ((i, c) in CIRCULOS.withIndex().reversed()) {
                    val pintura = campo.circulo(alvo, c.first)
                    drawPath(pintura, if (jogo.valeDobro) Mel.face else if (i == 0) Coral.face else Color.White, alpha = nitido * if (i == 0) .9f else .42f)
                    drawPath(pintura, Color.White, alpha = nitido * .92f, style = Stroke(5.dp.toPx() * e))
                }
                acesoEm?.let { (onde, raio) -> if (aceso.value > 0) drawPath(campo.circulo(onde, raio), Color.White, alpha = .8f * aceso.value) }

                sombra(campo.em(alvo), campo.u * BALDE * .62f * e * (1 - jogo.balde().h * 1.5f), .8f)
                sombra(campo.em(jogo.caoX, jogo.caoZ, .006f), campo.u * CAO * .56f * escalaEm(jogo.caoZ) * (1 - salto()))
                if (!jogo.naBoca && jogo.fase != Fase.NO_BALDE && jogo.fase != Fase.PULANDO) {
                    val b = jogo.bola
                    val onde = if (jogo.podeLancar) Offset(naMao().x, campo.em(0f, 0f).y) else campo.em(b.x, b.z)
                    sombra(onde, campo.u * BOLA * .8f * escalaEm(if (jogo.podeLancar) 0f else b.z) * (1 - b.h * .5f).coerceAtLeast(.4f))
                }
            },
        )

        fun DrawScope.desenharBola() {
            if (jogo.naBoca || jogo.fase == Fase.NO_BALDE) return
            val b = jogo.bola
            if (jogo.fase == Fase.PULANDO) {
                // Do balde para a boca dele, que está subindo ao encontro dela.
                val k = (jogo.tempo / PEGA_NO_AR_S).coerceAtMost(1f)
                val de = campo.em(jogo.balde().copy(h = ALTO_DO_BALDE))
                val e = escalaEm(jogo.caoZ)
                val onde = de + (bocaDele() - de) * k - Offset(0f, 4 * k * (1 - k) * campo.u * .42f * e)
                desenharFigura(bola, onde, campo.u * BOLA * e, k * 540)
                return
            }
            if (jogo.podeLancar) {
                val lado = campo.u * BOLA
                val mao = naMao() - Offset(0f, lado / 2 + 4 * pulinho.value * (1 - pulinho.value) * lado * .6f)
                val k = if (jogo.fase == Fase.FESTEJANDO && mira == null) (jogo.tempo / ENTREGA_S).coerceAtMost(1f) else 1f
                val de = bocaDele()
                desenharFigura(bola, de + (mao - de) * k - Offset(0f, 4 * k * (1 - k) * lado * .7f), lado * (.75f + .25f * k), k * 360)
                return
            }
            val (sx, sy) = deformacao(b)
            val lado = campo.u * BOLA * escalaEm(b.z)
            // Encosta no chão pela base, para o amasso não flutuar.
            val centro = campo.em(b.x, b.z, b.h) - Offset(0f, lado * sy / 2)
            scale(sx, sy, centro) { desenharFigura(bola, centro, lado, (b.z + b.x) * 900) }
        }

        fun DrawScope.desenharBalde() {
            val onde = jogo.balde()
            val lado = campo.u * BALDE * escalaEm(onde.z)
            val pe = campo.em(onde)
            // Com a bola dentro ele treme cada vez mais, até cuspir.
            val treme = if (jogo.fase == Fase.NO_BALDE) 7 * sin(jogo.tempo * 48) * (jogo.tempo * 2).coerceAtMost(1f) else 0f
            rotate(treme + 17 * sin(jogo.balancou * 24) * exp(-5 * jogo.balancou), pe) {
                desenharFigura(balde, pe - Offset(0f, lado * .42f), lado)
            }
            if (jogo.valeDobro && jogo.vez < LANCAMENTOS) {
                val canto = pe - Offset(dobro.size.width / 2f, lado * .98f + dobro.size.height * (.7f + .08f * sin(jogo.desdeOBalde * 6)))
                drawText(dobro, tinta, canto, drawStyle = Stroke(7.dp.toPx(), join = StrokeJoin.Round))
                drawText(dobro, Mel.face, canto, drawStyle = Fill)
            }
        }

        /** Quem está mais longe se desenha antes: ele fica no meio de duas camadas destas. */
        fun DrawScope.brinquedos(atrasDele: Boolean) {
            val bolaAtras = when (jogo.fase) {
                Fase.BUSCANDO -> jogo.bola.z > jogo.caoZ || jogo.vista == Vista.COSTAS
                else -> false
            }
            val baldeAtras = jogo.balde().z > jogo.caoZ
            val bolaPrimeiro = jogo.fase == Fase.BUSCANDO && jogo.bola.z > jogo.balde().z
            if (bolaPrimeiro && bolaAtras == atrasDele) desenharBola()
            if (baldeAtras == atrasDele) desenharBalde()
            if (!bolaPrimeiro && bolaAtras == atrasDele) desenharBola()
        }
        Spacer(Modifier.fillMaxSize().drawBehind { brinquedos(atrasDele = true) })

        // ---- ele ----
        CamadaDe(patio.atras, Modifier.fillMaxSize())
        val animacao by remember {
            derivedStateOf {
                when (jogo.fase) {
                    Fase.NA_MAO -> if (mira == null) Animacao.PARADO else Animacao.FELIZ
                    Fase.FIM -> Animacao.FELIZ
                    Fase.FESTEJANDO, Fase.PULANDO -> Animacao.PULO
                    Fase.PEGO -> Animacao.ROLAR
                    else -> when (jogo.aparencia.vista) {
                        null -> Animacao.PARADO
                        Vista.COSTAS -> Animacao.INDO
                        Vista.LADO -> Animacao.CORRENDO
                        Vista.FRENTE -> Animacao.VINDO
                    }
                }
            }
        }
        val naBoca by remember { derivedStateOf { jogo.naBoca } }
        fun olharPara(o: Offset) = (o - cabecaDele()).let { it / it.getDistance().coerceAtLeast(campo.u * .1f) * 1.3f }
        val livre by remember { derivedStateOf { jogo.pontos.takeIf { jogo.acabou && jogo.fase == Fase.FIM } } }
        val noFim = comemorando("bolinha", livre, bateu)
        FilhoteAnimado(
            if (livre != null) noFim else animacao,
            Modifier.pisando(with(densidade) { (campo.u * CAO).toDp() }, { campo.em(jogo.caoX, jogo.caoZ) }) {
                val e = escalaEm(jogo.caoZ)
                val (vista, largura) = jogo.aparencia
                // Na meia-volta ele dá um pulinho.
                translationY -= ((1 - largura) * .16f + salto()) * size.height * e
                scaleX = if (vista == Vista.LADO && !jogo.paraDireita) -e * largura else e * largura
                scaleY = e
                if (vista == Vista.COSTAS || vista == Vista.FRENTE) rotationZ = 7 * jogo.rumo
            },
            filhote.vestindo,
            // De olho na bola; correndo, para onde vai, com a cabeça baixa na hora de morder.
            olhar = {
                when {
                    jogo.podeLancar -> olharPara(naMao())
                    jogo.fase == Fase.NO_BALDE && jogo.vista == null -> olharPara(campo.em(jogo.balde()))
                    else -> Offset(jogo.rumo * 1.4f, if (jogo.mordendo) 1f else 0f)
                }
            },
            segurando = if (naBoca) "bolinha" else null,
            // De costas a boca não está à vista.
            boca = boca.takeIf { animacao != Animacao.INDO },
            trecho = if (animacao == Animacao.ROLAR) DE_BARRIGA_PARA_CIMA else null,
        )
        Spacer(Modifier.fillMaxSize().drawBehind { brinquedos(atrasDele = false) })

        // ---- a mira: some antes do chão, que o resto é com quem joga ----
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                val b = mirar(jogo, mira ?: return@drawBehind)
                val t = quandoChega(b)
                for (i in 1..9) {
                    val p = noAr(b, t * (.06f + i * .085f))
                    val e = escalaEm(p.z)
                    val onde = campo.em(p) - Offset(0f, campo.u * BOLA * e / 2)
                    val alfa = 1 - i / 11f
                    drawCircle(tinta, 8.5f.dp.toPx() * sqrt(e), onde, alpha = .3f * alfa)
                    drawCircle(Color.White, 6.5f.dp.toPx() * sqrt(e), onde, alpha = alfa)
                }
            },
        )
        CamadaDe(patio.soltas, Modifier.fillMaxSize())

        // ---- o que o jogo diz ----
        val letreiro by remember {
            derivedStateOf {
                when {
                    jogo.fase == Fase.FUGINDO -> "Pega ele!"
                    jogo.fase == Fase.NO_BALDE || jogo.fase == Fase.PULANDO -> "Na mosca!"
                    !jogo.podeLancar -> null
                    jogo.marcas.isEmpty() -> "Acerte o balde!"
                    jogo.valeDobro -> "Vale o dobro!"
                    else -> null
                }
            }
        }
        letreiro?.let { key(it) { Box(Modifier.apontando(tela.ponto(.5f, .3f))) { Letreiro(it) } } }
        if (acabou) Resultado("bolinha", jogo.pontos, bateu, recorde.valor, Modifier.apontando(Offset(tela.width / 2, cabecaDele().y - ladoDele() * .34f)))

        val comecou by remember { derivedStateOf { jogo.marcas.isNotEmpty() || !jogo.podeLancar } }
        Correndo(patio, comecou && !acabou)

        // ---- dica ----
        if (ensinar && !comecou) {
            val (x, y) = arrastoPara(jogo.balde())
            DedoDaDica(1_700, de = { naMao() - Offset(0f, campo.u * BOLA / 2) }, ate = { naMao() + Offset(x, y - BOLA / 2) * campo.u })
        }

        // ---- dedo: a tela inteira vale ----
        val aprendeu by rememberUpdatedState(aoAprender)
        fun jogar(b: Bola) {
            jogo = jogo.lancar(mirar(jogo, b))
            arrasto = Offset.Zero
            mira = null
            tremor.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
            Sons.tocar(Som.PULO, volume = .5f)
            aprendeu()
        }
        fun pegar() {
            jogo = jogo.pegar()
            if (jogo.fase != Fase.PEGO) return
            tremor.performHapticFeedback(HapticFeedbackType.Confirm)
            Sons.tocar(Som.CERTO, volume = .7f)
            patio.soltas.numero(cabecaDele(), medidor.measure("+$PEGA_PEGA", letra), tinta)
            patio.atras.explosao(cabecaDele(), ladoDele() * .2f, coracao)
        }
        val fugindo by remember { derivedStateOf { jogo.fase == Fase.FUGINDO } }
        if (!acabou) Box(
            Modifier.fillMaxSize()
                .semantics {
                    contentDescription = if (fugindo) "Pegar ele" else "Lançar a bolinha"
                    onClick(if (fugindo) "Pegar" else "Lançar") {
                        if (jogo.podeLancar) {
                            val (x, y) = arrastoPara(jogo.balde(1f))
                            jogar(lancamento(x, y, 0f, 0f, 1f))
                        } else pegar()
                        true
                    }
                }
                .pointerInput(campo) {
                    awaitEachGesture {
                        val dedo = awaitFirstDown()
                        if (jogo.fase == Fase.FUGINDO) {
                            val meio = peDele() - Offset(0f, ladoDele() * .4f)
                            if ((dedo.position - meio).getDistance() < maxOf(ladoDele() * .55f, 56.dp.toPx())) pegar()
                            else {
                                Sons.tocar(Som.TOQUE, volume = .4f)
                                patio.soltas.poeira(dedo.position, .8f)
                            }
                            return@awaitEachGesture
                        }
                        if (!jogo.podeLancar) return@awaitEachGesture
                        val rastro = VelocityTracker().apply { addPosition(dedo.uptimeMillis, dedo.position) }
                        var solta: Bola? = null
                        while (true) {
                            val toque = awaitPointerEvent().changes.firstOrNull { it.id == dedo.id } ?: break
                            rastro.addPosition(toque.uptimeMillis, toque.position)
                            val total = toque.position - dedo.position
                            toque.consume()
                            // Só encostar não gasta um lançamento.
                            if (solta != null || total.getDistance() > viewConfiguration.touchSlop) {
                                val v = rastro.calculateVelocity()
                                solta = lancamento(total.x, total.y, v.x, v.y, campo.u)
                                arrasto = Offset(total.x.coerceIn(-campo.u * .38f, campo.u * .38f), total.y.coerceIn(-campo.u * .5f, campo.u * .12f))
                                mira = solta
                            }
                            if (!toque.pressed) break
                        }
                        val b = solta
                        if (b != null) jogar(b)
                        else {
                            tremor.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            Sons.tocar(Som.QUIQUE, volume = .4f)
                            escopo.launch {
                                pulinho.snapTo(0f)
                                pulinho.animateTo(1f, tween(320, easing = LinearEasing))
                            }
                        }
                    }
                },
        )

        val mostra by remember { derivedStateOf { jogo.acabou && jogo.tempo > .9f } }
        DeNovo(mostra, R.drawable.obj_bolinha) {
            jogo = outraVez(jogo, Random.nextInt(100_000))
            bateu = false
        }
    }
}

/** Uma bolinha por lançamento: a que foi no balde vira estrela, as outras se apagam. */
@Composable
private fun RowScope.Placar(patio: Patio, marcas: List<Int>, pontos: Int) = Box(Modifier.weight(1f), Alignment.Center) {
    Pilula(
        Modifier.alvoDaFesta(patio.festa, AlvoDaFesta.NIVEL)
            .clearAndSetSemantics { contentDescription = "${pontosPor(pontos)}, ${marcas.size} de $LANCAMENTOS bolinhas" },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            repeat(LANCAMENTOS) { i ->
                val mosca = marcas.getOrNull(i) == NA_MOSCA * if (i == LANCAMENTOS - 1) 2 else 1
                Image(
                    pintura(if (mosca) R.drawable.obj_estrela else R.drawable.obj_bolinha), null,
                    Modifier.size(18.dp).alpha(if (i >= marcas.size || mosca) 1f else .28f),
                )
            }
        }
        Text(
            "$pontos", Modifier.widthIn(min = 26.dp),
            style = MaterialTheme.typography.headlineSmall, color = paleta.tinta, textAlign = TextAlign.Center, maxLines = 1,
        )
    }
}
