package com.victormenegate.ninho

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.view.children
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.aviso.LEMBRETES
import com.victormenegate.ninho.aviso.Recebido
import com.victormenegate.ninho.aviso.selo
import com.victormenegate.ninho.datas.Data
import com.victormenegate.ninho.desenho.Desenho
import com.victormenegate.ninho.desenho.Traco
import com.victormenegate.ninho.desenho.paraBitmap
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Necessidade
import com.victormenegate.ninho.filhote.Tesouro
import com.victormenegate.ninho.humor.Humor
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.widget.ConteudoDesenho
import com.victormenegate.ninho.widget.ConteudoFilhote
import com.victormenegate.ninho.widget.ConteudoNosso
import com.victormenegate.ninho.widget.Retrato
import java.io.File
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Desenha os widgets de verdade, pelas RemoteViews, sobre um papel de parede escuro. */
@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w411dp-h891dp-xhdpi", application = Application::class)
class WidgetFotos {
    private val contexto = ApplicationProvider.getApplicationContext<Context>()
    private val densidade get() = contexto.resources.displayMetrics.density
    private val agora = ZonedDateTime.parse("2026-12-16T15:00:00-03:00").toInstant().toEpochMilli()

    private fun retrato(
        barriga: Int = 82, energia: Int = 90, banho: Int = 75, cor: Paleta = Paleta.AZUL, nome: String = "Beto", acharam: Boolean = true,
    ) = Retrato(
        outroNome = nome, minhaCor = cor, corDoOutro = if (cor == Paleta.AZUL) Paleta.ROXO else Paleta.AZUL,
        fuso = "America/Sao_Paulo",
        filhote = Filhote(
            "Golden", 0, 0,
            mapOf(Necessidade.BARRIGA to barriga, Necessidade.ENERGIA to energia, Necessidade.CARINHO to 80, Necessidade.BANHO to banho)
                .mapValues { Filhote.Medida(it.value.toDouble(), agora) },
            vestindo = mapOf(Lugar.PESCOCO to "bandana-azul"),
            tesouro = Tesouro("2026-12-16", "beto", 5, null).takeIf { acharam },
        ),
        humor = Humor.FELIZ, humorDia = LocalDate.of(2026, 12, 16),
        datas = listOf(Data("d", "Natal", LocalDate.of(2020, 12, 25), true, "presente", "")),
    )

    private val coracao = Desenho(
        0xFFFFF6E3.toInt(),
        listOf(
            Traco(0xFFF0574A.toInt(), 60, (0..40).flatMap { i ->
                val t = i / 40.0 * 2 * Math.PI
                val x = 16 * sin(t) * sin(t) * sin(t)
                val y = 13 * cos(t) - 5 * cos(2 * t) - 2 * cos(3 * t) - cos(4 * t)
                listOf((500 + x * 20).toInt(), (470 - y * 20).toInt())
            }),
        ),
    )

    private fun widget(largura: Int, altura: Int, conteudo: @Composable () -> Unit): Bitmap =
        montar(largura, altura, conteudo).let { v -> Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { v.draw(Canvas(it)) } }

    private fun montar(largura: Int, altura: Int, conteudo: @Composable () -> Unit): FrameLayout {
        val remotas = runBlocking {
            GlanceRemoteViews().compose(contexto, DpSize(largura.dp, altura.dp), content = conteudo).remoteViews
        }
        val w = (largura * densidade).roundToInt()
        val h = (altura * densidade).roundToInt()
        val pai = FrameLayout(contexto)
        pai.addView(remotas.apply(contexto, pai), FrameLayout.LayoutParams(w, h))
        pai.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        pai.layout(0, 0, w, h)
        return pai
    }

    /** As telas que cada pedaço tocável do widget abre, na ordem em que aparecem. */
    private fun abre(conteudo: @Composable () -> Unit): List<Rota?> {
        fun todas(v: View): List<View> = listOf(v) + ((v as? ViewGroup)?.children?.flatMap(::todas)?.toList().orEmpty())
        return todas(montar(300, 100, conteudo)).filter { it.hasOnClickListeners() }.map {
            it.performClick()
            Rota.de(shadowOf(contexto as Application).nextStartedActivity?.getStringExtra("tela"))
        }
    }

    @Test fun `cada widget abre o que mostra`() {
        assertEquals(listOf(Rota.DESENHAR), abre { ConteudoDesenho(null, Paleta.ROXO) })
        assertEquals(listOf(Rota.DESENHO), abre { ConteudoDesenho(Recebido.Atual("Beto", coracao.papel, coracao.paraBitmap(100)), Paleta.ROXO) })
        assertEquals(listOf(Rota.HUMOR, Rota.NOSSO), abre { ConteudoNosso(retrato(), agora) })
        assertEquals("sem humor, o convite é dar um oi", listOf(Rota.RECADO, Rota.NOSSO), abre { ConteudoNosso(retrato().copy(humor = null), agora) })
        assertTrue(Rota.TESOURO in abre { ConteudoFilhote(retrato(acharam = false), agora) })
    }

    private fun salvar(arquivo: String, imagem: Bitmap, formato: Bitmap.CompressFormat = Bitmap.CompressFormat.PNG) {
        val onde = File("build/fotos/$arquivo")
        onde.parentFile?.mkdirs()
        onde.outputStream().use { imagem.compress(formato, 90, it) }
    }

    /** Uma linha de widgets por lista. */
    private fun tela(nome: String, vararg linhas: List<Bitmap>) {
        val vao = 16
        val w = linhas.maxOf { l -> l.sumOf { it.width + vao } } + vao
        val h = linhas.sumOf { l -> l.maxOf { it.height } + vao } + vao
        val fundo = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(fundo).apply { drawColor(Color.rgb(40, 52, 74)) }
        var y = vao
        for (linha in linhas) {
            var x = vao
            for (b in linha) {
                c.drawBitmap(b, x.toFloat(), y.toFloat(), null)
                x += b.width + vao
            }
            y += linha.maxOf { it.height } + vao
        }
        salvar("$nome.png", fundo)
    }

    @Test fun filhote() = tela(
        "widget-filhote",
        listOf(
            widget(180, 200) { ConteudoFilhote(retrato(), agora) },
            widget(160, 180) { ConteudoFilhote(retrato(barriga = 10, cor = Paleta.ROXO), agora) },
            widget(220, 180) { ConteudoFilhote(retrato(banho = 5), agora) },
        ),
        listOf(
            widget(130, 130) { ConteudoFilhote(retrato(energia = 5), agora) },
            widget(220, 220) { ConteudoFilhote(null, agora) },
        ),
        listOf(
            widget(220, 200) { ConteudoFilhote(retrato(acharam = false), agora) },
            widget(160, 180) { ConteudoFilhote(retrato(cor = Paleta.ROXO, acharam = false), agora) },
        ),
        listOf(widget(360, 300) { ConteudoFilhote(retrato(), agora) }),
    )

    /** Na semana de uma festa o enfeite dela fica ao lado dele. */
    @Test fun festa() {
        val natal = agora + 5 * 86_400_000L
        tela(
            "widget-festa",
            listOf(
                widget(180, 200) { ConteudoFilhote(retrato(energia = 5), natal) },
                widget(130, 130) { ConteudoFilhote(retrato(barriga = 10, cor = Paleta.ROXO), natal) },
            ),
            listOf(widget(360, 220) { ConteudoFilhote(retrato(banho = 5), natal) }),
        )
    }

    @Test fun nosso() = tela(
        "widget-nosso",
        listOf(widget(360, 90) { ConteudoNosso(retrato(), agora) }),
        listOf(widget(280, 56) { ConteudoNosso(retrato(), agora) }),
        listOf(widget(360, 90) { ConteudoNosso(retrato(cor = Paleta.ROXO, nome = "Ana Carolina").copy(humor = null, datas = emptyList()), agora) }),
        listOf(
            widget(180, 90) { ConteudoNosso(retrato(), agora) },
            widget(180, 90) { ConteudoNosso(null, agora) },
        ),
    )

    @Test fun desenho() {
        val recebido = Recebido.Atual("Beto", coracao.papel, coracao.paraBitmap(600))
        tela(
            "widget-desenho",
            listOf(
                widget(220, 220) { ConteudoDesenho(recebido, Paleta.ROXO) },
                widget(220, 220) { ConteudoDesenho(null, Paleta.ROXO) },
            ),
            listOf(
                widget(120, 120) { ConteudoDesenho(null, Paleta.AZUL) },
                widget(300, 180) { ConteudoDesenho(recebido.copy(nome = "Ana"), Paleta.AZUL) },
            ),
        )
    }

    /** A figura de cada tipo de aviso. */
    @Test fun avisos() = tela(
        "avisos-figuras",
        listOf("recado", "filhote", "humor", "pedido", "programa", LEMBRETES).map { selo(contexto, it, retrato(), if (it == LEMBRETES) Paleta.AZUL else Paleta.ROXO) },
    )

    /** As imagens do seletor de widgets, no formato do app: quando mudarem, `cp app/build/fotos/previa_*.webp` para res/drawable-nodpi. */
    @Test fun previas() {
        fun salvar(nome: String, imagem: Bitmap) = salvar("$nome.webp", imagem, Bitmap.CompressFormat.WEBP_LOSSY)
        salvar("previa_filhote", widget(180, 180) { ConteudoFilhote(retrato(), agora) })
        salvar("previa_nosso", widget(320, 80) { ConteudoNosso(retrato(), agora) })
        salvar("previa_desenho", widget(180, 180) { ConteudoDesenho(Recebido.Atual("Beto", coracao.papel, coracao.paraBitmap(360)), Paleta.ROXO) })
    }
}
