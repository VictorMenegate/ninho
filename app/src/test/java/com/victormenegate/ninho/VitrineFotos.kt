package com.victormenegate.ninho

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.drawable.AdaptiveIconDrawable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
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
private const val CAPTURA = "pt-rBR-w1080dp-h1920dp-mdpi"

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

    // ---- a página na Play Store ----

    /** O destaque: 1024 x 500. O que importa fica no meio, porque a loja corta as beiradas. */
    @Config(sdk = [35], qualifiers = "pt-rBR-w1024dp-h500dp-mdpi", application = Application::class)
    @Test fun destaque() = foto("loja-destaque") {
        Box(Modifier.fillMaxSize().ladoALado(.58f)) {
            Objeto(R.drawable.obj_lapis, 104, 26, 26, -10f)
            Objeto(R.drawable.obj_rosas, 128, 20, 350, -8f)
            Objeto(R.drawable.obj_bolinha, 92, 916, 376, 0f)
            Objeto(R.drawable.obj_estrela, 96, 904, 34, 14f)
            Column(Modifier.fillMaxHeight().padding(start = 156.dp), Arrangement.Center) {
                Text("Ninho", style = MaterialTheme.typography.displayLarge.copy(fontSize = 150.sp, lineHeight = 118.sp), color = Color.White)
                Text(
                    "Um filhote para o\ncasal criar junto", Modifier.offset(y = (-16).dp),
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 44.sp, lineHeight = 48.sp), color = Color.White,
                )
            }
            Dele(Animacao.FELIZ, 500.dp, Modifier.offset(x = 474.dp, y = 6.dp), segurando = "envelope")
        }
    }

    @Config(sdk = [35], qualifiers = CAPTURA, application = Application::class)
    @Test fun capturaCasa() = captura(1, "casa-cheia", "Um filhote para o\ncasal criar junto", Paleta.AZUL)

    @Config(sdk = [35], qualifiers = CAPTURA, application = Application::class)
    @Test fun capturaDesenhar() = captura(2, "desenhar", "Desenhe, e aparece no\ncelular do outro", Paleta.ROXO)

    @Config(sdk = [35], qualifiers = CAPTURA, application = Application::class)
    @Test fun capturaChegou() = captura(3, "desenho-chegou", "O que chega\nvira festa", Paleta.AZUL)

    @Config(sdk = [35], qualifiers = CAPTURA, application = Application::class)
    @Test fun capturaBrincar() = captura(4, "passeio-correndo", "Brincadeiras,\ntruques e passeios", Paleta.ROXO)

    @Config(sdk = [35], qualifiers = CAPTURA, application = Application::class)
    @Test fun capturaPedidos() = captura(5, "pedidos-cheio", "Um pede,\no outro faz e ganha", Paleta.AZUL)

    @Config(sdk = [35], qualifiers = CAPTURA, application = Application::class)
    @Test fun capturaNosso() = captura(6, "nosso-dois", "O humor e as\ndatas de vocês", Paleta.ROXO)

    @Config(sdk = [35], qualifiers = CAPTURA, application = Application::class)
    @Test fun capturaNinho() = captura(7, "ninho-cheio", "Um lugar que os\ndois constroem", Paleta.AZUL)

    @Config(sdk = [35], qualifiers = CAPTURA, application = Application::class)
    @Test fun capturaFoto() = captura(8, "foto-pronta", "Fotos dele\npara mandar", Paleta.ROXO)

    /** 1080 x 1920. A frase ocupa menos de um quinto, como a loja pede, e a tela aparece inteira, fotografada em 960 x 1536. */
    private fun captura(n: Int, tela: String, frase: String, cor: Paleta) {
        assumeTrue(arquivo("loja-$tela").exists())
        foto("loja-captura-$n") {
            Column(Modifier.fillMaxSize().background(cor.forte.face).granulado(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.height(324.dp), Alignment.Center) {
                    Text(
                        frase, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 84.sp, lineHeight = 88.sp),
                        color = Color.White, textAlign = TextAlign.Center,
                    )
                }
                Image(
                    BitmapFactory.decodeFile(arquivo("loja-$tela").path).asImageBitmap(), null,
                    Modifier.size(960.dp, 1_536.dp).sombreado(64.dp).clip(RoundedCornerShape(64.dp)),
                )
            }
        }
    }

    /** O ícone da loja, 512 x 512: o do celular sem a margem que o Android corta. */
    @Test fun icone() {
        val icone = ApplicationProvider.getApplicationContext<Application>().getDrawable(R.mipmap.ic_launcher) as AdaptiveIconDrawable
        guardar("loja-icone", 512) { tela -> for (camada in listOf(icone.background, icone.foreground)) { camada.setBounds(-128, -128, 640, 640); camada.draw(tela) } }
    }

    /** Ele recortado, para as páginas da internet. */
    @Test fun recortado() {
        val dele = retratoDoFilhote(ApplicationProvider.getApplicationContext(), Animacao.FELIZ, emptyMap(), 640, sombra = true)
        guardar("site-filhote", 640) { it.drawBitmap(dele, 0f, 0f, null) }
    }

    private fun guardar(nome: String, lado: Int, pintar: (android.graphics.Canvas) -> Unit) {
        val folha = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888).also { pintar(android.graphics.Canvas(it)) }
        arquivo(nome).apply { parentFile?.mkdirs() }.outputStream().use { folha.compress(Bitmap.CompressFormat.PNG, 100, it) }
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
        modifier.height(alto).aspectRatio(822f / 1782f).sombreado(46.dp).background(Color(0xFF1B1F33), RoundedCornerShape(46.dp)).padding(9.dp),
    ) {
        Image(
            BitmapFactory.decodeFile(arquivo(foto).path).asImageBitmap(), null,
            Modifier.fillMaxSize().clip(RoundedCornerShape(38.dp)), contentScale = ContentScale.Crop,
        )
    }

    /** A sombra do Android sai cortada nestas fotos, então esta é pintada. */
    private fun Modifier.sombreado(canto: Dp) = drawBehind {
        val sombra = Paint().apply {
            color = 0x73101433
            maskFilter = BlurMaskFilter(34.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
        }
        val desce = 18.dp.toPx()
        drawContext.canvas.nativeCanvas.drawRoundRect(0f, desce, size.width, size.height + desce, canto.toPx(), canto.toPx(), sombra)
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
    private fun Modifier.ladoALado(onde: Float = .70f) = drawBehind {
        val (w, h) = size
        drawRect(Paleta.AZUL.forte.face)
        drawPath(
            Path().apply {
                moveTo(w * onde, 0f)
                cubicTo(w * (onde - .1f), h * .34f, w * (onde + .1f), h * .66f, w * onde, h)
                lineTo(w, h)
                lineTo(w, 0f)
                close()
            },
            Paleta.ROXO.forte.face,
        )
    }.granulado()
}
