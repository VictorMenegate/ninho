package com.victormenegate.ninho.tela

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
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

val Tinta = Color(0xFF1D3B40)
val Mel = Color(0xFFF4B63F)
val Coral = Color(0xFFE8655A)
val Lago = Color(0xFF2F6F73)
val Nevoa = Color(0xFFEDF4F1)

@OptIn(ExperimentalTextApi::class)
private fun baloo(peso: FontWeight) =
    Font(R.font.baloo2, peso, variationSettings = FontVariation.Settings(FontVariation.weight(peso.weight)))

private val Baloo = FontFamily(baloo(FontWeight.Normal), baloo(FontWeight.SemiBold), baloo(FontWeight.Bold))

private fun estilo(tamanho: Int, linha: Int, peso: FontWeight) =
    TextStyle(fontFamily = Baloo, fontSize = tamanho.sp, lineHeight = linha.sp, fontWeight = peso)

@Composable
fun TemaNinho(conteudo: @Composable () -> Unit) = MaterialTheme(
    colorScheme = lightColorScheme(
        primary = Lago,
        onPrimary = Color.White,
        secondary = Mel,
        onSecondary = Tinta,
        error = Color(0xFFB3372D),
        background = Nevoa,
        onBackground = Tinta,
        surface = Color.White,
        onSurface = Tinta,
        onSurfaceVariant = Color(0xFF4E686B),
        outline = Color(0xFFB4C9C5),
    ),
    typography = Typography(
        displaySmall = estilo(40, 42, FontWeight.Bold),
        headlineSmall = estilo(26, 30, FontWeight.Bold),
        titleMedium = estilo(18, 24, FontWeight.SemiBold),
        bodyLarge = estilo(17, 24, FontWeight.Normal),
        bodyMedium = estilo(15, 20, FontWeight.Normal),
        labelLarge = estilo(17, 22, FontWeight.SemiBold),
    ),
    shapes = Shapes(medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(28.dp)),
    content = conteudo,
)
