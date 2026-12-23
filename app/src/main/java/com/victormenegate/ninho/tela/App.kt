package com.victormenegate.ninho.tela

import android.Manifest
import android.os.Build
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.ajustes.TelaAjustes
import com.victormenegate.ninho.aviso.buscarDeHoraEmHora
import com.victormenegate.ninho.datas.agendarLembretes
import com.victormenegate.ninho.desenho.TelaDesenhar
import com.victormenegate.ninho.desenho.TelaDesenhos
import com.victormenegate.ninho.filhote.brincar.TelaBanho
import com.victormenegate.ninho.filhote.brincar.TelaBolinha
import com.victormenegate.ninho.filhote.brincar.TelaCabo
import com.victormenegate.ninho.filhote.brincar.TelaComer
import com.victormenegate.ninho.filhote.brincar.TelaPasseio
import com.victormenegate.ninho.filhote.brincar.TelaTruques
import com.victormenegate.ninho.filhote.casa.TelaCasa
import com.victormenegate.ninho.humor.TelaHumor
import com.victormenegate.ninho.loja.TelaLoja
import com.victormenegate.ninho.nosso.TelaNosso
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.pedidos.TelaPedidos
import com.victormenegate.ninho.recados.TelaRecado
import com.victormenegate.ninho.tela.pecas.ALTURA_DA_BARRA
import com.victormenegate.ninho.tela.pecas.BarraDeBaixo
import com.victormenegate.ninho.tela.pecas.temBarra

@Composable
fun App(pedida: Rota?, atendida: () -> Unit) {
    val fluxo = remember { Nuvem.sessao() }
    val sessao by fluxo.collectAsStateWithLifecycle(Sessao.Carregando)

    TemaNinho((sessao as? Sessao.Juntos)?.minhaCor ?: Paleta.AZUL) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            when (val s = sessao) {
                Sessao.Carregando -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
                Sessao.Fora -> TelaEntrar()
                is Sessao.SemCasal -> TelaConectar()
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
                    Telas(s, nav)
                    FestaDoEncontro(s)
                }
            }
        }
    }
}

/** Cada tela cuida do recuo de cima. As abas não precisam do recuo de baixo: a barra já o ocupa. */
@Composable
private fun Telas(s: Sessao.Juntos, nav: Navegador) = Box(Modifier.fillMaxSize()) {
    AnimatedContent(
        nav.atual,
        Modifier.fillMaxSize(),
        transitionSpec = {
            (fadeIn(tween(160)) + scaleIn(spring(dampingRatio = .8f, stiffness = 700f), .97f)) togetherWith fadeOut(tween(90))
        },
        label = "telas",
    ) { rota ->
        // O lugar da barra vai com a tela, não com o destino: senão a que sai muda de tamanho no caminho.
        val embaixo = if (rota.temBarra) Modifier.navigationBarsPadding().padding(bottom = ALTURA_DA_BARRA) else Modifier
        Box(Modifier.fillMaxSize().then(embaixo)) {
            when (rota) {
                Rota.CASA -> TelaCasa(s, nav)
                Rota.DESENHAR -> TelaDesenhar(s, nav)
                Rota.DESENHOS -> TelaDesenhos(s, nav)
                Rota.PEDIDOS -> TelaPedidos(s, nav)
                Rota.NOSSO -> TelaNosso(s, nav)
                Rota.HUMOR -> TelaHumor(s, nav)
                Rota.LOJA -> TelaLoja(s, nav)
                Rota.RECADO -> TelaRecado(s, nav)
                Rota.AJUSTES -> TelaAjustes(s, nav)
                Rota.COMER -> TelaComer(s, nav)
                Rota.BANHO -> TelaBanho(s, nav)
                Rota.BOLINHA -> TelaBolinha(s, nav)
                Rota.CABO -> TelaCabo(s, nav)
                Rota.PASSEIO -> TelaPasseio(s, nav)
                Rota.TRUQUES -> TelaTruques(s, nav)
            }
        }
    }
    AnimatedVisibility(
        nav.atual.temBarra, Modifier.align(Alignment.BottomCenter),
        enter = slideInVertically(spring(dampingRatio = .8f, stiffness = 500f)) { it },
        exit = slideOutVertically(tween(120)) { it },
    ) { BarraDeBaixo(nav.atual, nav::abrir) }
}

@Composable
private fun PrepararAvisos(s: Sessao.Juntos) {
    val contexto = LocalContext.current
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(s.uid) {
        if (Build.VERSION.SDK_INT >= 33) pedir.launch(Manifest.permission.POST_NOTIFICATIONS)
        buscarDeHoraEmHora(contexto)
        agendarLembretes(contexto)
        runCatching { Nuvem.pedirRegistro() }.onFailure { Log.w("App", "registrando aparelho", it) }
    }
}
