package com.victormenegate.ninho.filhote.brincar

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.arte.ALTO_DELE
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.CABECA_DELE
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.casa.AlvoDaFesta
import com.victormenegate.ninho.filhote.casa.Balao
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.Ideia
import com.victormenegate.ninho.filhote.casa.Particulas
import com.victormenegate.ninho.filhote.casa.alvoDaFesta
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.filhote.casa.luva
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Baloo
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.RelogioClaro
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.sombra
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

@Composable
fun TelaEsconde(s: Sessao.Juntos, nav: Navegador) =
    TelaDeBrincar(s, "esconde", Acao.ESCONDE) { filhote, contrato, agora, cuidar, ensinar, aoAprender ->
        EscondeConteudo(s, filhote, contrato, agora, nav::voltar, cuidar, ensinar = ensinar, aoAprender = aoAprender)
    }

/**
 * Como a figura tapa o filhote. [lado] é o tamanho dela contado no de todas; o resto, frações dela.
 * [parede] é a meia largura do que tapa na altura do rabo, em volta de [meio].
 */
private class Tapume(
    val nome: String,
    @param:DrawableRes val figura: Int,
    val lado: Float,
    val topo: Float,
    val pe: Float,
    val parede: Float,
    val meio: Float = .5f,
    /** A cara dele sai por cima. Sem isso, ele espia deitado, pelo lado. */
    val porCima: Boolean = true,
    /** Quanto o rabo desce, para sair embaixo do telhado ou da copa. */
    val desce: Float = 0f,
    /** Quanto acima do pé da figura ele deita: a quina de trás dela é mais alta, e as patas têm de sumir ali. */
    val recua: Float = 0f,
    /** Quanto a mais ele sai para o lado, para o telhado não tapar o focinho. */
    val sai: Float = 0f,
)

private val Esconderijo.tapume: Tapume
    get() = when (this) {
        Esconderijo.MOITA -> MOITA
        Esconderijo.CASINHA -> CASINHA
        Esconderijo.ARVORE -> ARVORE
        Esconderijo.PRESENTE -> PRESENTE
        Esconderijo.BALDE -> BALDE
        Esconderijo.ALMOFADA -> ALMOFADA
    }

private val MOITA = Tapume("Moita", R.drawable.obj_moita, 1.24f, .27f, .742f, .38f)
private val CASINHA = Tapume("Casinha", R.drawable.obj_casinha, 1.24f, .1f, .9f, .37f, .49f, porCima = false, desce = .17f, recua = .12f, sai = .1f)
private val ARVORE = Tapume("Árvore", R.drawable.obj_arvore, 1.66f, .06f, .94f, .13f, .505f, porCima = false, desce = .2f, recua = .045f)
private val PRESENTE = Tapume("Presente", R.drawable.obj_presente, .98f, .24f, .941f, .38f, porCima = false, recua = .14f)
private val BALDE = Tapume("Balde", R.drawable.obj_balde, 1f, .25f, .94f, .32f)
private val ALMOFADA = Tapume("Almofada", R.drawable.obj_almofada, .96f, .11f, .941f, .37f)

/** O tamanho dele escondido, contado no dos esconderijos. */
private const val CAO = 1.25f
private const val CAO_NO_MEIO = 1.62f
private const val SALTO_S = .62f
private const val SUSTO_S = .7f

/** Até aqui o salto dele é por trás do esconderijo; daqui em diante, por cima de tudo. */
private const val PASSA_NA_FRENTE_S = SALTO_S * .42f

private val NAO_ESTA = Ideia(R.drawable.obj_pata, "Ele não está aqui", nao = true)
private val LATIU = Ideia(R.drawable.obj_pata, "Latido")

/** Do deitar, o pedaço em que ele já está no chão e de olhos abertos. */
private val ESPIANDO = 0.26f..0.29f

private enum class Parte { RABO, CARA, INTEIRO }

/** As medidas do jardim em pixels, para uma tela deste tamanho. */
private class Jardim(val tela: Size) {
    /** Em tela baixa tudo encolhe, para uma fileira não tapar a outra. */
    val base = minOf(tela.width * .38f, tela.height * .185f)

    fun escala(p: Posto) = .76f + .24f * p.perto
    fun chao(p: Posto) = Offset(tela.width * p.x, tela.height * (.57f + .3f * p.perto))

    /** Onde a figura inteira é desenhada. */
    fun quadro(p: Posto): Rect {
        val t = p.qual.tapume
        val lado = base * escala(p) * t.lado
        val chao = chao(p)
        return Rect(Offset(chao.x - lado * t.meio, chao.y - lado * t.pe), Size(lado, lado))
    }

    fun topo(p: Posto) = quadro(p).let { Offset(it.left + it.width * p.qual.tapume.meio, it.top + it.height * p.qual.tapume.topo) }

    val meio = Offset(tela.width / 2, tela.height * .85f)
}

private fun suave(t: Float) = t.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

@Composable
fun EscondeConteudo(
    s: Sessao.Juntos,
    filhote: Filhote,
    contrato: Contrato,
    agora: Long,
    voltar: () -> Unit,
    cuidar: suspend () -> Premio,
    modifier: Modifier = Modifier,
    semente: Int = remember { Random.nextInt(100_000) },
    ensinar: Boolean = false,
    aoAprender: () -> Unit = {},
) {
    var jogo by remember { mutableStateOf(Esconde(semente)) }

    Patio(
        s, filhote, contrato, agora, Acao.ESCONDE, voltar, cuidar, modifier, R.drawable.cenario_jardim,
        placar = { patio ->
            val achados by remember { derivedStateOf { jogo.rodada + if (jogo.vez == Vez.ACHOU || jogo.vez == Vez.FIM) 1 else 0 } }
            Box(Modifier.weight(1f), Alignment.Center) {
                Pilula(Modifier.alvoDaFesta(patio.festa, AlvoDaFesta.NIVEL)) { Estrelas(achados, RODADAS_DO_ESCONDE, 32.dp) }
            }
        },
    ) { patio ->
        val tremor = LocalHapticFeedback.current
        val densidade = LocalDensity.current
        val jardim = remember(constraints) { Jardim(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())) }
        val coracao = pintura(R.drawable.obj_coracao)
        val estrela = pintura(R.drawable.obj_estrela)
        val borboleta = pintura(R.drawable.obj_borboleta)
        val passarinho = pintura(R.drawable.obj_passarinho)
        var relogio by remember { mutableFloatStateOf(0f) }
        /** Quando cada um levou o toque errado. */
        val sustos = remember { mutableStateMapOf<Esconderijo, Float>() }
        var engano by remember { mutableStateOf<Posto?>(null) }

        val postos by remember { derivedStateOf { jogo.postos } }
        val dele by remember { derivedStateOf { jogo.dele } }
        val vez by remember { derivedStateOf { jogo.vez } }
        val postoDele = postos.first { it.qual == dele }

        LaunchedEffect(engano) {
            if (engano != null) {
                delay(1_100)
                engano = null
            }
        }

        Laco { dt ->
            relogio += dt
            val antes = jogo
            val novo = avancar(antes, dt)
            jogo = novo
            if (novo.numero != null && novo.numero != antes.numero) {
                Sons.tocar(Som.TOQUE, .8f + .2f * (novo.numero ?: 0))
                tremor.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            if (novo.rodada != antes.rodada) sustos.clear()
            val p = pista(novo)
            if (p != null && p.vez != pista(antes)?.vez) {
                val posto = novo.postos.first { it.qual == novo.dele }
                when (p.tipo) {
                    TipoDePista.FOLHAS -> {
                        patio.soltas.folhas(jardim.topo(posto), jardim.base * jardim.escala(posto))
                        Sons.tocar(Som.SACODE, 1.3f, .35f)
                    }
                    TipoDePista.AU -> Sons.tocar(Som.AU)
                    else -> if (p.clareza > .6f) Sons.tocar(Som.AU, volume = .7f)
                }
            }
            if (novo.vez == Vez.ACHOU && antes.tempo < SALTO_S && novo.tempo >= SALTO_S) {
                Sons.tocar(Som.LATIDO, volume = .8f)
                tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                patio.soltas.poeira(jardim.meio, 1.3f)
                patio.atras.explosao(jardim.meio - Offset(0f, jardim.base * CAO_NO_MEIO * (CHAO - CABECA_DELE)), jardim.base * CAO_NO_MEIO * .2f, coracao, estrela)
            }
            if (novo.vez == Vez.FIM && antes.vez != Vez.FIM) patio.premiar()
        }

        // ---- sombras, a dele também: por cima das peças ela viraria mancha ----
        if (vez == Vez.FIM) ConfeteNoFundo()
        val noMeio by remember { derivedStateOf { jogo.vez == Vez.COMECO || jogo.vez == Vez.FIM || (jogo.vez == Vez.ACHOU && jogo.tempo > PASSA_NA_FRENTE_S) } }
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                for (p in postos) {
                    val largura = jardim.base * jardim.escala(p) * if (p.qual == Esconderijo.ARVORE) .7f else .98f
                    sombra(jardim.chao(p) - Offset(0f, largura * .05f), largura * .86f)
                }
                val pousou = if (jogo.vez == Vez.ACHOU) suave(jogo.tempo / SALTO_S) else 1f
                if (noMeio) sombra(jardim.meio, jardim.base * CAO_NO_MEIO * .62f * pousou, pousou)
            },
        )

        // ---- esconderijos, do fundo para a frente, com ele atrás do dele ----
        val aprendeu by rememberUpdatedState(aoAprender)
        fun procurarEm(p: Posto) {
            val antes = jogo
            val novo = procurar(antes, p.qual)
            if (novo == antes) return
            jogo = novo
            if (novo.vez == Vez.ACHOU) {
                Sons.tocar(Som.CERTO)
                Sons.tocar(Som.PULO, volume = .6f)
                tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
                engano = null
                patio.soltas.folhas(jardim.topo(p), jardim.base * jardim.escala(p))
                aprendeu()
            } else {
                Sons.tocar(Som.NAO, volume = .6f)
                tremor.performHapticFeedback(HapticFeedbackType.Reject)
                sustos[p.qual] = relogio
                engano = p
                patio.soltas.voa(jardim.topo(p), if (p.x > .45f) passarinho else borboleta, paraDireita = p.x <= .45f)
            }
        }
        for (p in postos.sortedBy { it.perto }) key(p.qual) {
            if (p == postoDele && vez != Vez.COMECO && vez != Vez.FIM) Escondido(jardim, p, { jogo }, { relogio }, filhote.vestindo)
            Peca(
                jardim, p, procurando = vez == Vez.PROCURANDO,
                balanco = {
                    val passou = relogio - (sustos[p.qual] ?: -9f)
                    val errado = if (passou < SUSTO_S) sin(passou * 26) * 9 * (1 - passou / SUSTO_S) else 0f
                    val dica = if (p.qual == jogo.dele) pista(jogo) else null
                    val treme = when (dica?.tipo) {
                        null -> 0f
                        TipoDePista.FOLHAS -> 5f
                        TipoDePista.AU -> 3f
                        else -> 1.2f * dica.clareza
                    }
                    errado + sin(relogio * 38) * treme * (dica?.forca ?: 0f)
                },
            ) { procurarEm(p) }
        }

        // ---- ele, no meio ----
        CamadaDe(patio.atras, Modifier.fillMaxSize())
        if (noMeio) NoMeio(jardim, postoDele, { jogo }, if (vez == Vez.COMECO) Animacao.PARADO else Animacao.FELIZ, filhote.vestindo)
        CamadaDe(patio.soltas, Modifier.fillMaxSize())

        // ---- letreiros e balões ----
        val auau by remember { derivedStateOf { pista(jogo)?.let { it.tipo == TipoDePista.AU || it.clareza > .6f } == true } }
        val pousou by remember { derivedStateOf { jogo.vez == Vez.ACHOU && jogo.tempo > SALTO_S } }
        val cabeca = jardim.meio - Offset(0f, jardim.base * CAO_NO_MEIO * if (Lugar.CABECA in filhote.vestindo) .98f else CHAO - ALTO_DELE)
        val errou = engano
        val respiro = Offset(0f, 14f * densidade.density)
        when {
            vez == Vez.COMECO -> Box(Modifier.apontando(cabeca - respiro)) { Letreiro("Feche os olhos!") }
            pousou -> Box(Modifier.apontando(cabeca - respiro)) { Letreiro("Achou!") }
            vez == Vez.FIM -> Box(Modifier.apontando(cabeca - respiro)) { Letreiro("Achou todas!") }
            errou != null && vez == Vez.PROCURANDO -> Box(Modifier.apontando(jardim.topo(errou))) { Balao(NAO_ESTA) }
            auau -> Box(Modifier.apontando(jardim.topo(postoDele))) { Balao(LATIU) }
        }

        // ---- dica: a mão toca onde a pista apareceu ----
        val mostrou by remember { derivedStateOf { jogo.vez == Vez.PROCURANDO && jogo.tempo > 1.2f } }
        if (ensinar && mostrou) Spacer(
            Modifier.fillMaxSize().drawBehind {
                val batida = abs(sin(relogio * 3.4f))
                val alvo = jardim.quadro(postoDele)
                val ponta = Offset(alvo.center.x, alvo.top + alvo.height * .62f)
                drawCircle(Color.White.copy(alpha = .5f * (1 - batida)), (14 + 26 * (1 - batida)).dp.toPx(), ponta)
                luva(ponta + Offset(0f, 16.dp.toPx() * batida), apertando = batida < .3f)
            },
        )

        // ---- olhos de quem procura ----
        val fechando by remember { derivedStateOf { jogo.palpebra > .5f } }
        RelogioClaro(fechando)
        val cor = paleta
        Spacer(Modifier.fillMaxSize().drawBehind { palpebras(jogo.palpebra, cor) })
        if (vez == Vez.CONTANDO) Espiada({ jogo.tempo / CONTAGEM_S }, filhote.vestindo, cor.tinta)
        val numero by remember { derivedStateOf { jogo.numero } }
        numero?.let { n -> key(n) { Numero(if (n == 3) "3!" else "$n", Modifier.align(Alignment.Center).padding(bottom = 60.dp)) } }

        // ---- fim ----
        val acabou by remember { derivedStateOf { jogo.vez == Vez.FIM && jogo.tempo > 1.1f } }
        AnimatedVisibility(
            acabou, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 20.dp),
            enter = fadeIn() + scaleIn(spring(dampingRatio = .4f, stiffness = 400f), .97f), exit = fadeOut(),
        ) {
            BotaoGordo("De novo", { jogo = Esconde(Random.nextInt(100_000)) }, Modifier.widthIn(min = 220.dp), Mel, R.drawable.obj_esconde)
        }
    }
}

/** Um esconderijo: treme pelo pé e só responde ao toque na parte pintada. */
@Composable
private fun Peca(jardim: Jardim, p: Posto, procurando: Boolean, balanco: () -> Float, aoTocar: () -> Unit) {
    val t = p.qual.tapume
    val quadro = jardim.quadro(p)
    val densidade = LocalDensity.current
    val afunda = remember { Animatable(1f) }
    Box(Modifier.offset { IntOffset(quadro.left.roundToInt(), quadro.top.roundToInt()) }.size(with(densidade) { quadro.width.toDp() })) {
        Image(
            pintura(t.figura), null,
            Modifier.fillMaxSize().graphicsLayer {
                transformOrigin = TransformOrigin(t.meio, t.pe)
                rotationZ = balanco()
                scaleY = afunda.value
            },
        )
        val folga = with(densidade) { (quadro.width * .08f).toDp() }
        Box(
            Modifier.matchParentSize()
                .padding(start = folga, end = folga, top = with(densidade) { (quadro.height * t.topo).toDp() }, bottom = with(densidade) { (quadro.height * (1 - t.pe)).toDp() })
                .semantics { contentDescription = t.nome }
                .clickable(null, null, enabled = procurando, onClickLabel = "Procurar", onClick = aoTocar),
        )
    }
}

/** O pedaço dele que aparece por trás do esconderijo [p]: o rabo, a cara, ou ele inteiro quando salta. */
@Composable
private fun Escondido(jardim: Jardim, p: Posto, jogo: () -> Esconde, relogio: () -> Float, vestindo: Map<Lugar, String>) {
    val parte by remember {
        derivedStateOf {
            val j = jogo()
            when {
                j.vez == Vez.ACHOU -> Parte.INTEIRO.takeIf { j.tempo <= PASSA_NA_FRENTE_S }
                else -> when (pista(j)?.tipo) {
                    TipoDePista.RABO -> Parte.RABO
                    TipoDePista.CARA -> Parte.CARA
                    else -> null
                }
            }
        }
    }
    val mostra = parte ?: return
    val t = p.qual.tapume
    val quadro = jardim.quadro(p)
    val lado = jardim.base * jardim.escala(p) * CAO
    val chao = jardim.chao(p).y
    val sentido = if (p.paraDireita) 1f else -1f
    val beira = quadro.left + quadro.width * (t.meio + sentido * t.parede)
    val topo = quadro.top + quadro.height * t.topo
    val porCima = mostra == Parte.CARA && t.porCima

    /** Canto de cima à esquerda do quadro dele. */
    fun canto(): Offset {
        val j = jogo()
        if (j.vez == Vez.ACHOU) return salto(jardim, p, j.tempo).let { (pe, l) -> pe - Offset(l / 2, l * CHAO) }
        val dica = pista(j) ?: return Offset(-9_999f, 0f)
        val f = suave(dica.forca)
        return when {
            mostra == Parte.RABO -> {
                val sai = (.37f - (.13f + .02f * dica.clareza) * f) * lado
                Offset(beira - sentido * sai - lado / 2, chao - lado * (CHAO - t.desce))
            }
            porCima -> Offset(quadro.left + quadro.width * t.meio - lado * .47f, topo - lado * (ALTO_DELE + (.2f + .15f * dica.clareza) * f))
            // Deitado ele vai até 82% do quadro. O focinho aponta para a direita: para a esquerda, sai espelhado.
            else -> Offset(
                beira - lado / 2 - sentido * lado * (.34f - (.42f + t.sai + .1f * dica.clareza) * f),
                chao - quadro.height * t.recua - lado * CHAO,
            )
        }
    }

    Box(
        Modifier.fillMaxSize().drawWithContent {
            if (jogo().vez == Vez.ACHOU) return@drawWithContent drawContent()
            if (mostra == Parte.RABO) {
                // De perfil, o rabo vai de 14% a 26% do quadro e fica acima de 67%; dali em diante já é ele.
                val c = canto()
                val raiz = c.x + lado * (.5f + sentido * .24f)
                return@drawWithContent clipRect(
                    left = if (sentido > 0) raiz else 0f, right = if (sentido > 0) size.width else raiz, bottom = c.y + lado * .67f,
                ) { this@drawWithContent.drawContent() }
            }
            val dentro = lado * .06f
            clipRect(
                left = if (porCima || sentido < 0) 0f else beira - dentro,
                right = if (porCima || sentido > 0) size.width else beira + dentro,
                bottom = if (porCima) topo + lado * .2f else size.height,
            ) {
                if (!porCima) sombra(canto() + Offset(lado * (.5f + sentido * .2f), lado * CHAO), lado * .4f)
                this@drawWithContent.drawContent()
            }
        },
    ) {
        FilhoteAnimado(
            when (mostra) {
                Parte.RABO -> Animacao.EM_PE
                Parte.CARA -> if (porCima) Animacao.PARADO else Animacao.DEITAR
                Parte.INTEIRO -> Animacao.FELIZ
            },
            Modifier.noCanto(lado, LocalDensity.current.density).graphicsLayer {
                val c = canto()
                translationX = c.x
                translationY = c.y
                val inverte = if (mostra == Parte.RABO) p.paraDireita else mostra == Parte.CARA && !porCima && !p.paraDireita
                scaleX = if (inverte) -1f else 1f
            },
            if (mostra == Parte.RABO) emptyMap() else vestindo,
            trecho = if (mostra == Parte.CARA && !porCima) ESPIANDO else null,
            rabo = { if (mostra == Parte.RABO) sin(relogio() * 17) * 20 else 0f },
        )
    }
}

/** O arco de trás do esconderijo até o meio da tela: onde ele pisa e o tamanho do quadro. */
private fun salto(jardim: Jardim, p: Posto, tempo: Float): Pair<Offset, Float> {
    val t = (tempo / SALTO_S).coerceIn(0f, 1f)
    val de = jardim.chao(p)
    val lado = jardim.base * (jardim.escala(p) * CAO * (1 - t) + CAO_NO_MEIO * t)
    val alto = sin(t * Math.PI.toFloat()) * jardim.base * 1.1f
    return de + (jardim.meio - de) * t - Offset(0f, alto) to lado
}

@Composable
private fun NoMeio(jardim: Jardim, p: Posto, jogo: () -> Esconde, animacao: Animacao, vestindo: Map<Lugar, String>) {
    val cheio = jardim.base * CAO_NO_MEIO
    FilhoteAnimado(
        animacao,
        Modifier.noCanto(cheio, LocalDensity.current.density).graphicsLayer {
            val j = jogo()
            val (pe, lado) = if (j.vez == Vez.ACHOU) salto(jardim, p, j.tempo) else jardim.meio to cheio
            transformOrigin = TransformOrigin(.5f, CHAO)
            translationX = pe.x - cheio / 2
            translationY = pe.y - cheio * CHAO
            // Pousa achatado e volta.
            val tombo = if (j.vez == Vez.ACHOU) (1 - abs(j.tempo - SALTO_S - .07f) / .14f).coerceIn(0f, 1f) else 0f
            scaleX = lado / cheio * (1 + .1f * tombo)
            scaleY = lado / cheio * (1 - .14f * tombo)
        },
        vestindo,
    )
}

private fun Modifier.noCanto(lado: Float, densidade: Float) =
    wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(Dp(lado / densidade))

/** Centraliza o balão acima de [ponta], em pixels, sem deixar sair da tela. */
internal fun Modifier.apontando(ponta: Offset): Modifier = layout { medivel, limites ->
    val balao = medivel.measure(limites.copy(minWidth = 0, minHeight = 0))
    layout(limites.maxWidth, limites.maxHeight) {
        val borda = 12.dp.roundToPx()
        balao.place(
            (ponta.x - balao.width / 2f).roundToInt().coerceIn(borda, (limites.maxWidth - balao.width - borda).coerceAtLeast(borda)),
            (ponta.y - balao.height).roundToInt().coerceAtLeast(borda),
        )
    }
}

@Composable
private fun Numero(texto: String, modifier: Modifier) {
    val pula = remember { Animatable(1.4f) }
    LaunchedEffect(Unit) { pula.animateTo(1f, spring(dampingRatio = .45f, stiffness = 600f)) }
    Text(
        texto, modifier.graphicsLayer { scaleX = pula.value; scaleY = pula.value },
        style = TextStyle(fontFamily = Baloo, fontWeight = MaterialTheme.typography.displayLarge.fontWeight, fontSize = 150.sp, lineHeight = 150.sp),
        color = Color.White,
    )
}

/** Fecham como um olho: a fresta some para o meio. */
private fun DrawScope.palpebras(quanto: Float, cor: Paleta) {
    if (quanto <= 0f) return
    val pele = Brush.verticalGradient(listOf(cor.tinta, cor.forte.quina))
    val abre = 1 - suave(quanto)
    if (abre < .01f) return drawRect(pele)
    val fresta = Size(size.width * (1.3f + 1.6f * abre), size.height * 1.7f * abre)
    val caminho = Path().apply {
        fillType = PathFillType.EvenOdd
        addRect(Rect(Offset.Zero, size))
        addOval(Rect(center - Offset(fresta.width / 2, fresta.height / 2), fresta))
    }
    drawPath(caminho, pele)
}

/** Quem conta espia por baixo da pálpebra, e só vê patas correndo de um lado para o outro. [t] vai de 0 a 1 na contagem. */
@Composable
private fun Espiada(t: () -> Float, vestindo: Map<Lugar, String>, cor: Color) = Box(
    Modifier.fillMaxSize().drawWithContent {
        val abre = suave(t() / .16f) * suave((1 - t()) / .1f)
        if (abre <= 0f) return@drawWithContent
        val borda = size.height * .8f
        fun beira(desce: Float) = borda + size.height * desce * abre
        val meio = size.width / 2
        val fresta = Path().apply {
            moveTo(-size.width * .1f, borda)
            quadraticTo(meio, beira(.06f), size.width * 1.1f, borda)
            quadraticTo(meio, beira(.32f), -size.width * .1f, borda)
        }
        clipPath(fresta) {
            // A pálpebra faz sombra no alto da fresta.
            drawRect(Brush.verticalGradient(0f to GRAMA_NA_SOMBRA, .4f to GRAMA, startY = borda, endY = borda + size.height * .16f))
            sombra(Offset(correndo(t()).first * size.width, size.height * PISA_NA_ESPIADA), size.width * .55f)
            this@drawWithContent.drawContent()
        }
        // Cílios saindo da beira de cima, abertos em leque e curvados para fora.
        for (i in -4..4) {
            val x = i / 4.4f
            val raiz = Offset(meio + x * size.width * .5f, borda + size.height * .03f * abre * (1 - .69f * x * x) - 1.dp.toPx())
            val ponta = raiz + Offset(x * 22, 25f - 6 * abs(x)) * (density * abre)
            val curva = raiz + Offset(x * 5, 17f) * (density * abre)
            val grosso = Offset(2.5.dp.toPx(), 0f)
            val cilio = Path().apply {
                moveTo(raiz.x - grosso.x, raiz.y)
                quadraticTo(curva.x - grosso.x, curva.y, ponta.x, ponta.y)
                quadraticTo(curva.x + grosso.x, curva.y, raiz.x + grosso.x, raiz.y)
                close()
            }
            drawPath(cilio, cor)
        }
    },
) {
    val indo by remember { derivedStateOf { correndo(t()).second } }
    BoxWithConstraints {
        val lado = maxWidth * .95f
        FilhoteAnimado(
            Animacao.CORRENDO,
            Modifier.requiredSize(lado).graphicsLayer {
                translationX = correndo(t()).first * constraints.maxWidth - size.width / 2
                translationY = constraints.maxHeight * PISA_NA_ESPIADA - size.height * CHAO
                scaleX = if (indo) 1f else -1f
            },
            vestindo,
        )
    }
}

private const val PISA_NA_ESPIADA = .905f
private val GRAMA = Color(0xFF73D27E)
private val GRAMA_NA_SOMBRA = Color(0xFF3FA763)

/** Onde ele está, em larguras de tela, e se vai para a direita: passa, e volta. */
private fun correndo(t: Float): Pair<Float, Boolean> {
    val indo = t < .52f
    val anda = ((if (indo) t - .1f else t - .52f) / .42f).coerceIn(0f, 1f) * 2.4f
    return (if (indo) anda - .7f else 1.7f - anda) to indo
}

private val FOLHAS = listOf(Color(0xFF2FA35C), Color(0xFF59C774), Color(0xFF1F8A4C))

private fun Particulas.folhas(onde: Offset, largura: Float) = repeat(9) { i ->
    val x = (Random.nextFloat() - .5f) * largura * .8f
    val rumo = Random.nextFloat() * 2 - 1
    val giro = Random.nextInt(-300, 300)
    soltar(900, i * 45L) { t ->
        val p = onde + Offset(x + rumo * 50.dp.toPx() * t + sin(t * 9 + i) * 6.dp.toPx(), largura * .18f - 40.dp.toPx() * t + 150.dp.toPx() * t * t)
        rotate(giro * t + i * 40, p) {
            val folha = Size(13.dp.toPx(), 7.dp.toPx())
            drawOval(FOLHAS[i % FOLHAS.size].copy(alpha = ((1 - t) * 2.5f).coerceAtMost(1f)), p - Offset(folha.width / 2, folha.height / 2), folha)
        }
    }
}

/** Quem morava ali sai voando, assustado. */
private fun Particulas.voa(de: Offset, quem: Painter, paraDireita: Boolean) = soltar(1_900) { t ->
    val sentido = if (paraDireita) 1 else -1
    val sobe = 1 - (1 - t) * (1 - t)
    val onde = de + Offset(sentido * (150 * t).dp.toPx() + sin(t * 14) * 9.dp.toPx(), -(270 * sobe).dp.toPx() + sin(t * 22) * 6.dp.toPx())
    val bate = .72f + .28f * abs(sin(t * 40))
    scale(1f, bate, onde) {
        desenharFigura(quem, onde, (46 + 14 * (t * 5).coerceAtMost(1f)).dp.toPx(), sentido * 10f, ((1 - t) * 4).coerceAtMost(1f))
    }
}
