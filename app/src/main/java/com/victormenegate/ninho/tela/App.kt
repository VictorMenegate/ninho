package com.victormenegate.ninho.tela

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.afazeres.TelaSorteio
import com.victormenegate.ninho.ajustes.FolhaDaConta
import com.victormenegate.ninho.ajustes.TelaAjustes
import com.victormenegate.ninho.album.TelaAlbum
import com.victormenegate.ninho.aviso.Novidades
import com.victormenegate.ninho.aviso.agendarChamado
import com.victormenegate.ninho.aviso.buscarDeHoraEmHora
import com.victormenegate.ninho.aviso.prenderPedidos
import com.victormenegate.ninho.aviso.recolherAvisos
import com.victormenegate.ninho.datas.agendarLembretes
import com.victormenegate.ninho.datas.datasDe
import com.victormenegate.ninho.datas.epocaEm
import com.victormenegate.ninho.desenho.TelaDesenhar
import com.victormenegate.ninho.desenho.TelaDesenhos
import com.victormenegate.ninho.filhote.brincar.TelaBanho
import com.victormenegate.ninho.filhote.brincar.TelaBolhas
import com.victormenegate.ninho.filhote.brincar.TelaBolinha
import com.victormenegate.ninho.filhote.brincar.TelaCabo
import com.victormenegate.ninho.filhote.brincar.TelaComer
import com.victormenegate.ninho.filhote.brincar.TelaCopinhos
import com.victormenegate.ninho.filhote.brincar.TelaDanca
import com.victormenegate.ninho.filhote.brincar.TelaEsconde
import com.victormenegate.ninho.filhote.brincar.TelaPasseio
import com.victormenegate.ninho.filhote.brincar.TelaPetiscos
import com.victormenegate.ninho.filhote.brincar.TelaTesouro
import com.victormenegate.ninho.filhote.brincar.TelaTruques
import com.victormenegate.ninho.filhote.casa.TelaCasa
import com.victormenegate.ninho.filhote.ninho.TelaNinho
import com.victormenegate.ninho.foto.TelaFoto
import com.victormenegate.ninho.humor.TelaHumor
import com.victormenegate.ninho.humor.lembrarHoje
import com.victormenegate.ninho.loja.TelaLoja
import com.victormenegate.ninho.mandar.MANDAR
import com.victormenegate.ninho.mercado.TelaMercado
import com.victormenegate.ninho.nosso.TelaNosso
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.pedidos.Espera
import com.victormenegate.ninho.pedidos.TelaPedidos
import com.victormenegate.ninho.pedidos.oQueEspera
import com.victormenegate.ninho.recados.TelaRecado
import com.victormenegate.ninho.tela.pecas.ALTURA_DA_BARRA
import com.victormenegate.ninho.tela.pecas.BarraDeBaixo
import com.victormenegate.ninho.tela.pecas.Esperando
import com.victormenegate.ninho.tela.pecas.Faixa
import com.victormenegate.ninho.tela.pecas.FaixaDeNovidade
import com.victormenegate.ninho.tela.pecas.MusicaDaqui
import com.victormenegate.ninho.tela.pecas.coberto
import com.victormenegate.ninho.tela.pecas.temBarra
import com.victormenegate.ninho.versao.Atualizador
import com.victormenegate.ninho.versao.procurarVersoes
import kotlinx.coroutines.delay

@Composable
fun App(pedida: Rota?, atendida: () -> Unit) {
    val fluxo = remember { Nuvem.sessao() }
    val sessao by fluxo.collectAsStateWithLifecycle(Sessao.Carregando)
    val saindo by Nuvem.saindo.collectAsStateWithLifecycle()

    TemaNinho((sessao as? Sessao.Juntos)?.minhaCor ?: Paleta.AZUL) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            when (val s = if (saindo) null else sessao) {
                null -> Esperando("Saindo…")
                Sessao.Carregando -> Esperando()
                Sessao.Fora -> TelaEntrar()
                is Sessao.SemCasal -> TelaConectar(s.antes)
                is Sessao.Juntos -> {
                    PrepararAvisos(s)
                    val nav = rememberSaveable(saver = Navegador.Guardar) { Navegador() }
                    LaunchedEffect(pedida) {
                        if (pedida != null) {
                            nav.abrir(pedida)
                            atendida()
                        }
                    }
                    BackHandler(nav.podeVoltar, nav::voltar)
                    Box(Modifier.coberto(esperandoPar)) { Telas(s, nav) }
                    // A janela do sistema por cima da festa a estragaria, e ela só acontece uma vez.
                    if (esperandoPar) FestaDoEncontro(s) else ConviteParaAvisos(s.outroNome)
                }
            }
            FolhaDaConta()
        }
    }
}

/** Cada tela cuida do recuo de cima. As abas não precisam do recuo de baixo: a barra já o ocupa. */
@Composable
private fun Telas(s: Sessao.Juntos, nav: Navegador) = Box(Modifier.fillMaxSize()) {
    val contexto = LocalContext.current
    val hoje = lembrarHoje(s)
    // À meia-noite, o pedido que se repete volta a esperar por alguém sem nada mudar no banco.
    val esperando by aoVivo<List<Espera>?>(s, "esperando/$hoje", null) { oQueEspera(s, hoje) }
    LaunchedEffect(esperando) { esperando?.let { prenderPedidos(contexto, it) } }
    val datas by aoVivo(s, "datas", emptyList()) { datasDe(s) }
    val novidade by Novidades.agora.collectAsStateWithLifecycle()
    // Quem já está na tela vê a novidade acontecer ali mesmo.
    LaunchedEffect(novidade, nav.atual) { novidade?.takeIf { nav.atual.mostra(it.rota) }?.let(Novidades::vista) }
    RecolherAoVer(nav.atual)
    MusicaDaqui(musicaDe(nav.atual))
    Trocas(nav) { Tela(it, s, nav) }
    AnimatedVisibility(
        nav.atual.temBarra, Modifier.align(Alignment.BottomCenter),
        enter = slideInVertically(spring(dampingRatio = .8f, stiffness = 500f)) { it },
        exit = slideOutVertically(tween(120)) { it },
    ) { BarraDeBaixo(nav.atual, nav::abrir, pendentes = esperando.orEmpty().size, epoca = epocaEm(hoje, datas)) }
    FaixaDeNovidade(
        novidade?.takeIf { !nav.atual.mostra(it.rota) }, s.corDoOutro.forte,
        abrir = { nav.abrir(it.rota); Novidades.vista(it) },
        sumiu = Novidades::vista,
        Modifier.align(Alignment.TopCenter),
    )
}

/** A tela de agora. Quem volta a acha como deixou: a rolagem, a opção. Fora da pilha, ou aberta por um aviso, começa do zero. */
@Composable
internal fun Trocas(nav: Navegador, tela: @Composable (Rota) -> Unit) {
    val guardado = rememberSaveableStateHolder()
    LaunchedEffect(nav.pilha) {
        // Quem troca o desenho pela foto acha o desenho na volta, e o contrário.
        val guardadas = nav.pilha.toSet() + if (nav.pilha.any { it in MANDAR }) MANDAR else emptySet()
        (Rota.entries - guardadas + Rota.DESENHO).forEach { guardado.removeState(it.id) }
    }
    AnimatedContent(
        nav.atual,
        Modifier.fillMaxSize(),
        transitionSpec = {
            // Entre as de mandar, a nova aparece por cima da outra: assim o alto, que é o mesmo, não pisca.
            if (initialState in MANDAR && targetState in MANDAR) fadeIn(tween(160)) togetherWith fadeOut(tween(1, 160))
            else (fadeIn(tween(160)) + scaleIn(spring(dampingRatio = .8f, stiffness = 700f), .97f)) togetherWith fadeOut(tween(90))
        },
        label = "telas",
    ) { rota ->
        // O lugar da barra vai com a tela, não com o destino: senão a que sai muda de tamanho no caminho.
        val embaixo = if (rota.temBarra) Modifier.navigationBarsPadding().padding(bottom = ALTURA_DA_BARRA) else Modifier
        guardado.SaveableStateProvider(rota.id) {
            Box(Modifier.fillMaxSize().then(if (rota in MANDAR) Modifier.background(paleta.fundo) else embaixo)) { tela(rota) }
        }
    }
}

@Composable
private fun Tela(rota: Rota, s: Sessao.Juntos, nav: Navegador) = when (rota) {
    Rota.CASA -> TelaCasa(s, nav)
    Rota.DESENHAR -> TelaDesenhar(s, nav)
    Rota.DESENHOS -> TelaDesenhos(s, nav)
    Rota.DESENHO -> TelaDesenhos(s, nav, chegou = true)
    Rota.PEDIDOS -> TelaPedidos(s, nav)
    Rota.NOSSO -> TelaNosso(s, nav)
    Rota.HUMOR -> TelaHumor(s, nav)
    Rota.LOJA -> TelaLoja(s, nav)
    Rota.NINHO -> TelaNinho(s, nav)
    Rota.RECADO -> TelaRecado(s, nav)
    Rota.AJUSTES -> TelaAjustes(s, nav)
    Rota.COMER -> TelaComer(s, nav)
    Rota.BANHO -> TelaBanho(s, nav)
    Rota.BOLINHA -> TelaBolinha(s, nav)
    Rota.CABO -> TelaCabo(s, nav)
    Rota.PASSEIO -> TelaPasseio(s, nav)
    Rota.TRUQUES -> TelaTruques(s, nav)
    Rota.ESCONDE -> TelaEsconde(s, nav)
    Rota.PETISCOS -> TelaPetiscos(s, nav)
    Rota.COPINHOS -> TelaCopinhos(s, nav)
    Rota.BOLHAS -> TelaBolhas(s, nav)
    Rota.DANCA -> TelaDanca(s, nav)
    Rota.TESOURO -> TelaTesouro(s, nav)
    Rota.ALBUM -> TelaAlbum(s, nav)
    Rota.FOTO -> TelaFoto(s, nav)
    Rota.MERCADO -> TelaMercado(s, nav)
    Rota.SORTEIO -> TelaSorteio(s, nav)
}

/** A música é dele: toca em casa, na loja e nos jogos. Onde se escreve, se desenha ou se lê, silêncio. */
internal fun musicaDe(rota: Rota): Faixa? = when (rota) {
    Rota.CASA, Rota.LOJA, Rota.NINHO, Rota.ALBUM, Rota.AJUSTES, Rota.COMER, Rota.BANHO -> Faixa.CASA
    Rota.BOLINHA, Rota.CABO, Rota.TRUQUES, Rota.ESCONDE, Rota.TESOURO, Rota.PETISCOS, Rota.COPINHOS, Rota.BOLHAS, Rota.SORTEIO ->
        Faixa.BRINCAR
    Rota.PASSEIO -> Faixa.PASSEIO
    // Quem põe a música da dança é a própria tela, na hora em que ela começa.
    Rota.DANCA -> null
    Rota.DESENHAR, Rota.DESENHOS, Rota.DESENHO, Rota.PEDIDOS, Rota.NOSSO, Rota.HUMOR, Rota.RECADO, Rota.FOTO, Rota.MERCADO -> null
}

/** Ver é ficar na tela: a casa aparece por um instante a caminho da que o aviso ou o widget pediu, e isso não conta. */
@Composable
internal fun RecolherAoVer(rota: Rota) {
    val contexto = LocalContext.current
    val ciclo = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(rota) {
        ciclo.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            delay(1_000)
            recolherAvisos(contexto, rota)
        }
    }
}

@Composable
private fun PrepararAvisos(s: Sessao.Juntos) {
    val contexto = LocalContext.current
    LaunchedEffect(s.uid) {
        buscarDeHoraEmHora(contexto)
        agendarLembretes(contexto)
        agendarChamado(contexto)
        procurarVersoes(contexto)
        runCatching { Atualizador.procurar(contexto) }.onFailure { Log.w("App", "procurando versão nova", it) }
        runCatching { Nuvem.pedirRegistro() }.onFailure { Log.w("App", "registrando aparelho", it) }
    }
}
