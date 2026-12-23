package com.victormenegate.ninho.filhote.casa

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.Cartao

/** O bilhete aberto, na cor de quem escreveu. */
@Composable
fun CartaoDoRecado(texto: String, de: String, cor: Paleta, aoResponder: () -> Unit, aoFechar: () -> Unit) {
    val abre = remember { Animatable(0f) }
    LaunchedEffect(Unit) { abre.animateTo(1f, spring(dampingRatio = .55f, stiffness = 380f)) }
    BackHandler(onBack = aoFechar)
    Box(
        Modifier.fillMaxSize().background(Noite.copy(alpha = .62f)).pointerInput(aoFechar) { detectTapGestures { aoFechar() } },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.padding(horizontal = 28.dp).pointerInput(Unit) { detectTapGestures {} }.graphicsLayer {
                val e = .9f + .1f * abre.value
                scaleX = e; scaleY = e
                translationY = (1 - abre.value) * 40.dp.toPx()
            },
            contentAlignment = Alignment.TopCenter,
        ) {
            Cartao(Modifier.padding(top = 62.dp).fillMaxWidth(), cor = cor.fundo, quina = cor.forte.face, recuo = 20.dp) {
                Column(Modifier.fillMaxWidth().padding(top = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("De $de", style = MaterialTheme.typography.labelLarge, color = cor.forte.quina, maxLines = 1)
                    Text(
                        texto,
                        Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()).padding(top = 6.dp, bottom = 20.dp),
                        style = if (texto.length <= 70) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                        color = cor.tinta, textAlign = TextAlign.Center,
                    )
                    BotaoGordo("Responder", aoResponder, Modifier.fillMaxWidth(), icone = R.drawable.obj_lapis)
                    BotaoTexto("Fechar", aoFechar, cor = cor.tintaFraca)
                }
            }
            Image(
                painterResource(R.drawable.obj_envelope), null,
                Modifier.size(124.dp).graphicsLayer { rotationZ = -8f * abre.value },
            )
        }
    }
}
