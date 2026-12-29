package com.victormenegate.ninho.tela.pecas

import android.annotation.SuppressLint
import android.content.Context
import android.util.LruCache
import android.util.TypedValue
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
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

/**
 * As imagens já abertas, para a tela que volta não decodificar tudo de novo no meio da transição:
 * `painterResource` só guarda a dele enquanto está à vista.
 */
private val abertas = object : LruCache<Any, ImageBitmap>((Runtime.getRuntime().maxMemory() / 1024 / 6).toInt()) {
    override fun sizeOf(chave: Any, imagem: ImageBitmap) = imagem.width * imagem.height * 4 / 1024
}

/** A imagem já aberta com esta [chave], ou a que [abrir] fizer agora. */
fun guardada(chave: Any, abrir: () -> ImageBitmap): ImageBitmap = abertas[chave] ?: abrir().also { abertas.put(chave, it) }

fun abrirImagem(contexto: Context, @DrawableRes id: Int): ImageBitmap = guardada(id) { ImageBitmap.imageResource(contexto.resources, id) }

/** O sistema pediu memória: o que está na tela continua lá, só o guardado sai. */
fun esquecerImagens() = abertas.evictAll()

@Composable
fun imagem(@DrawableRes id: Int): ImageBitmap {
    val contexto = LocalContext.current
    return remember(id) { abrirImagem(contexto, id) }
}

/** O mesmo que `painterResource`, com as imagens guardadas entre uma tela e outra. */
@Composable
fun pintura(@DrawableRes id: Int): Painter {
    val contexto = LocalContext.current
    val vetor = remember(id) { TypedValue().also { contexto.resources.getValue(id, it, true) }.string.endsWith(".xml") }
    return if (vetor) painterResource(id) else BitmapPainter(imagem(id))
}
