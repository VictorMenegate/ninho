package com.victormenegate.ninho.desenho

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAToa
import com.victormenegate.ninho.filhote.arte.chamarOlhar
import com.victormenegate.ninho.filhote.arte.donoDoOlhar
import com.victormenegate.ninho.filhote.arte.lembrarOlhar
import com.victormenegate.ninho.filhote.filhoteAoVivo
import com.victormenegate.ninho.mandar.LARGA
import com.victormenegate.ninho.mandar.TopoDeMandar
import com.victormenegate.ninho.nuvem.DesenhoGuardado
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.aoVivo
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.Tecla
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

private val Tinta = Color(0xFF24304D)
private val PAPEIS = listOf(
    "branco" to Color.White, "creme" to Color(0xFFFFF1D2), "rosa" to Color(0xFFFFD9DC),
    "azul" to Color(0xFFCFE8F5), "lilás" to Color(0xFFE9DCFF), "noite" to Color(0xFF1B2A41),
)

/** Além destas, a cor de cada um dos dois. */
private val CANETAS = listOf(
    "rosa" to Color(0xFFFF7FAE), "coral" to Color(0xFFF0574A), "mel" to Color(0xFFFFC145),
    "verde" to Color(0xFF3FA35B), "céu" to Color(0xFF4DBDF0), "marrom" to Color(0xFF9A5B33), "tinta" to Tinta, "branca" to Color.White,
)
private val PONTAS = listOf("fina" to 8, "média" to 20, "grossa" to 48)

/** Um por conta: quem entra depois no mesmo celular não acha a folha de quem saiu. */
@Composable
internal fun rascunhoDe(uid: String): Pair<Rascunho, File> {
    val arquivo = Rascunho.arquivo(LocalContext.current, uid)
    val r = viewModel<Rascunho>(key = uid)
    LifecycleStartEffect(r) {
        r.abrir(arquivo)
        onStopOrDispose { r.guardar(arquivo) }
    }
    return r to arquivo
}

@Composable
fun TelaDesenhar(s: Sessao.Juntos, nav: Navegador) {
    val (r, arquivo) = rascunhoDe(s.uid)
    val ultimo by aoVivo(s, "ultimo", emptyList()) { Nuvem.recentes(s, quantos = 1) }
    val filhote by filhoteAoVivo(s)
    var chegou by remember { mutableStateOf(false) }
    DesenharConteudo(
        r = r,
        s = s,
        ultimo = ultimo.firstOrNull(),
        vestindo = filhote?.vestindo.orEmpty(),
        chegou = chegou,
        trocar = nav::trocar,
        aoVoltar = nav::voltar,
        aoVerDesenhos = { nav.abrir(Rota.DESENHOS) },
        aoMandar = {
            chegou = false
            Nuvem.enviar(s, it).addOnSuccessListener { chegou = true }
            // A cópia sai já: reaberta depois de um app encerrado, mandaria de novo.
            r.guardar(arquivo)
        },
    )
}

@Composable
fun DesenharConteudo(
    r: Rascunho,
    s: Sessao.Juntos,
    ultimo: DesenhoGuardado?,
    vestindo: Map<Lugar, String>,
    /** O servidor já tem o que saiu por [aoMandar]. */
    chegou: Boolean,
    aoVoltar: () -> Unit,
    aoVerDesenhos: () -> Unit,
    aoMandar: (Desenho) -> Unit,
    trocar: (Rota) -> Unit = {},
) {
    var indo by remember { mutableStateOf<Desenho?>(null) }
    AnimatedContent(indo, transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(160)) }, label = "mandar") { desenho ->
        if (desenho == null) {
            Prancheta(r, s, ultimo, vestindo, trocar, aoVoltar, aoVerDesenhos) {
                val pronto = Desenho(r.papel, r.tracos.toList())
                if (pronto.tracos.paraTexto().length > MAX_TEXTO) {
                    r.erro = "Grande demais. Desfaça um pouco."
                } else {
                    // Sai já, com a folha limpa: voltar no meio da entrega não pode mandar duas vezes.
                    r.recomecar()
                    aoMandar(pronto)
                    indo = pronto
                }
            }
        } else {
            EntregaDoDesenho(desenho, s, vestindo, chegou, aoDesenharOutro = { indo = null }, aoSair = aoVoltar)
        }
    }
}

@Composable
private fun Prancheta(
    r: Rascunho,
    s: Sessao.Juntos,
    ultimo: DesenhoGuardado?,
    vestindo: Map<Lugar, String>,
    trocar: (Rota) -> Unit,
    aoVoltar: () -> Unit,
    aoVerDesenhos: () -> Unit,
    aoMandar: () -> Unit,
) {
    val minha = paleta.forte.face.toArgb()
    val olhar = lembrarOlhar()
    var escolhendoPapel by remember { mutableStateOf(false) }

    // Risco que começa na beirada parece o gesto de voltar. Ligado desde que o dedo encosta, porque o
    // Android escolhe quem atende a volta antes de avisar que tomou o toque.
    var dedoNaFolha by remember { mutableStateOf(false) }
    BackHandler(dedoNaFolha) { dedoNaFolha = false }

    Column(Modifier.fillMaxSize().chamarOlhar(olhar).safeDrawingPadding()) {
        TopoDeMandar(Rota.DESENHAR, trocar, aoVoltar)
        BoxWithConstraints(Modifier.weight(1f).padding(start = 12.dp, end = 12.dp, bottom = 6.dp)) {
            // Numa janela mais larga que alta os botões vão para o lado: embaixo deles não sobraria folha.
            val deitada = maxWidth > maxHeight * LARGA
            // A linha dele, o botão e os vãos somam 158. O que a folha quadrada não usa engorda os botões, até sobrar para ele.
            val sobra = maxHeight - (if (deitada) 0.dp else maxWidth) - 158.dp
            val folgada = sobra >= if (deitada) 192.dp else 160.dp
            val linha = if (folgada) (sobra / 4).coerceIn(48.dp, 70.dp) else 58.dp
            val dele = if (deitada) 96.dp else 82.dp + (sobra - linha * if (folgada) 4 else 2).coerceIn(0.dp, 60.dp)

            val alto = @Composable {
                Row(
                    Modifier.fillMaxWidth().height(56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (ultimo == null) BotaoRedondo(R.drawable.obj_moldura, "Nossos desenhos", aoVerDesenhos)
                    else Miniatura(ultimo.desenho, s.corDe(ultimo.autor), aoVerDesenhos)
                    Box(Modifier.weight(1f))
                    BotaoRedondo(R.drawable.ic_desfazer, "Desfazer", r::desfazer, ligado = r.podeDesfazer)
                    BotaoRedondo(R.drawable.ic_lixo, "Limpar", r::limpar, ligado = r.tracos.isNotEmpty())
                }
            }
            val folha = @Composable { modifier: Modifier ->
                BoxWithConstraints(modifier, contentAlignment = Alignment.BottomCenter) {
                    Box(Modifier.size(min(maxWidth, maxHeight)), Alignment.Center) {
                        FolhaViva(
                            r,
                            Modifier.shadow(6.dp, MaterialTheme.shapes.large).clip(MaterialTheme.shapes.large)
                                .semantics { contentDescription = "Folha de desenho" }
                                .systemGestureExclusion()
                                .pointerInput(minha) { riscar(r, minha) { dedoNaFolha = it } },
                        )
                        if (r.tracos.isEmpty() && r.naMao.isEmpty()) Text(
                            "Desenhe aqui",
                            style = MaterialTheme.typography.headlineSmall,
                            color = (if (Color(r.papel).luminance() > .5f) Tinta else Color.White).copy(alpha = .3f),
                        )
                        // Ele assiste sentado na beirada da folha. A camada própria poupa a folha de ser repintada com ele.
                        FilhoteAToa(
                            Modifier.align(Alignment.TopCenter).offset(y = 5.dp - dele * CHAO).requiredSize(dele).donoDoOlhar(olhar).graphicsLayer {},
                            vestindo,
                            atento = { dedoNaFolha },
                            olhar = { olhar.onde },
                        )
                    }
                }
            }
            val embaixo = @Composable {
                Cores(r, s, minha, escolhendoPapel, folgada, linha) { escolhendoPapel = false }
                Ferramentas(r, Color(r.cor ?: minha), escolhendoPapel, folgada, linha) { escolhendoPapel = !escolhendoPapel }

                r.erro?.let { Text(it, Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center) }
                BotaoGordo(
                    "Mandar pra ${s.outroNome}", aoMandar, Modifier.fillMaxWidth(), Mel, R.drawable.ic_mandar,
                    ligado = r.tracos.isNotEmpty(),
                )
            }

            if (deitada) Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                folha(Modifier.weight(3f).fillMaxHeight().padding(top = dele * CHAO - 5.dp))
                Column(Modifier.weight(2f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Bottom)) {
                    alto()
                    embaixo()
                }
            } else Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                alto()
                folha(Modifier.weight(1f).fillMaxWidth())
                embaixo()
            }
        }
    }
}

@Composable
private fun Miniatura(desenho: Desenho, cor: Paleta, aoTocar: () -> Unit) = Folha(
    desenho,
    Modifier.size(52.dp).rotate(-6f).clip(RoundedCornerShape(12.dp))
        .clickable(role = Role.Button, onClick = aoTocar)
        .border(3.dp, cor.forte.face, RoundedCornerShape(12.dp))
        .semantics { contentDescription = "Nossos desenhos" },
)

/** Duas fileiras de potes de tinta ou, em tela baixa, uma que rola. Os papéis ocupam o mesmo lugar. */
@Composable
private fun Cores(
    r: Rascunho, s: Sessao.Juntos, minha: Int, escolhendoPapel: Boolean, folgada: Boolean, linha: Dp, aoEscolherPapel: () -> Unit,
) {
    if (escolhendoPapel) {
        Row(Modifier.fillMaxWidth().height(if (folgada) linha * 2 else linha), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((nome, cor) in PAPEIS) Tecla(
                { r.trocarPapel(cor.toArgb()); aoEscolherPapel() },
                Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = "Papel $nome"; selected = r.papel == cor.toArgb() },
                Tom(cor, if (r.papel == cor.toArgb()) paleta.forte.face else lerp(cor, Tinta, .25f)),
                RoundedCornerShape(16.dp),
            ) {}
        }
        return
    }
    val canetas = listOf("minha" to paleta.forte.face, "de ${s.outroNome}" to s.corDoOutro.forte.face) + CANETAS
    val pote = @Composable { (nome, cor): Pair<String, Color>, modifier: Modifier ->
        Pote("Cor $nome", !r.apagando && (r.cor ?: minha) == cor.toArgb(), cor, linha, modifier) { r.pegarCor(cor.toArgb().takeIf { it != minha }) }
    }
    if (folgada) Column {
        for (fileira in canetas.chunked(canetas.size / 2)) Row { for (c in fileira) pote(c, Modifier.weight(1f)) }
    } else Row(Modifier.horizontalScroll(rememberScrollState())) {
        for (c in canetas) pote(c, Modifier.width(linha))
    }
}

/** Uma tecla acesa por vez: ela diz o que o dedo vai fazer. */
@Composable
private fun Ferramentas(r: Rascunho, cor: Color, escolhendoPapel: Boolean, folgada: Boolean, linha: Dp, aoPapel: () -> Unit) {
    // Papel branco na tecla branca sumiria.
    val visivel = if (cor == Color.White) Tinta else cor
    val acesa = { esta: Boolean -> esta && !escolhendoPapel }
    val pegar = { ferramenta: () -> Unit -> { ferramenta(); if (escolhendoPapel) aoPapel() } }
    val riscar = @Composable { tecla: Modifier ->
        for ((nome, valor) in PONTAS) Ferramenta(
            "Ponta $nome", acesa(!r.apagando && r.carimbo == null && r.ponta == valor), pegar { r.pegarPonta(valor) }, tecla,
            // Carimbo e borracha usam o tamanho da última ponta.
            lembrada = r.ponta == valor,
        ) { Box(Modifier.size((10 + valor / 2f).dp).background(visivel, CircleShape)) }
        Ferramenta("Borracha", acesa(r.apagando), pegar(r::pegarBorracha), tecla) { IconeDaBorracha() }
        Ferramenta("Papel", escolhendoPapel, aoPapel, tecla) {
            val forma = RoundedCornerShape(topStart = 5.dp, topEnd = 12.dp, bottomEnd = 5.dp, bottomStart = 5.dp)
            Box(Modifier.size(28.dp, 33.dp).background(Color(r.papel), forma).border(2.5.dp, Tinta, forma))
        }
    }
    val carimbar = @Composable { tecla: Modifier ->
        for (c in Carimbo.entries) Ferramenta("Carimbo ${c.nome}", acesa(r.carimbo == c), pegar { r.pegarCarimbo(c) }, tecla) { Figurinha(c, visivel) }
    }
    if (folgada) Column {
        Row(Modifier.fillMaxWidth().height(linha)) { riscar(Modifier.weight(1f)) }
        Row(Modifier.fillMaxWidth().height(linha)) { carimbar(Modifier.weight(1f)) }
    } else Row(Modifier.horizontalScroll(rememberScrollState()).height(linha)) {
        riscar(Modifier.width(56.dp))
        carimbar(Modifier.width(56.dp))
    }
}

@Composable
private fun Pote(nome: String, escolhido: Boolean, cor: Color, altura: Dp, modifier: Modifier, aoTocar: () -> Unit) =
    BoxWithConstraints(modifier.height(altura), Alignment.Center) {
        val lado = min(maxWidth, altura) - 2.dp
        // O escolhido fica dentro de um anel; os outros enchem o lugar.
        val folga by animateDpAsState(if (escolhido) 6.dp else 3.dp, spring(dampingRatio = .45f, stiffness = 600f), label = "pote")
        Tecla(
            aoTocar,
            Modifier.size(lado).then(if (escolhido) Modifier.border(3.dp, paleta.tinta, CircleShape) else Modifier).padding(folga)
                .semantics { contentDescription = nome; selected = escolhido },
            Tom(cor, lerp(cor, Tinta, .28f)),
            CircleShape,
            altura = 4.dp,
        ) {}
    }

@Composable
private fun Ferramenta(
    nome: String, escolhida: Boolean, aoTocar: () -> Unit, modifier: Modifier, lembrada: Boolean = false, figura: @Composable () -> Unit,
) = Tecla(
    aoTocar,
    modifier.padding(3.dp).fillMaxHeight()
        .then(if (lembrada && !escolhida) Modifier.border(2.dp, paleta.forte.face, RoundedCornerShape(18.dp)) else Modifier)
        .semantics { contentDescription = nome; selected = escolhida },
    if (escolhida) Tom(paleta.macio, paleta.forte.face) else Papel,
    RoundedCornerShape(18.dp),
    altura = 5.dp,
) { figura() }

@Composable
private fun IconeDaBorracha() = Canvas(Modifier.size(34.dp)) {
    val canto = CornerRadius(size.width * .14f)
    rotate(-35f) {
        val topo = Offset(size.width * .08f, size.height * .28f)
        val tamanho = Size(size.width * .84f, size.height * .46f)
        drawRoundRect(Color(0xFFFF7FAE), topo, tamanho, canto)
        clipRect(left = size.width * .58f) { drawRoundRect(Color(0xFF3F8FD2), topo, tamanho, canto) }
    }
}

/** O ícone é o próprio carimbo: o que se vê é o que sai na folha. */
@Composable
private fun Figurinha(carimbo: Carimbo, cor: Color) {
    val pintor = remember { Pintor() }
    val tracos = remember(carimbo, cor) { carimbo.tracos(LADO / 2, LADO / 2, LADO / 2, cor.toArgb()) }
    Canvas(Modifier.size(36.dp)) { drawIntoCanvas { pintor.pintar(it.nativeCanvas, tracos, size.width) } }
}

/** [aoSegurar] diz se há um dedo na folha; fica ligado quando o sistema toma o gesto para si. */
private suspend fun PointerInputScope.riscar(r: Rascunho, minha: Int, aoSegurar: (Boolean) -> Unit) = awaitEachGesture {
    fun unidade(v: Float) = (v / size.width * LADO).roundToInt().coerceIn(0, LADO)

    val dedo = awaitFirstDown()
    dedo.consume()
    aoSegurar(true)
    val carimbo = r.carimbo
    val cor = if (r.apagando) borracha(r.papel) else r.cor ?: minha
    val ponta = if (r.apagando) (r.ponta * 2.5f).roundToInt() else r.ponta
    val pontos = mutableListOf(unidade(dedo.position.x), unidade(dedo.position.y))

    // O risco segue o dedo com uma folga pequena: o tremor da mão e os saltos da tela não aparecem nele.
    var liso = dedo.position
    fun juntar(p: Offset) {
        liso += (p - liso) * .45f
        val x = unidade(liso.x)
        val y = unidade(liso.y)
        // Tremida de menos de 3 milésimos não aparece e só engorda o desenho.
        if (abs(x - pontos[pontos.size - 2]) + abs(y - pontos.last()) < 3) return
        pontos += x
        pontos += y
    }

    /** Com a ponta debaixo do dedo, que o risco ainda não alcançou. */
    fun mostrar(p: Offset) {
        val x = unidade(p.x)
        val y = unidade(p.y)
        r.naMao = when {
            carimbo != null -> carimbo.tracos(x, y, 60 + r.ponta * 2, cor)
            x == pontos[pontos.size - 2] && y == pontos.last() -> listOf(Traco(cor, ponta, pontos.toList()))
            else -> listOf(Traco(cor, ponta, pontos + x + y))
        }
    }

    var tomado = false
    try {
        mostrar(dedo.position)
        while (true) {
            val toque = awaitPointerEvent().changes.firstOrNull { it.id == dedo.id }
            if (toque == null || !toque.pressed) {
                // O toque que o sistema tomou para si termina já consumido: não era um risco.
                tomado = toque?.isConsumed == true
                if (!tomado) r.soltar()
                break
            }
            toque.consume()
            // Desfazer ou limpar com o outro dedo encerra o gesto.
            if (r.naMao.isEmpty()) break
            toque.historical.forEach { juntar(it.position) }
            juntar(toque.position)
            mostrar(toque.position)
        }
    } finally {
        r.naMao = emptyList()
        if (!tomado) aoSegurar(false)
    }
}
