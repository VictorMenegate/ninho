package com.victormenegate.ninho.tela

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.victormenegate.ninho.R

/** Uma cor de botão com a sombra dura de baixo ([quina]), que dá o jeito de brinquedo. */
@Immutable
data class Tom(val face: Color, val quina: Color, val texto: Color = Color.White)

/** Cada pessoa tem a sua cor: o app dela inteiro usa essa paleta, e o que é dela aparece assim para o outro. */
@Immutable
enum class Paleta(
    val id: String,
    val forte: Tom,
    /** Fundo das telas. */
    val fundo: Color,
    /** Área grande de cor suave, entre o fundo e o forte. */
    val macio: Color,
    /** Texto principal: bem escuro, puxado para a cor. */
    val tinta: Color,
    val tintaFraca: Color,
) {
    AZUL(
        id = "azul",
        forte = Tom(Color(0xFF2F6BFF), Color(0xFF1D49BE)),
        fundo = Color(0xFFE3EFFF),
        macio = Color(0xFFBBD6FF),
        tinta = Color(0xFF142654),
        tintaFraca = Color(0xFF4C5F8F),
    ),
    ROXO(
        id = "roxo",
        forte = Tom(Color(0xFF8748F5), Color(0xFF5F2BBD)),
        fundo = Color(0xFFF0E6FF),
        macio = Color(0xFFD9C2FF),
        tinta = Color(0xFF2B1757),
        tintaFraca = Color(0xFF67538F),
    ),
    ;

    companion object {
        fun de(id: String?): Paleta = entries.firstOrNull { it.id == id } ?: AZUL
    }
}

val Mel = Tom(Color(0xFFFFC145), Color(0xFFD8902A), Color(0xFF4A2B00))
val Coral = Tom(Color(0xFFF0574A), Color(0xFFB93A30))
val Folha = Tom(Color(0xFF1F9D61), Color(0xFF147045))
val Papel = Tom(Color(0xFFFFFFFF), Color(0xFFC9D3E6), Color(0xFF24304D))
val Creme = Color(0xFFFFF6E3)

private val PaletaLocal = staticCompositionLocalOf { Paleta.AZUL }

/** A paleta de quem está com o celular na mão. */
val paleta: Paleta @Composable get() = PaletaLocal.current

@OptIn(ExperimentalTextApi::class)
private fun baloo(peso: FontWeight) =
    Font(R.font.baloo2, peso, variationSettings = FontVariation.Settings(FontVariation.weight(peso.weight)))

val Baloo = FontFamily(
    baloo(FontWeight.Medium), baloo(FontWeight.SemiBold), baloo(FontWeight.Bold), baloo(FontWeight.ExtraBold),
)

private fun estilo(tamanho: Int, linha: Int, peso: FontWeight) =
    TextStyle(fontFamily = Baloo, fontSize = tamanho.sp, lineHeight = linha.sp, fontWeight = peso)

@Composable
fun TemaNinho(cor: Paleta = Paleta.AZUL, conteudo: @Composable () -> Unit) =
    CompositionLocalProvider(PaletaLocal provides cor) {
        MaterialTheme(
            colorScheme = lightColorScheme(
                primary = cor.forte.face,
                onPrimary = Color.White,
                secondary = Mel.face,
                onSecondary = Mel.texto,
                error = Color(0xFFB3372D),
                background = cor.fundo,
                onBackground = cor.tinta,
                surface = Color.White,
                onSurface = cor.tinta,
                onSurfaceVariant = cor.tintaFraca,
                surfaceContainerLow = Color.White,
                outline = cor.macio,
            ),
            typography = Typography(
                displayLarge = estilo(56, 56, FontWeight.ExtraBold),
                displaySmall = estilo(40, 42, FontWeight.ExtraBold),
                headlineSmall = estilo(27, 30, FontWeight.ExtraBold),
                titleMedium = estilo(19, 23, FontWeight.Bold),
                bodyLarge = estilo(17, 23, FontWeight.Medium),
                bodyMedium = estilo(15, 20, FontWeight.Medium),
                labelLarge = estilo(18, 22, FontWeight.Bold),
                labelMedium = estilo(14, 17, FontWeight.Bold),
            ),
            shapes = Shapes(
                small = RoundedCornerShape(14.dp),
                medium = RoundedCornerShape(22.dp),
                large = RoundedCornerShape(30.dp),
            ),
            content = conteudo,
        )
    }
