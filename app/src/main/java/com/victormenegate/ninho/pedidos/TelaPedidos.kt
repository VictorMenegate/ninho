package com.victormenegate.ninho.pedidos

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import com.google.firebase.firestore.FieldValue
import com.victormenegate.ninho.MainActivity
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.aviso.buscarAssimQueDer
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.aoVivo
import com.victormenegate.ninho.tela.pecas.Esperando

private const val UM_DIA_MS = 86_400_000L

@Composable
fun TelaPedidos(s: Sessao.Juntos, nav: Navegador) {
    // `null` enquanto não chegou, para a tela vazia não piscar.
    val pedidos by aoVivo<List<Pedido>?>(s, "pedidos", null) { pedidosDe(s) }
    val vales by aoVivo<List<Vale>?>(s, "vales", null) { valesDe(s) }
    val guardados by aoVivo<List<Guardado>?>(s, "guardados", null) { guardadosDe(s) }

    val contexto = LocalContext.current
    val notas = remember { contexto.getSharedPreferences("pedidos", Context.MODE_PRIVATE) }
    // Num aparelho novo só o último dia é novidade: o que já foi festejado no antigo não volta.
    var vistoAte by remember(s.uid) { mutableLongStateOf(notas.getLong(s.uid, System.currentTimeMillis() - UM_DIA_MS)) }

    val acoes = remember(s.casalId) {
        suspend fun chamar(nome: String, vararg dados: Pair<String, Any?>) {
            Nuvem.chamar(nome, mapOf(*dados))
            // Quem resolveu e já guardou o celular não ouve mais o banco, e a notificação presa ficaria com o que passou.
            if (!MainActivity.naFrente) buscarAssimQueDer(contexto)
        }
        Acoes(
            pedir = { id, titulo, tamanho, repete ->
                chamar("criarPedido", "id" to id, "titulo" to titulo, "tamanho" to tamanho.id, "repete" to repete?.id)
            },
            fazer = { chamar("fazerPedido", "pedido" to it) },
            confirmar = { id, ok -> chamar("confirmarPedido", "pedido" to id, "ok" to ok) },
            apagar = { chamar("apagarPedido", "pedido" to it) },
            parar = { chamar("pararRepeticao", "pedido" to it) },
            oferecer = { titulo, preco ->
                Nuvem.semEsperar(
                    "oferecendo vale",
                    Nuvem.noCasal(s, "vales").add(
                        mapOf("titulo" to titulo, "preco" to preco, "de" to s.uid, "em" to FieldValue.serverTimestamp()),
                    ),
                )
            },
            tirarVale = { Nuvem.semEsperar("tirando vale", Nuvem.noCasal(s, "vales").document(it).delete()) },
            comprar = { chamar("comprarVale", "vale" to it) },
            usar = { chamar("usarVale", "guardado" to it) },
            cumprir = { chamar("cumprirVale", "guardado" to it) },
        )
    }

    val p = pedidos
    val v = vales
    val g = guardados
    if (p == null || v == null || g == null) {
        Esperando()
        return
    }
    PedidosConteudo(
        s, p, v, g, acoes,
        vistoAte = vistoAte,
        aoVerGanhos = { vistoAte = it; notas.edit { putLong(s.uid, it) } },
        abrirLoja = { nav.abrir(Rota.LOJA) },
    )
}
