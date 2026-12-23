package com.victormenegate.ninho.desenho

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.ajustes.lembrarAparelho
import com.victormenegate.ninho.aviso.receber
import com.victormenegate.ninho.nuvem.DesenhoGuardado
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.Cabecalho
import com.victormenegate.ninho.tela.pecas.Cartao
import com.victormenegate.ninho.tela.pecas.Vazio

@Composable
fun TelaDesenhos(s: Sessao.Juntos, nav: Navegador) {
    val contexto = LocalContext.current
    val fluxo = remember(s.casalId) { Nuvem.recentes(s) }
    val recentes by fluxo.collectAsStateWithLifecycle(null)
    val doOutro = recentes?.firstOrNull { it.autor == s.outroUid }

    // Com o app aberto o widget também acompanha, mesmo que o push demore.
    LaunchedEffect(doOutro?.id) { if (doOutro != null) receber(contexto) }

    val aparelho = lembrarAparelho()
    DesenhosConteudo(
        s = s,
        desenhos = recentes,
        semWidget = aparelho.semWidget,
        podeAtrasar = aparelho.podeAtrasar,
        aoVoltar = nav::voltar,
        aoDesenhar = { nav.abrir(Rota.DESENHAR) },
        aoPorWidget = aparelho::porWidget,
        aoLiberar = { aparelho.liberarBateria() },
        aoApagar = { Nuvem.semEsperar("apagando desenho", Nuvem.noCasal(s, "desenhos").document(it.id).delete()) },
    )
}

/** [desenhos] vem do mais novo para o mais velho; `null` enquanto carrega. */
@Composable
fun DesenhosConteudo(
    s: Sessao.Juntos,
    desenhos: List<DesenhoGuardado>?,
    semWidget: Boolean,
    podeAtrasar: Boolean,
    aoVoltar: () -> Unit,
    aoDesenhar: () -> Unit,
    aoPorWidget: () -> Unit,
    aoLiberar: () -> Unit,
    aoApagar: (DesenhoGuardado) -> Unit,
    agora: Long = System.currentTimeMillis(),
    abertoNoInicio: String? = null,
) {
    var aberto by rememberSaveable { mutableStateOf(abertoNoInicio) }
    // O último que chegou ganha a parede inteira.
    val destaque = desenhos?.firstOrNull { it.autor == s.outroUid }
    val resto = desenhos.orEmpty().filter { it.id != destaque?.id }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Cabecalho("Desenhos", Modifier.padding(horizontal = 16.dp), aoVoltar)
            LazyVerticalGrid(
                GridCells.Fixed(2),
                Modifier.weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                if (semWidget) item(span = { GridItemSpan(maxLineSpan) }) {
                    Dica(R.drawable.obj_moldura, "Na tela inicial", "Pôr widget", aoPorWidget)
                }
                if (podeAtrasar) item(span = { GridItemSpan(maxLineSpan) }) {
                    Dica(R.drawable.obj_sol, "Chegar na hora", "Liberar", aoLiberar)
                }
                if (desenhos != null && desenhos.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                    Vazio(R.drawable.obj_lapis, "Parede vazia", texto = "Cole o primeiro.")
                }
                if (destaque != null) item(span = { GridItemSpan(maxLineSpan) }) {
                    Foto(s, destaque, -1.5f, Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) { aberto = destaque.id }
                }
                itemsIndexed(resto, key = { _, d -> d.id }) { i, d ->
                    Foto(s, d, INCLINACOES[i % INCLINACOES.size]) { aberto = d.id }
                }
            }
            BotaoGordo(
                "Desenhar pra ${s.outroNome}",
                aoDesenhar,
                Modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp).fillMaxWidth(),
                Mel,
                R.drawable.obj_lapis,
            )
        }
        desenhos?.firstOrNull { it.id == aberto }?.let { d ->
            Grande(s, d, agora, aoFechar = { aberto = null }) {
                aoApagar(d)
                aberto = null
            }
        }
    }
}

private val INCLINACOES = listOf(2.5f, -2f, -3f, 1.5f)

private fun autor(s: Sessao.Juntos, d: DesenhoGuardado) = if (d.autor == s.uid) "Você" else s.outroNome

/** Foto colada com fita: a borda é a cor de quem fez. */
@Composable
private fun Foto(s: Sessao.Juntos, d: DesenhoGuardado, giro: Float, modifier: Modifier = Modifier, aoTocar: (() -> Unit)? = null) =
    Box(modifier.rotate(giro), Alignment.TopCenter) {
        val cor = s.corDe(d.autor).forte.face
        val forma = RoundedCornerShape(18.dp)
        Column(
            Modifier.shadow(5.dp, forma).clip(forma).background(cor)
                .then(if (aoTocar != null) Modifier.clickable(role = Role.Button, onClick = aoTocar) else Modifier)
                .semantics(mergeDescendants = true) { contentDescription = "Desenho de ${autor(s, d)}" }
                .padding(start = 7.dp, end = 7.dp, top = 7.dp, bottom = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Folha(d.desenho, Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)))
            Text(autor(s, d), color = Color.White, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.offset(y = (-9).dp).size(56.dp, 20.dp).rotate(-giro * 2).background(Mel.face.copy(alpha = .85f)))
    }

@Composable
private fun Grande(s: Sessao.Juntos, d: DesenhoGuardado, agora: Long, aoFechar: () -> Unit, aoApagar: () -> Unit) {
    var confirmando by remember(d.id) { mutableStateOf(false) }
    BackHandler(onBack = aoFechar)
    Box(
        Modifier.fillMaxSize().background(paleta.tinta.copy(alpha = .9f))
            .pointerInput(Unit) { detectTapGestures { aoFechar() } },
    ) {
        Column(
            Modifier.align(Alignment.Center).safeDrawingPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val quando = if (agora - d.em < DateUtils.MINUTE_IN_MILLIS) "agora"
            else DateUtils.getRelativeTimeSpanString(d.em, agora, DateUtils.MINUTE_IN_MILLIS).toString().replaceFirstChar { it.lowercase() }
            Foto(s, d, 0f, Modifier.weight(1f, fill = false))
            Text(
                "${autor(s, d)}, $quando",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            if (confirmando) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BotaoGordo("Ficar", { confirmando = false }, Modifier.weight(1f))
                    BotaoGordo("Apagar", aoApagar, Modifier.weight(1f), Coral, R.drawable.ic_lixo)
                }
            } else if (d.autor == s.uid) {
                BotaoTexto("Apagar", { confirmando = true }, cor = Color.White)
            }
        }
        BotaoRedondo(R.drawable.ic_fechar, "Fechar", aoFechar, Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(16.dp))
    }
}

@Composable
private fun Dica(figura: Int, texto: String, acao: String, aoTocar: () -> Unit) = Cartao(Modifier.fillMaxWidth(), recuo = 10.dp) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Image(painterResource(figura), null, Modifier.size(40.dp))
        Text(texto, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 2)
        BotaoGordo(acao, aoTocar, Modifier.height(56.dp))
    }
}
