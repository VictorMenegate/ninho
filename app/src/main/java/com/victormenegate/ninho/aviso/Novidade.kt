package com.victormenegate.ninho.aviso

import android.graphics.Bitmap
import com.victormenegate.ninho.Rota
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** O que o outro acabou de fazer, com o app já aberto: vira uma faixa no topo em vez de um aviso do sistema. */
class Novidade(val titulo: String, val texto: String?, val rota: Rota, val figura: Bitmap)

object Novidades {
    private val _agora = MutableStateFlow<Novidade?>(null)
    val agora: StateFlow<Novidade?> = _agora.asStateFlow()

    fun chegou(n: Novidade) { _agora.value = n }

    /** Só apaga a que a tela mostrou: outra pode ter chegado no meio. */
    fun vista(n: Novidade) { _agora.compareAndSet(n, null) }
}
