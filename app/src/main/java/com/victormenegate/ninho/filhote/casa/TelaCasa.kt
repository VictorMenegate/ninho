package com.victormenegate.ninho.filhote.casa

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.preferredFrameRate
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.album.lembrarAlbum
import com.victormenegate.ninho.datas.Data
import com.victormenegate.ninho.datas.datasDe
import com.victormenegate.ninho.datas.porPerto
import com.victormenegate.ninho.desenho.Desenho
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.CuidadorDaNuvem
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Jeito
import com.victormenegate.ninho.filhote.Necessidade
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.Manias
import com.victormenegate.ninho.filhote.arte.Olhar
import com.victormenegate.ninho.filhote.arte.chamarOlhar
import com.victormenegate.ninho.filhote.arte.lembrarOlhar
import com.victormenegate.ninho.filhote.filhoteAoVivo
import com.victormenegate.ninho.humor.Humor
import com.victormenegate.ninho.humor.HumorDoDia
import com.victormenegate.ninho.humor.humores
import com.victormenegate.ninho.nuvem.DesenhoGuardado
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.recados.Recado
import com.victormenegate.ninho.recados.fechados
import com.victormenegate.ninho.recados.lembrarAbertos
import com.victormenegate.ninho.recados.recados
import com.victormenegate.ninho.tela.aoVivo
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.Esperando
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.Faixa
import com.victormenegate.ninho.tela.pecas.FolhaDeBaixo
import com.victormenegate.ninho.tela.pecas.MusicaDaqui
import com.victormenegate.ninho.tela.pecas.RelogioClaro
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.figura
import com.victormenegate.ninho.tela.pecas.imagem
import com.victormenegate.ninho.tela.pecas.lembrarTarefa
import com.victormenegate.ninho.tela.pecas.pintura
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun TelaCasa(s: Sessao.Juntos, nav: Navegador) {
    val contexto = LocalContext.current
    val contrato = remember { Contrato.de(contexto) }

    var agora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val ciclo = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(ciclo) {
        ciclo.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                agora = System.currentTimeMillis()
                delay(5_000)
            }
        }
    }
    val hoje = diaDe(agora, s)

    val filhote by filhoteAoVivo(s)
    val desenho by aoVivo<DesenhoGuardado?>(s, "desenho do outro", null) { Nuvem.desenhoDoOutro(s) }
    val datas by aoVivo(s, "datas", emptyList()) { datasDe(s) }
    // `null` enquanto não chegou, para o convite não piscar em quem já contou.
    val humoresDeHoje by aoVivo<List<HumorDoDia>?>(s, "humores $hoje", null) { humores(s, dias = 1) }
    val bilhetes by aoVivo(s, "recados", emptyList()) { recados(s) }
    val abertos = lembrarAbertos(s, bilhetes)

    val ele = filhote
    if (ele == null) {
        Esperando()
        return
    }
    val album = lembrarAlbum(s, ele, contrato, agora)
    CasaConteudo(
        s, ele, contrato, agora, nav::abrir,
        cuidar = { CuidadorDaNuvem.cuidar(it) },
        figurinhaNova = album.temNova,
        desenho = desenho?.desenho,
        data = datas.porPerto(hoje).firstOrNull { it.proxima(hoje) != null },
        humorDoOutro = humoresDeHoje?.firstOrNull { it.autor == s.outroUid && it.dia == hoje }?.humor,
        conteiMeuHumor = humoresDeHoje?.any { it.autor == s.uid && it.dia == hoje } ?: true,
        recado = bilhetes.fechados(s, abertos.ids).lastOrNull(),
        aoLerRecado = abertos::abrir,
    )
}

private fun diaDe(agora: Long, s: Sessao.Juntos): LocalDate = Instant.ofEpochMilli(agora).atZone(ZoneId.of(s.fuso)).toLocalDate()

/** O outro cuidou dele "há pouco" até aqui. */
private const val HA_POUCO_MS = 3 * 3_600_000L
private const val SONECA_MS = 4_800L

/** O que o app conta no alto da tela, com palavras. O que é do filhote vai em [ideia], no balão dele. */
private data class Legenda(
    val texto: String, @param:DrawableRes val figura: Int? = null, val ideia: Ideia? = null, val doOutro: Boolean = false,
)

private val SEM_SONO = Ideia(R.drawable.obj_almofada, "Sem sono", nao = true)
private val LICAO = Legenda("Passe o dedo nele")

/** Quadros por segundo da casa. Ela fica aberta e se mexe sem parar: em 120, respirar só esquentaria o celular. */
private const val CALMO = 60f

@Composable
fun CasaConteudo(
    s: Sessao.Juntos,
    filhote: Filhote,
    contrato: Contrato,
    agora: Long,
    abrir: (Rota) -> Unit,
    cuidar: suspend (Acao) -> Premio,
    modifier: Modifier = Modifier,
    desenho: Desenho? = null,
    data: Data? = null,
    humorDoOutro: Humor? = null,
    conteiMeuHumor: Boolean = true,
    recado: Recado? = null,
    aoLerRecado: (Recado) -> Unit = {},
    figurinhaNova: Boolean = false,
    olhar: Olhar = lembrarOlhar(),
) = BoxWithConstraints(modifier.fillMaxSize().preferredFrameRate(CALMO).chamarOlhar(olhar)) {
    val hoje = diaDe(agora, s)
    val quanto = Necessidade.entries.associateWith { filhote.quanto(it, contrato, agora) }
    val nivel = filhote.nivel(contrato)
    val temTesouro = filhote.temTesouro(hoje)
    val pior = filhote.maisPrecisa(contrato, agora).takeIf { it.second < POUCO }?.first
    // Antes do primeiro cuidado ele não precisa de nada, mas é por aqui que se começa.
    val chama = pior ?: Necessidade.BARRIGA.takeIf { filhote.xp == 0 }
    val acesa = diasAtras(s.sequencia.ultimoDia, hoje) == 0L
    val dias = if (diasAtras(s.sequencia.ultimoDia, hoje) in 0..1) s.sequencia.dias else 0

    val festa = lembrarFesta()
    val sono = lembrarTarefa()
    val mimo = lembrarTarefa()
    var dormindo by remember { mutableStateOf(false) }
    var ensinando by remember { mutableStateOf(false) }
    var contando by remember { mutableStateOf<Legenda?>(null) }
    var brincando by remember { mutableStateOf(false) }
    var lendo by remember { mutableStateOf<Recado?>(null) }
    // Só é lido na hora de comemorar; estado aqui redesenharia a tela à toa.
    val meioDele = remember { arrayOf(Offset.Unspecified) }

    LaunchedEffect(sono.erro) { sono.erro?.let { contando = Legenda(it, ideia = SEM_SONO.takeIf { _ -> it == ACORDADO }) } }
    LaunchedEffect(contando) {
        if (contando != null) {
            delay(2_600)
            contando = null
            sono.erro = null
        }
    }
    // O primeiro cuidado do dia quase sempre é em outra tela: na volta ele conta.
    var diaVisto by rememberSaveable { mutableStateOf(s.sequencia.ultimoDia) }
    LaunchedEffect(s.sequencia.ultimoDia) {
        if (s.sequencia.ultimoDia == diaVisto) return@LaunchedEffect
        diaVisto = s.sequencia.ultimoDia
        if (acesa) contando = Legenda(contaDosDias(dias, true), R.drawable.obj_fogo)
    }
    LaunchedEffect(ensinando) {
        if (ensinando) {
            delay(LICAO_MS.toLong())
            ensinando = false
        }
    }

    fun dormir() {
        val espera = filhote.esperaMs(Acao.DORMIR, contrato, agora)
        if (espera > 0) {
            contando = if (quanto.getValue(Necessidade.ENERGIA) < POUCO) Legenda("Sono em ${minutos(espera)}", R.drawable.obj_almofada, SEM_SONO)
            else Legenda(ACORDADO, ideia = SEM_SONO)
            Sons.tocar(Som.NAO)
            return
        }
        sono.fazer({ if (it == "muito-cedo") ACORDADO else null }) {
            dormindo = true
            try {
                val premio = coroutineScope {
                    val pedido = async { withTimeoutOrNull(15_000) { cuidar(Acao.DORMIR) } }
                    delay(SONECA_MS)
                    pedido.await()
                }
                dormindo = false
                if (premio != null) festa.comemorar(premio, nivel, meioDele[0]) else contando = Legenda("Sem internet")
            } finally {
                dormindo = false
            }
        }
    }

    fun carinho() {
        ensinando = false
        // A espera é o servidor quem confere, porque o relógio do celular pode estar errado. Sem aviso se
        // ele recusar: o carinho já aconteceu na tela.
        mimo.fazer { festa.comemorar(cuidar(Acao.CARINHO), nivel, meioDele[0]) }
    }

    fun atender(n: Necessidade) = when (n) {
        Necessidade.BARRIGA -> abrir(Rota.COMER)
        Necessidade.BANHO -> abrir(Rota.BANHO)
        Necessidade.ENERGIA -> dormir()
        Necessidade.CARINHO -> ensinando = true
    }

    // ---- medidas: tudo se arruma em volta de onde ele pisa ----
    val densidade = LocalDensity.current
    // Guardadas em dp: na volta a casa já nasce arrumada.
    var medidaDoTopo by rememberSaveable { mutableFloatStateOf(84f) }
    var medidaDeBaixo by rememberSaveable { mutableFloatStateOf(190f) }
    val alturaDoTopo = medidaDoTopo.dp
    val alturaDeBaixo = medidaDeBaixo.dp
    val pe = maxHeight - alturaDeBaixo - 14.dp
    val vao = pe - alturaDoTopo
    val baixa = vao < 360.dp
    val cheio = minOf(maxWidth * .95f, vao * .74f)
    // Só crescer tem mola. Com o lado inteiro nela, ele se ajeitava quicando a cada entrada na casa.
    val porte by animateFloatAsState(tamanhoNoNivel(nivel), spring(dampingRatio = .5f, stiffness = 200f), label = "porte dele")
    val lado = cheio * porte
    val alto = pe - lado * CHAO
    // Com altura, a parede guarda uma linha para a etiqueta de quem cuidou.
    val cabeEtiqueta = vao >= 380.dp
    val barbante = alturaDoTopo + if (cabeEtiqueta) 38.dp else 10.dp
    val apertado = vao < 440.dp || maxWidth < 380.dp
    // Em tela estreita com a letra aumentada, as palavras dos balões cobririam o rosto dele e o calendário.
    val soFigura = maxWidth < 380.dp && densidade.fontScale > 1.15f
    val peca = if (apertado) 84.dp else 110.dp
    val pertoDaCabeca = maxHeight - alto - lado * if (baixa) .36f else if (apertado) .21f else .17f

    val cenario = imagem(figura("cenario_" + filhote.cenario))
    val noite by animateFloatAsState(if (dormindo) 1f else 0f, tween(800), label = "noite")
    val escuro = remember(cenario) { cenario.escuroEmCima() }
    RelogioClaro(escuro || dormindo)
    if (dormindo) MusicaDaqui(Faixa.DORMIR)

    Cenario(cenario, pe, Modifier.matchParentSize().sangrar())
    VidaNoCenario(filhote.cenario, cenario, pe, Modifier.matchParentSize().sangrar())
    Pendurado(barbante, peca, 2_900, Modifier.align(Alignment.TopStart).padding(start = if (apertado) 14.dp else 18.dp)) {
        PortaRetrato(desenho, s.outroNome, s.corDoOutro, { abrir(if (desenho == null) Rota.DESENHAR else Rota.DESENHOS) })
    }
    Pendurado(barbante, peca, 3_500, Modifier.align(Alignment.TopEnd).padding(end = if (apertado) 14.dp else 18.dp)) {
        Calendario(data, hoje, { abrir(Rota.NOSSO) }, apertado = apertado)
    }

    Spacer(Modifier.matchParentSize().sangrar().drawBehind { drawRect(Noite, alpha = .78f * noite) })
    Image(
        pintura(R.drawable.obj_lua), null,
        Modifier.align(Alignment.TopCenter).offset(y = alturaDoTopo + 14.dp).size(104.dp)
            .graphicsLayer { alpha = noite; translationY = (1 - noite) * 40.dp.toPx() },
    )

    // Some de noite, para a cena ficar só com ele.
    val deDia = Modifier.graphicsLayer { alpha = 1 - noite }
    FilhoteVivo(
        animacaoDo(filhote.jeito(contrato, agora)),
        descricao = filhote.nome + (pior?.let { ". " + pedido(it).descricao } ?: ""),
        Modifier.offset((maxWidth - lado) / 2, alto).size(lado).onGloballyPositioned { meioDele[0] = it.boundsInRoot().center },
        filhote.vestindo,
        Manias.de(filhote.jeito(contrato, agora)),
        dormindo = dormindo,
        comRecado = recado != null,
        ensinando = ensinando,
        noite = { noite },
        olhar = olhar,
        festejos = festa.fechadas,
        chegando = Saudade.vemCorrendo,
        aoChegar = Saudade::veio,
        aoTocar = recado?.let { { lendo = it; aoLerRecado(it) } },
        aoFazerCarinho = ::carinho,
    )

    HumorDeHoje(
        s, humorDoOutro, conteiMeuHumor, { abrir(Rota.HUMOR) },
        Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = pertoDaCabeca).then(deDia),
        curto = soFigura,
    )
    Lembrancas(
        figurinhaNova, abrir,
        Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = alturaDeBaixo + 6.dp).then(deDia),
    )
    if (temTesouro) SinalDoTesouro(
        { abrir(Rota.TESOURO) },
        Modifier.align(Alignment.BottomStart).padding(start = 6.dp, bottom = alturaDeBaixo + 2.dp).then(deDia),
    )
    // No alto da cabeça, do lado de fora do chapéu.
    val nuca = with(densidade) { Offset((maxWidth / 2 + lado * .16f).toPx(), (alto + lado * .2f).toPx()) }
    val ideia = contando?.ideia ?: when {
        ensinando -> pedido(Necessidade.CARINHO)
        recado != null -> if (recado.foto != null) Ideia(R.drawable.obj_camera, "Trouxe uma foto") else Ideia(R.drawable.obj_envelope, "Trouxe um recado")
        chama != null -> pedido(chama)
        temTesouro -> Ideia(R.drawable.obj_pa, "Farejou um tesouro")
        else -> null
    }
    AnimatedContent(
        ideia,
        Modifier.saindoDe(nuca).then(deDia),
        transitionSpec = { (fadeIn(tween(160)) + scaleIn(spring(dampingRatio = .5f, stiffness = 500f), .9f)) togetherWith fadeOut(tween(90)) },
        contentAlignment = Alignment.BottomStart,
        label = "pensamento",
    ) { i ->
        if (i != null) Pensamento(
            i,
            aoTocar = when {
                contando?.ideia != null || ensinando -> null
                recado != null -> { { lendo = recado; aoLerRecado(recado) } }
                chama != null -> { { atender(chama) } }
                temTesouro -> { { abrir(Rota.TESOURO) } }
                else -> null
            },
        )
    }

    val doOutro = filhote.ultimo?.takeIf { cabeEtiqueta && it.uid == s.outroUid && agora - it.em < HA_POUCO_MS }
        ?.let { oQueFez(it.acao) }?.let { (fez, figura) -> Legenda("${s.outroNome} $fez", figura, doOutro = true) }
    AnimatedContent(
        contando ?: LICAO.takeIf { ensinando } ?: doOutro,
        Modifier.align(Alignment.TopCenter).offset(y = alturaDoTopo + 2.dp).then(deDia),
        transitionSpec = { (fadeIn() + slideInVertically { -it }) togetherWith fadeOut(tween(120)) },
        contentAlignment = Alignment.TopCenter,
        label = "legenda",
    ) { dita ->
        if (dita != null) Etiqueta(
            dita.texto, icone = dita.figura,
            cor = if (dita.doOutro) s.corDoOutro.macio else Color.White,
            corDoTexto = if (dita.doOutro) s.corDoOutro.tinta else paleta.tinta,
        )
    }

    Topo(
        filhote.nome, nivel, filhote.progresso(contrato), s.ossinhos,
        dias, acesa, festa, abrir,
        aoTocarNoFogo = { contando = Legenda(contaDosDias(dias, acesa), R.drawable.obj_fogo) },
        Modifier.align(Alignment.TopCenter).onSizeChanged { medidaDoTopo = with(densidade) { it.height.toDp().value } }
            .statusBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp).then(deDia),
    )
    Column(
        Modifier.align(Alignment.BottomCenter).onSizeChanged { medidaDeBaixo = with(densidade) { it.height.toDp().value } }
            .padding(start = 14.dp, end = 14.dp, bottom = 12.dp).then(deDia),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Medidores(quanto, chama, ::atender)
        LinhaDeAcoes({ brincando = true }, abrir)
    }

    // Dormindo, nada responde: um toque aqui abriria outra tela sem a pessoa ver o botão.
    if (dormindo) Spacer(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures {} })

    CamadaDaFesta(festa, Modifier.matchParentSize().sangrar(), filhote.vestindo)

    AnimatedContent(
        lendo, Modifier.matchParentSize().sangrar(),
        transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
        label = "recado",
    ) { aberto ->
        if (aberto != null) CartaoDoRecado(
            s, aberto,
            aoResponder = { lendo = null; abrir(Rota.RECADO) },
            aoFechar = { lendo = null },
            coberto = SANGRIA,
        )
    }

    if (brincando) FolhaDeBaixo({ brincando = false }, "Brincar") {
        Brincadeiras(filhote, contrato, agora, temTesouro) { brincando = false; abrir(it) }
    }
}

private const val ACORDADO = "Ele está sem sono"

/** De 86% a 100% até o nível 8: dá para ver que ele cresceu, e ele nunca some na tela. */
internal fun tamanhoNoNivel(nivel: Int): Float = .86f + .14f * ((nivel - 1) / 7f).coerceIn(0f, 1f)

/** A alegria sai nas manias: pulando sem parar ele cansaria quem olha. */
private fun animacaoDo(jeito: Jeito) = when (jeito) {
    Jeito.FELIZ, Jeito.BEM -> Animacao.PARADO
    Jeito.FAMINTO, Jeito.SUJO, Jeito.CARENTE, Jeito.COM_SONO -> Animacao.TRISTE
}

private fun diasAtras(dia: String?, hoje: LocalDate): Long =
    if (dia == null) Long.MAX_VALUE else hoje.toEpochDay() - LocalDate.parse(dia).toEpochDay()
