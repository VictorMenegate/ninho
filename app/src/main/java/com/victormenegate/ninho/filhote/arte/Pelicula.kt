package com.victormenegate.ninho.filhote.arte

import android.content.res.AssetManager
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.victormenegate.ninho.filhote.Lugar
import java.io.IOException
import org.json.JSONArray
import org.json.JSONObject

/** Onde prender algo num quadro. [x] e [y] vão de 0 a 1; [escala] é a largura do objeto em quadros. */
data class Ancora(val x: Float, val y: Float, val graus: Float, val escala: Float)

/** Os quadros de uma animação, em `assets/filhote/<id>/00.webp`, e as âncoras em `<id>.json`. */
class Pelicula private constructor(private val assets: AssetManager, private val id: String, json: JSONObject) {
    val quadros: Int = json.getInt("quadros")
    val fps: Int = json.getInt("fps")
    val volta: Boolean = json.getBoolean("volta")
    private val ancoras: Map<String, List<Ancora>> = json.getJSONObject("ancoras").let { todas ->
        todas.keys().asSequence().associateWith { nome -> todas.getJSONArray(nome).let { l -> List(l.length()) { ancora(l.getJSONArray(it)) } } }
    }

    fun ancora(lugar: Lugar, quadro: Int): Ancora? = ancoras[lugar.id]?.getOrNull(quadro)
    fun boca(quadro: Int): Ancora? = ancoras["boca"]?.getOrNull(quadro)

    fun quadro(i: Int): ImageBitmap {
        val caminho = "filhote/$id/%02d.webp".format(i)
        return guardados.get(caminho) ?: assets.open(caminho).use(BitmapFactory::decodeStream).asImageBitmap()
            .also { guardados.put(caminho, it) }
    }

    private fun ancora(a: JSONArray) =
        Ancora(a.getDouble(0).toFloat(), a.getDouble(1).toFloat(), a.getDouble(2).toFloat(), a.getDouble(3).toFloat())

    companion object {
        /** Cabe uma volta de duas animações: 40 quadros de 640 px dão uns 65 MB. */
        private val guardados = LruCache<String, ImageBitmap>(40)
        private val lidas = HashMap<String, Pelicula?>()

        /** `null` enquanto a arte dessa animação não existe. */
        fun de(assets: AssetManager, animacao: Animacao): Pelicula? = synchronized(lidas) {
            lidas.getOrPut(animacao.id) {
                try {
                    val texto = assets.open("filhote/${animacao.id}.json").bufferedReader().use { it.readText() }
                    Pelicula(assets, animacao.id, JSONObject(texto))
                } catch (_: IOException) {
                    null
                }
            }
        }
    }
}
