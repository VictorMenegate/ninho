package com.victormenegate.ninho

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.encenar
import com.victormenegate.ninho.filhote.arte.retratoDoFilhote
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Folhas de contato das animações e das roupas, em `app/build/fotos/filhote-*.png`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class)
class FilhoteFotos {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    private fun folha(nome: String, linhas: List<List<Bitmap>>) {
        val lado = linhas[0][0].width
        val b = Bitmap.createBitmap(lado * linhas.maxOf { it.size }, lado * linhas.size, Bitmap.Config.ARGB_8888)
        val c = Canvas(b).apply { drawColor(Color.rgb(207, 228, 255)) }
        linhas.forEachIndexed { y, l -> l.forEachIndexed { x, q -> c.drawBitmap(q, x * lado * 1f, y * lado * 1f, null) } }
        File("build/fotos").mkdirs()
        File("build/fotos/filhote-$nome.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun tira(a: Animacao) = List(8) { retratoDoFilhote(app, a, emptyMap(), 200, it / 8f) }

    @Test fun animacoes() = Animacao.entries.chunked(5).forEachIndexed { i, grupo -> folha("animacoes-${i + 1}", grupo.map(::tira)) }

    /** Cada roupa da loja, nele de frente e em cada corpo: é aqui que se vê se uma nova caiu bem. */
    @Test fun roupas() {
        val itens = Contrato.de(app).itens.mapNotNull { i -> i.lugar?.let { it to i.id } }
        folha("roupas", itens.chunked(6).map { l -> l.map { retratoDoFilhote(app, Animacao.PARADO, mapOf(it), 300) } })
        val corpos = listOf(Animacao.CORRENDO, Animacao.DORMINDO, Animacao.VINDO, Animacao.INDO, Animacao.FAREJANDO, Animacao.ROLAR).map { it to if (it == Animacao.ROLAR) .5f else 0f }
        itens.chunked(8).forEachIndexed { i, grupo ->
            folha("roupas-corpos-${i + 1}", grupo.map { r -> corpos.map { (a, t) -> retratoDoFilhote(app, a, mapOf(r), 220, t) } })
        }
        val tudo = mapOf(Lugar.CABECA to "gorro", Lugar.ROSTO to "oculos", Lugar.PESCOCO to "cachecol")
        folha("vestido", listOf(listOf(Animacao.CORRENDO, Animacao.DORMINDO, Animacao.PUXAR, Animacao.INDO, Animacao.VINDO).map { retratoDoFilhote(app, it, tudo, 360) }))
        folha("segurando", listOf(listOf(Animacao.CORRENDO, Animacao.PARADO, Animacao.PUXAR, Animacao.VINDO).map { retratoDoFilhote(app, it, emptyMap(), 360, .1f, "bolinha") }))
    }

    @Test fun `o que nao se repete termina onde o parado comeca`() {
        val inicio = retratoDoFilhote(app, Animacao.PARADO, emptyMap(), 120)
        for (a in Animacao.entries.filter { !encenar(it).volta }) {
            val fim = retratoDoFilhote(app, a, emptyMap(), 120, .999f)
            var diferentes = 0
            for (x in 0 until 120) for (y in 0 until 120) {
                if (kotlin.math.abs(Color.alpha(inicio.getPixel(x, y)) - Color.alpha(fim.getPixel(x, y))) > 90) diferentes++
            }
            assertTrue("$a termina longe do parado: $diferentes pontos", diferentes < 260)
        }
    }
}
