package com.victormenegate.ninho.desenho

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.nuvem.DesenhoGuardado
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.Tecla
import kotlin.math.abs
import kotlin.math.roundToInt

private val Tinta = Color(0xFF24304D)
private val PAPEIS = listOf(
    "Branco" to Color.White, "Creme" to Color(0xFFFFF1D2), "Rosa" to Color(0xFFFFD9DC),
    "Azul" to Color(0xFFCFE8F5), "Lilás" to Color(0xFFE9DCFF), "Noite" to Color(0xFF1B2A41),
)
private val PONTAS = listOf("Fina" to 8, "Média" to 20, "Grossa" to 48)

/** A borracha é caneta na cor do papel. A transparência quase nula só serve para reconhecê-la se o papel mudar. */
private fun borracha(papel: Int) = (papel and 0x00FFFFFF) or (0xFE shl 24)

/** Fica fora da tela para o rascunho sobreviver a girar o aparelho ou voltar sem querer. */
class Rascunho : ViewModel() {
    val tracos = mutableStateListOf<Traco>()
    var papel by mutableIntStateOf(Color.White.toArgb())
        private set

    /** `null` é a cor da pessoa, que pode mudar nos ajustes. */
    var cor by mutableStateOf<Int?>(null)
    var ponta by mutableIntStateOf(20)
    var apagando by mutableStateOf(false)
    var carimbo by mutableStateOf<Carimbo?>(null)
    var erro by mutableStateOf<String?>(null)

    /** Quantos traços havia antes de cada gesto: um carimbo são vários e sai de uma vez. */
    private val passos = mutableListOf<Int>()

    fun marcar() {
        passos += tracos.size
    }

    fun desfazer() {
        val antes = passos.removeLastOrNull() ?: (tracos.size - 1)
        while (tracos.size > antes.coerceAtLeast(0)) tracos.removeAt(tracos.lastIndex)
        erro = null
    }

    fun limpar() {
        tracos.clear()
        passos.clear()
        erro = null
    }

    fun trocarPapel(novo: Int) {
        for (i in tracos.indices) if (tracos[i].cor ushr 24 == 0xFE) tracos[i] = tracos[i].copy(cor = borracha(novo))
        papel = novo
    }
}

@Composable
fun TelaDesenhar(s: Sessao.Juntos, nav: Navegador, r: Rascunho = viewModel()) {
    val fluxo = remember(s.casalId) { Nuvem.recentes(s) }
    val recentes by fluxo.collectAsStateWithLifecycle(null)
    DesenharConteudo(
        r = r,
        outroNome = s.outroNome,
        corDoOutro = s.corDoOutro,
        ultimo = recentes?.firstOrNull(),
        corDoUltimo = recentes?.firstOrNull()?.let { s.corDe(it.autor) },
        aoVoltar = nav::voltar,
        aoVerDesenhos = { nav.abrir(Rota.DESENHOS) },
        aoMandar = { Nuvem.enviar(s, it) },
        aoVoar = nav::voltar,
    )
}

@Composable
fun DesenharConteudo(
    r: Rascunho,
    outroNome: String,
    corDoOutro: Paleta,
    ultimo: DesenhoGuardado?,
    corDoUltimo: Paleta?,
    aoVoltar: () -> Unit,
    aoVerDesenhos: () -> Unit,
    aoMandar: (Desenho) -> Unit,
    /** O desenho já saiu da tela voando. */
    aoVoar: () -> Unit,
) {
    val minha = paleta.forte.face.toArgb()
    var escolhendoPapel by remember { mutableStateOf(false) }
    var voando by remember { mutableStateOf<Desenho?>(null) }
    val voo = remember { Animatable(0f) }
    val acabou by rememberUpdatedState(aoVoar)
    LaunchedEffect(voando) {
        if (voando != null) {
            voo.animateTo(1f, tween(900, easing = LinearEasing))
            acabou()
        }
    }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BotaoRedondo(R.drawable.ic_voltar, "Voltar", aoVoltar)
            if (ultimo == null) BotaoRedondo(R.drawable.obj_moldura, "Nossos desenhos", aoVerDesenhos)
            else Miniatura(ultimo.desenho, corDoUltimo ?: corDoOutro, aoVerDesenhos)
            Box(Modifier.weight(1f))
            val vazia = r.tracos.isEmpty()
            BotaoRedondo(R.drawable.ic_desfazer, "Desfazer", r::desfazer)
            BotaoRedondo(R.drawable.ic_lixo, "Limpar", { if (!vazia) r.limpar() })
        }

        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Folha(
                Desenho(r.papel, r.tracos.toList()),
                Modifier.shadow(6.dp, MaterialTheme.shapes.large).clip(MaterialTheme.shapes.large)
                    .semantics { contentDescription = "Folha de desenho" }
                    .pointerInput(minha) { riscar(r, minha) },
            )
            voando?.let { Aviaozinho(it) { voo.value } }
        }

        val corAtual = r.cor ?: minha
        Linha {
            if (escolhendoPapel) {
                PAPEIS.forEach { (nome, cor) ->
                    Bolinha("Papel $nome", r.papel == cor.toArgb(), cor) {
                        r.trocarPapel(cor.toArgb())
                        escolhendoPapel = false
                    }
                }
            } else {
                val canetas = listOf(
                    "Minha cor" to paleta.forte.face, "Cor de $outroNome" to corDoOutro.forte.face, "Tinta" to Tinta,
                    "Coral" to Color(0xFFF0574A), "Rosa" to Color(0xFFFF7FAE), "Mel" to Color(0xFFFFC145),
                    "Folha" to Color(0xFF3FA35B), "Branco" to Color.White,
                )
                canetas.forEach { (nome, cor) ->
                    Bolinha("Caneta $nome", !r.apagando && corAtual == cor.toArgb(), cor) {
                        r.cor = cor.toArgb().takeIf { it != minha }
                        r.apagando = false
                    }
                }
            }
        }
        Linha {
            val visivel = Color(corAtual).takeIf { corAtual != Color.White.toArgb() } ?: Tinta
            PONTAS.forEach { (nome, valor) ->
                Ferramenta("Ponta $nome", r.ponta == valor, { r.ponta = valor }) { Box(Modifier.size((8 + valor / 2.4f).dp).background(visivel, CircleShape)) }
            }
            Ferramenta("Borracha", r.apagando, { r.apagando = !r.apagando; r.carimbo = null }) { IconeDaBorracha() }
            Carimbo.entries.forEach { c ->
                Ferramenta("Carimbo ${c.nome}", r.carimbo == c, { r.carimbo = c.takeIf { r.carimbo != c }; r.apagando = false }) {
                    Figurinha(c, visivel)
                }
            }
            Ferramenta("Papel", escolhendoPapel, { escolhendoPapel = !escolhendoPapel }) {
                Box(
                    Modifier.size(26.dp, 30.dp)
                        .background(Color(r.papel), RoundedCornerShape(topStart = 5.dp, topEnd = 12.dp, bottomEnd = 5.dp, bottomStart = 5.dp))
                        .border(2.5.dp, Tinta, RoundedCornerShape(topStart = 5.dp, topEnd = 12.dp, bottomEnd = 5.dp, bottomStart = 5.dp)),
                )
            }
        }

        r.erro?.let { Text(it, Modifier.align(Alignment.CenterHorizontally), color = MaterialTheme.colorScheme.error) }
        BotaoGordo(
            "Mandar",
            {
                if (r.tracos.paraTexto().length > MAX_TEXTO) {
                    r.erro = "Grande demais. Desfaça um pouco."
                } else {
                    val desenho = Desenho(r.papel, r.tracos.toList())
                    // Sai já: voltar no meio do voo não pode mandar duas vezes.
                    aoMandar(desenho)
                    r.limpar()
                    voando = desenho
                }
            },
            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            Mel,
            R.drawable.ic_mandar,
            ligado = r.tracos.isNotEmpty(),
        )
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

/** A folha se dobra ao meio e sai voando. [t] vai de 0 a 1. */
@Composable
private fun Aviaozinho(desenho: Desenho, t: () -> Float) {
    val verso = paleta.macio
    val aba = paleta.forte.face
    val dobra = { FastOutSlowInEasing.transform((t() / .45f).coerceAtMost(1f)) }
    Box(
        Modifier.graphicsLayer {
            val vai = ((t() - .4f) / .6f).coerceIn(0f, 1f)
            val escala = 1f - .25f * dobra() - .65f * vai
            scaleX = escala
            scaleY = escala
            translationX = vai * vai * size.width * 1.1f
            translationY = -vai * vai * size.height * 1.3f
            rotationZ = 24f * vai
        },
    ) {
        Folha(desenho, Modifier.drawWithContent { clipRect(top = size.height / 2) { this@drawWithContent.drawContent() } })
        Folha(
            desenho,
            Modifier.graphicsLayer {
                rotationX = -180f * dobra()
                cameraDistance = 24f * density
            }.drawWithContent {
                clipRect(bottom = size.height / 2) {
                    // Passada a metade da volta, o que se vê é o verso.
                    if (dobra() < .5f) {
                        this@drawWithContent.drawContent()
                    } else {
                        // Com a aba, o papel dobrado vira um envelope.
                        drawRect(verso)
                        drawPath(
                            Path().apply {
                                moveTo(0f, size.height / 2)
                                lineTo(size.width, size.height / 2)
                                lineTo(size.width / 2, size.height * .23f)
                                close()
                            },
                            aba,
                        )
                    }
                }
            },
        )
    }
}

private suspend fun PointerInputScope.riscar(r: Rascunho, minha: Int) = awaitEachGesture {
    fun unidade(v: Float) = (v / size.width * LADO).toInt().coerceIn(0, LADO)

    val dedo = awaitFirstDown()
    dedo.consume()
    val carimbo = r.carimbo
    val cor = if (r.apagando) borracha(r.papel) else r.cor ?: minha
    val ponta = if (r.apagando) (r.ponta * 2.5f).roundToInt() else r.ponta
    val pontos = mutableListOf(unidade(dedo.position.x), unidade(dedo.position.y))
    r.marcar()
    val inicio = r.tracos.size

    fun carimbar(p: Offset) {
        while (r.tracos.size > inicio) r.tracos.removeAt(r.tracos.lastIndex)
        r.tracos.addAll(carimbo!!.tracos(unidade(p.x), unidade(p.y), 60 + r.ponta * 2, cor))
    }

    if (carimbo != null) carimbar(dedo.position) else r.tracos.add(Traco(cor, ponta, pontos.toList()))

    fun juntar(p: Offset) {
        val x = unidade(p.x)
        val y = unidade(p.y)
        // Tremida de menos de 3 milésimos não aparece e só engorda o desenho.
        if (abs(x - pontos[pontos.size - 2]) + abs(y - pontos.last()) < 3) return
        pontos += x
        pontos += y
    }

    while (true) {
        val toque = awaitPointerEvent().changes.firstOrNull { it.id == dedo.id } ?: break
        if (!toque.pressed) break
        toque.consume()
        // Desfazer ou limpar com o outro dedo encerra o gesto.
        if (r.tracos.size <= inicio) break
        if (carimbo != null) {
            carimbar(toque.position)
        } else {
            toque.historical.forEach { juntar(it.position) }
            juntar(toque.position)
            r.tracos[inicio] = Traco(cor, ponta, pontos.toList())
        }
    }
}

@Composable
private fun Linha(conteudo: @Composable RowScope.() -> Unit) = Row(
    Modifier.fillMaxWidth().height(54.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
    content = conteudo,
)

@Composable
private fun RowScope.Bolinha(nome: String, escolhida: Boolean, cor: Color, aoTocar: () -> Unit) = Box(
    Modifier.weight(1f).height(52.dp)
        .clickable(role = Role.RadioButton, onClick = aoTocar)
        .semantics { contentDescription = nome; selected = escolhida },
    contentAlignment = Alignment.Center,
) {
    val anel = if (escolhida) paleta.tinta else paleta.tintaFraca.copy(alpha = .25f)
    Box(
        Modifier.size(if (escolhida) 46.dp else 38.dp)
            .border(if (escolhida) 3.dp else 1.5.dp, anel, CircleShape)
            .padding(if (escolhida) 6.dp else 1.5.dp)
            .background(cor, CircleShape),
    )
}

@Composable
private fun RowScope.Ferramenta(nome: String, escolhida: Boolean, aoTocar: () -> Unit, figura: @Composable () -> Unit) = Tecla(
    aoTocar,
    Modifier.weight(1f).padding(horizontal = 2.dp).height(52.dp).semantics { contentDescription = nome; selected = escolhida },
    if (escolhida) Tom(paleta.macio, paleta.forte.face) else Papel,
    RoundedCornerShape(16.dp),
    altura = 4.dp,
) { figura() }

@Composable
private fun IconeDaBorracha() = Canvas(Modifier.size(30.dp)) {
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
    Canvas(Modifier.size(30.dp)) { drawIntoCanvas { pintor.pintar(it.nativeCanvas, tracos, size.width) } }
}
