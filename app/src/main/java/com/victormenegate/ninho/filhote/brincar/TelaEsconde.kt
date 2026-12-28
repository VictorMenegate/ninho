package com.victormenegate.ninho.filhote.brincar

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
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
import com.victormenegate.ninho.filhote.arte.NO_CHAO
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
import com.victormenegate.ninho.tela.pecas.RelogioClaro
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.sombra
import com.victormenegate.ninho.tela.pecas.tomSubindo
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.exp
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

/** Correndo para se esconder, até aqui ele passa na frente de tudo. */
private const val NA_FRENTE = .5f

/** Achado de noite, a luz toma o jardim em tanto tempo. */
private const val AMANHECE_S = .8f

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

    val facho = base * .68f

    /** Sem dedo a lanterna balança sozinha, no meio, onde não há ninguém. */
    fun passeioDaLuz(relogio: Float) = Offset(tela.width * (.5f + .1f * sin(relogio * 1.3f)), tela.height * (.74f + .03f * sin(relogio * 2.1f)))
}

private fun suave(t: Float) = t.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

@Composable
internal fun EscondeConteudo(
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
    recorde: Recorde = lembrarRecorde("esconde"),
) {
    var jogo by remember { mutableStateOf(Esconde(semente)) }
    var bateu by remember { mutableStateOf(false) }

    Patio(
        s, filhote, contrato, agora, Acao.ESCONDE, voltar, cuidar, modifier, R.drawable.cenario_jardim,
        placar = { patio ->
            val achados by remember { derivedStateOf { jogo.rodada + if (jogo.vez == Vez.ACHOU || jogo.vez == Vez.FIM) 1 else 0 } }
            val pontos by remember { derivedStateOf { jogo.pontos } }
            Placar(patio, achados, pontos)
        },
    ) { patio ->
        val tremor = LocalHapticFeedback.current
        val densidade = LocalDensity.current
        val jardim = remember(constraints) { Jardim(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())) }
        val coracao = pintura(R.drawable.obj_coracao)
        val estrela = pintura(R.drawable.obj_estrela)
        val borboleta = pintura(R.drawable.obj_borboleta)
        val passarinho = pintura(R.drawable.obj_passarinho)
        val lua = pintura(R.drawable.obj_lua)
        val cor = paleta
        val medidor = rememberTextMeasurer()
        val letra = MaterialTheme.typography.headlineSmall
        var relogio by remember { mutableFloatStateOf(0f) }
        /** Onde a lanterna ilumina e para onde o dedo a chamou. */
        var luz by remember(jardim) { mutableStateOf(jardim.meio) }
        var dedo by remember(jardim) { mutableStateOf<Offset?>(null) }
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
            luz += ((dedo ?: jardim.passeioDaLuz(relogio)) - luz) * (1 - exp(-dt * 16))
            val antes = jogo
            val novo = avancar(antes, dt)
            jogo = novo
            if (novo.numero != null && novo.numero != antes.numero) {
                Sons.tocar(Som.TOQUE, .8f + .2f * (novo.numero ?: 0))
                tremor.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            if (novo.rodada != antes.rodada) {
                sustos.clear()
                dedo = null
            }
            // Pego no meio do jardim, ele leva um susto e corre.
            if (novo.caminho < 1 && antes.tempo < PALPEBRA_S && novo.tempo >= PALPEBRA_S) {
                Sons.tocar(Som.AU)
                tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
            }
            val bicho = engodo(novo)
            val era = engodo(antes)
            if (bicho != null && bicho.vez != era?.vez) {
                val posto = novo.postos.first { it.qual == bicho.onde }
                patio.soltas.folhas(jardim.topo(posto), jardim.base * jardim.escala(posto))
                Sons.tocar(Som.SACODE, 1.3f, .35f)
            }
            if (bicho == null && era != null && novo.vez == Vez.PROCURANDO) {
                val posto = novo.postos.first { it.qual == era.onde }
                patio.soltas.voa(jardim.topo(posto), if (posto.x > .45f) passarinho else borboleta, paraDireita = posto.x <= .45f)
            }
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
            if (novo.vez == Vez.FIM && antes.vez != Vez.FIM) {
                bateu = recorde.bater(novo.pontos)
                patio.premiar()
            }
        }

        // ---- sombras, a dele também: por cima das peças ela viraria mancha ----
        if (vez == Vez.FIM) ConfeteNoFundo()
        val noMeio by remember { derivedStateOf { jogo.vez == Vez.COMECO || jogo.vez == Vez.FIM || (jogo.vez == Vez.ACHOU && (jogo.tempo > PASSA_NA_FRENTE_S || jogo.feito < NA_FRENTE)) } }
        val correndo by remember { derivedStateOf { jogo.caminho.let { if (it >= 1) null else it < NA_FRENTE } } }
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                for (p in postos) {
                    val largura = jardim.base * jardim.escala(p) * if (p.qual == Esconderijo.ARVORE) .7f else .98f
                    sombra(jardim.chao(p) - Offset(0f, largura * .05f), largura * .86f)
                }
                // Quem o acompanha é a sombra dele mesmo; no salto, que passa por cima das peças, ela espera no lugar em que ele vai pisar.
                if (jogo.saltando) suave(jogo.tempo / SALTO_S).let { sombra(jardim.meio - Offset(0f, jardim.base * CAO_NO_MEIO * .022f), jardim.base * CAO_NO_MEIO * .62f * it, it) }
                if (jogo.caminho < 1) corrida(jardim, postoDele, jogo.caminho).let { (pe, lado) -> sombra(pe, lado * .6f) }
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
                Sons.tocar(Som.CERTO, tomSubindo(novo.rodada, RODADAS_DO_ESCONDE))
                Sons.tocar(Som.PULO, volume = .6f)
                tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
                engano = null
                patio.soltas.folhas(jardim.topo(p), jardim.base * jardim.escala(p))
                patio.soltas.numero(jardim.topo(p), medidor.measure("+${novo.ganho}", letra), cor.tinta)
                aprendeu()
            } else {
                Sons.tocar(Som.NAO, volume = .6f)
                tremor.performHapticFeedback(HapticFeedbackType.Reject)
                sustos[p.qual] = relogio
                engano = p
                patio.soltas.voa(jardim.topo(p), if (p.x > .45f) passarinho else borboleta, paraDireita = p.x <= .45f)
            }
        }
        val noite by remember { derivedStateOf { jogo.ultima && (jogo.vez == Vez.PROCURANDO || (jogo.vez == Vez.ACHOU && jogo.tempo < AMANHECE_S)) } }
        Box(Modifier.fillMaxSize().seguindo(noite && vez == Vez.PROCURANDO) { dedo = it }) {
        for (p in postos.sortedBy { it.perto }) key(p.qual) {
            if (p == postoDele && correndo == false) Atrasado(jardim, p, { jogo.caminho }, filhote.vestindo) { procurarEm(p) }
            if (p == postoDele && correndo == null && vez != Vez.COMECO && vez != Vez.FIM) Escondido(jardim, p, { jogo }, { relogio }, filhote.vestindo)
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
                    val bicho = engodo(jogo)?.takeIf { it.onde == p.qual }?.forca ?: 0f
                    errado + sin(relogio * 38) * (treme * (dica?.forca ?: 0f) + 5 * bicho)
                },
            ) { procurarEm(p) }
        }
        }

        // ---- ele, no meio ----
        CamadaDe(patio.atras, Modifier.fillMaxSize())
        if (correndo == true) Atrasado(jardim, postoDele, { jogo.caminho }, filhote.vestindo) { procurarEm(postoDele) }
        val caprichou by remember { derivedStateOf { jogo.erros == 0 } }
        val fim by remember { derivedStateOf { jogo.pontos.takeIf { jogo.vez == Vez.FIM } } }
        val noFim = comemorando("esconde", fim, bateu)
        if (noMeio) NoMeio(
            jardim, postoDele, { jogo },
            when {
                vez == Vez.COMECO -> Animacao.PARADO
                vez == Vez.FIM -> noFim
                // Achado sem errar, ele se rende; com erro, fez a pessoa de boba e acha graça.
                caprichou -> Animacao.FELIZ
                else -> Animacao.CARETA
            },
            filhote.vestindo,
        )
        CamadaDe(patio.soltas, Modifier.fillMaxSize())

        // ---- noite ----
        if (noite) Spacer(Modifier.fillMaxSize().drawBehind { anoitecer(jardim, luz, jogo, relogio, lua, cor) })

        // ---- letreiros e balões ----
        // De noite ele late, mas de onde só a lanterna diz.
        val auau by remember { derivedStateOf { !jogo.ultima && pista(jogo)?.let { it.tipo == TipoDePista.AU || it.clareza > .6f } == true } }
        val pousou by remember { derivedStateOf { jogo.vez == Vez.ACHOU && jogo.tempo > SALTO_S } }
        val cabeca = jardim.meio - Offset(0f, jardim.base * CAO_NO_MEIO * if (Lugar.CABECA in filhote.vestindo) .98f else CHAO - ALTO_DELE)
        val errou = engano
        val noEscuro by remember { derivedStateOf { dedo == null && jogo.vez == Vez.PROCURANDO && jogo.tempo > PALPEBRA_S } }
        val respiro = Offset(0f, 14f * densidade.density)
        Correndo(patio, vez != Vez.COMECO && vez != Vez.FIM)
        when {
            vez == Vez.COMECO -> Box(Modifier.apontando(cabeca - respiro)) { Letreiro("Feche os olhos!") }
            pousou -> Box(Modifier.apontando(cabeca - respiro)) {
                Letreiro(if (jogo.feito < 1) "No flagra!" else if (jogo.ganho >= DE_PRIMEIRA + 6) "De primeira!" else "Achou!")
            }
            vez == Vez.FIM -> Resultado("esconde", jogo.pontos, bateu, recorde.valor, Modifier.apontando(cabeca - respiro))
            noite && noEscuro -> Box(Modifier.apontando(Offset(jardim.tela.width / 2, jardim.tela.height * .34f))) { Letreiro("Use a lanterna!") }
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

        if (noite && noEscuro) DedoDaDica(2_400, de = { ponto(.3f, .8f) }, ate = { ponto(.72f, .62f) })

        // ---- olhos de quem procura ----
        val fechando by remember { derivedStateOf { jogo.palpebra > .5f } }
        RelogioClaro(fechando)
        Spacer(Modifier.fillMaxSize().drawBehind { palpebras(jogo.palpebra, cor) })
        if (vez == Vez.CONTANDO) Espiada({ jogo.tempo / CONTAGEM_S }, filhote.vestindo, cor.tinta)
        val numero by remember { derivedStateOf { jogo.numero } }
        numero?.let { n -> key(n) { Numero(if (n == 3) "3!" else "$n", Modifier.align(Alignment.Center).padding(bottom = 60.dp)) } }

        // ---- fim ----
        val acabou by remember { derivedStateOf { jogo.vez == Vez.FIM && jogo.tempo > 1.1f } }
        DeNovo(acabou, R.drawable.obj_esconde) {
            jogo = Esconde(Random.nextInt(100_000))
            bateu = false
        }
    }
}

/** Uma pata por vez em que ele foi achado; a última rodada é a da lua. */
@Composable
private fun RowScope.Placar(patio: Patio, achados: Int, pontos: Int) = Box(Modifier.weight(1f), Alignment.Center) {
    Pilula(
        Modifier.alvoDaFesta(patio.festa, AlvoDaFesta.NIVEL)
            .clearAndSetSemantics { contentDescription = "${pontosPor(pontos)}, achou $achados de $RODADAS_DO_ESCONDE" },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(RODADAS_DO_ESCONDE) { i ->
                Image(
                    pintura(if (i == RODADAS_DO_ESCONDE - 1) R.drawable.obj_lua else R.drawable.obj_pata), null,
                    Modifier.size(20.dp).alpha(if (i < achados) 1f else .28f),
                )
            }
        }
        Text(
            "$pontos", Modifier.widthIn(min = 26.dp),
            style = MaterialTheme.typography.headlineSmall, color = paleta.tinta, textAlign = TextAlign.Center, maxLines = 1,
        )
    }
}

/** A lanterna vai aonde o dedo for. O dedo que arrasta só ilumina: procurar é tocar e soltar no lugar. */
private fun Modifier.seguindo(noite: Boolean, levar: (Offset) -> Unit) = pointerInput(noite) {
    if (!noite) return@pointerInput
    awaitEachGesture {
        val desceu = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        levar(desceu.position)
        var arrastou = false
        do {
            val dedos = awaitPointerEvent(PointerEventPass.Initial).changes
            val dele = dedos.firstOrNull { it.id == desceu.id } ?: break
            if ((dele.position - desceu.position).getDistance() > viewConfiguration.touchSlop) arrastou = true
            levar(dele.position)
            // Consumido aqui, o esconderijo embaixo do dedo não toma o arrasto por toque.
            if (arrastou) dele.consume()
        } while (dele.pressed)
    }
}

/** Atrasado, ele corre do meio do jardim para trás do esconderijo [p]. Dá para pegá-lo no caminho. */
@Composable
private fun Atrasado(jardim: Jardim, p: Posto, caminho: () -> Float, vestindo: Map<Lugar, String>, aoPegar: () -> Unit) {
    val parado by remember { derivedStateOf { caminho() <= 0f } }
    val cheio = jardim.base * CAO_NO_MEIO
    Box(
        Modifier.noCanto(cheio, LocalDensity.current.density).graphicsLayer {
            val (pe, lado) = corrida(jardim, p, caminho())
            transformOrigin = TransformOrigin(.5f, CHAO)
            translationX = pe.x - cheio / 2
            translationY = pe.y - cheio * CHAO
            scaleX = lado / cheio * if (p.x < .5f && !parado) -1 else 1
            scaleY = lado / cheio
        }.semantics { contentDescription = "Filhote correndo" }.clickable(null, null, onClickLabel = "Pegar", onClick = aoPegar),
    ) { FilhoteAnimado(if (parado) Animacao.PARADO else Animacao.CORRENDO, Modifier.fillMaxSize(), vestindo) }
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
                j.vez == Vez.ACHOU -> Parte.INTEIRO.takeIf { j.tempo <= PASSA_NA_FRENTE_S && j.feito >= NA_FRENTE }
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
        if (j.vez == Vez.ACHOU) return salto(jardim, p, j).let { (pe, l) -> pe - Offset(l / 2, l * CHAO) }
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

/** Do meio do jardim até trás do esconderijo, aos pulinhos: onde ele pisa e o tamanho do quadro. */
private fun corrida(jardim: Jardim, p: Posto, t: Float): Pair<Offset, Float> {
    val lado = jardim.base * (CAO_NO_MEIO * (1 - t) + jardim.escala(p) * CAO * t)
    return jardim.meio + (jardim.chao(p) - jardim.meio) * t to lado
}

private val Esconde.saltando get() = vez == Vez.ACHOU && tempo < SALTO_S

/** O arco de onde ele foi achado até o meio da tela. */
private fun salto(jardim: Jardim, p: Posto, j: Esconde): Pair<Offset, Float> {
    val t = (j.tempo / SALTO_S).coerceIn(0f, 1f)
    val (pe, lado) = corrida(jardim, p, j.feito * (1 - t))
    return pe - Offset(0f, sin(t * Math.PI.toFloat()) * jardim.base * 1.1f) to lado
}

@Composable
private fun NoMeio(jardim: Jardim, p: Posto, jogo: () -> Esconde, animacao: Animacao, vestindo: Map<Lugar, String>) {
    val cheio = jardim.base * CAO_NO_MEIO
    val saltando by remember { derivedStateOf { jogo().saltando } }
    FilhoteAnimado(
        animacao,
        Modifier.noCanto(cheio, LocalDensity.current.density).graphicsLayer {
            val j = jogo()
            val (pe, lado) = if (j.vez == Vez.ACHOU) salto(jardim, p, j) else jardim.meio to cheio
            transformOrigin = TransformOrigin(.5f, CHAO)
            translationX = pe.x - cheio / 2
            translationY = pe.y - cheio * CHAO
            // Pousa achatado e volta.
            val tombo = if (j.vez == Vez.ACHOU) (1 - abs(j.tempo - SALTO_S - .07f) / .14f).coerceIn(0f, 1f) else 0f
            scaleX = lado / cheio * (1 + .1f * tombo)
            scaleY = lado / cheio * (1 - .14f * tombo)
        },
        vestindo,
        chao = NO_CHAO.takeIf { !saltando },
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
            chao = NO_CHAO,
        )
    }
}

private val NOITE = Color(0xFF0B1440)
private val CLARAO = Color(0xFFFFE9A0)
private val ESTRELAS_DO_CEU = Random(8).let { sorte -> List(26) { Triple(sorte.nextFloat(), sorte.nextFloat(), sorte.nextFloat()) } }
private val VAGALUME = Color(0xFFE9FF8A)

/** O escuro com o buraco que a lanterna abre, o céu dela e os vaga-lumes. */
private fun DrawScope.anoitecer(jardim: Jardim, luz: Offset, j: Esconde, relogio: Float, lua: Painter, cor: Paleta) {
    val abre = if (j.vez == Vez.ACHOU) suave(j.tempo / AMANHECE_S) else 0f
    val escuro = 1 - abre
    val raio = jardim.facho * (1 + 5 * abre)
    drawRect(Brush.radialGradient(0f to Color.Transparent, .72f to Color.Transparent, 1f to NOITE.copy(alpha = .93f * escuro), center = luz, radius = raio))
    drawRect(Brush.radialGradient(0f to CLARAO.copy(alpha = .2f * escuro), .8f to CLARAO.copy(alpha = .12f * escuro), 1f to Color.Transparent, center = luz, radius = raio))

    // Céu.
    for ((x, y, brilho) in ESTRELAS_DO_CEU) {
        val pisca = .35f + .65f * abs(sin(relogio * (.7f + brilho) + brilho * 40))
        drawCircle(Color.White.copy(alpha = pisca * escuro), (.9f + 1.3f * brilho).dp.toPx(), Offset(size.width * x, size.height * (.08f + .22f * y)))
    }
    val ondeALua = Offset(size.width * .8f, size.height * .17f)
    drawCircle(Brush.radialGradient(listOf(CLARAO.copy(alpha = .35f * escuro), Color.Transparent), ondeALua, 74.dp.toPx()), 74.dp.toPx(), ondeALua)
    desenharFigura(lua, ondeALua, 68.dp.toPx(), alfa = escuro)

    // Vaga-lumes: quando a procura demora, eles vão se juntando em volta dele.
    val dele = jardim.quadro(j.postos.first { it.qual == j.dele })
    val juntos = suave((j.tempo - 7f) / 6f)
    for (i in 0 until 8) {
        val solto = Offset(
            size.width * (.5f + .46f * sin(relogio * (.21f + i * .03f) + i * 2.4f)),
            size.height * (.68f + .24f * sin(relogio * (.27f + i * .02f) + i * 1.7f)),
        )
        val roda = relogio * 1.1f + i * .785f
        val perto = dele.center + Offset(sin(roda) * dele.width * .58f, sin(roda * 1.3f) * dele.height * .42f)
        val onde = solto + (perto - solto) * juntos
        val acende = (.5f + .5f * sin(relogio * 2.6f + i * 1.9f)).let { it * it } * escuro
        drawCircle(VAGALUME.copy(alpha = .22f * acende), 9.dp.toPx(), onde)
        drawCircle(VAGALUME.copy(alpha = acende), 2.4.dp.toPx(), onde)
    }
    lanterna(luz, raio, escuro, cor)
}

/** A lanterna na mão de quem procura, apontada para [alvo]. */
private fun DrawScope.lanterna(alvo: Offset, raio: Float, forca: Float, cor: Paleta) {
    val d = 1.dp.toPx()
    val punho = Offset(size.width / 2, size.height + 22 * d)
    val rumo = (alvo - punho).let { it / it.getDistance().coerceAtLeast(1f) }
    val lado = Offset(-rumo.y, rumo.x)
    val vidro = punho + rumo * (118 * d)
    drawPath(
        Path().apply {
            listOf(vidro + lado * (21 * d), alvo + lado * raio, alvo - lado * raio, vidro - lado * (21 * d)).forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
            close()
        },
        Brush.linearGradient(listOf(CLARAO.copy(alpha = .42f * forca), CLARAO.copy(alpha = 0f)), vidro, alvo),
    )
    rotate(Math.toDegrees(atan2(rumo.x, -rumo.y).toDouble()).toFloat(), punho) {
        fun bloco(meiaLargura: Float, de: Float, ate: Float, canto: Float, tinta: Color) {
            val onde = Offset(punho.x - meiaLargura * d, punho.y - ate * d)
            val tamanho = Size(meiaLargura * 2 * d, (ate - de) * d)
            drawRoundRect(cor.tinta, onde - Offset(3 * d, 3 * d), Size(tamanho.width + 6 * d, tamanho.height + 6 * d), CornerRadius((canto + 3) * d))
            drawRoundRect(tinta, onde, tamanho, CornerRadius(canto * d))
        }
        bloco(14f, 0f, 90f, 6f, cor.forte.face)
        bloco(23f, 88f, 112f, 8f, Mel.face)
        bloco(18f, 112f, 118f, 3f, CLARAO)
        drawCircle(Color.White, 5 * d, Offset(punho.x, punho.y - 62 * d))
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
