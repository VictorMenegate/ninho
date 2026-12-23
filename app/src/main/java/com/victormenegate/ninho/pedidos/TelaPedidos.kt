package com.victormenegate.ninho.pedidos

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.firebase.firestore.FieldValue
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao

private const val UM_DIA_MS = 86_400_000L

@Composable
fun TelaPedidos(s: Sessao.Juntos, nav: Navegador) {
    // `null` enquanto não chegou, para a tela vazia não piscar.
    val pedidos by remember(s.casalId) { pedidosDe(s) }.collectAsStateWithLifecycle(null)
    val vales by remember(s.casalId) { valesDe(s) }.collectAsStateWithLifecycle(null)
    val guardados by remember(s.casalId) { guardadosDe(s) }.collectAsStateWithLifecycle(null)

    val contexto = LocalContext.current
    val notas = remember { contexto.getSharedPreferences("pedidos", Context.MODE_PRIVATE) }
    // Num aparelho novo só o último dia é novidade: o que já foi festejado no antigo não volta.
    var vistoAte by remember(s.uid) { mutableLongStateOf(notas.getLong(s.uid, System.currentTimeMillis() - UM_DIA_MS)) }

    val acoes = remember(s.casalId) {
        Acoes(
            pedir = { id, titulo, tamanho ->
                Nuvem.chamar("criarPedido", mapOf("id" to id, "titulo" to titulo, "tamanho" to tamanho.id))
            },
            fazer = { Nuvem.chamar("fazerPedido", mapOf("pedido" to it)) },
            confirmar = { id, ok -> Nuvem.chamar("confirmarPedido", mapOf("pedido" to id, "ok" to ok)) },
            apagar = { Nuvem.chamar("apagarPedido", mapOf("pedido" to it)) },
            oferecer = { titulo, preco ->
                Nuvem.semEsperar(
                    "oferecendo vale",
                    Nuvem.noCasal(s, "vales").add(
                        mapOf("titulo" to titulo, "preco" to preco, "de" to s.uid, "em" to FieldValue.serverTimestamp()),
                    ),
                )
            },
            tirarVale = { Nuvem.semEsperar("tirando vale", Nuvem.noCasal(s, "vales").document(it).delete()) },
            comprar = { Nuvem.chamar("comprarVale", mapOf("vale" to it)) },
            usar = { Nuvem.chamar("usarVale", mapOf("guardado" to it)) },
            cumprir = { Nuvem.chamar("cumprirVale", mapOf("guardado" to it)) },
        )
    }

    val p = pedidos
    val v = vales
    val g = guardados
    if (p == null || v == null || g == null) {
        Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        return
    }
    PedidosConteudo(
        s, p, v, g, acoes,
        vistoAte = vistoAte,
        aoVerGanhos = { vistoAte = it; notas.edit { putLong(s.uid, it) } },
        abrirLoja = { nav.abrir(Rota.LOJA) },
    )
}
