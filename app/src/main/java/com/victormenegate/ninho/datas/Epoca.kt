package com.victormenegate.ninho.datas

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.victormenegate.ninho.R
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private val AZUL = Color(0xFF4C7DFF)
private val ROXO = Color(0xFF9A5CFF)
private val MEL = Color(0xFFFFC23D)
private val CORAL = Color(0xFFFF6B5E)
private val VERDE = Color(0xFF2FB36A)
private val ROSA = Color(0xFFFF7FAE)
private val LARANJA = Color(0xFFFF8A34)

/**
 * As festas que enfeitam o app na semana em que caem: [varal] pende no alto da casa, [noChao] fica ao lado dele e
 * [luzes] acendem na barra de abas. [parabens] é o que a casa diz no próprio dia.
 */
enum class Epoca(
    val parabens: String,
    @param:DrawableRes val noChao: Int,
    val varal: List<Int>,
    val luzes: List<Color>,
    internal val cai: (ano: Int) -> LocalDate,
) {
    ANO_NOVO(
        "Feliz ano novo!", R.drawable.obj_foguetes, listOf(R.drawable.obj_globo, R.drawable.obj_estrela),
        listOf(MEL, Color.White, AZUL, ROXO), { LocalDate.of(it, 1, 1) },
    ),
    CARNAVAL(
        "É Carnaval!", R.drawable.obj_tambor, listOf(R.drawable.obj_mascara, R.drawable.obj_estrela),
        listOf(ROXO, MEL, VERDE, CORAL), { pascoa(it).minusDays(47) },
    ),
    PASCOA("Feliz Páscoa!", R.drawable.obj_cesta, listOf(R.drawable.obj_ovo), listOf(ROSA, MEL, AZUL), ::pascoa),
    NAMORADOS(
        "Feliz dia, vocês dois!", R.drawable.obj_rosas, listOf(R.drawable.obj_coracao),
        listOf(CORAL, ROSA), { LocalDate.of(it, 6, 12) },
    ),
    SAO_JOAO(
        "Viva São João!", R.drawable.obj_fogueira,
        listOf(R.drawable.obj_bandeirinha_azul, R.drawable.obj_bandeirinha_mel, R.drawable.obj_bandeirinha_coral),
        listOf(AZUL, MEL, CORAL), { LocalDate.of(it, 6, 24) },
    ),
    CRIANCAS(
        "Dia das Crianças!", R.drawable.obj_urso, listOf(R.drawable.obj_pipa, R.drawable.obj_balao),
        listOf(AZUL, MEL, CORAL, VERDE), { LocalDate.of(it, 10, 12) },
    ),
    HALLOWEEN(
        "Feliz Halloween!", R.drawable.obj_abobora, listOf(R.drawable.obj_fantasma, R.drawable.obj_morcego),
        listOf(LARANJA, ROXO), { LocalDate.of(it, 10, 31) },
    ),
    NATAL(
        "Feliz Natal!", R.drawable.obj_pinheiro, listOf(R.drawable.obj_bola_natal, R.drawable.obj_bengala),
        listOf(CORAL, VERDE, MEL), { LocalDate.of(it, 12, 25) },
    );

    /** Quantos dias faltam para a próxima vez, contando [hoje]. */
    fun faltam(hoje: LocalDate): Int =
        ChronoUnit.DAYS.between(hoje, cai(hoje.year).takeIf { !it.isBefore(hoje) } ?: cai(hoje.year + 1)).toInt()
}

/** Os enfeites entram seis dias antes e saem quando o dia acaba. */
private const val ANTES = 6

/** A festa desta semana, se houver. O aniversário do namoro ou do casamento enfeita como o dia dos namorados, e vale mais que as outras. */
fun epocaEm(hoje: LocalDate, datas: List<Data> = emptyList()): Epoca? =
    if (datas.any { it.anos(hoje) != null && it.faltam(hoje)!! <= ANTES }) Epoca.NAMORADOS
    else Epoca.entries.firstOrNull { it.faltam(hoje) <= ANTES }

/** O domingo de Páscoa, pela conta de Meeus: vale para qualquer ano do nosso calendário. */
internal fun pascoa(ano: Int): LocalDate {
    val (a, b, c) = Triple(ano % 19, ano / 100, ano % 100)
    val h = (19 * a + b - b / 4 - (b - (b + 8) / 25 + 1) / 3 + 15) % 30
    val l = (32 + 2 * (b % 4) + 2 * (c / 4) - h - c % 4) % 7
    val n = h + l - 7 * ((a + 11 * h + 22 * l) / 451) + 114
    return LocalDate.of(ano, n / 31, n % 31 + 1)
}
