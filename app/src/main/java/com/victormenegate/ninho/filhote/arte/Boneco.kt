package com.victormenegate.ninho.filhote.arte

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.geometry.Offset
import androidx.core.graphics.PathParser
import androidx.core.graphics.toColorInt
import com.victormenegate.ninho.tela.pecas.PISADA
import com.victormenegate.ninho.tela.pecas.sombra
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import org.json.JSONArray
import org.json.JSONObject

/** A que altura do chão, em fração do quadro, uma sola já não faz sombra própria. */
private const val DESCOLA = .05f

/** Quanto a cabeça desce, em fração do quadro, até a sombra dela no pescoço começar a sumir e até sumir de vez. */
private const val DESCOBRE = .02f
private const val DESCOBERTO = .11f

/** Quanto um osso saiu do repouso. O giro e a escala acontecem em volta do pivô dele. */
class Junta(var x: Float = 0f, var y: Float = 0f, var graus: Float = 0f, var sx: Float = 1f, var sy: Float = 1f, var alfa: Float = 1f) {
    fun copiar(o: Junta) {
        x = o.x; y = o.y; graus = o.graus; sx = o.sx; sy = o.sy; alfa = o.alfa
    }

    /** Anda [quanto] do caminho até [o]. O que aparece e o que some fica como está. */
    internal fun ir(o: Junta, quanto: Float) {
        x += (o.x - x) * quanto
        y += (o.y - y) * quanto
        graus += (o.graus - graus) * quanto
        sx += (o.sx - sx) * quanto
        sy += (o.sy - sy) * quanto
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

    fun copiar(outra: Pose) {
        for ((nome, junta) in juntas) junta.copiar(outra.juntas.getValue(nome))
    }

    /**
     * Fica no caminho entre [saida] e esta: 0 é lá, 1 é aqui. O que aparece ou some troca de uma vez, no meio; o olho que
     * muda de desenho fecha até lá e abre de novo. [olhos] é por onde vão os olhos, que não esperam o resto do corpo.
     */
    fun vir(saida: Pose, quanto: Float, olhos: Float = quanto) {
        val outroE = olhoQueSeVe(OLHOS_E) != saida.olhoQueSeVe(OLHOS_E)
        val outroD = olhoQueSeVe(OLHOS_D) != saida.olhoQueSeVe(OLHOS_D)
        // Pego no meio de uma piscada, o mesmo olho só acaba de abrir.
        val doOlho = if (outroE || outroD) olhos else min(1f, 3 * olhos)
        var trocam = 0
        for (i in ERGUIDAS.indices) if (trocar(ERGUIDAS[i], saida, quanto)) trocam = trocam or (1 shl i)
        for ((nome, j) in juntas) {
            val erguida = DA_ERGUIDA[nome]
            if (erguida != null && trocam shr erguida and 1 == 1) continue
            val la = saida.juntas.getValue(nome)
            val k = if (nome in DOS_OLHOS) doOlho else quanto
            j.ir(la, 1 - k)
            if (k < .5f) j.alfa = la.alfa
        }
        if (outroE) apertar(OLHOS_E, olhos)
        if (outroD) apertar(OLHOS_D, olhos)
    }

    /**
     * A perna do chão e a erguida, uma no lugar da outra, se [saida] mostra a que esta não mostra. Quem sai vai primeiro até
     * onde as duas se parecem, a do chão encolhida e a erguida dobrada embaixo, e só dali vem a outra.
     */
    private fun trocar(e: Erguida, saida: Pose, quanto: Float): Boolean {
        val erguida = this[e.ossos[0]].alfa
        val erguidaLa = saida[e.ossos[0]].alfa
        if (erguida == erguidaLa) return false
        val vai = rampa(quanto, 0f, TROCA_A_PATA)
        val vem = rampa(quanto, TROCA_A_PATA, 1f)
        val noChao = this[e.noChao]
        noChao.ir(saida[e.noChao], 1 - if (erguida > .5f) vai else vem)
        for (i in e.ossos.indices) with(this[e.ossos[i]]) {
            if (erguida > .5f) return@with ir(e.dobrada[i], 1 - vem)
            copiar(e.dobrada[i])
            ir(saida[e.ossos[i]], 1 - vai)
        }
        if (quanto < TROCA_A_PATA) {
            noChao.alfa = saida[e.noChao].alfa
            this[e.ossos[0]].alfa = erguidaLa
        }
        return true
    }

    /**
     * Vai ao encontro de [outra], que é de outro corpo: em .5 a cabeça e a boca das duas estão do mesmo jeito. O resto não
     * tem par do lado de lá e, nesse ponto, está em repouso.
     */
    internal fun encontrar(outra: Pose, quanto: Float) {
        for ((nome, j) in juntas) {
            val la = if (nome in EM_TODO_CORPO) outra.juntas[nome] else null
            if (la != null) j.ir(la, quanto) else j.ir(repouso.getValue(nome), 2 * quanto)
        }
    }

    /** Volta parte do caminho ao repouso: em 1 não sobra nada do que a encenação pediu. */
    internal fun acalmar(quanto: Float) {
        for ((nome, j) in juntas) j.ir(repouso.getValue(nome), quanto)
    }

    private fun olhoQueSeVe(olhos: Array<String>): Int {
        for (i in olhos.indices) if (this[olhos[i]].alfa > .5f) return i
        return -1
    }

    /** A pálpebra no meio da troca de um olho por outro: em 0 e em 1 não aparece, em .5 está quase fechada. */
    internal fun apertar(olhos: Array<String>, quanto: Float) {
        for (o in olhos) this[o].sy *= .16f + .84f * abs(2 * quanto - 1)
    }

    private companion object {
        val NEUTRA = Junta()
        val DOS_OLHOS = setOf(*OLHOS_E, *OLHOS_D)

        /** De qual das [ERGUIDAS] é cada osso. */
        val DA_ERGUIDA = HashMap<String, Int>().apply {
            ERGUIDAS.forEachIndexed { i, e ->
                put(e.noChao, i)
                for (osso in e.ossos) put(osso, i)
            }
        }
        const val TROCA_A_PATA = .4f
        val EM_TODO_CORPO = setOf("tudo", "cabeca", "rosto", "queixo")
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

    private class Forma(val caminho: Path, val pincel: Paint, val recorte: Path?, val alfa: Float)

    /** Formas seguidas do mesmo osso, e a figura delas já pintadas, quando houver. */
    private class Peca(val osso: Osso, val formas: List<Forma>) {
        @Volatile var figura: Figura? = null
    }

    /** O ponto de [osso] que encosta no chão e a largura do que encosta. */
    private class Sola(val osso: Osso, val x: Float, val y: Float, val largura: Float) {
        /** Onde ela está agora e, em [chao], a altura em que ela pisa quando ele está em repouso: tudo em fração do quadro. */
        var agoraX = 0f
        var agoraY = 0f
        var chao = 0f
    }

    /** [caixa] é o lugar da imagem nas medidas do desenho. */
    private class Figura(val imagem: Bitmap, val caixa: RectF)

    private val quadroX: Float
    private val quadroY: Float
    private val lado: Float
    private val ossos = LinkedHashMap<String, Osso>()
    private val pecas: List<Peca>
    private val depoisDoPescoco: Int
    private val repouso: Map<String, Junta>
    private val solas: List<Sola>
    private val cabeca: Osso
    private val cabecaEmRepouso: Float

    /** A sombra da cabeça, no corpo em que ela sai da frente do pescoço para ir ao chão. */
    private val pescoco: Osso?
    private val mundo = Matrix()
    private val ponto = FloatArray(2)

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
        val juntas = ArrayList<Pair<Osso, MutableList<Forma>>>()
        for (f in json.getJSONArray("formas").objetos()) {
            val osso = ossos.getValue(f.getString("osso"))
            val caminho = PathParser.createPathFromPathData(f.getString("d"))
            if (f.has("id")) porId[f.getString("id")] = caminho
            if (juntas.lastOrNull()?.first !== osso) juntas += osso to mutableListOf()
            val recorte = f.optString("dentro").takeIf { it.isNotEmpty() }?.let(porId::getValue)
            juntas.last().second += Forma(caminho, pincel(f), recorte, f.optDouble("alfa", 1.0).toFloat())
        }
        pecas = juntas.map { (osso, formas) -> Peca(osso, formas) }
        val daCabeca = pecas.indices.filter { i -> generateSequence(pecas[i].osso) { it.pai }.any { it.nome == "cabeca" } }
        depoisDoPescoco = if ("nuca" in ossos) daCabeca.last() + 1 else daCabeca.first()
        val r = json.getJSONObject("repouso")
        repouso = ossos.keys.associateWith { nome ->
            val j = r.optJSONObject(nome) ?: JSONObject()
            fun n(campo: String, padrao: Double) = j.optDouble(campo, padrao).toFloat()
            Junta(n("x", 0.0), n("y", 0.0), n("graus", 0.0), n("sx", 1.0), n("sy", 1.0), n("alfa", 1.0))
        }
        solas = json.getJSONArray("solas").let { l -> List(l.length()) { l.getJSONArray(it) } }
            .map { Sola(ossos.getValue(it.getString(0)), it.numero(1), it.numero(2), it.numero(3) / lado) }
        articular(1f, novaPose())
        acharSolas(1f)
        for (s in solas) s.chao = s.agoraY
        cabeca = ossos.getValue("cabeca")
        cabecaEmRepouso = alturaDaCabeca(1f)
        pescoco = ossos["pescoco"]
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

    /** Põe os ossos no lugar para as [Molas], que perguntam a seguir por [presoAoDeCima]. */
    internal fun articular(pose: Pose) = articular(lado, pose)

    /** Leva [pontos], contados da raiz de [osso] e presos ao osso de cima dele, para [la], nas medidas do desenho. */
    internal fun presoAoDeCima(osso: String, pontos: FloatArray, la: FloatArray): Boolean {
        val o = ossos[osso] ?: return false
        for (i in la.indices) la[i] = pontos.getOrElse(i) { EIXOS[i] } + if (i % 2 == 0) o.px else o.py
        (o.pai?.matriz ?: mundo).mapPoints(la)
        return true
    }

    /** Onde um ponto preso a [osso] foi parar, em fração do quadro. */
    @Synchronized
    fun ponto(pose: Pose, osso: String, x: Float, y: Float): Offset {
        articular(1f, pose)
        val p = floatArrayOf(x, y)
        ossos.getValue(osso).matriz.mapPoints(p)
        return Offset(p[0], p[1])
    }

    /** Onde ela se prende, em fração do quadro. */
    private fun alturaDaCabeca(tamanho: Float): Float {
        ponto[0] = cabeca.px
        ponto[1] = cabeca.py
        cabeca.matriz.mapPoints(ponto)
        return ponto[1] / tamanho
    }

    private fun acharSolas(tamanho: Float) {
        for (s in solas) {
            ponto[0] = s.x
            ponto[1] = s.y
            s.osso.matriz.mapPoints(ponto)
            s.agoraX = ponto[0] / tamanho
            s.agoraY = ponto[1] / tamanho
        }
    }

    /**
     * A sombra dele, com os ossos já no lugar: uma larga e fraca, do corpo, e uma curta e escura colada em cada sola, que
     * some quando ela sai do chão. É essa que o faz pisar: só com a larga ele parece solto no ar. O chão está [abaixo] do
     * normal quando quem chama o ergueu.
     */
    private fun sombrear(tela: Canvas, tamanho: Float, abaixo: Float) {
        acharSolas(tamanho)
        var esquerda = 1f
        var direita = 0f
        var ar = 1f
        for (s in solas) {
            esquerda = min(esquerda, s.agoraX - s.largura / 2)
            direita = max(direita, s.agoraX + s.largura / 2)
            ar = min(ar, s.chao - s.agoraY + abaixo)
        }
        ar = ar.coerceAtLeast(0f)
        val perto = (1 - 3 * ar).coerceAtLeast(.3f)
        tela.sombra((esquerda + direita) / 2 * tamanho, (CHAO - .022f + abaixo) * tamanho, (1.1f * (direita - esquerda) + .1f) * (1 - ar) * tamanho, .8f * perto)
        for (s in solas) {
            val colada = 1 - (s.chao - s.agoraY + abaixo) / DESCOLA
            if (colada > 0) tela.sombra(s.agoraX * tamanho, (s.chao + abaixo) * tamanho, s.largura * tamanho, colada.coerceAtMost(1f), PISADA)
        }
    }

    /**
     * Pinta cada peça uma vez, no tamanho de um quadro de [largura] pixels. Daí em diante a tela só gira as figuras,
     * que custa bem menos que refazer traço, degradê e recorte a cada quadro. Leva um tempo: chame fora da linha da tela.
     */
    fun figurar(largura: Int) {
        val escala = largura / lado
        for (p in pecas) if (p.figura == null) p.figura = synchronized(this) { figura(p.formas, escala) }
    }

    private fun figura(formas: List<Forma>, escala: Float): Figura {
        val tudo = RectF()
        val uma = RectF()
        val dentro = RectF()
        for (f in formas) {
            f.caminho.computeBounds(uma, true)
            uma.inset(-f.pincel.strokeWidth / 2, -f.pincel.strokeWidth / 2)
            f.recorte?.computeBounds(dentro, true)
            if (f.recorte == null || uma.intersect(dentro)) tudo.union(uma)
        }
        // A sobra vazia em volta é o que deixa o contorno macio quando a figura gira.
        val x = tudo.left - 2 / escala
        val y = tudo.top - 2 / escala
        val largura = ceil(tudo.width() * escala).toInt() + 4
        val altura = ceil(tudo.height() * escala).toInt() + 4
        val imagem = Bitmap.createBitmap(largura, altura, Bitmap.Config.ARGB_8888)
        val tela = Canvas(imagem)
        tela.scale(escala, escala)
        tela.translate(-x, -y)
        for (f in formas) pintar(tela, f, 1f)
        imagem.setHasMipMap(true)
        imagem.prepareToDraw()
        return Figura(imagem, RectF(x, y, x + largura / escala, y + altura / escala))
    }

    private fun pintar(tela: Canvas, f: Forma, alfa: Float) {
        f.pincel.alpha = (alfa * f.alfa * 255).toInt()
        if (f.recorte == null) return tela.drawPath(f.caminho, f.pincel)
        tela.save()
        tela.clipPath(f.recorte)
        tela.drawPath(f.caminho, f.pincel)
        tela.restore()
    }

    /**
     * A roupa do pescoço entra atrás da cabeça ou, de costas, por cima da nuca; a da cabeça e a do rosto, por cima
     * de tudo. As figuras prontas só servem à tela: widget, aviso e figurinha saem dos traços, nítidos em qualquer tamanho.
     * Com [chao], ele faz sombra: é quanto o chão está abaixo do normal, em fração do quadro.
     */
    @Synchronized
    fun desenhar(
        tela: Canvas,
        tamanho: Float,
        pose: Pose,
        roupas: List<RoupaPosta> = emptyList(),
        prontas: Boolean = tela.isHardwareAccelerated,
        chao: Float? = null,
    ) {
        articular(tamanho, pose)
        if (pescoco != null) pescoco.alfa *= 1 - rampa(alturaDaCabeca(tamanho) - cabecaEmRepouso, DESCOBRE, DESCOBERTO)
        if (chao != null) sombrear(tela, tamanho, chao)
        pecas.forEachIndexed { i, p ->
            if (i == depoisDoPescoco) vestir(tela, roupas, noTronco = true)
            val alfa = p.osso.alfa
            if (alfa <= .01f) return@forEachIndexed
            tela.save()
            tela.concat(p.osso.matriz)
            val figura = if (prontas) p.figura else null
            if (figura == null) {
                for (f in p.formas) pintar(tela, f, alfa)
            } else {
                pincelDaFigura.alpha = (alfa * 255).toInt()
                tela.drawBitmap(figura.imagem, null, figura.caixa, pincelDaFigura)
            }
            tela.restore()
        }
        vestir(tela, roupas, noTronco = false)
    }

    private val pincelDaFigura = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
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
            r.recorte?.let(tela::clipPath)
            tela.drawBitmap(r.imagem, 0f, 0f, pincelDaRoupa)
            tela.restore()
        }
    }

    companion object {
        /** Depois da ponta: a raiz e cem passos para cada lado. */
        private val EIXOS = floatArrayOf(0f, 0f, 0f, 0f, 100f, 0f, 0f, 100f)
        private val lidos = HashMap<Corpo, Boneco>()

        fun de(contexto: Context, corpo: Corpo): Boneco = synchronized(lidos) {
            lidos.getOrPut(corpo) {
                val texto = contexto.assets.open("filhote/${corpo.id}.json").bufferedReader().use { it.readText() }
                Boneco(JSONObject(texto))
            }
        }
    }
}

/** [maior] é o maior tamanho em que ele aparece assim, em fração da largura da tela. */
enum class Corpo(val id: String, val maior: Float = 1f) {
    FRENTE("frente"), PERFIL("perfil"), DEITADO("deitado"), COSTAS("costas", .7f), VINDO("vindo", .7f),

    /** De perfil, com o focinho no chão. */
    RASTRO("rastro", .7f),

    /** De costas no chão, de lado para nós. */
    BARRIGA("barriga"),
}

/** Uma roupa já posicionada: centro, largura e giro nas medidas do desenho, no espaço de [osso]. [recorte] é nos pontos da imagem. */
class RoupaPosta(
    val imagem: Bitmap,
    val osso: String,
    val x: Float,
    val y: Float,
    val largura: Float,
    val graus: Float,
    val recorte: Path? = null,
)

private fun JSONArray.numero(i: Int) = getDouble(i).toFloat()
private fun JSONArray.objetos() = List(length()) { getJSONObject(it) }
