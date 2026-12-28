package com.victormenegate.ninho.tela

import android.content.Context
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.arte.Boneco
import com.victormenegate.ninho.filhote.arte.Corpo
import com.victormenegate.ninho.tela.pecas.abrirImagem

/** O que a casa vai desenhar, na ordem em que aparece. */
private val DA_CASA = listOf(
    R.drawable.cenario_sala, R.drawable.obj_pata, R.drawable.obj_lapis, R.drawable.obj_ossinho, R.drawable.obj_lista, R.drawable.obj_calendario,
    R.drawable.obj_fogo, R.drawable.obj_engrenagem, R.drawable.obj_sacola, R.drawable.obj_bolinha, R.drawable.obj_envelope,
)

/** Os cinco corpos pintados neste tamanho ocupam uns 18 MB. */
private const val MAIOR_FIGURA = 1080

/** Enquanto a sessão é lida, o filhote e a casa já vão sendo abertos fora da linha principal. */
fun aquecer(contexto: Context) {
    Corpo.entries.forEach { Boneco.de(contexto, it) }
    Contrato.de(contexto)
    DA_CASA.forEach { abrirImagem(contexto, it) }
    val largura = contexto.resources.displayMetrics.run { minOf(widthPixels, heightPixels) }
    Corpo.entries.forEach { Boneco.de(contexto, it).figurar((largura.coerceAtMost(MAIOR_FIGURA) * it.maior).toInt()) }
}
