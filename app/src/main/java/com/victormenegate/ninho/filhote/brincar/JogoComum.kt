package com.victormenegate.ninho.filhote.brincar

import android.animation.ValueAnimator
import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.ComFilhote
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.CuidadorDaNuvem
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.encenar
import com.victormenegate.ninho.filhote.casa.AlvoDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDaFesta
import com.victormenegate.ninho.filhote.casa.Cenario
import com.victormenegate.ninho.filhote.casa.Confete
import com.victormenegate.ninho.filhote.casa.Festa
import com.victormenegate.ninho.filhote.casa.Particulas
import com.victormenegate.ninho.filhote.casa.alvoDaFesta
import com.victormenegate.ninho.filhote.casa.desenharFigura
import com.victormenegate.ninho.filhote.casa.escuroEmCima
import com.victormenegate.ninho.filhote.casa.lembrarFesta
import com.victormenegate.ninho.filhote.casa.luva
import com.victormenegate.ninho.filhote.casa.raios
import com.victormenegate.ninho.nuvem.FalhaDeRegra
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Creme
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.RelogioClaro
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.Tarefa
import com.victormenegate.ninho.tela.pecas.imagem
import com.victormenegate.ninho.tela.pecas.lembrarTarefa
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.tela.pecas.tomSubindo
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

/** Onde fica o horizonte, na altura da tela: alto o bastante para sobrar chão para correr. */
internal const val HORIZONTE_DO_JOGO = .52f

/** Liga o banco e o servidor para uma brincadeira. */
@Composable
internal fun TelaDeBrincar(
    s: Sessao.Juntos,
    nome: String,
    acao: Acao,
    conteudo: @Composable (Filhote, Contrato, agora: Long, cuidar: suspend () -> Premio, ensinar: Boolean, aoAprender: () -> Unit) -> Unit,
) {
    val agora = lembrarAgora()
    val licao = lembrarPrimeiraVez(nome)
    ComFilhote(s) { ele, contrato -> conteudo(ele, contrato, agora, { CuidadorDaNuvem.cuidar(acao) }, licao.ensinar, licao::aprendeu) }
}

/** A luva que ensina só aparece até a pessoa fazer o gesto pela primeira vez neste celular. */
internal class PrimeiraVez(private val nome: String, private val guardado: SharedPreferences) {
    var ensinar by mutableStateOf(!guardado.getBoolean(nome, false))
        private set

    fun aprendeu() {
        if (!ensinar) return
        ensinar = false
        guardado.edit { putBoolean(nome, true) }
    }
}

@Composable
internal fun lembrarPrimeiraVez(nome: String): PrimeiraVez {
    val guardado = lembrarGuardado()
    return remember(nome) { PrimeiraVez(nome, guardado) }
}

@Composable
private fun lembrarGuardado(): SharedPreferences {
    val contexto = LocalContext.current
    return remember { contexto.getSharedPreferences("brincar", Context.MODE_PRIVATE) }
}

/** O melhor de quem usa este celular, para a próxima vez ter o que bater. */
internal class Recorde(valor: Int, private val guardar: (Int) -> Unit) {
    var valor by mutableIntStateOf(valor)
        private set

    fun bater(feito: Int): Boolean {
        if (feito <= valor) return false
        valor = feito
        guardar(feito)
        return true
    }
}

@Composable
internal fun lembrarRecorde(nome: String): Recorde {
    val guardado = lembrarGuardado()
    return remember(nome) { Recorde(guardado.getInt("recorde-$nome", 0)) { guardado.edit { putInt("recorde-$nome", it) } } }
}

/** Quantas estrelas vale o melhor que a pessoa já fez, neste celular, em cada jogo. Quem nunca pontuou não tem nenhuma. */
@Composable
internal fun lembrarEstrelas(): (jogo: String) -> Int {
    val guardado = lembrarGuardado()
    return { jogo -> guardado.getInt("recorde-$jogo", 0).let { if (it == 0) 0 else METAS.getValue(jogo).estrelas(it) } }
}

/** O que as brincadeiras têm em volta: prêmio, poeira e a espera. */
internal class Patio(val festa: Festa, private val tarefa: Tarefa) {
    val soltas = Particulas()

    /** As que a tela desenha antes dele: comemoração não tapa a cara de quem comemora. */
    val atras = Particulas()
    var premiar: () -> Unit = {}

    /** A partida acabou sem internet: o prêmio fica guardado até conseguir pegar. */
    var devendo by mutableStateOf(false)
    val ocupado: Boolean get() = tarefa.ocupada
    val erro: String? get() = tarefa.erro

    fun fazer(acao: suspend () -> Unit) = tarefa.fazer({ null }, acao)
}

/** Cenário, camadas da brincadeira em [jogo], topo, prêmios. [placar] vai entre o voltar e os ossinhos. */
@Composable
internal fun Patio(
    s: Sessao.Juntos,
    filhote: Filhote,
    contrato: Contrato,
    agora: Long,
    /** A que ganha o prêmio; o do tesouro é outro. */
    acao: Acao?,
    voltar: () -> Unit,
    cuidar: suspend () -> Premio,
    modifier: Modifier = Modifier,
    /** Correr é no quintal, more ele onde morar: a sala não tem chão para isso. */
    @DrawableRes fundo: Int = R.drawable.cenario_quintal,
    cenario: ImageBitmap = imagem(fundo),
    /** A altura da tela de onde o prêmio sai. A de sempre é acima da cabeça dele: do meio, ele nasceria na cara. */
    premioEm: Float = .36f,
    placar: @Composable RowScope.(Patio) -> Unit,
    jogo: @Composable BoxWithConstraintsScope.(Patio) -> Unit,
) = BoxWithConstraints(modifier.fillMaxSize()) {
    val festa = lembrarFesta()
    val tarefa = lembrarTarefa()
    val patio = remember(festa, tarefa) { Patio(festa, tarefa) }
    // Cada brincadeira rende uma vez por dia para cada um. Depois disso a partida vale por ela mesma.
    val rende by rememberUpdatedState(acao == null || filhote.sobram(acao, s.uid, contrato, s.diaEm(agora)) > 0)
    // O show só dá experiência: não há ossinho a prometer.
    val paga = acao == null || contrato.acoes.getValue(acao).ossinhos > 0
    val nivel by rememberUpdatedState(filhote.nivel(contrato))
    val pedir by rememberUpdatedState(cuidar)
    LaunchedEffect(tarefa.erro) {
        if (tarefa.erro != null) {
            delay(3_000)
            tarefa.erro = null
        }
    }
    val deOnde = Offset(constraints.maxWidth / 2f, constraints.maxHeight * premioEm)
    // Quem sabe se já ganhou é o servidor: com o relógio daqui errado, o dia também está.
    patio.premiar = {
        patio.devendo = acao != null && rende
        patio.fazer {
            // O banco costuma avisar do nível novo antes de a resposta chegar.
            val antes = nivel
            val premio = try {
                pedir()
            } catch (e: FalhaDeRegra) {
                patio.devendo = false
                throw e
            }
            patio.devendo = false
            festa.comemorar(premio, antes, deOnde)
        }
    }

    RelogioClaro(remember(cenario) { cenario.escuroEmCima() })
    Cenario(cenario, maxHeight * HORIZONTE_DO_JOGO + 44.dp, Modifier.fillMaxSize(), zoom = 1.25f)

    jogo(patio)

    Column(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BotaoRedondo(R.drawable.ic_voltar, "Voltar", voltar)
            placar(patio)
            Pilula(Modifier.alvoDaFesta(festa, AlvoDaFesta.OSSINHOS)) {
                Image(pintura(R.drawable.obj_ossinho), null, Modifier.size(26.dp))
                Text("${s.ossinhos}", style = MaterialTheme.typography.labelLarge, color = paleta.tinta, maxLines = 1)
            }
        }
        // Quem já ganhou não conta com o prêmio: dizer que faltou internet só assustaria.
        val aviso = if (!rende) "Ossinho amanhã".takeIf { paga } else patio.erro
        val premio = if (paga) R.drawable.obj_ossinho else R.drawable.obj_estrela
        if (aviso != null) Etiqueta(aviso, cor = Color.White, icone = premio)
        if (patio.devendo && !patio.ocupado) BotaoGordo("Pegar prêmio", patio.premiar, icone = premio)
    }

    CamadaDaFesta(festa, Modifier.fillMaxSize(), filhote.vestindo)
}

@Composable
internal fun Pilula(modifier: Modifier = Modifier, conteudo: @Composable RowScope.() -> Unit) = Row(
    // Sem a borda ela some sobre nuvem.
    modifier.height(48.dp).clip(CircleShape).background(Color.White).border(2.dp, paleta.macio, CircleShape).padding(horizontal = 12.dp),
    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
    verticalAlignment = Alignment.CenterVertically,
    content = conteudo,
)

/** O que o jogo conta. Na cor de quem joga, para não parecer fala do filhote, que só mostra figuras. */
@Composable
internal fun Letreiro(texto: String, modifier: Modifier = Modifier) {
    val cresce = remember { Animatable(.7f) }
    LaunchedEffect(Unit) { cresce.animateTo(1f, spring(dampingRatio = .45f, stiffness = 500f)) }
    Text(
        texto,
        modifier.graphicsLayer {
            scaleX = cresce.value
            scaleY = cresce.value
        }.clip(CircleShape).background(Color.White).padding(3.dp).background(paleta.forte.face, CircleShape)
            .padding(horizontal = 20.dp, vertical = 6.dp),
        style = MaterialTheme.typography.headlineSmall, color = paleta.forte.texto, maxLines = 1,
    )
}

/** O que acabou de acontecer na partida, em letras grandes por um instante. */
internal class Anuncios {
    var texto by mutableStateOf<String?>(null)
        private set

    /** Muda a cada um, para o mesmo texto pular de novo. */
    var vez by mutableIntStateOf(0)
        private set

    fun dizer(novo: String) {
        texto = novo
        vez++
    }

    fun calar() {
        texto = null
    }
}

/** O anúncio da vez, com a base em [onde]; sem nenhum, [senao]. */
@Composable
internal fun Anunciando(anuncios: Anuncios, onde: Offset, senao: @Composable () -> Unit = {}) {
    val texto = anuncios.texto
    key(anuncios.vez) {
        if (texto != null) LaunchedEffect(Unit) {
            delay(1_300)
            anuncios.calar()
        }
        Box(Modifier.apontando(onde)) { if (texto != null) Letreiro(texto) else senao() }
    }
}

/** Acertos em seguida, com o foguinho. */
@Composable
internal fun Seguidos(texto: String) = Etiqueta(texto, cor = Color.White, icone = R.drawable.obj_fogo)

/** Os três últimos segundos batem, cada um mais agudo. [antes] e [agora] são o que falta, em segundos. */
internal fun tiqueDoFim(antes: Float, agora: Float) {
    for (s in 3 downTo 1) if (antes > s && agora <= s) Sons.tocar(Som.TOQUE, 1.75f - .2f * s, espera = 0)
}

/** Tudo em tons de ouro, do claro ao escuro. */
internal val OURO = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            .3f, .59f, .11f, 0f, 112f,
            .3f, .59f, .11f, 0f, 48f,
            .15f, .3f, .05f, 0f, -20f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
)

/** Feixes de luz que giram em volta de [meio]. */
internal fun DrawScope.feixes(meio: Offset, giro: Float, alfa: Float, cor: Color = Color.White) =
    rotate(giro, meio) { drawPath(raios(meio, size.maxDimension * 1.5f), cor, alfa) }

/** O dedo que manda é o último que desceu: quem troca de mão no meio não perde o controle. [desceu] diz se é o começo do toque. */
internal suspend fun PointerInputScope.seguirUltimoDedo(aoLevar: (Offset, desceu: Boolean) -> Unit) = awaitPointerEventScope {
    var dono: PointerId? = null
    while (true) {
        val dedos = awaitPointerEvent().changes
        val novo = dedos.lastOrNull { it.changedToDown() }
        if (novo != null) dono = novo.id
        val toque = dedos.firstOrNull { it.id == dono && it.pressed } ?: dedos.lastOrNull { it.pressed }
        dono = toque?.id
        dedos.forEach { it.consume() }
        if (toque != null) aoLevar(toque.position, novo != null)
    }
}

/** Um passo do jogo por quadro, em segundos, nunca maior que [PASSO_MAXIMO]. */
@Composable
internal fun Laco(passo: (Float) -> Unit) {
    val atual by rememberUpdatedState(passo)
    LaunchedEffect(Unit) {
        var antes = withFrameNanos { it }
        while (true) {
            val agora = withFrameNanos { it }
            atual(((agora - antes) / 1e9f).coerceAtMost(PASSO_MAXIMO))
            antes = agora
        }
    }
}

/** A luva da primeira vez, arrastando de [de] para [ate] a cada [voltaMs]. */
@Composable
internal fun DedoDaDica(voltaMs: Int, de: Size.() -> Offset, ate: Size.() -> Offset) {
    val t by rememberInfiniteTransition(label = "dica").animateFloat(
        0f, 1f, infiniteRepeatable(tween(voltaMs, easing = LinearEasing)), label = "luva",
    )
    val animada = remember { ValueAnimator.areAnimatorsEnabled() }
    Spacer(Modifier.fillMaxSize().drawBehind { dedoDaDica(size.de(), size.ate(), momentoDaDica(t, animada)) })
}

/** Com as animações do aparelho desligadas [t] para no 1, em que a luva já sumiu: fica no meio do gesto. */
internal fun momentoDaDica(t: Float, animada: Boolean): Float = if (animada) t else .5f

internal fun forcaDaDica(t: Float): Float = if (t > .8f) (1 - t) / .2f else 1f

private fun DrawScope.dedoDaDica(de: Offset, ate: Offset, t: Float) {
    val anda = (t / .7f).coerceAtMost(1f)
    val vai = anda * anda * (3 - 2 * anda)
    val alfa = forcaDaDica(t)
    for (i in 6 downTo 1) {
        val atras = (vai - i * .07f).coerceAtLeast(0f)
        drawCircle(Color.White.copy(alpha = .4f * alfa * (1 - i / 7f)), (22 - i * 2).dp.toPx(), de + (ate - de) * atras)
    }
    luva(de + (ate - de) * vai, alfa = alfa)
}

internal fun Particulas.poeira(onde: Offset, forca: Float = 1f) = repeat(5) { i ->
    val rumo = (i - 2) * .5f + Random.nextFloat() * .3f
    soltar(450) { t ->
        val longe = 46.dp.toPx() * forca * t
        drawCircle(
            Creme.copy(alpha = .85f * (1 - t)),
            (4 + 9 * t).dp.toPx() * forca,
            onde + Offset(sin(rumo) * longe * 1.4f, -cos(rumo) * longe * .45f),
        )
    }
}

/** Figuras que estouram juntas de trás de algo com [raio]. */
internal fun Particulas.explosao(onde: Offset, raio: Float, vararg figuras: Painter) = repeat(14) { i ->
    val rumo = ((i + Random.nextFloat()) / 14 - .5f) * 4.6f
    val longe = 60 + Random.nextInt(90)
    val lado = 22 + Random.nextInt(19)
    val giro = Random.nextInt(-70, 70)
    soltar(900L + Random.nextInt(400)) { t ->
        val saiu = 1 - (1 - t) * (1 - t)
        val p = onde + Offset(sin(rumo), -cos(rumo)) * (raio + longe.dp.toPx() * saiu) + Offset(0f, 120.dp.toPx() * t * t)
        desenharFigura(figuras[i % figuras.size], p, (lado * (.6f + 3 * t).coerceAtMost(1f)).dp.toPx(), giro * t, (1 - t) * 2.5f)
    }
}

private val MIGALHAS = listOf(Color(0xFFC98A3D), Color(0xFFE8B765), Color(0xFF9C6428))

/** O que cai da [boca] quando ele morde. */
internal fun Particulas.migalhas(boca: Offset) {
    val pedacos = List(9) { Triple(Random.nextFloat() * 2 - 1, Random.nextFloat(), MIGALHAS[it % MIGALHAS.size]) }
    soltar(700) { t ->
        for ((lado, forca, cor) in pedacos) {
            val x = lado * 80.dp.toPx() * t
            val y = (-50 - 60 * forca).dp.toPx() * t + 220.dp.toPx() * t * t
            drawCircle(cor, (3 + 3 * forca).dp.toPx() * (1 - t * .5f), boca + Offset(x, y), alpha = 1 - t * t)
        }
    }
}

/** "+2" que sobe de [onde] e some. O contorno é o que o faz ler sobre qualquer coisa. */
internal fun Particulas.numero(onde: Offset, texto: TextLayoutResult, contorno: Color) = soltar(800) { t ->
    val sobe = 54.dp.toPx() * (1 - (1 - t) * (1 - t))
    val canto = onde - Offset(texto.size.width / 2f, texto.size.height / 2f + sobe)
    val alfa = ((1 - t) * 3).coerceAtMost(1f)
    drawText(texto, contorno, canto, alfa, drawStyle = Stroke(7.dp.toPx(), join = StrokeJoin.Round))
    // Sem o estilo escrito de novo, o branco sairia vazado como o contorno.
    drawText(texto, Color.White, canto, alfa, drawStyle = Fill)
}

/** Confete entre o cenário e o que vier depois. A caixa é para ele não passar também para trás do cenário. */
@Composable
internal fun ConfeteNoFundo() = Box(Modifier.fillMaxSize()) { Confete(Modifier.fillMaxSize()) }

/** Um quadro dele de [lado], com o ponto em que pisa em [pe]. O que mais mexer nele vai em [mais]. */
internal fun Modifier.pisando(lado: Dp, pe: () -> Offset, mais: GraphicsLayerScope.() -> Unit = {}): Modifier =
    wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(lado).graphicsLayer {
        val onde = pe()
        transformOrigin = TransformOrigin(.5f, CHAO)
        translationX = onde.x - size.width / 2
        translationY = onde.y - size.height * CHAO
        mais()
    }

/** Os pontos, com o tempo que [resta], de 1 a 0, se gastando em volta da [figura]. Com ele [parado], o anel fica dourado. */
@Composable
internal fun RowScope.PontosNoTempo(
    patio: Patio, @DrawableRes figura: Int, pontos: Int, parado: () -> Boolean = { false }, resta: () -> Float,
) = Box(Modifier.weight(1f), Alignment.Center) {
    val quanto by rememberUpdatedState(resta)
    val espera by rememberUpdatedState(parado)
    val acabando by remember { derivedStateOf { quanto() < ACABANDO } }
    val dourado by remember { derivedStateOf { espera() } }
    val gasto = if (dourado) Creme else paleta.macio
    val sobra = if (dourado) Mel.face else if (acabando) Coral.face else paleta.forte.face
    val pulo = remember { Animatable(1f) }
    LaunchedEffect(pontos) {
        if (pontos == 0) return@LaunchedEffect
        // Mais que isto os três algarismos passam por cima do anel.
        pulo.snapTo(1.2f)
        pulo.animateTo(1f, spring(dampingRatio = .45f, stiffness = 500f))
    }
    Pilula(Modifier.alvoDaFesta(patio.festa, AlvoDaFesta.NIVEL).clearAndSetSemantics { contentDescription = pontosPor(pontos) }) {
        Box(
            Modifier.size(38.dp).drawBehind {
                val traco = Stroke(5.dp.toPx(), cap = StrokeCap.Round)
                val folga = traco.width / 2
                fun arco(cor: Color, graus: Float) =
                    drawArc(cor, -90f, graus, false, Offset(folga, folga), Size(size.width - traco.width, size.height - traco.width), style = traco)
                arco(gasto, 360f)
                if (quanto() > 0) arco(sobra, 360 * quanto())
            },
            Alignment.Center,
        ) { Image(pintura(figura), null, Modifier.size(24.dp)) }
        Text(
            "$pontos", Modifier.widthIn(min = 26.dp).graphicsLayer { scaleX = pulo.value; scaleY = pulo.value },
            style = MaterialTheme.typography.headlineSmall, color = paleta.tinta, textAlign = TextAlign.Center, maxLines = 1,
        )
    }
}

/** Daqui para baixo o tempo fica vermelho. */
private const val ACABANDO = .2f

internal fun pontosPor(pontos: Int) = if (pontos == 1) "1 ponto" else "$pontos pontos"

/** As estrelas do [jogo], uma por vez, quanto deu e, sem bater o [recorde], quanto falta para a próxima. */
@Composable
internal fun Resultado(jogo: String, pontos: Int, bateu: Boolean, recorde: Int, modifier: Modifier = Modifier) = Column(
    modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
) {
    val ganhas = METAS.getValue(jogo).estrelas(pontos)
    var acesas by remember { mutableIntStateOf(0) }
    LaunchedEffect(ganhas) {
        while (acesas < ganhas) {
            delay(260)
            Sons.tocar(Som.ESTRELA, tomSubindo(acesas, 3), .6f)
            acesas++
        }
    }
    Pilula { Estrelas(acesas, 3, 36.dp) }
    Letreiro(if (bateu) "Recorde! $pontos" else pontosPor(pontos))
    if (!bateu) Etiqueta("Recorde: $recorde", cor = Color.White, icone = R.drawable.obj_estrela)
}

/** Três estrelas ou recorde: antes de ficar só contente, ele pula com as patas para o alto. */
internal fun foiVitoria(jogo: String, pontos: Int, bateu: Boolean) = bateu || METAS.getValue(jogo).estrelas(pontos) == 3

/** O que ele faz com a partida terminada. [pontos] é nulo até ele estar livre para comemorar. */
@Composable
internal fun comemorando(jogo: String, pontos: Int?, bateu: Boolean): Animacao {
    val vitoria = pontos != null && foiVitoria(jogo, pontos, bateu)
    var pulou by remember(vitoria) { mutableStateOf(false) }
    LaunchedEffect(vitoria) {
        if (!vitoria) return@LaunchedEffect
        delay((encenar(Animacao.VITORIA).segundos * 1_000).toLong())
        pulou = true
    }
    return if (vitoria && !pulou) Animacao.VITORIA else Animacao.FELIZ
}

/** Diz se a partida está correndo, para a festa de nível não abrir por cima dela. */
@Composable
internal fun Correndo(patio: Patio, corre: Boolean) = SideEffect { patio.festa.segura = corre }

/** Embaixo, à mão, quando a partida [acabou]. */
@Composable
internal fun BoxScope.DeNovo(acabou: Boolean, @DrawableRes figura: Int, aoTocar: () -> Unit) = AnimatedVisibility(
    acabou, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 24.dp),
    enter = fadeIn() + scaleIn(spring(dampingRatio = .4f, stiffness = 400f), .97f), exit = fadeOut(),
) { BotaoGordo("De novo", aoTocar, Modifier.widthIn(min = 220.dp), Mel, figura) }

internal fun Size.ponto(x: Float, y: Float) = Offset(width * x, height * y)
