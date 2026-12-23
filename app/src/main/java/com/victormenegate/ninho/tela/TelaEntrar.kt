package com.victormenegate.ninho.tela

import android.util.Log
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.victormenegate.ninho.BuildConfig
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.granulado
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun TelaEntrar() {
    val tela = LocalActivity.current
    // Fundo escuro: os ícones da barra de status precisam ficar claros só aqui.
    DisposableEffect(tela) {
        val barra = tela?.window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        barra?.isAppearanceLightStatusBars = false
        onDispose { barra?.isAppearanceLightStatusBars = true }
    }
    val escopo = rememberCoroutineScope()
    var ocupado by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }

    fun tentar(acao: suspend () -> Unit) = escopo.launch {
        ocupado = true
        erro = null
        try {
            acao()
        } catch (e: CancellationException) {
            throw e
        } catch (_: GetCredentialCancellationException) {
        } catch (e: Exception) {
            Log.w("TelaEntrar", "entrando", e)
            erro = "Não deu para entrar. Veja a internet."
        } finally {
            ocupado = false
        }
    }

    EntrarConteudo(
        ocupado, erro, BuildConfig.EMULADOR,
        aoEntrar = { tela?.let { tentar { Nuvem.entrar(it) } } },
        aoEntrarDeTeste = { nome -> tentar { Nuvem.entrarDeTeste(nome) } },
    )
}

@Composable
fun EntrarConteudo(
    ocupado: Boolean,
    erro: String?,
    deTeste: Boolean,
    aoEntrar: () -> Unit,
    aoEntrarDeTeste: (String) -> Unit,
) = Box(Modifier.fillMaxSize().duasMetades()) {
    BoxWithConstraints(Modifier.fillMaxSize(), Alignment.Center) {
        // O ninho no meio, em cima da emenda das duas cores.
        val roda = min(maxWidth * .76f, maxHeight * .4f)
        Box(Modifier.size(roda).clip(CircleShape).background(Creme).granulado(), Alignment.Center) {
            var vez by remember { mutableIntStateOf(0) }
            FilhoteAnimado(Animacao.FELIZ, Modifier.size(roda * .88f), vez = vez) { vez++ }
        }
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "Ninho",
            Modifier.padding(top = 36.dp),
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 92.sp, lineHeight = 96.sp),
            color = Color.White,
        )
        Text("Só de vocês dois", style = MaterialTheme.typography.titleMedium, color = Color.White)
        Box(Modifier.weight(1f))
        erro?.let { Text(it, Modifier.padding(bottom = 12.dp), color = Color.White, textAlign = TextAlign.Center) }
        if (deTeste) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (nome in listOf("Ana", "Beto")) {
                    BotaoGordo("Sou $nome", { aoEntrarDeTeste(nome) }, Modifier.weight(1f), Mel, ligado = !ocupado)
                }
            }
        } else {
            BotaoGordo(if (ocupado) "Entrando…" else "Entrar com Google", aoEntrar, Modifier.fillMaxWidth(), Mel, ligado = !ocupado)
        }
    }
}

/** Azul em cima, roxo embaixo, encontrando numa onda: as duas cores do casal. */
internal fun Modifier.duasMetades(): Modifier = drawBehind {
    val w = size.width
    val h = size.height
    drawRect(Paleta.AZUL.forte.face)
    drawPath(
        Path().apply {
            moveTo(0f, h * .55f)
            cubicTo(w * .34f, h * .43f, w * .66f, h * .57f, w, h * .45f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        },
        Paleta.ROXO.forte.face,
    )
}.granulado()
