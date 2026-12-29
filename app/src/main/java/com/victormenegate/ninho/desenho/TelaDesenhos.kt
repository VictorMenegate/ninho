package com.victormenegate.ninho.desenho

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.ajustes.Avisos
import com.victormenegate.ninho.ajustes.FolhaDaBateria
import com.victormenegate.ninho.ajustes.FolhaDosWidgets
import com.victormenegate.ninho.ajustes.WidgetDoApp
import com.victormenegate.ninho.ajustes.lembrarAparelho
import com.victormenegate.ninho.aviso.receber
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.casa.Confete
import com.victormenegate.ninho.nuvem.DesenhoGuardado
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.aoVivo
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.Cabecalho
import com.victormenegate.ninho.tela.pecas.Cartao
import com.victormenegate.ninho.tela.pecas.RelogioClaro
import com.victormenegate.ninho.tela.pecas.coberto
import com.victormenegate.ninho.tela.pecas.granulado
import com.victormenegate.ninho.tela.pecas.pintura

/** [chegou]: a pessoa veio pelo aviso, então o que chegou já aparece aberto. */
@Composable
fun TelaDesenhos(s: Sessao.Juntos, nav: Navegador, chegou: Boolean = false) {
    val contexto = LocalContext.current
    val recentes by aoVivo<List<DesenhoGuardado>?>(s, "recentes", null) { Nuvem.recentes(s) }
    val doOutro = recentes?.firstOrNull { it.autor == s.outroUid }

    // Com o app aberto o widget também acompanha, mesmo que o push demore.
    LaunchedEffect(doOutro?.id) { if (doOutro != null) receber(contexto) }

    val aparelho = lembrarAparelho()
    var pondoWidget by rememberSaveable { mutableStateOf(false) }
    if (pondoWidget) FolhaDosWidgets(aparelho) { pondoWidget = false }
    FolhaDaBateria(aparelho)
    DesenhosConteudo(
        s = s,
        desenhos = recentes,
        semWidget = WidgetDoApp.DESENHO !in aparelho.postos,
        avisos = aparelho.avisos,
        aoVoltar = nav::voltar,
        aoDesenhar = { nav.abrir(Rota.DESENHAR) },
        aoPorWidget = { pondoWidget = true },
        aoLigarAvisos = aparelho::ligarAvisos,
        aoApagar = { Nuvem.semEsperar("apagando desenho", Nuvem.noCasal(s, "desenhos").document(it.id).delete()) },
        chegou = chegou,
        vez = nav.vez,
    )
}

/** [desenhos] vem do mais novo para o mais velho; `null` enquanto carrega. */
@Composable
fun DesenhosConteudo(
    s: Sessao.Juntos,
    desenhos: List<DesenhoGuardado>?,
    semWidget: Boolean,
    avisos: Avisos,
    aoVoltar: () -> Unit,
    aoDesenhar: () -> Unit,
    aoPorWidget: () -> Unit,
    aoLigarAvisos: () -> Unit,
    aoApagar: (DesenhoGuardado) -> Unit,
    agora: Long = System.currentTimeMillis(),
    abertoNoInicio: String? = null,
    chegou: Boolean = false,
    vez: Int = 0,
) {
    var aberto by rememberSaveable { mutableStateOf(abertoNoInicio) }
    // O último que chegou ganha a parede inteira.
    val destaque = desenhos?.firstOrNull { it.autor == s.outroUid }
    val resto = desenhos.orEmpty().filter { it.id != destaque?.id }
    LaunchedEffect(destaque?.id, vez) { if (chegou && destaque != null) aberto = destaque.id }

    val grande = desenhos?.firstOrNull { it.id == aberto }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Numa tela aberta a folha não pode ocupar a largura toda: ela tem que caber na altura.
        val maior = maxHeight * .55f
        Column(Modifier.fillMaxSize().coberto(grande != null).statusBarsPadding()) {
            Cabecalho("Desenhos", Modifier.padding(horizontal = 16.dp), aoVoltar)
            LazyVerticalGrid(
                GridCells.Adaptive(130.dp),
                Modifier.weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                if (desenhos != null && desenhos.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        FilhoteAnimado(Animacao.FELIZ, Modifier.size(230.dp), segurando = "lapis")
                        Text("Parede vazia", style = MaterialTheme.typography.headlineSmall)
                        Text("Cole o primeiro.", color = paleta.tintaFraca)
                    }
                }
                if (destaque != null) item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth(), Alignment.TopCenter) {
                        Foto(s, destaque, -1.5f, Modifier.widthIn(max = maior).padding(horizontal = 8.dp, vertical = 4.dp)) { aberto = destaque.id }
                    }
                }
                // Depois do desenho que chegou: preparar o celular nunca vem antes dele.
                if (semWidget) item(span = { GridItemSpan(maxLineSpan) }) {
                    Dica(R.drawable.obj_moldura, "Na tela inicial", "Pôr", aoPorWidget)
                }
                if (avisos != Avisos.NA_HORA) item(span = { GridItemSpan(maxLineSpan) }) {
                    if (avisos == Avisos.DESLIGADOS) Dica(R.drawable.obj_envelope, "Avisos", "Ligar", aoLigarAvisos)
                    else Dica(R.drawable.obj_envelope, "Avisos mais rápidos", "Quero", aoLigarAvisos)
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
        grande?.let { d ->
            Grande(
                s, d, agora, festa = chegou && d.id == destaque?.id,
                aoFechar = { aberto = null },
                aoResponder = { aberto = null; aoDesenhar() },
                aoApagar = { aberto = null; aoApagar(d) },
            )
        }
    }
}

private val INCLINACOES = listOf(2.5f, -2f, -3f, 1.5f)

private fun autor(s: Sessao.Juntos, d: DesenhoGuardado) = if (d.autor == s.uid) "Você" else s.outroNome

/** Foto colada com fita: a borda é a cor de quem fez. */
@Composable
private fun Foto(
    s: Sessao.Juntos, d: DesenhoGuardado, giro: Float, modifier: Modifier = Modifier,
    /** Sobre um fundo da própria cor, a moldura é branca. */
    clara: Boolean = false,
    aoTocar: (() -> Unit)? = null,
) = Box(modifier.rotate(giro), Alignment.TopCenter) {
    val cor = s.corDe(d.autor).forte.face
    val forma = RoundedCornerShape(18.dp)
    Column(
        Modifier.shadow(5.dp, forma).clip(forma).background(if (clara) Color.White else cor)
            .then(if (aoTocar != null) Modifier.clickable(role = Role.Button, onClick = aoTocar) else Modifier)
            .semantics(mergeDescendants = true) { contentDescription = "Desenho de ${autor(s, d)}" }
            .padding(start = 7.dp, end = 7.dp, top = 7.dp, bottom = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Folha(d.desenho, Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)))
        Text(autor(s, d), color = if (clara) cor else Color.White, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    Box(Modifier.offset(y = (-9).dp).size(56.dp, 20.dp).rotate(-giro * 2).background(Mel.face.copy(alpha = .85f)))
}

/** Um desenho com a tela só para ele, na cor de quem fez. */
@Composable
private fun Grande(
    s: Sessao.Juntos, d: DesenhoGuardado, agora: Long, festa: Boolean, aoFechar: () -> Unit, aoResponder: () -> Unit, aoApagar: () -> Unit,
) {
    var confirmando by remember(d.id) { mutableStateOf(false) }
    RelogioClaro()
    BackHandler(onBack = aoFechar)
    Box(
        Modifier.fillMaxSize().background(s.corDe(d.autor).forte.face).granulado()
            .pointerInput(Unit) { detectTapGestures { aoFechar() } },
    ) {
        Column(
            Modifier.align(Alignment.Center).safeDrawingPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            val quando = if (agora - d.em < DateUtils.MINUTE_IN_MILLIS) "agora"
            else DateUtils.getRelativeTimeSpanString(d.em, agora, DateUtils.MINUTE_IN_MILLIS).toString().replaceFirstChar { it.lowercase() }
            // Chegando pelo aviso, ele vem junto, sentado na borda da folha. Em celular baixo a folha encolhe: inteira, e com o nome.
            BoxWithConstraints(Modifier.weight(1f, fill = false), Alignment.TopCenter) {
                val dele = if (festa) 118.dp else 0.dp
                Foto(s, d, -1.5f, Modifier.padding(top = dele).widthIn(max = maxHeight - dele - 28.dp), clara = true)
                if (festa) FilhoteAnimado(Animacao.FELIZ, Modifier.size(140.dp))
            }
            Text(quando, color = Color.White, style = MaterialTheme.typography.titleMedium)
            when {
                d.autor == s.outroUid ->
                    BotaoGordo("Responder", aoResponder, Modifier.widthIn(min = 220.dp), Mel, R.drawable.obj_lapis)
                confirmando -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BotaoGordo("Ficar", { confirmando = false }, Modifier.weight(1f), Papel)
                    BotaoGordo("Apagar", aoApagar, Modifier.weight(1f), Coral, R.drawable.ic_lixo)
                }
                else -> BotaoTexto("Apagar", { confirmando = true }, cor = Color.White)
            }
        }
        if (festa) Confete(Modifier.fillMaxSize())
        BotaoRedondo(R.drawable.ic_fechar, "Fechar", aoFechar, Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(16.dp))
    }
}

@Composable
private fun Dica(figura: Int, texto: String, acao: String, aoTocar: () -> Unit) = Cartao(Modifier.fillMaxWidth(), recuo = 10.dp) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Image(pintura(figura), null, Modifier.size(40.dp))
        Text(texto, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 2)
        BotaoGordo(acao, aoTocar, Modifier.height(56.dp))
    }
}
