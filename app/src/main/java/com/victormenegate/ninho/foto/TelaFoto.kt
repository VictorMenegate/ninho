package com.victormenegate.ninho.foto

import android.graphics.Bitmap
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.core.graphics.withClip
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.filhote.ComFilhote
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.arte.NO_CHAO
import com.victormenegate.ninho.filhote.arte.retratoDoFilhote
import com.victormenegate.ninho.filhote.brincar.DedoDaDica
import com.victormenegate.ninho.filhote.brincar.lembrarPrimeiraVez
import com.victormenegate.ninho.filhote.ninho.imagemDo
import com.victormenegate.ninho.humor.lembrarHoje
import com.victormenegate.ninho.mandar.LARGA
import com.victormenegate.ninho.mandar.TopoDeMandar
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.recados.CenaDaEntrega
import com.victormenegate.ninho.recados.Entrega
import com.victormenegate.ninho.recados.mandarFoto
import com.victormenegate.ninho.tela.Folha
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoFigura
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.Campo
import com.victormenegate.ninho.tela.pecas.FolhaDeBaixo
import com.victormenegate.ninho.tela.pecas.RelogioClaro
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.coberto
import com.victormenegate.ninho.tela.pecas.granulado
import com.victormenegate.ninho.tela.pecas.imagem
import com.victormenegate.ninho.tela.pecas.lembrarTarefa
import com.victormenegate.ninho.tela.pecas.pintura
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TelaFoto(s: Sessao.Juntos, nav: Navegador) = ComFilhote(s) { ele, _ ->
    val contexto = LocalContext.current
    val licao = lembrarPrimeiraVez("foto")
    FotoConteudo(
        s, ele, lembrarHoje(s), nav::voltar,
        aoRevelar = { withContext(Dispatchers.Default) { revelar(contexto, it) } },
        aoMandar = ::mandarFoto,
        aoCompartilhar = { contexto.startActivity(folhaDeMandar(emprestar(contexto, it))) },
        aoGuardar = if (guardaNaGaleria) { { guardar(contexto, it) } } else null,
        ensinar = licao.ensinar, aoAprender = licao::aprendeu, trocar = nav::trocar,
    )
}

@Composable
fun FotoConteudo(
    s: Sessao.Juntos,
    filhote: Filhote,
    hoje: LocalDate,
    aoVoltar: () -> Unit,
    aoRevelar: suspend (Cena) -> Bitmap,
    /** Para a outra pessoa, num recado. */
    aoMandar: suspend (id: String, foto: Cena) -> Unit,
    /** Para outro app. */
    aoCompartilhar: suspend (Bitmap) -> Unit,
    /** `null` quando este Android só deixa compartilhar. */
    aoGuardar: (suspend (Bitmap) -> Unit)?,
    modifier: Modifier = Modifier,
    ensinar: Boolean = false,
    aoAprender: () -> Unit = {},
    trocar: (Rota) -> Unit = {},
) = Box(modifier.fillMaxSize()) {
    var pose by rememberSaveable { mutableStateOf(PoseDaFoto.CONTENTE) }
    var moldura by rememberSaveable { mutableStateOf(Moldura.BRANCA) }
    var legenda by rememberSaveable { mutableStateOf("") }
    var enquadre by rememberSaveable { mutableStateOf(Enquadre()) }
    var escrevendo by rememberSaveable { mutableStateOf(false) }
    var foto by remember { mutableStateOf<Tirada?>(null) }
    // Um id por foto: refeita na volta ou mandada de novo depois de uma resposta perdida, ela não chega em dobro.
    var tirada by rememberSaveable { mutableStateOf<String?>(null) }
    val clarao = remember { Animatable(0f) }
    val tarefa = lembrarTarefa()
    val tremor = LocalHapticFeedback.current
    val escopo = rememberCoroutineScope()

    val chapeu = alturaDoChapeu(filhote.vestindo)
    fun posar(nova: PoseDaFoto) {
        pose = nova
        enquadre = enquadre.dentro(nova, chapeu)
        when (nova) {
            PoseDaFoto.CONTENTE -> Sons.tocar(Som.AU)
            PoseDaFoto.PULANDO -> Sons.tocar(Som.PULO)
            PoseDaFoto.DORMINDO -> Sons.tocar(Som.RONCO)
            else -> Sons.tocar(Som.TOQUE)
        }
    }

    // Sem legenda, o nome dele. O enquadre entra só na hora de tirar: aqui, cada movimento do dedo refaria a tela.
    val cena = Cena(
        filhote.lar, filhote.vestindo, pose, Enquadre(), moldura, legenda.trim().ifEmpty { filhote.nome }, hoje, s.minhaCor, s.corDoOutro,
    )
    suspend fun tirar(id: String = UUID.randomUUID().toString()) {
        val nova = cena.copy(enquadre = enquadre)
        foto = Tirada(id, nova, aoRevelar(nova))
        tirada = id
    }
    // Quem saiu com a foto pronta, ou teve o app fechado pelo sistema, volta para ela: é tirada de novo, igual.
    LaunchedEffect(Unit) { tirada?.let { tarefa.fazer { tirar(it) } } }

    // Com a foto pronta por cima, o leitor de tela só acha a foto.
    Column(Modifier.fillMaxSize().coberto(foto != null).statusBarsPadding().navigationBarsPadding()) {
        TopoDeMandar(Rota.FOTO, trocar, aoVoltar)
        BoxWithConstraints(Modifier.weight(1f).padding(horizontal = 16.dp).padding(top = 6.dp, bottom = 12.dp)) {
            val visor = @Composable { modifier: Modifier ->
                Visor(
                    cena, { enquadre }, modifier,
                    aoMexer = { centro, arrasto, aumento ->
                        enquadre = mexer(enquadre, centro, arrasto, aumento, pose, chapeu)
                        aoAprender()
                    },
                    aoTocarNele = { posar(pose.outra()) },
                    aoTocarNaLegenda = { escrevendo = true },
                    ensinar = ensinar,
                )
            }
            val embaixo = @Composable {
                Poses(filhote.vestindo, pose, ::posar)
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Tecla(
                        { moldura = moldura.outra(); Sons.tocar(Som.TOQUE) },
                        Modifier.weight(1f).height(92.dp).semantics { contentDescription = "Moldura ${moldura.nome}, trocar" }, Papel,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Spacer(
                                Modifier.size(32.dp, 40.dp).shadow(2.dp, RoundedCornerShape(4.dp)).clip(RoundedCornerShape(4.dp)).background(paleta.macio)
                                    .drawBehind { nasMedidasDaFoto { desenharMoldura(moldura, s.minhaCor, s.corDoOutro) } },
                            )
                            Text("Moldura", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                    Tecla(
                        {
                            tarefa.fazer {
                                tremor.performHapticFeedback(HapticFeedbackType.Confirm)
                                Sons.tocar(Som.FOTO)
                                escopo.launch {
                                    clarao.snapTo(1f)
                                    clarao.animateTo(0f, tween(520, delayMillis = 90))
                                }
                                tirar()
                            }
                        },
                        Modifier.size(100.dp, 102.dp).semantics { contentDescription = "Tirar foto" },
                        forma = CircleShape, altura = 8.dp,
                    ) { Image(pintura(R.drawable.obj_camera), null, Modifier.size(62.dp)) }
                    BotaoFigura(R.drawable.obj_lapis, "Legenda", { escrevendo = true }, Modifier.weight(1f).height(92.dp), figuraDp = 40.dp)
                }
            }

            if (maxWidth > maxHeight * LARGA) Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                visor(Modifier.weight(1f).fillMaxHeight())
                Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) { embaixo() }
            } else Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                visor(Modifier.weight(1f))
                embaixo()
            }
        }
    }

    AnimatedVisibility(foto != null, Modifier.matchParentSize(), enter = fadeIn(tween(200)), exit = fadeOut(tween(160))) {
        // Guarda a última para ela não sumir antes da tela.
        var ultima by remember { mutableStateOf(foto) }
        if (foto != null) ultima = foto
        ultima?.let { Pronta(s, it, aoMandar, aoCompartilhar, aoGuardar) { foto = null; tirada = null } }
    }
    Spacer(Modifier.matchParentSize().drawBehind { drawRect(Color.White, alpha = clarao.value) })

    if (escrevendo) FolhaDeBaixo({ escrevendo = false }, "Legenda") {
        CampoDaLegenda(legenda, { legenda = it }) { escrevendo = false }
    }
}

@Composable
internal fun CampoDaLegenda(legenda: String, aoMudar: (String) -> Unit, aoPronto: () -> Unit) {
    Campo(legenda, aoMudar, "Nosso bebê", maximo = MAIOR_LEGENDA, aoConfirmar = aoPronto)
    BotaoGordo("Pronto", aoPronto, Modifier.fillMaxWidth())
}

/** Deixa desenhar neste espaço com as medidas da foto pronta. */
private fun DrawScope.nasMedidasDaFoto(desenho: android.graphics.Canvas.() -> Unit) = drawIntoCanvas {
    val tela = it.nativeCanvas
    tela.save()
    tela.scale(size.width / LARGURA, size.width / LARGURA)
    tela.desenho()
    tela.restore()
}

/** A foto antes de ser tirada, com ele vivo dentro. */
@Composable
private fun Visor(
    cena: Cena,
    /** Lido só ao desenhar. */
    enquadre: () -> Enquadre,
    modifier: Modifier,
    aoMexer: (centro: Offset, arrasto: Offset, aumento: Float) -> Unit,
    aoTocarNele: () -> Unit,
    aoTocarNaLegenda: () -> Unit,
    ensinar: Boolean,
) = BoxWithConstraints(modifier.fillMaxWidth(), Alignment.Center) {
    val contexto = LocalContext.current
    val densidade = LocalDensity.current
    val largura = min(maxWidth, maxHeight * LARGURA / ALTURA)
    val k = with(densidade) { largura.toPx() } / LARGURA
    val fundo = imagemDo(cena.lar)
    val letra = remember { letra(contexto) }
    val mexer by rememberUpdatedState(aoMexer)
    val tocar by rememberUpdatedState(aoTocarNele)

    // Cada pose nova chega com um pulinho.
    val mola = remember { Animatable(1f) }
    LaunchedEffect(cena.pose) {
        mola.snapTo(.93f)
        mola.animateTo(1f, spring(dampingRatio = .4f, stiffness = 500f))
    }

    val forma = RoundedCornerShape(10.dp)
    Box(Modifier.size(largura, largura * ALTURA / LARGURA).shadow(8.dp, forma).clip(forma).background(Color.White)) {
        Box(
            Modifier.fillMaxSize().clipToBounds().drawBehind {
                nasMedidasDaFoto { withClip(JANELA) { desenharFundo(fundo.asAndroidBitmap()) } }
            },
        ) {
            val lado = with(densidade) { (JANELA.width() * LADO * k).toDp() }
            FilhoteAnimado(
                cena.pose.animacao,
                Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(lado).graphicsLayer {
                    val e = enquadre()
                    val pe = pisa(e)
                    transformOrigin = TransformOrigin(.5f, CHAO)
                    translationX = pe.first * k - size.width / 2
                    translationY = pe.second * k - size.height * CHAO
                    scaleX = e.zoom * (2 - mola.value)
                    scaleY = e.zoom * mola.value
                },
                cena.vestindo,
                trecho = cena.pose.trecho,
                chao = NO_CHAO,
            )
        }
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                nasMedidasDaFoto {
                    desenharMoldura(cena.moldura, cena.minha, cena.outra)
                    escrever(letra, cena.moldura, cena.legenda, cena.dia, cena.minha)
                }
            },
        )
        Box(
            Modifier.fillMaxSize()
                .semantics {
                    contentDescription = "Ele ${cena.pose.nome.lowercase()}. Arraste para mudar de lugar"
                    onClick("Outra pose") { tocar(); true }
                }
                .pointerInput(k) {
                    detectTransformGestures { centro, arrasto, aumento, _ ->
                        val largo = JANELA.width() * k
                        val alto = JANELA.height() * k
                        mexer(
                            Offset((centro.x - JANELA.left * k) / largo, (centro.y - JANELA.top * k) / alto),
                            Offset(arrasto.x / largo, arrasto.y / alto), aumento,
                        )
                    }
                }
                .pointerInput(Unit) { detectTapGestures { tocar() } },
        )
        // A faixa branca é da legenda: tocar nela escreve.
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(largura * (ALTURA - JANELA.bottom) / LARGURA)
                .clickable(onClickLabel = "Escrever a legenda", onClick = aoTocarNaLegenda)
                .semantics { contentDescription = "Legenda: ${cena.legenda}" },
        )
        if (ensinar) DedoDaDica(1_800, de = { Offset(width * .5f, height * .6f) }, ate = { Offset(width * .78f, height * .6f) })
    }
}

@Composable
private fun Poses(vestindo: Map<Lugar, String>, escolhida: PoseDaFoto, aoEscolher: (PoseDaFoto) -> Unit) {
    val contexto = LocalContext.current
    val retratos by produceState(emptyMap<PoseDaFoto, ImageBitmap>(), vestindo) {
        value = withContext(Dispatchers.Default) {
            PoseDaFoto.entries.associateWith { retratoDoFilhote(contexto, it.animacao, vestindo, 160, it.t).asImageBitmap() }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (p in PoseDaFoto.entries) {
            val esta = p == escolhida
            Tecla(
                { aoEscolher(p) },
                Modifier.weight(1f).aspectRatio(.94f).semantics { contentDescription = p.nome; selected = esta },
                if (esta) Tom(paleta.macio, paleta.forte.face, paleta.tinta) else Papel,
                RoundedCornerShape(16.dp), altura = 5.dp,
            ) { retratos[p]?.let { Image(it, null, Modifier.fillMaxSize().padding(3.dp)) } }
        }
    }
}

private class Tirada(val id: String, val cena: Cena, val imagem: Bitmap)

/** A foto cai na mesa e vai aparecendo, como a de máquina instantânea. */
@Composable
private fun Pronta(
    s: Sessao.Juntos,
    foto: Tirada,
    aoMandar: suspend (id: String, foto: Cena) -> Unit,
    aoCompartilhar: suspend (Bitmap) -> Unit,
    aoGuardar: (suspend (Bitmap) -> Unit)?,
    aoFechar: () -> Unit,
) {
    val imagem = remember(foto) { foto.imagem.asImageBitmap() }
    val cai = remember { Animatable(0f) }
    val revela = remember { Animatable(0f) }
    val tarefa = lembrarTarefa()
    var guardada by rememberSaveable { mutableStateOf(false) }
    var mandada by rememberSaveable { mutableStateOf(false) }
    var levando by remember { mutableStateOf(false) }
    val entrega = remember { Entrega() }
    val tremor = LocalHapticFeedback.current
    BackHandler(onBack = aoFechar)
    RelogioClaro(!levando)
    LaunchedEffect(foto) {
        launch { cai.animateTo(1f, spring(dampingRatio = .62f, stiffness = 130f)) }
        launch { revela.animateTo(1f, tween(1_700, delayMillis = 350, easing = LinearEasing)) }
        delay(230)
        Sons.tocar(Som.QUIQUE, .8f, .6f)
        tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
        delay(1_500)
        Sons.tocar(Som.ESTRELA)
    }
    fun fazer(acao: suspend (Bitmap) -> Unit, depois: () -> Unit = {}) = tarefa.fazer {
        try {
            acao(foto.imagem)
            depois()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Aqui não há servidor: a frase geral da tarefa falaria de internet.
            Log.w("Foto", "entregando a foto", e)
            tarefa.erro = "Não deu. Tente de novo."
        }
    }
    fun mandar() = tarefa.fazer {
        levando = true
        try {
            entrega.levar { aoMandar(foto.id, foto.cena) }
            mandada = true
        } finally {
            levando = false
        }
    }

    Column(
        Modifier.fillMaxSize().background(paleta.forte.face).granulado().pointerInput(Unit) { detectTapGestures {} }
            .statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
            val largura = min(maxWidth - 12.dp, (maxHeight - 24.dp) * LARGURA / ALTURA)
            Image(
                imagem, "Foto pronta",
                Modifier.size(largura, largura * ALTURA / LARGURA)
                    .graphicsLayer {
                        translationY = (cai.value - 1) * size.height * 1.5f
                        rotationZ = -22 + 19.5f * cai.value
                    }
                    .shadow(16.dp, RoundedCornerShape(8.dp)).clip(RoundedCornerShape(8.dp))
                    .drawWithContent {
                        drawContent()
                        val k = size.width / LARGURA
                        val falta = 1 - FastOutSlowInEasing.transform(revela.value)
                        drawRect(
                            Color(0xFFF3EBDD), Offset(JANELA.left, JANELA.top) * k, Size(JANELA.width(), JANELA.height()) * k, alpha = .94f * falta,
                        )
                    }
                    .graphicsLayer { colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(.25f + .75f * revela.value) }) },
            )
        }
        tarefa.erro?.let { Text(it, color = Color.White, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center) }
        BotaoGordo(
            if (mandada) "Entregue" else "Mandar pra ${s.outroNome}", { if (!mandada) mandar() },
            Modifier.fillMaxWidth(), if (mandada) Folha else Mel, R.drawable.obj_envelope, ligado = !tarefa.ocupada,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val cada = Modifier.weight(1f)
            if (aoGuardar != null) BotaoFigura(
                R.drawable.obj_moldura, if (guardada) "Guardada" else "Guardar",
                { if (!guardada) fazer(aoGuardar) { guardada = true; Sons.tocar(Som.CERTO) } },
                cada, if (guardada) Folha else Papel, figuraDp = 40.dp,
            )
            BotaoFigura(R.drawable.obj_passarinho, "Compartilhar", { fazer(aoCompartilhar) }, cada, figuraDp = 40.dp)
            BotaoFigura(R.drawable.obj_camera, "Outra", aoFechar, cada, figuraDp = 40.dp)
        }
    }

    AnimatedVisibility(levando, Modifier.fillMaxSize(), enter = fadeIn(tween(160)), exit = fadeOut(tween(260))) {
        // Enquanto ele leva, voltar não faz nada.
        BackHandler {}
        CenaDaEntrega(s, foto.cena.vestindo, entrega) {
            Image(imagem, null, Modifier.size(150.dp, 150.dp * ALTURA / LARGURA).shadow(10.dp, RoundedCornerShape(6.dp)).clip(RoundedCornerShape(6.dp)))
        }
    }
}
