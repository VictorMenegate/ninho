package com.victormenegate.ninho.tela

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.victormenegate.ninho.R
import com.victormenegate.ninho.ajustes.NomeDoFilhote
import com.victormenegate.ninho.filhote.CuidadorDaNuvem
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.casa.Confete
import com.victormenegate.ninho.filhote.filhoteDe
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.Cartao
import com.victormenegate.ninho.tela.pecas.RelogioClaro
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.granulado
import com.victormenegate.ninho.tela.pecas.lembrarTarefa

/** Como ele nasce no servidor, até alguém escolher. */
private const val SEM_NOME = "Golden"

/** Vai por cima do app: a tela de conectar some no instante em que o casal nasce. Termina com o batizado. */
@Composable
fun FestaDoEncontro(s: Sessao.Juntos) {
    val filhote by remember(s.casalId) { filhoteDe(s) }.collectAsStateWithLifecycle(null)
    val tarefa = lembrarTarefa()
    var batizando by rememberSaveable { mutableStateOf(false) }
    var escrito by rememberSaveable { mutableStateOf("") }
    var euDei by rememberSaveable { mutableStateOf<String?>(null) }
    val fechar = { esperandoPar = false }
    BackHandler(onBack = fechar)
    if (!batizando) EncontroConteudo(s) { batizando = true }
    else BatizadoConteudo(
        nome = euDei ?: filhote?.nome?.takeIf { it != SEM_NOME },
        quemDeu = s.outroNome.takeIf { euDei == null },
        escrito = escrito,
        ocupado = tarefa.ocupada,
        erro = tarefa.erro,
        aoEscrever = { escrito = it; tarefa.erro = null },
        aoSalvar = {
            tarefa.fazer({ if (it == "nome-invalido") "Só letras e números." else null }) {
                CuidadorDaNuvem.batizar(escrito)
                euDei = escrito.trim()
                Sons.tocar(Som.PREMIO)
            }
        },
        aoFechar = fechar,
    )
}

/** A roda creme em que ele aparece sobre as duas cores. */
@Composable
private fun Roda(animacao: Animacao, modifier: Modifier = Modifier) = BoxWithConstraints(modifier, Alignment.Center) {
    val lado = min(min(maxWidth, maxHeight), 290.dp)
    var vez by remember { mutableIntStateOf(0) }
    Box(Modifier.size(lado).clip(CircleShape).background(Creme).granulado(), Alignment.Center) {
        FilhoteAnimado(animacao, Modifier.size(lado * .88f), vez = vez) { vez++ }
    }
}

@Composable
fun EncontroConteudo(s: Sessao.Juntos, aoSeguir: () -> Unit) {
    RelogioClaro()
    val chegada = remember { Animatable(0f) }
    LaunchedEffect(Unit) { Sons.tocar(Som.NIVEL) }
    LaunchedEffect(Unit) { chegada.animateTo(1f, spring(dampingRatio = .55f, stiffness = 120f)) }
    // O azul vem da esquerda, como na metade de cima da entrada.
    val azulSouEu = s.minhaCor == Paleta.AZUL
    val esquerda = if (azulSouEu) s.meuNome else s.outroNome
    val direita = if (azulSouEu) s.outroNome else s.meuNome

    Box(Modifier.fillMaxSize().duasMetades().pointerInput(Unit) { detectTapGestures {} }, Alignment.Center) {
        Column(
            Modifier.fillMaxWidth().safeDrawingPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                @Composable
                fun Cara(nome: String, cor: Paleta, lado: Float) = Box(
                    Modifier.graphicsLayer { translationX = (1 - chegada.value) * lado * 200.dp.toPx() }
                        .size(100.dp).clip(CircleShape).background(cor.forte.face).border(5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Text(nome.take(1).uppercase(), style = MaterialTheme.typography.displayLarge, color = Color.White) }
                Cara(esquerda, Paleta.AZUL, -1f)
                Image(painterResource(R.drawable.obj_coracao), null, Modifier.padding(horizontal = 8.dp).size(72.dp))
                Cara(direita, Paleta.ROXO, 1f)
            }
            Text("$esquerda e $direita", style = MaterialTheme.typography.displaySmall, color = Color.White, textAlign = TextAlign.Center)
            Roda(Animacao.PULO, Modifier.weight(1f, fill = false))
            BotaoGordo("Oba!", aoSeguir, Modifier.padding(top = 12.dp).widthIn(min = 200.dp), Mel)
        }
        Confete(Modifier.fillMaxSize())
    }
}

/** [nome] é o que ele já ganhou, e [quemDeu], a outra pessoa quando foi ela. Sem nome, é a vez de escolher. */
@Composable
fun BatizadoConteudo(
    nome: String?,
    quemDeu: String?,
    escrito: String,
    ocupado: Boolean,
    erro: String?,
    aoEscrever: (String) -> Unit,
    aoSalvar: () -> Unit,
    aoFechar: () -> Unit,
) {
    RelogioClaro()
    Box(Modifier.fillMaxSize().duasMetades().pointerInput(Unit) { detectTapGestures {} }) {
        AnimatedContent(nome, label = "batizado") { dele ->
            Column(
                Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            ) {
                if (dele == null) {
                    Text("Como ele vai se chamar?", style = MaterialTheme.typography.displaySmall, color = Color.White, textAlign = TextAlign.Center)
                    Roda(Animacao.FELIZ, Modifier.weight(1f, fill = false))
                    Cartao(Modifier.fillMaxWidth(), corDoTexto = paleta.tinta) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            NomeDoFilhote(escrito, aoEscrever, ocupado, erro, aoSalvar)
                        }
                    }
                    BotaoTexto("Depois", aoFechar, cor = Color.White)
                } else {
                    if (quemDeu != null) Text("$quemDeu escolheu", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Text(dele, style = MaterialTheme.typography.displayLarge, color = Color.White, textAlign = TextAlign.Center)
                    Roda(Animacao.PULO, Modifier.weight(1f, fill = false))
                    BotaoGordo("Oba!", aoFechar, Modifier.padding(top = 12.dp).widthIn(min = 200.dp), Mel)
                }
            }
        }
        if (nome != null) Confete(Modifier.fillMaxSize())
    }
}
