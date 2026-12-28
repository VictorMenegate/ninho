package com.victormenegate.ninho

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.Boneco
import com.victormenegate.ninho.filhote.arte.encenar
import java.io.File
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** As peças prontas que a tela usa mostram o mesmo filhote que os traços. Traços, peças e diferença em `app/build/fotos/boneco-*.png`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class)
class BonecoTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    private fun conferir(animacao: Animacao, t: Float) {
        val cena = encenar(animacao)
        val boneco = Boneco.de(app, cena.corpo(t)).apply { figurar(1080) }
        val pose = boneco.novaPose().also { cena.posar(it, t) }
        fun quadro(prontas: Boolean) = Bitmap.createBitmap(LADO, LADO, Bitmap.Config.ARGB_8888).also {
            boneco.desenhar(Canvas(it).apply { drawColor(Color.WHITE) }, LADO.toFloat(), pose, prontas = prontas)
        }
        val tracos = quadro(prontas = false)
        val prontas = quadro(prontas = true)
        val folha = Bitmap.createBitmap(LADO * 3, LADO, Bitmap.Config.ARGB_8888)
        var soma = 0L
        var longe = 0
        for (x in 0 until LADO) for (y in 0 until LADO) {
            val a = tracos.getPixel(x, y)
            val b = prontas.getPixel(x, y)
            val d = maxOf(abs(Color.red(a) - Color.red(b)), abs(Color.green(a) - Color.green(b)), abs(Color.blue(a) - Color.blue(b)))
            soma += d
            if (d > 60) longe++
            folha.setPixel(LADO * 2 + x, y, Color.rgb((d * 4).coerceAtMost(255), 0, 0))
        }
        Canvas(folha).run {
            drawBitmap(tracos, 0f, 0f, null)
            drawBitmap(prontas, LADO.toFloat(), 0f, null)
        }
        File("build/fotos").mkdirs()
        File("build/fotos/boneco-${animacao.id}.png").outputStream().use { folha.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val media = soma / (LADO * LADO).toFloat()
        println("$animacao: media $media, longe $longe")
        assertTrue("$animacao: média $media e $longe pontos longe", media < 1.5f && longe < 300)
    }

    @Test fun sentado() = conferir(Animacao.PARADO, .2f)

    @Test fun correndo() = conferir(Animacao.CORRENDO, .3f)

    @Test fun rolando() = conferir(Animacao.ROLAR, .45f)

    @Test fun `de costas`() = conferir(Animacao.INDO, .5f)

    @Test fun `correndo de frente`() = conferir(Animacao.VINDO, .1f)

    private companion object {
        const val LADO = 540
    }
}
