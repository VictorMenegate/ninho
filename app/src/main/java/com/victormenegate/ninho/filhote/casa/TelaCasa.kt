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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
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
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.preferredFrameRate
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.lifecycle.repeatOnLifecycle
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.album.lembrarAlbum
import com.victormenegate.ninho.datas.Data
import com.victormenegate.ninho.datas.Epoca
import com.victormenegate.ninho.datas.datasDe
import com.victormenegate.ninho.datas.epocaEm
import com.victormenegate.ninho.datas.porPerto
import com.victormenegate.ninho.desenho.Desenho
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.CuidadorDaNuvem
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Jeito
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Necessidade
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.arte.ALTO_DELE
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
    // `null` enquanto não chegaram: até lá o balão espera, para não mostrar uma coisa e trocar logo por outra mais importante.
    val humoresDeHoje by aoVivo<List<HumorDoDia>?>(s, "humores $hoje", null) { humores(s, dias = 1) }
    val bilhetes by aoVivo<List<Recado>?>(s, "recados", null) { recados(s) }
    val abertos = lembrarAbertos(s, bilhetes.orEmpty())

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
        recado = bilhetes.orEmpty().fechados(s, abertos.ids).lastOrNull(),
        aoLerRecado = abertos::abrir,
        esperando = humoresDeHoje == null || bilhetes == null,
        epoca = epocaEm(hoje, datas),
    )
}

private fun diaDe(agora: Long, s: Sessao.Juntos): LocalDate = Instant.ofEpochMilli(agora).atZone(ZoneId.of(s.fuso)).toLocalDate()

private const val SONECA_MS = 4_800L

/** Tempo de ver um balão que só conta uma coisa. Aí ele dá lugar ao próximo. */
private const val DE_VISTA_MS = 6_000L

/** O chão à frente das patas, onde ficam a pá e o álbum. */
private val PISO = 26.dp

/** O que o app conta no alto da tela, com palavras. O que é do filhote vai em [ideia], no balão dele. */
private data class Legenda(val texto: String, @param:DrawableRes val figura: Int? = null, val ideia: Ideia? = null)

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
    /** Ainda não se sabe se há recado ou humor novo: o balão não aparece. */
    esperando: Boolean = false,
    epoca: Epoca? = null,
    vistas: Vistas = lembrarVistas(),
    olhar: Olhar = lembrarOlhar(),
) = BoxWithConstraints(modifier.fillMaxSize().preferredFrameRate(CALMO).chamarOlhar(olhar)) {
    val hoje = diaDe(agora, s)
    val quanto = Necessidade.entries.associateWith { filhote.quanto(it, contrato, agora) }
    val nivel = filhote.nivel(contrato)
    val temTesouro = filhote.temTesouro(hoje)
    val pede = filhote.pede(contrato, agora)
    val novidade = if (esperando) null else novidade(s.outroUid, recado, filhote.ultimo, humorDoOutro, conteiMeuHumor, vistas.marcas, agora, hoje)

    val festa = lembrarFesta()
    val sono = lembrarTarefa()
    val mimo = lembrarTarefa()
    var dormindo by remember { mutableStateOf(false) }
    var ensinando by remember { mutableStateOf(false) }
    var contando by remember { mutableStateOf<Legenda?>(null) }
    var brincando by remember { mutableStateOf(false) }
    var vendoFicha by remember { mutableStateOf(false) }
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
    var diaVisto by rememberSaveable { mutableStateOf(s.cuidados.ultimoDia) }
    LaunchedEffect(s.cuidados.ultimoDia) {
        if (s.cuidados.ultimoDia == diaVisto) return@LaunchedEffect
        diaVisto = s.cuidados.ultimoDia
        if (diaVisto == hoje.toString()) contando = Legenda(contar(s.cuidados.total, "dia cuidado!", "dias cuidados!"), R.drawable.obj_pata)
    }
    // No próprio dia, uma vez a cada vez que se abre o app.
    var deuParabens by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(epoca) {
        if (epoca?.faltam(hoje) != 0 || deuParabens) return@LaunchedEffect
        deuParabens = true
        contando = Legenda(epoca.parabens, epoca.varal.first())
    }
    LaunchedEffect(ensinando) {
        if (ensinando) {
            delay(LICAO_MS.toLong())
            ensinando = false
        }
    }

    val app by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val aVista = app == Lifecycle.State.RESUMED && !dormindo && lendo == null && !brincando && !vendoFicha
    // Quem pede mais tempo nos ajustes de acessibilidade do celular tem mais tempo aqui.
    val deVista = LocalAccessibilityManager.current?.calculateRecommendedTimeoutMillis(DE_VISTA_MS, containsText = true, containsControls = true) ?: DE_VISTA_MS
    LaunchedEffect(novidade, aVista) {
        if (novidade?.marca == null || !aVista) return@LaunchedEffect
        delay(deVista)
        vistas.ver(novidade)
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
    var medidaDeBaixo by rememberSaveable { mutableFloatStateOf(96f) }
    val alturaDoTopo = medidaDoTopo.dp
    val alturaDeBaixo = medidaDeBaixo.dp
    val fundo = maxHeight - alturaDeBaixo
    val vao = fundo - PISO - alturaDoTopo
    val baixa = vao < 430.dp
    // Com altura, a parede guarda uma linha para a legenda.
    val barbante = alturaDoTopo + if (vao >= 460.dp) 38.dp else 10.dp
    val apertado = vao < 520.dp || maxWidth < 380.dp
    val peca = if (apertado) 84.dp else 110.dp
    val cheio = minOf(maxWidth * 1.12f, vao * .74f)
    // Ele fica no meio do que sobra entre a parede e os botões, com lugar para um balão em cima.
    val parede = barbante + peca * 1.1f
    val altura = cheio * (CHAO - ALTO_DELE)
    val pe = minOf(maxOf((parede + fundo + altura) / 2, parede + 60.dp + altura), fundo - PISO)
    // Só crescer tem mola. Com o lado inteiro nela, ele se ajeitava quicando a cada entrada na casa.
    val porte by animateFloatAsState(tamanhoNoNivel(nivel), spring(dampingRatio = .5f, stiffness = 200f), label = "porte dele")
    val lado = cheio * porte
    val alto = pe - lado * CHAO
    val medidor = if (baixa) 64.dp else 78.dp
    val livro = if (baixa) 66.dp else 78.dp
    // Com chapéu, ou com pouco espaço, as palavras do balão cobririam a cabeça dele.
    val deChapeu = Lugar.CABECA in filhote.vestindo
    val curto = baixa || deChapeu || (maxWidth < 380.dp && densidade.fontScale > 1.15f)
    val altoDaCabeca = alto + lado * if (baixa) ALTO_DELE + .06f else ALTO_DELE

    val cenario = imagem(figura("cenario_" + filhote.cenario))
    val noite by animateFloatAsState(if (dormindo) 1f else 0f, tween(800), label = "noite")
    val escuro = remember(cenario) { cenario.escuroEmCima() }
    RelogioClaro(escuro || dormindo)
    if (dormindo) MusicaDaqui(Faixa.DORMIR)

    Cenario(cenario, pe, Modifier.matchParentSize().sangrar())
    VidaNoCenario(filhote.cenario, cenario, pe, Modifier.matchParentSize().sangrar(), epoca)
    if (epoca != null) {
        Varal(epoca, alturaDoTopo, Modifier.matchParentSize())
        val enfeite = cheio * .32f
        // Acima do rabo dele, que senão taparia a cara da abóbora e da fogueira.
        EnfeiteNoChao(epoca, enfeite, Modifier.offset(maxWidth * .14f - enfeite / 2, pe - cheio * .1f - enfeite))
    }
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
        descricao = filhote.nome + pede.joinToString("") { ". " + pedido(it).descricao },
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

    // Um balão por vez, acima da cabeça. O que ele pensa sai de perto dela; o que é de alguém, do canto da tela.
    AnimatedContent(
        contando?.ideia ?: novidade,
        Modifier.align(Alignment.TopStart).offset(y = altoDaCabeca - ALTURA_DO_BALAO).height(ALTURA_DO_BALAO).then(deDia),
        transitionSpec = { (fadeIn(tween(160)) + scaleIn(spring(dampingRatio = .5f, stiffness = 500f), .9f)) togetherWith fadeOut(tween(90)) using null },
        contentAlignment = Alignment.BottomStart,
        label = "balão",
    ) { no ->
        Box(Modifier.width(maxWidth / 2 - lado * if (deChapeu) .17f else .13f).fillMaxHeight(), if (no is Novidade && no !is Novidade.Chegou) Alignment.BottomStart else Alignment.BottomEnd) {
            when (no) {
                is Ideia -> Pensamento(no, null, Modifier.offset(y = 12.dp), daDireita = true)
                is Novidade.Chegou -> BalaoDaCasa(s, no, { lendo = no.recado; aoLerRecado(no.recado) }, Modifier.offset(y = 12.dp))
                is Novidade -> BalaoDaCasa(
                    s, no, { vistas.ver(no); if (no !is Novidade.Cuidou) abrir(Rota.HUMOR) },
                    Modifier.wrapContentWidth(Alignment.Start, unbounded = true).padding(start = 12.dp), curto,
                )
                else -> {}
            }
        }
    }

    if (temTesouro) SinalDoTesouro(
        { abrir(Rota.TESOURO) },
        Modifier.align(Alignment.BottomStart).padding(bottom = alturaDeBaixo - 2.dp).then(deDia),
    )
    LivroDoAlbum(
        figurinhaNova, { abrir(Rota.ALBUM) },
        Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = alturaDeBaixo - 6.dp).then(deDia), livro,
    )
    Medidores(
        pede, quanto, ::atender,
        Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = alturaDeBaixo + livro).then(deDia), medidor,
    )

    AnimatedContent(
        contando ?: LICAO.takeIf { ensinando },
        Modifier.align(Alignment.TopCenter).offset(y = alturaDoTopo + 2.dp).then(deDia),
        transitionSpec = { (fadeIn() + slideInVertically { -it }) togetherWith fadeOut(tween(120)) },
        contentAlignment = Alignment.TopCenter,
        label = "legenda",
    ) { dita -> if (dita != null) Etiqueta(dita.texto, icone = dita.figura, cor = Color.White) }

    Topo(
        filhote.nome, nivel, filhote.progresso(contrato), s.ossinhos, festa,
        { vendoFicha = true }, { abrir(Rota.LOJA) },
        Modifier.align(Alignment.TopCenter).onSizeChanged { medidaDoTopo = with(densidade) { it.height.toDp().value } }
            .statusBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp).then(deDia),
    )
    LinhaDeAcoes(
        { brincando = true }, { abrir(Rota.LOJA) },
        Modifier.align(Alignment.BottomCenter).onSizeChanged { medidaDeBaixo = with(densidade) { it.height.toDp().value } }
            .padding(start = 14.dp, end = 14.dp, bottom = 12.dp).then(deDia),
    )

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

    if (vendoFicha) FolhaDeBaixo({ vendoFicha = false }, filhote.nome) {
        Ficha(nivel, filhote.progresso(contrato), quanto, s.cuidados.total, { vendoFicha = false; atender(it) }) { vendoFicha = false; abrir(Rota.AJUSTES) }
    }
    if (brincando) FolhaDeBaixo({ brincando = false }, "Brincar") {
        Brincadeiras(filhote, contrato, agora, temTesouro) { brincando = false; abrir(it) }
    }
}

private const val ACORDADO = "Ele está sem sono"

/** Reservada para o balão mais alto; ele encosta embaixo. */
private val ALTURA_DO_BALAO = 96.dp

/** De 86% a 100% até o nível 8: dá para ver que ele cresceu, e ele nunca some na tela. */
internal fun tamanhoNoNivel(nivel: Int): Float = .86f + .14f * ((nivel - 1) / 7f).coerceIn(0f, 1f)

/** A alegria sai nas manias: pulando sem parar ele cansaria quem olha. */
private fun animacaoDo(jeito: Jeito) = when (jeito) {
    Jeito.FELIZ, Jeito.BEM -> Animacao.PARADO
    Jeito.FAMINTO, Jeito.SUJO, Jeito.CARENTE, Jeito.COM_SONO -> Animacao.TRISTE
}
