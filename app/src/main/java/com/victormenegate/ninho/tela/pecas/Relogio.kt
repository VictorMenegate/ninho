package com.victormenegate.ninho.tela.pecas

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.core.view.WindowCompat

/** Quantas camadas à vista têm fundo escuro. Uma festa por cima da casa não apaga o pedido da casa ao sair. */
private var pedidos = 0

/** Hora e bateria em branco enquanto o fundo é escuro. */
@Composable
fun RelogioClaro(claro: Boolean = true) {
    val janela = LocalActivity.current?.window ?: return
    DisposableEffect(janela, claro) {
        val barras = WindowCompat.getInsetsController(janela, janela.decorView)
        fun mudar(quanto: Int) {
            if (claro) pedidos += quanto
            barras.isAppearanceLightStatusBars = pedidos == 0
        }
        mudar(1)
        onDispose { mudar(-1) }
    }
}
