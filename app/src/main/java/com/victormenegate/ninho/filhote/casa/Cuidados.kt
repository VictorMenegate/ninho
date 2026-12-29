package com.victormenegate.ninho.filhote.casa

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Necessidade
import com.victormenegate.ninho.filhote.brincar.estrela
import com.victormenegate.ninho.filhote.brincar.lembrarEstrelas
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Folha
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoFigura
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.pintura

/** Abaixo disto ele pede, e o medidor chama. */
const val POUCO = 30

/** Quantos medidores a casa mostra, no máximo. */
private const val NA_CASA = 2

/**
 * O que ele pede agora, do mais urgente. Antes do primeiro cuidado ele não precisa de nada, mas é pela comida que se
 * começa.
 */
fun Filhote.pede(contrato: Contrato, agora: Long): List<Necessidade> =
    porUrgencia(contrato, agora).filter { it.second < POUCO }.take(NA_CASA).map { it.first }
        .ifEmpty { if (xp == 0) listOf(Necessidade.BARRIGA) else emptyList() }

/** Os medidores do que ele pede, o mais urgente em cima e chamando. Cada lugar é reservado: nada se mexe quando um enche. */
@Composable
fun Medidores(
    pede: List<Necessidade>, quanto: Map<Necessidade, Int>, aoTocar: (Necessidade) -> Unit, modifier: Modifier = Modifier, lado: Dp = 78.dp,
    /** Numa janela em que não cabem dois. */
    soUm: Boolean = false,
) =
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(if (soUm) 1 else NA_CASA) { i ->
            AnimatedContent(
                pede.getOrNull(i), Modifier.size(width = lado + 2.dp, height = alturaDoMedidor(lado)),
                transitionSpec = { (fadeIn(tween(160)) + scaleIn(spring(dampingRatio = .5f, stiffness = 500f), .7f)) togetherWith (fadeOut(tween(160)) + scaleOut(tween(160), .7f)) using null },
                label = "medidor",
            ) { n -> if (n != null) Medidor(n, quanto.getValue(n), chamando = i == 0, lado) { aoTocar(n) } }
        }
    }

private fun alturaDoMedidor(lado: Dp) = lado + 15.dp

/** Uma sacudida de vez em quando, em graus, em quem está [chamando]. */
@Composable
internal fun lembrarBalanco(chamando: Boolean): () -> Float {
    if (!chamando) return { 0f }
    val graus = rememberInfiniteTransition(label = "chamando").animateFloat(
        0f, 0f,
        infiniteRepeatable(keyframes { durationMillis = 2_600; 0f at 0; -7f at 90; 7f at 210; -5f at 330; 3f at 440; 0f at 560 }),
        label = "balanco",
    )
    return { graus.value }
}

@Composable
private fun Medidor(n: Necessidade, valor: Int, chamando: Boolean, lado: Dp, aoTocar: () -> Unit) {
    val balanco = lembrarBalanco(chamando)
    Box(Modifier.width(lado + 2.dp).graphicsLayer { rotationZ = balanco() }, contentAlignment = Alignment.BottomCenter) {
        Tecla(
            aoTocar,
            Modifier.padding(bottom = 9.dp).size(width = lado, height = lado + 6.dp).semantics { contentDescription = "${n.nome}, $valor de 100" },
            Papel, CircleShape,
        ) { Anel(n, valor, Modifier.fillMaxSize().padding(4.dp)) }
        Text(
            n.nome,
            Modifier.height(24.dp).clip(CircleShape).background(if (valor < POUCO) Coral.quina else Color.White)
                .padding(horizontal = 7.dp).wrapContentHeight(),
            style = MaterialTheme.typography.labelMedium,
            color = if (valor < POUCO) Color.White else paleta.tinta,
            // Com a letra do celular aumentada ela encolhe até a palavra caber inteira.
            autoSize = TextAutoSize.StepBased(8.sp, MaterialTheme.typography.labelMedium.fontSize),
            maxLines = 1, softWrap = false,
        )
    }
}

/** A figura da necessidade, com o quanto dela em volta: verde, amarelo e, quando ele pede, vermelho. */
@Composable
internal fun Anel(n: Necessidade, valor: Int, modifier: Modifier = Modifier) {
    val cheio by animateFloatAsState(valor / 100f, spring(dampingRatio = .8f, stiffness = 90f), label = "medidor")
    val cor by animateColorAsState(if (valor >= 60) Folha.face else if (valor >= POUCO) Mel.face else Coral.face, label = "cor do medidor")
    val trilho = paleta.fundo
    Box(
        modifier.drawBehind {
            val grosso = size.width * .114f
            val canto = Offset(grosso / 2, grosso / 2)
            val tamanho = Size(size.width - grosso, size.height - grosso)
            drawArc(trilho, 0f, 360f, false, canto, tamanho, style = Stroke(grosso))
            drawArc(cor, -90f, 360 * cheio.coerceIn(.03f, 1f), false, canto, tamanho, style = Stroke(grosso, cap = StrokeCap.Round))
        },
        contentAlignment = Alignment.Center,
    ) { Image(pintura(n.figura), null, Modifier.fillMaxSize(.6f)) }
}

/** Brincar é o botão da tela; a loja e o ninho, onde os ossinhos viram coisa, ficam dos lados, menores. */
@Composable
fun LinhaDeAcoes(aoBrincar: () -> Unit, aoAbrirLoja: () -> Unit, aoAbrirNinho: () -> Unit, modifier: Modifier = Modifier) = Row(
    modifier.fillMaxWidth().height(IntrinsicSize.Max),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
) {
    BotaoFigura(R.drawable.obj_sacola, "Loja", aoAbrirLoja, Modifier.weight(1f), figuraDp = 36.dp)
    Tecla(aoBrincar, Modifier.weight(2.2f).fillMaxHeight(), altura = 8.dp) {
        Row(Modifier.padding(horizontal = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Image(pintura(R.drawable.obj_bolinha), null, Modifier.size(40.dp))
            val letra = MaterialTheme.typography.headlineSmall
            Text("Brincar", style = letra, autoSize = TextAutoSize.StepBased(12.sp, letra.fontSize), maxLines = 1, softWrap = false)
        }
    }
    BotaoFigura(R.drawable.obj_casinha, "Ninho", aoAbrirNinho, Modifier.weight(1f), figuraDp = 36.dp)
}

/** [jogos] são os nomes dos recordes dela: a dança tem dois, e o banho, nenhum. */
private class Brincadeira(val rota: Rota, val nome: String, val figura: Int, val acao: Acao, vararg val jogos: String)

private val TESOURO = Brincadeira(Rota.TESOURO, "Tesouro do dia", R.drawable.obj_bau, Acao.TESOURO)

private val BRINCADEIRAS = listOf(
    Brincadeira(Rota.BOLINHA, "Bolinha", R.drawable.obj_bolinha, Acao.BOLINHA, "bolinha"),
    Brincadeira(Rota.ESCONDE, "Esconde-esconde", R.drawable.obj_esconde, Acao.ESCONDE, "esconde"),
    Brincadeira(Rota.PETISCOS, "Petiscos", R.drawable.obj_biscoito, Acao.PETISCOS, "petiscos"),
    Brincadeira(Rota.BOLHAS, "Bolhas", R.drawable.obj_bolha, Acao.BOLHAS, "bolhas"),
    Brincadeira(Rota.COPINHOS, "Copinhos", R.drawable.obj_copo, Acao.COPINHOS, "copinhos"),
    Brincadeira(Rota.DANCA, "Dança", R.drawable.obj_nota, Acao.DANCA, "danca", "danca-agitada"),
    Brincadeira(Rota.CABO, "Cabo de guerra", R.drawable.obj_corda, Acao.CABO, "cabo"),
    Brincadeira(Rota.PASSEIO, "Passeio", R.drawable.obj_coleira, Acao.PASSEIO, "passeio"),
    Brincadeira(Rota.TRUQUES, "Truques", R.drawable.obj_estrela, Acao.TRUQUE, "show"),
)

/** As que dão ossinho, com o banho, que também dá. Treinar truque só ensina. */
private val AS_QUE_PAGAM = BRINCADEIRAS.filter { it.acao != Acao.TRUQUE } + Brincadeira(Rota.BANHO, "Banho", R.drawable.obj_esponja, Acao.BANHO)

/**
 * O que vai na folha do Brincar: o tesouro, que é um por dia para os dois, e as outras embaixo, que rendem uma vez por dia para
 * cada um. [paraGanhar] mostra só as que dão ossinho.
 */
@Composable
fun Brincadeiras(
    s: Sessao.Juntos,
    filhote: Filhote,
    contrato: Contrato,
    agora: Long,
    paraGanhar: Boolean = false,
    abrir: (Rota) -> Unit,
) = BoxWithConstraints {
    // Em tela baixa as quatro linhas cabem sem rolar.
    val figura = if (maxHeight < 560.dp) 50.dp else 66.dp
    val estrelas = lembrarEstrelas()
    val hoje = s.diaEm(agora)
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CartaoDoTesouro(filhote.temTesouro(hoje), figura) { abrir(TESOURO.rota) }
        for (linha in (if (paraGanhar) AS_QUE_PAGAM else BRINCADEIRAS).chunked(3)) Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            for (b in linha) CartaoDeBrincar(
                b, filhote, contrato, rende = filhote.sobram(b.acao, s.uid, contrato, hoje) > 0, figura,
                // Quem veio buscar ossinho quer saber dele, e não do recorde.
                estrelas = if (paraGanhar) null else b.jogos.maxOf(estrelas),
                Modifier.weight(1f).fillMaxHeight(),
            ) { abrir(b.rota) }
        }
    }
}

@Composable
private fun CartaoDoTesouro(temTesouro: Boolean, figura: Dp, aoTocar: () -> Unit) {
    val balanco = lembrarBalanco(temTesouro)
    Tecla(
        aoTocar, Modifier.fillMaxWidth().semantics { contentDescription = TESOURO.nome },
        if (temTesouro) Mel else Tom(paleta.fundo, paleta.macio, paleta.tinta),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                pintura(if (temTesouro) TESOURO.figura else R.drawable.obj_bau_aberto), null,
                Modifier.size(figura).graphicsLayer { rotationZ = balanco() },
            )
            Text(TESOURO.nome, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 1)
            Rodape(if (temTesouro) "Hoje!" else "Amanhã")
        }
    }
}

@Composable
private fun CartaoDeBrincar(b: Brincadeira, filhote: Filhote, contrato: Contrato, rende: Boolean, figura: Dp, estrelas: Int?, modifier: Modifier, aoTocar: () -> Unit) =
    Tecla(aoTocar, modifier.semantics { contentDescription = b.nome }, Tom(paleta.fundo, paleta.macio, paleta.tinta)) {
        Column(
            Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            // A corda é fina e deitada: inclinada e maior, enche o cartão como as outras.
            val ajuste = if (b.acao == Acao.CABO) Modifier.graphicsLayer { rotationZ = -34f; scaleX = 1.3f; scaleY = 1.3f } else Modifier
            Box(Modifier.fillMaxWidth(), Alignment.Center) {
                Image(pintura(b.figura), null, Modifier.size(figura).then(ajuste))
                if (estrelas != null) EstrelasEmPe(estrelas, Modifier.align(Alignment.CenterEnd))
            }
            val letra = MaterialTheme.typography.labelMedium
            Text(b.nome, style = letra, autoSize = TextAutoSize.StepBased(9.sp, letra.fontSize), maxLines = 1, softWrap = false)
            when {
                b.acao == Acao.TRUQUE -> Rodape("${contrato.truques.count(filhote::sabe)} de ${contrato.truques.size}")
                // Dá para brincar já; o prêmio é que só volta amanhã.
                !rende -> Rodape("Amanhã", apagado = true)
                else -> Rodape("+${contrato.acoes.getValue(b.acao).ossinhos}", R.drawable.obj_ossinho)
            }
        }
    }

/** As três do jogo, de baixo para cima, no lugar que sobra ao lado da figura: assim a folha não cresce. */
@Composable
private fun EstrelasEmPe(ganhas: Int, modifier: Modifier) {
    val apagada = paleta.macio
    Spacer(
        modifier.size(15.dp, 46.dp).semantics { contentDescription = "$ganhas de 3 estrelas" }.drawBehind {
            repeat(3) { i -> estrela(Offset(size.width / 2, size.height * (5 - 2 * i) / 6), size.width * .4f, if (i < ganhas) Mel.face else apagada) }
        },
    )
}

@Composable
private fun Rodape(texto: String, figura: Int? = null, apagado: Boolean = false) = Row(
    Modifier.padding(top = 2.dp).clip(CircleShape).background(Color.White).padding(horizontal = 10.dp, vertical = 3.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    if (figura != null) Image(pintura(figura), null, Modifier.size(20.dp))
    Text(texto, style = MaterialTheme.typography.labelMedium, color = if (apagado) paleta.tintaFraca else paleta.tinta, maxLines = 1)
}
