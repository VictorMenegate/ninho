package com.victormenegate.ninho.filhote.brincar

import android.animation.ValueAnimator
import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.ComFilhote
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.CuidadorDaNuvem
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Premio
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
import com.victormenegate.ninho.filhote.casa.minutos
import com.victormenegate.ninho.nuvem.FalhaDeRegra
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Creme
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.RelogioClaro
import com.victormenegate.ninho.tela.pecas.Tarefa
import com.victormenegate.ninho.tela.pecas.imagem
import com.victormenegate.ninho.tela.pecas.lembrarTarefa
import com.victormenegate.ninho.tela.pecas.pintura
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

    fun fazer(acao: suspend () -> Unit) = tarefa.fazer({ if (it == "muito-cedo") "Sem ossinho agora" else null }, acao)
}

/** Cenário, camadas da brincadeira em [jogo], topo, prêmios. [placar] vai entre o voltar e os ossinhos. */
@Composable
internal fun Patio(
    s: Sessao.Juntos,
    filhote: Filhote,
    contrato: Contrato,
    agora: Long,
    /** De quem é a espera do ossinho; o tesouro não tem. */
    acao: Acao?,
    voltar: () -> Unit,
    cuidar: suspend () -> Premio,
    modifier: Modifier = Modifier,
    @DrawableRes fundo: Int = R.drawable.cenario_quintal,
    /** A altura da tela de onde o prêmio sai. A de sempre é acima da cabeça dele: do meio, ele nasceria na cara. */
    premioEm: Float = .36f,
    placar: @Composable RowScope.(Patio) -> Unit,
    jogo: @Composable BoxWithConstraintsScope.(Patio) -> Unit,
) = BoxWithConstraints(modifier.fillMaxSize()) {
    val festa = lembrarFesta()
    val tarefa = lembrarTarefa()
    val patio = remember(festa, tarefa) { Patio(festa, tarefa) }
    val falta = if (acao == null) 0 else filhote.esperaMs(acao, contrato, agora)
    val nivel by rememberUpdatedState(filhote.nivel(contrato))
    val pedir by rememberUpdatedState(cuidar)
    LaunchedEffect(tarefa.erro) {
        if (tarefa.erro != null) {
            delay(3_000)
            tarefa.erro = null
        }
    }
    val deOnde = Offset(constraints.maxWidth / 2f, constraints.maxHeight * premioEm)
    // Quem sabe se já dá é o servidor: com o relógio daqui errado, a conta da espera também está.
    patio.premiar = {
        patio.devendo = acao != null && falta == 0L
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

    // Correr é no quintal, more ele onde morar: a sala não tem chão para isso.
    val cenario = imagem(fundo)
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
        // Na espera ninguém conta com o prêmio: dizer que faltou internet só assustaria.
        val aviso = if (falta > 0) "Ossinho em ${minutos(falta)}" else patio.erro
        if (aviso != null) Etiqueta(aviso, cor = Color.White, icone = R.drawable.obj_ossinho)
        if (patio.devendo && !patio.ocupado) BotaoGordo("Pegar prêmio", patio.premiar, icone = R.drawable.obj_ossinho)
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

/** Confete entre o cenário e o que vier depois. A caixa é para ele não passar também para trás do cenário. */
@Composable
internal fun ConfeteNoFundo() = Box(Modifier.fillMaxSize()) { Confete(Modifier.fillMaxSize()) }

internal fun Size.ponto(x: Float, y: Float) = Offset(width * x, height * y)
