package com.victormenegate.ninho.filhote.arte

import android.content.Context
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.tela.pecas.guardada
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max

/*
 * Os truques que ele aprende depois dos cinco primeiros e que não são festa, mania nem dança já prontas. Como nas
 * comemorações, cada ato tem hora certa: o ponto da volta vira segundos (`s`) logo na entrada.
 */

/** Ele fazendo cada truque, pelo id, e o melhor instante para um retrato. */
fun poseDoTruque(truque: String): Pair<Animacao, Float> = when (truque) {
    "pata" -> Animacao.PATA to .41f
    "latir" -> Animacao.LATIR to .23f
    "deitar" -> Animacao.DEITAR to .5f
    "rolar" -> Animacao.ROLAR to .49f
    "pular" -> Animacao.PULO to .58f
    "girar" -> Animacao.RODAR to .3f
    "beijo" -> Animacao.BEIJO to .43f
    "reverencia" -> Animacao.REVERENCIA to .5f
    "toca" -> Animacao.TOCA to .4f
    "dancar" -> Animacao.BAILAR to .875f
    "desfilar" -> Animacao.PASSARELA to .2f
    else -> Animacao.PARADO to 0f
}

/** Ele fazendo o [truque], vestido como está, guardado entre uma tela e outra. */
fun imagemDoTruque(contexto: Context, truque: String, vestindo: Map<Lugar, String>): ImageBitmap = guardada("truque-$truque" to vestindo) {
    val (animacao, instante) = poseDoTruque(truque)
    recorteDoFilhote(contexto, animacao, vestindo, 240, instante).asImageBitmap()
}

private const val REVERENCIA = 2.9f

/** Quando ele se vira de lado, já se levantando, e quando volta a ficar de frente, já sentado. */
private const val SE_CURVA = .24f
private const val SE_CURVOU = 2.38f

private val curvaPeito = Trilha(.62f, 0f, .92f, 1.06f, 1.04f, 1f, 1.28f, .84f, 1.46f, 1.02f, 1.74f, 1f, 2.02f, 0f)
private val curvaVai = Trilha(.58f, 0f, .94f, -30f, 1.74f, -30f, 2.04f, 0f)
private val curvaPatas = Trilha(.52f, 0f, .84f, 70f, 1.76f, 70f, 2.06f, 0f)

/** De quem agradece os aplausos: peito no chão, traseira no alto e o rabo a mil, sem tirar os olhos da plateia. */
internal val reverencia = Encenacao(
    REVERENCIA, false, Corpos(Corpo.FRENTE, SE_CURVA / REVERENCIA to Corpo.PERFIL, SE_CURVOU / REVERENCIA to Corpo.FRENTE),
    parada = 1.5f / REVERENCIA,
) { t ->
    val s = t * REVERENCIA
    if (s < SE_CURVA) return@Encenacao esmagar(.05f * rampa(s, .04f, SE_CURVA))
    if (s >= SE_CURVOU) {
        assentar(s - SE_CURVOU)
        this["rabo"].graus = 14 * vaivem(s, SE_CURVOU + .04f, REVERENCIA, 2, .1f)
        olhos("contente", 1 - rampa(s, 2.7f, 2.84f))
        return@Encenacao
    }
    val desce = curvaPeito.em(s)
    espreguicarDeLado(desce, curvaVai.em(s), curvaPatas.em(s), 0f, sentado = 1 - rampa(s, .26f, .54f) + rampa(s, 2.08f, 2.34f))
    // A cabeça não desce com o peito: quem se curva para brincar olha para cima.
    this["cabeca"].graus += -44 * desce + 3 * onda(s, 2) * janela(s, 1f, 1.8f, .15f)
    this["cabeca"].x += 6 * desce
    this["cabeca"].y -= 10 * desce
    segurarCabeca(1 - rampa(s, SE_CURVA, .5f) + rampa(s, 2.14f, SE_CURVOU))
    this["rabo"].graus = -8 * desce + 30 * vaivem(s, .8f, 2.1f, 7, .16f)
    orelhas(8 * desce)
    olhos("contente", janela(s, .8f, SE_CURVOU + .1f, .1f))
}

private const val TOCA = 1.7f

/** A hora em que a pata dele encontra a nossa mão. */
private const val BATEU = .62f
private val tocaErgue = Trilha(.06f, 0f, .16f, -.04f, .46f, 1.08f, .60f, 1f, 1.24f, 1f, 1.32f, 1.04f, 1.6f, 0f)
private val tocaEmpurra = Trilha(.46f, 0f, BATEU, 1f, .78f, .1f, .9f, .3f, 1.2f, 0f)

/** Toca aqui: a pata sobe até a altura do focinho, com a sola para cá, bate e espera um instante lá em cima. */
internal val toca = Encenacao(TOCA, false, parada = BATEU / TOCA) { t ->
    val s = t * TOCA
    val ergue = tocaErgue.em(s)
    val alto = rampa(ergue, VIRA_PATINHA, 1f)
    val bate = tocaEmpurra.em(s)
    erguerPata(ESQUERDA, ergue.coerceIn(0f, 1.1f), -20 + 26 * alto)
    with(this["patinha_e"]) {
        x += -34 * alto
        y = -128 * alto - 10 * bate
        sx *= 1 + .2f * alto + .22f * bate
        sy *= 1 + .2f * alto + .22f * bate
    }
    // Lá em cima a sombra dela cairia fora do corpo.
    this["sombra_da_pata_e"].alfa = 1 - alto
    val peso = janela(s, .04f, 1.62f, .24f)
    this["braco_e"].y = -16 * max(0f, ergue)
    esmagar(.05f * janela(s, .02f, .3f, .1f) - .045f * bate)
    this["tronco"].graus = 4.5f * peso - 1.5f * bate
    this["cabeca"].graus = 11 * peso - 3 * bate
    this["cabeca"].x = 9 * peso
    this["cabeca"].y = -6 * alto - 6 * bate
    this["rabo"].graus = 24 * vaivem(s, .1f, TOCA, 5, .14f)
    orelhas(12 * bate)
    this["queixo"].sy = 1 + .1f * bate
    olhos("contente", janela(s, .5f, 1.56f, .07f))
}

private const val BAILAR = 4f

/** Onde o gingado acaba e vem o pulo do fim. */
private const val FINAL = 3.2f

/** A dança de quem quer ver só um número: um compasso e meio de gingado e o pulo de patas para o alto. */
internal val bailar = Encenacao(BAILAR, false, parada = .82f) { t ->
    val s = t * BAILAR
    if (s < FINAL) gingar(s / 2, janela(s, 0f, FINAL, .3f)) else saltarDePatas((s - FINAL) / (BAILAR - FINAL))
}

private const val PASSARELA = 4.2f

/** Vira para a direita, vai, dá meia volta de costas, vem até o meio e se vira para nós. */
private val desfileVira = Trilha(.10f, 0f, .42f, 90f, 1.34f, 90f, 1.78f, 270f, 2.84f, 270f, 3.18f, 360f)
private val desfileAnda = Trilha(.30f, 0f, 1.42f, 150f, 1.70f, 150f, 2.96f, 0f)
private fun voltaDaPassarela(t: Float) = desfileVira.em(t * PASSARELA)
private val corpoNaPassarela = girando(NUMA_VOLTA, ::voltaDaPassarela)

/** Vai e volta de peito estufado, como quem nasceu para a passarela, e no meio dela posa e pisca. */
internal val passarela = Encenacao(PASSARELA, false, corpoNaPassarela, parada = 3.7f / PASSARELA) { t ->
    val s = t * PASSARELA
    val virado = voltaDaPassarela(t)
    val anda = janela(s, .16f, 3.18f, .16f)
    val pose = janela(s, 3.24f, PASSARELA, .2f)
    // Devagar, para ser visto.
    val passo = s * 1.8f
    esmagar(.06f * janela(s, 0f, .2f, .08f) + .08f * janela(s, 3.10f, 3.34f, .1f) - .04f * janela(s, 3.28f, 3.58f, .1f))
    this["tudo"].x = desfileAnda.em(s)
    this["tudo"].y = -8 * abs(onda(passo)) * anda
    for (perna in PERNAS) this[perna].graus = 16 * onda(passo, 1, if (perna.startsWith("frente")) 0f else .5f) * anda
    this["rabo"].graus = 20 * onda(s, 3)
    this["cabeca"].graus = -6 * anda + 14 * pose
    this["cabeca"].y = -8 * anda - 10 * pose
    encher(1.6f * anda + 2.4f * pose)
    this["braco_d"].graus = -15 * pose
    this["braco_d"].y = -12 * pose
    orelhas(7 * onda(passo, 1, .2f) * anda + 8 * pose)
    if (virado > 0 && virado < 360) darAVolta(corpoNaPassarela(t), virado, anda)
    olhos("contente", janela(s, .12f, 3.36f, .08f))
    piscarUmOlho(janela(s, 3.56f, 3.96f, .07f))
}

/** O gingado no ponto [t] do compasso, com [f] de força. */
internal fun Pose.gingar(t: Float, f: Float = 1f) {
    val lado = cos(4 * PI * t).toFloat() * f
    val sobe = abs(onda(t, 2)) * f
    this["tudo"].x = 13 * lado
    this["tudo"].y = -17 * sobe
    esmagar(.05f * (f - sobe) - .02f * f)
    this["tronco"].graus = 5 * lado
    this["cabeca"].graus = -9 * cos(4 * PI * (t - .03)).toFloat() * f
    this["cabeca"].y = -8 * f + 9 * (f - sobe)
    this["braco_e"].y = -30 * max(0f, lado)
    this["braco_e"].graus = 10 * max(0f, lado)
    this["braco_d"].y = -30 * max(0f, -lado)
    this["braco_d"].graus = -10 * max(0f, -lado)
    this["rabo"].graus = 30 * onda(t, 4) * f
    orelhas((10 + 12 * onda(t, 4, .3f)) * f)
    // De olhos fechados quando a música o leva; abertos no último tempo, para ver se estão dançando com ele.
    if (f > .5f && t.mod(1f) !in .62f..<.94f) olhos("contente")
}
