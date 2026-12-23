package com.victormenegate.ninho.tela

import android.content.Intent
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.nuvem.FalhaDeRegra
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.Cabecalho
import com.victormenegate.ninho.tela.pecas.Tecla
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Caminho { ESCOLHER, DIGITAR, MANDAR }

/** Quem passou por [TelaConectar] e ganhou um casal merece a [FestaDoEncontro]; quem já entra conectado, não. */
internal var esperandoPar by mutableStateOf(false)

@Composable
fun TelaConectar() {
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    var caminho by rememberSaveable { mutableStateOf(Caminho.ESCOLHER) }
    var meuCodigo by rememberSaveable { mutableStateOf<String?>(null) }
    var expiraEm by rememberSaveable { mutableLongStateOf(0L) }
    var digitado by rememberSaveable { mutableStateOf("") }
    var erro by remember { mutableStateOf<String?>(null) }
    var ocupado by remember { mutableStateOf(false) }
    var agora by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) { esperandoPar = true }
    LaunchedEffect(expiraEm) {
        agora = System.currentTimeMillis()
        while (agora < expiraEm) {
            delay(1_000)
            agora = System.currentTimeMillis()
        }
    }

    fun tentar(acao: suspend () -> Unit) = escopo.launch {
        ocupado = true
        erro = null
        try {
            acao()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FalhaDeRegra) {
            erro = when (e.motivo) {
                "proprio-codigo" -> "Esse código é o seu."
                "muitas-tentativas" -> "Muitas tentativas. Espere 1 hora."
                "ja-tem-casal" -> "Você já tem par."
                else -> "Código errado ou vencido."
            }
        } catch (e: Exception) {
            Log.w("TelaConectar", "convite", e)
            erro = "Sem internet. Tente de novo."
        } finally {
            ocupado = false
        }
    }

    fun gerar() {
        tentar {
            val c = Nuvem.criarConvite()
            meuCodigo = c.codigo
            expiraEm = c.expiraEm
        }
    }

    val codigo = meuCodigo?.takeIf { agora < expiraEm }
    BackHandler(caminho != Caminho.ESCOLHER) { caminho = Caminho.ESCOLHER; erro = null }
    ConectarConteudo(
        caminho = caminho,
        codigo = codigo,
        faltam = ((expiraEm - agora) / 1000).coerceAtLeast(0),
        digitado = digitado,
        ocupado = ocupado,
        erro = erro,
        aoEscolher = {
            caminho = it
            erro = null
            if (it == Caminho.MANDAR && codigo == null) gerar()
        },
        aoDigitar = { digitado = it.filter(Char::isDigit).take(6); erro = null },
        aoConectar = { if (digitado.length == 6 && !ocupado) tentar { Nuvem.aceitarConvite(digitado) } },
        aoGerar = ::gerar,
        aoCompartilhar = {
            val texto = Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, "Meu código no Ninho é $codigo. Vale por 10 minutos.")
            contexto.startActivity(Intent.createChooser(texto, null))
        },
        aoSair = {
            esperandoPar = false
            escopo.launch { Nuvem.sair(contexto) }
        },
    )
}

@Composable
fun ConectarConteudo(
    caminho: Caminho,
    codigo: String?,
    /** Segundos até o [codigo] vencer. */
    faltam: Long,
    digitado: String,
    ocupado: Boolean,
    erro: String?,
    aoEscolher: (Caminho) -> Unit,
    aoDigitar: (String) -> Unit,
    aoConectar: () -> Unit,
    aoGerar: () -> Unit,
    aoCompartilhar: () -> Unit,
    aoSair: () -> Unit,
) = Column(Modifier.fillMaxSize().safeDrawingPadding()) {
    val titulo = when (caminho) {
        Caminho.ESCOLHER -> "Juntar vocês"
        Caminho.DIGITAR -> "Digite o código"
        Caminho.MANDAR -> "Seu código"
    }
    Cabecalho(titulo, Modifier.padding(horizontal = 20.dp), if (caminho == Caminho.ESCOLHER) null else ({ aoEscolher(Caminho.ESCOLHER) }))

    val escolhendo = caminho == Caminho.ESCOLHER
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, if (escolhendo) Alignment.CenterVertically else Alignment.Top),
    ) {
        when (caminho) {
            Caminho.ESCOLHER -> {
                var vez by remember { mutableIntStateOf(0) }
                FilhoteAnimado(Animacao.FELIZ, Modifier.size(200.dp), vez = vez) { vez++ }
                // Na ordem em que o casal faz, e já na cor que cada um ganha: quem cria o código fica azul.
                Escolha("Criar código", R.drawable.obj_presente, Paleta.AZUL.forte) { aoEscolher(Caminho.MANDAR) }
                Escolha("Tenho um código", R.drawable.obj_envelope, Paleta.ROXO.forte) { aoEscolher(Caminho.DIGITAR) }
                BotaoTexto("Sair da conta", aoSair, cor = paleta.tintaFraca)
            }

            Caminho.DIGITAR -> {
                val foco = remember { FocusRequester() }
                LaunchedEffect(Unit) { foco.requestFocus() }
                BasicTextField(
                    digitado,
                    aoDigitar,
                    Modifier.fillMaxWidth().padding(top = 24.dp).focusRequester(foco).semantics { contentDescription = "Código de 6 dígitos" },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { aoConectar() }),
                    decorationBox = { Caixinhas(digitado, comCursor = true) },
                )
                Aviso(erro)
                BotaoGordo(if (ocupado) "Um instante…" else "Conectar", aoConectar, Modifier.fillMaxWidth(), ligado = digitado.length == 6 && !ocupado)
            }

            Caminho.MANDAR -> {
                Spacer(Modifier.size(8.dp))
                Caixinhas(codigo.orEmpty(), comCursor = false)
                Text(
                    when {
                        codigo != null -> "Vale por %d:%02d".format(faltam / 60, faltam % 60)
                        ocupado -> "Um instante…"
                        else -> "Código vencido"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = paleta.tintaFraca,
                )
                var vez by remember { mutableIntStateOf(0) }
                FilhoteAnimado(Animacao.SENTAR, Modifier.size(190.dp), vez = vez) { vez++ }
                Aviso(erro)
                if (codigo != null) BotaoGordo("Compartilhar", aoCompartilhar, Modifier.fillMaxWidth(), Mel, R.drawable.ic_mandar)
                else BotaoGordo("Novo código", aoGerar, Modifier.fillMaxWidth(), Mel, ligado = !ocupado)
            }
        }
    }
}

@Composable
private fun Escolha(texto: String, figura: Int, tom: Tom, aoTocar: () -> Unit) =
    Tecla(aoTocar, Modifier.fillMaxWidth(), tom, RoundedCornerShape(30.dp), altura = 8.dp) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 26.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Image(painterResource(figura), null, Modifier.size(60.dp))
            Text(texto, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
        }
    }

/** Seis caixas, em dois grupos de três: é assim que se dita um código. */
@Composable
private fun Caixinhas(texto: String, comCursor: Boolean) = Row(
    Modifier.fillMaxWidth().widthIn(max = 420.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
) {
    repeat(6) { i ->
        if (i == 3) Spacer(Modifier.size(6.dp))
        val aqui = comCursor && i == texto.length
        Box(
            Modifier.weight(1f).aspectRatio(.72f).clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .border(if (aqui) 4.dp else 2.dp, if (aqui) paleta.forte.face else paleta.macio, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                texto.getOrNull(i)?.toString().orEmpty(),
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 38.sp),
                color = paleta.tinta,
            )
        }
    }
}

@Composable
private fun Aviso(erro: String?) {
    if (erro != null) Text(erro, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
}
