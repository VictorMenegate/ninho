package com.victormenegate.ninho

import android.app.Application
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.retratoDoFilhote
import com.victormenegate.ninho.filhote.casa.raios
import com.victormenegate.ninho.filhote.ninho.Lar
import com.victormenegate.ninho.foto.Cena
import com.victormenegate.ninho.foto.Enquadre
import com.victormenegate.ninho.foto.Moldura
import com.victormenegate.ninho.foto.PoseDaFoto
import com.victormenegate.ninho.foto.revelar
import com.victormenegate.ninho.tela.Folha
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.pecas.granulado
import java.io.File
import java.time.LocalDate
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.robolectric.annotation.Config

private const val QUADRADO = "pt-rBR-w800dp-h800dp-xhdpi"

/** As imagens de divulgação, montadas com as fotos das telas: saem na segunda vez, quando as outras já estão em `build/fotos`. */
class VitrineFotos : Fotos() {
    private fun arquivo(foto: String) = File("build/fotos/$foto.png")

    @Config(sdk = [35], qualifiers = "pt-rBR-w1600dp-h900dp-mdpi", application = Application::class)
    @Test fun capa() = vitrine("vitrine-capa", "Pet virtual e app de casal,\ntudo num só", 210, 50)

    @Config(sdk = [35], qualifiers = "en-rUS-w1600dp-h900dp-mdpi", application = Application::class)
    @Test fun cover() = vitrine("vitrine-cover", "A virtual pet and a couples app,\nall in one", 210, 42)

    private fun vitrine(nome: String, frase: String, titulo: Int, letra: Int) {
        assumeTrue(listOf("desenhar", "dia-tranquilo-roxo").all { arquivo(it).exists() })
        foto(nome) {
            Box(Modifier.fillMaxSize().ladoALado()) {
                Column(
                    Modifier.fillMaxHeight().width(700.dp).padding(start = 90.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text("Ninho", style = MaterialTheme.typography.displayLarge.copy(fontSize = titulo.sp, lineHeight = (titulo * .8f).sp), color = Color.White)
                    Text(frase, style = MaterialTheme.typography.headlineSmall.copy(fontSize = letra.sp, lineHeight = (letra * 1.2f).sp), color = Color.White)
                }
                Celular("desenhar", 720.dp, Modifier.offset(x = 770.dp, y = 74.dp).rotate(-6f))
                Celular("dia-tranquilo-roxo", 720.dp, Modifier.offset(x = 1_190.dp, y = 74.dp).rotate(6f))
                Dele(Animacao.FELIZ, 560.dp, Modifier.offset(x = 868.dp, y = 372.dp))
            }
        }
    }

    @Config(sdk = [35], qualifiers = QUADRADO, application = Application::class)
    @Test fun obrigado() = premio("obrigado", Paleta.AZUL.forte.face) {
        Dele(Animacao.FELIZ, 720.dp, Modifier.align(Alignment.Center), segurando = "envelope")
    }

    @Config(sdk = [35], qualifiers = QUADRADO, application = Application::class)
    @Test fun antes() = premio("antes", Paleta.ROXO.forte.face) {
        Celular("desenhar", 660.dp, Modifier.offset(x = 92.dp, y = 58.dp).rotate(-8f))
        Celular("dia-tranquilo-roxo", 660.dp, Modifier.offset(x = 404.dp, y = 58.dp).rotate(8f))
        Dele(Animacao.FELIZ, 520.dp, Modifier.align(Alignment.BottomCenter).offset(y = 14.dp), mapOf(Lugar.PESCOCO to "coleira"))
    }

    @Config(sdk = [35], qualifiers = QUADRADO, application = Application::class)
    @Test fun kit() = premio("kit", Mel.face) {
        Polaroide("neve", PoseDaFoto.CONTENTE, Moldura.METADES, "Que frio!", mapOf(Lugar.CABECA to "gorro", Lugar.PESCOCO to "cachecol"), Modifier.offset(x = 56.dp, y = 70.dp).rotate(-11f))
        Polaroide("praia", PoseDaFoto.PULANDO, Moldura.LISTRAS, "Férias", mapOf(Lugar.ROSTO to "oculos"), Modifier.offset(x = 400.dp, y = 84.dp).rotate(10f))
        Polaroide("cerejeiras", PoseDaFoto.PATA, Moldura.CORACOES, "Nosso bebê", mapOf(Lugar.CABECA to "coroa"), Modifier.offset(x = 226.dp, y = 296.dp).rotate(-2f))
    }

    @Config(sdk = [35], qualifiers = QUADRADO, application = Application::class)
    @Test fun ideia() = premio("ideia", Folha.face) {
        Objeto(R.drawable.obj_coroa_real, 150, 62, 90, -14f)
        Objeto(R.drawable.obj_oculos_estrela, 170, 318, 26, 4f)
        Objeto(R.drawable.obj_pipa, 180, 570, 74, 10f)
        Objeto(R.drawable.obj_cachecol, 150, 30, 372, 12f)
        Objeto(R.drawable.obj_carrossel, 176, 602, 346, 6f)
        Dele(Animacao.FELIZ, 600.dp, Modifier.align(Alignment.BottomCenter).offset(y = (-6).dp), segurando = "lapis")
    }

    /** A capa do perfil: quadrada. Na tela larga só aparece a faixa do meio; no celular o nome cobre a metade de baixo. */
    @Config(sdk = [35], qualifiers = QUADRADO, application = Application::class)
    @Test fun perfil() = foto("vitrine-perfil") {
        Box(Modifier.fillMaxSize()) {
            Image(painterResource(R.drawable.cenario_quintal), null, Modifier.align(Alignment.TopCenter).requiredSize(800.dp, 1_600.dp).offset(y = (-145).dp))
            Image(
                retratoDoFilhote(LocalContext.current, Animacao.FELIZ, emptyMap(), 1_200, sombra = true).asImageBitmap(), null,
                Modifier.offset(x = 520.dp, y = 280.dp).size(215.dp),
            )
        }
    }

    /** O quadrado de cada recompensa da campanha: uma cor, raios de luz e ele. */
    private fun premio(nome: String, cor: Color, conteudo: @Composable BoxScope.() -> Unit) {
        assumeTrue(arquivo("desenhar").exists())
        foto("vitrine-$nome") {
            Box(
                Modifier.fillMaxSize().background(cor).drawBehind { drawPath(raios(center, size.maxDimension), Color.White, .1f) }.granulado(),
                content = conteudo,
            )
        }
    }

    @Composable
    private fun Objeto(id: Int, lado: Int, x: Int, y: Int, giro: Float) =
        Image(painterResource(id), null, Modifier.offset(x.dp, y.dp).size(lado.dp).rotate(giro))

    @Composable
    private fun Polaroide(lugar: String, pose: PoseDaFoto, moldura: Moldura, legenda: String, vestindo: Map<Lugar, String>, modifier: Modifier) {
        val cena = Cena(Lar(lugar), vestindo, pose, Enquadre(), moldura, legenda, LocalDate.of(2026, 12, 23), Paleta.AZUL, Paleta.ROXO)
        val papel = revelar(LocalContext.current, cena, 1_080).asImageBitmap()
        Image(papel, null, modifier.width(350.dp).aspectRatio(papel.width / papel.height.toFloat()).shadow(16.dp, RoundedCornerShape(8.dp)).clip(RoundedCornerShape(8.dp)))
    }

    @Composable
    private fun Celular(foto: String, alto: Dp, modifier: Modifier) = Box(
        modifier.height(alto).aspectRatio(822f / 1782f).drawBehind {
            val sombra = Paint().apply {
                color = 0x73101433
                maskFilter = BlurMaskFilter(34.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
            }
            drawContext.canvas.nativeCanvas.drawRoundRect(0f, 18.dp.toPx(), size.width, size.height + 18.dp.toPx(), 46.dp.toPx(), 46.dp.toPx(), sombra)
        }.background(Color(0xFF1B1F33), RoundedCornerShape(46.dp)).padding(9.dp),
    ) {
        Image(
            BitmapFactory.decodeFile(arquivo(foto).path).asImageBitmap(), null,
            Modifier.fillMaxSize().clip(RoundedCornerShape(38.dp)), contentScale = ContentScale.Crop,
        )
    }

    /** Ele, com a sombra que o põe na frente dos celulares. */
    @Composable
    private fun Dele(animacao: Animacao, lado: Dp, modifier: Modifier, vestindo: Map<Lugar, String> = emptyMap(), segurando: String? = null) = Box(
        modifier.size(lado).drawBehind {
            val chao = Offset(size.width / 2, size.height * .93f)
            drawOval(
                Brush.radialGradient(listOf(Color(0x66101433), Color.Transparent), chao, size.width * .36f),
                Offset(chao.x - size.width * .36f, chao.y - size.height * .05f), Size(size.width * .72f, size.height * .1f),
            )
        },
    ) {
        Image(retratoDoFilhote(LocalContext.current, animacao, vestindo, 1_200, segurando = segurando).asImageBitmap(), null, Modifier.fillMaxSize())
    }

    /** O azul de um e o roxo do outro, encontrando numa onda em pé. */
    private fun Modifier.ladoALado() = drawBehind {
        val (w, h) = size
        drawRect(Paleta.AZUL.forte.face)
        drawPath(
            Path().apply {
                moveTo(w * .70f, 0f)
                cubicTo(w * .60f, h * .34f, w * .80f, h * .66f, w * .70f, h)
                lineTo(w, h)
                lineTo(w, 0f)
                close()
            },
            Paleta.ROXO.forte.face,
        )
    }.granulado()
}
