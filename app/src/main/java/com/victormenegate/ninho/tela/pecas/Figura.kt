package com.victormenegate.ninho.tela.pecas

import android.annotation.SuppressLint
import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.victormenegate.ninho.R

/** Desenho achado pelo nome, para o que vem do contrato ou do banco. Nome desconhecido vira uma estrela. */
@SuppressLint("DiscouragedApi")
@DrawableRes
fun figuraDe(contexto: Context, nome: String): Int =
    contexto.resources.getIdentifier(nome, "drawable", contexto.packageName).takeIf { it != 0 } ?: R.drawable.obj_estrela

@Composable
@DrawableRes
fun figura(nome: String): Int {
    val contexto = LocalContext.current
    return remember(nome) { figuraDe(contexto, nome) }
}
