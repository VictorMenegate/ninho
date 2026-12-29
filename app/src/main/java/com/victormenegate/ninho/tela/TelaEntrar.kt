package com.victormenegate.ninho.tela

import android.util.Log
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.victormenegate.ninho.BuildConfig
import com.victormenegate.ninho.ajustes.PRIVACIDADE
import com.victormenegate.ninho.ajustes.TERMOS
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.Campo
import com.victormenegate.ninho.tela.pecas.FolhaDeBaixo
import com.victormenegate.ninho.tela.pecas.RelogioClaro
import com.victormenegate.ninho.tela.pecas.granulado
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Menor que isto, no espaço que sobrou, ele vira uma mancha: melhor não aparecer. */
internal val PEQUENO_DEMAIS = 80.dp

@Composable
fun TelaEntrar() {
    RelogioClaro()
    val tela = LocalActivity.current
    val escopo = rememberCoroutineScope()
    var ocupado by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var comSenha by rememberSaveable { mutableStateOf(false) }
    // Quem saiu no meio da espera pode entrar agora em outra conta, que já tem par.
    LaunchedEffect(Unit) { esperandoPar = false }

    fun tentar(acao: suspend () -> Unit) = escopo.launch {
        ocupado = true
        erro = null
        try {
            acao()
        } catch (e: CancellationException) {
            throw e
        } catch (_: GetCredentialCancellationException) {
        } catch (_: NoCredentialException) {
            erro = "Ponha uma conta do Google neste celular."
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
        aoSegurar = { comSenha = true },
    )
    if (comSenha) FolhaDeBaixo({ comSenha = false; erro = null }, "Entrar com senha") {
        ComSenha(ocupado, erro) { email, senha -> tentar { Nuvem.entrarComSenha(email, senha) } }
    }
}

@Composable
fun EntrarConteudo(
    ocupado: Boolean,
    erro: String?,
    deTeste: Boolean,
    aoEntrar: () -> Unit,
    aoEntrarDeTeste: (String) -> Unit,
    /** Segurar o nome do app abre a entrada de quem revisa o app para a loja, que não tem conta do Google. */
    aoSegurar: () -> Unit,
) = Column(
    Modifier.fillMaxSize().duasMetades().safeDrawingPadding().padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    Text(
        "Ninho",
        Modifier.padding(top = 24.dp).pointerInput(Unit) { detectTapGestures(onLongPress = { aoSegurar() }) },
        style = MaterialTheme.typography.displayLarge.copy(fontSize = 92.sp, lineHeight = 96.sp),
        color = Color.White,
    )
    Text("Só de vocês dois", style = MaterialTheme.typography.titleMedium, color = Color.White)
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(vertical = 20.dp), Alignment.Center) {
        val roda = min(maxWidth * .9f, maxHeight)
        if (roda >= PEQUENO_DEMAIS) Box(Modifier.size(roda).clip(CircleShape).background(Creme).granulado(), Alignment.Center) {
            var vez by remember { mutableIntStateOf(0) }
            FilhoteAnimado(Animacao.FELIZ, Modifier.size(roda * .88f), vez = vez) { vez++ }
        }
    }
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
    Combinado(Modifier.padding(top = 14.dp))
}

@Composable
private fun Combinado(modifier: Modifier) {
    val sublinhado = TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline))
    Text(
        buildAnnotatedString {
            append("Só para maiores de 18. Ao entrar, você aceita os ")
            withLink(LinkAnnotation.Url(TERMOS, sublinhado)) { append("Termos") }
            append(" e a ")
            withLink(LinkAnnotation.Url(PRIVACIDADE, sublinhado)) { append("Privacidade") }
            append(".")
        },
        modifier,
        color = Color.White,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
    )
}

@Composable
fun ColumnScope.ComSenha(ocupado: Boolean, erro: String?, aoEntrar: (email: String, senha: String) -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    var senha by remember { mutableStateOf("") }
    val pronto = email.isNotBlank() && senha.isNotEmpty() && !ocupado
    Campo(email, { email = it }, "E-mail", teclado = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next))
    Campo(
        senha, { senha = it }, "Senha",
        teclado = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        aoConfirmar = { if (pronto) aoEntrar(email.trim(), senha) },
    )
    if (erro != null) Text(erro, Modifier.align(Alignment.CenterHorizontally), color = MaterialTheme.colorScheme.error)
    BotaoGordo(if (ocupado) "Entrando…" else "Entrar", { aoEntrar(email.trim(), senha) }, Modifier.fillMaxWidth(), ligado = pronto)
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
