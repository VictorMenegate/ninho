package com.victormenegate.ninho.filhote.arte

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.ui.geometry.Offset
import androidx.core.graphics.PathParser
import androidx.core.graphics.toColorInt
import org.json.JSONArray
import org.json.JSONObject

/** Quanto um osso saiu do repouso. O giro e a escala acontecem em volta do pivô dele. */
class Junta(var x: Float = 0f, var y: Float = 0f, var graus: Float = 0f, var sx: Float = 1f, var sy: Float = 1f, var alfa: Float = 1f) {
    fun copiar(o: Junta) {
        x = o.x; y = o.y; graus = o.graus; sx = o.sx; sy = o.sy; alfa = o.alfa
    }
}

/** A pose de um boneco num instante. Volta ao repouso a cada quadro, então a animação só diz o que muda. */
class Pose internal constructor(private val repouso: Map<String, Junta>) {
    private val juntas = repouso.mapValues { Junta() }

    /** Osso que este corpo não tem é ignorado: a mesma encenação serve para corpos diferentes. */
    private val nenhum = Junta()

    operator fun get(osso: String): Junta = juntas[osso] ?: nenhum

    fun repousar() {
        for ((nome, junta) in juntas) junta.copiar(repouso.getValue(nome))
        nenhum.copiar(NEUTRA)
    }

    private companion object {
        val NEUTRA = Junta()
    }
}

/**
 * Desenho vetorial articulado, lido de `assets/filhote/<nome>.json` (gerado por `arte/filhote`):
 * ossos em árvore e formas em ordem de pintura, cada uma presa a um osso. É um só por corpo no app inteiro,
 * e o widget e as figurinhas o desenham fora da linha da tela: um de cada vez.
 */
class Boneco(json: JSONObject) {
    private class Osso(val nome: String, val pai: Osso?, val px: Float, val py: Float, val base: Matrix?) {
        val matriz = Matrix()
        var alfa = 1f
    }

    private class Forma(val osso: Osso, val caminho: Path, val pincel: Paint, val recorte: Path?, val alfa: Float)

    private val quadroX: Float
    private val quadroY: Float
    private val lado: Float
    private val ossos = LinkedHashMap<String, Osso>()
    private val formas: List<Forma>
    private val primeiraDaCabeca: Int
    private val repouso: Map<String, Junta>

    init {
        json.getJSONArray("quadro").let { quadroX = it.numero(0); quadroY = it.numero(1); lado = it.numero(2) }
        for (o in json.getJSONArray("ossos").objetos()) {
            val nome = o.getString("id")
            val pivo = o.getJSONArray("pivo")
            val base = o.optJSONArray("base")?.let {
                Matrix().apply {
                    setRotate(it.numero(2), it.numero(3), it.numero(4))
                    preTranslate(it.numero(0), it.numero(1))
                    preScale(it.numero(5), it.numero(5), it.numero(3), it.numero(4))
                }
            }
            ossos[nome] = Osso(nome, ossos[o.optString("pai")], pivo.numero(0), pivo.numero(1), base)
        }
        val porId = HashMap<String, Path>()
        formas = json.getJSONArray("formas").objetos().map { f ->
            val caminho = PathParser.createPathFromPathData(f.getString("d"))
            if (f.has("id")) porId[f.getString("id")] = caminho
            Forma(
                ossos.getValue(f.getString("osso")),
                caminho,
                pincel(f),
                f.optString("dentro").takeIf { it.isNotEmpty() }?.let(porId::getValue),
                f.optDouble("alfa", 1.0).toFloat(),
            )
        }
        primeiraDaCabeca = formas.indexOfFirst { f -> generateSequence(f.osso) { it.pai }.any { it.nome == "cabeca" } }
        val r = json.getJSONObject("repouso")
        repouso = ossos.keys.associateWith { nome ->
            val j = r.optJSONObject(nome) ?: JSONObject()
            fun n(campo: String, padrao: Double) = j.optDouble(campo, padrao).toFloat()
            Junta(n("x", 0.0), n("y", 0.0), n("graus", 0.0), n("sx", 1.0), n("sy", 1.0), n("alfa", 1.0))
        }
    }

    fun novaPose() = Pose(repouso).apply { repousar() }

    private fun pincel(f: JSONObject) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        when (val t = f.get("tinta")) {
            is String -> color = t.toColorInt()
            is JSONObject -> {
                val em = t.getJSONArray("em")
                val cores = t.getJSONArray("cores")
                val tons = IntArray(cores.length()) { cor(cores.getJSONArray(it).getString(1)) }
                val onde = FloatArray(cores.length()) { cores.getJSONArray(it).numero(0) }
                shader = if (t.getString("tipo") == "linha") {
                    LinearGradient(em.numero(0), em.numero(1), em.numero(2), em.numero(3), tons, onde, Shader.TileMode.CLAMP)
                } else {
                    RadialGradient(em.numero(0), em.numero(1), em.numero(2), tons, onde, Shader.TileMode.CLAMP)
                }
            }
        }
        if (f.has("traco")) {
            style = Paint.Style.STROKE
            strokeWidth = f.getDouble("traco").toFloat()
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
    }

    /** O arquivo guarda `#RRGGBBAA`, como na web; o Android lê `#AARRGGBB`. */
    private fun cor(hex: String) = (if (hex.length == 9) "#" + hex.substring(7) + hex.substring(1, 7) else hex).toColorInt()

    private val mundo = Matrix()

    private fun articular(tamanho: Float, pose: Pose) {
        mundo.setScale(tamanho / lado, tamanho / lado)
        mundo.preTranslate(-quadroX, -quadroY)
        for (o in ossos.values) {
            val j = pose[o.nome]
            o.matriz.set(o.pai?.matriz ?: mundo)
            o.base?.let(o.matriz::preConcat)
            o.matriz.preTranslate(o.px + j.x, o.py + j.y)
            o.matriz.preRotate(j.graus)
            o.matriz.preScale(j.sx, j.sy)
            o.matriz.preTranslate(-o.px, -o.py)
            o.alfa = (o.pai?.alfa ?: 1f) * j.alfa
        }
    }

    /** Onde um ponto preso a [osso] foi parar, em fração do quadro. */
    @Synchronized
    fun ponto(pose: Pose, osso: String, x: Float, y: Float): Offset {
        articular(1f, pose)
        val p = floatArrayOf(x, y)
        ossos.getValue(osso).matriz.mapPoints(p)
        return Offset(p[0], p[1])
    }

    /** A roupa do pescoço entra atrás da cabeça; a da cabeça e a do rosto, por cima de tudo. */
    @Synchronized
    fun desenhar(tela: Canvas, tamanho: Float, pose: Pose, roupas: List<RoupaPosta> = emptyList()) {
        articular(tamanho, pose)
        formas.forEachIndexed { i, f ->
            if (i == primeiraDaCabeca) vestir(tela, roupas, noTronco = true)
            val alfa = f.osso.alfa * f.alfa
            if (alfa <= .01f) return@forEachIndexed
            tela.save()
            tela.concat(f.osso.matriz)
            f.recorte?.let(tela::clipPath)
            f.pincel.alpha = (alfa * 255).toInt()
            tela.drawPath(f.caminho, f.pincel)
            tela.restore()
        }
        vestir(tela, roupas, noTronco = false)
    }

    private val pincelDaRoupa = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private fun vestir(tela: Canvas, roupas: List<RoupaPosta>, noTronco: Boolean) {
        for (r in roupas) {
            if ((r.osso == "tronco") != noTronco) continue
            tela.save()
            tela.concat(ossos.getValue(r.osso).matriz)
            tela.rotate(r.graus, r.x, r.y)
            val escala = r.largura / r.imagem.width
            tela.translate(r.x - r.largura / 2, r.y - r.imagem.height * escala / 2)
            tela.scale(escala, escala)
            tela.drawBitmap(r.imagem, 0f, 0f, pincelDaRoupa)
            tela.restore()
        }
    }

    companion object {
        private val lidos = HashMap<Corpo, Boneco>()

        fun de(contexto: Context, corpo: Corpo): Boneco = synchronized(lidos) {
            lidos.getOrPut(corpo) {
                val texto = contexto.assets.open("filhote/${corpo.id}.json").bufferedReader().use { it.readText() }
                Boneco(JSONObject(texto))
            }
        }
    }
}

enum class Corpo(val id: String) { FRENTE("frente"), PERFIL("perfil"), DEITADO("deitado") }

/** Uma roupa já posicionada: centro, largura e giro nas medidas do desenho, no espaço de [osso]. */
class RoupaPosta(val imagem: Bitmap, val osso: String, val x: Float, val y: Float, val largura: Float, val graus: Float)

private fun JSONArray.numero(i: Int) = getDouble(i).toFloat()
private fun JSONArray.objetos() = List(length()) { getJSONObject(it) }
