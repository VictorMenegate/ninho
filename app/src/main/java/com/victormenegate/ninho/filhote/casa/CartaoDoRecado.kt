package com.victormenegate.ninho.filhote.casa

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.victormenegate.ninho.R
import com.victormenegate.ninho.foto.ALTURA
import com.victormenegate.ninho.foto.LARGURA
import com.victormenegate.ninho.foto.Polaroide
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.recados.Recado
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.Cartao
import com.victormenegate.ninho.tela.pecas.RelogioClaro
import com.victormenegate.ninho.tela.pecas.pintura

/** O bilhete aberto, na cor de quem mandou. [coberto] é o quanto do fundo fica atrás de outra coisa, embaixo. */
@Composable
fun CartaoDoRecado(s: Sessao.Juntos, recado: Recado, aoResponder: () -> Unit, aoFechar: () -> Unit, coberto: Dp = 0.dp) {
    val meu = recado.autor == s.uid
    val cor = s.corDe(recado.autor)
    val texto = recado.texto
    val abre = remember { Animatable(0f) }
    LaunchedEffect(Unit) { abre.animateTo(1f, spring(dampingRatio = .55f, stiffness = 380f)) }
    BackHandler(onBack = aoFechar)
    RelogioClaro()
    BoxWithConstraints(
        Modifier.fillMaxSize().semantics { paneTitle = "Recado" }.background(Noite.copy(alpha = .62f)).pointerInput(aoFechar) { detectTapGestures { aoFechar() } }
            .systemBarsPadding().padding(bottom = coberto),
        contentAlignment = Alignment.Center,
    ) {
        // Em tela baixa a foto encolhe, para os botões caberem junto.
        val largura = min(216.dp, (maxHeight - 330.dp) * LARGURA / ALTURA).coerceAtLeast(120.dp)
        Box(
            Modifier.padding(horizontal = 28.dp).graphicsLayer {
                val e = .9f + .1f * abre.value
                scaleX = e; scaleY = e
                translationY = (1 - abre.value) * 40.dp.toPx()
            }.verticalScroll(rememberScrollState()).pointerInput(Unit) { detectTapGestures {} },
            contentAlignment = Alignment.TopCenter,
        ) {
            Cartao(Modifier.padding(top = 62.dp).fillMaxWidth(), cor = cor.fundo, quina = cor.forte.face, recuo = 20.dp) {
                Column(Modifier.fillMaxWidth().padding(top = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (meu) "Para ${s.outroNome}" else "De ${s.outroNome}", style = MaterialTheme.typography.labelLarge, color = cor.forte.quina, maxLines = 1)
                    recado.foto?.let { Polaroide(it, largura, Modifier.padding(top = 10.dp, bottom = 22.dp).graphicsLayer { rotationZ = -2f }) }
                    if (texto.isNotEmpty()) Text(
                        texto,
                        Modifier.padding(top = 6.dp, bottom = 20.dp),
                        style = if (texto.length <= 70) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                        color = cor.tinta, textAlign = TextAlign.Center,
                    )
                    if (!meu) BotaoGordo("Responder", aoResponder, Modifier.fillMaxWidth(), icone = R.drawable.obj_lapis)
                    BotaoTexto("Fechar", aoFechar, cor = cor.tintaFraca)
                }
            }
            Image(
                pintura(R.drawable.obj_envelope), null,
                Modifier.size(124.dp).graphicsLayer { rotationZ = -8f * abre.value },
            )
        }
    }
}
