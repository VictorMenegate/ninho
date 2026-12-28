package com.victormenegate.ninho.filhote.brincar

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/*
 * As regras do passeio, sem tela. Distâncias em dp: x cresce para a frente, h é a altura sobre o chão.
 */

/** Um passo do relógio do jogo. */
const val PASSO = 1f / 60f
private const val IMPULSO = 640f
private const val GRAVIDADE = 1700f
private const val GRAVIDADE_SEGURANDO = 900f
private const val FOLEGO = .22f
private const val LENTIDAO = 1.2f
private const val SUJEIRA = 5f

/** Toque dado um pouco antes de encostar no chão ainda vale. */
private const val TOQUE_ADIANTADO = .15f

/** Metade do apoio das patas: menor que o desenho, para a poça só pegar quem pisou mesmo. */
private const val PATAS = 10f

/** Até onde ele alcança, para os lados e para cima. */
private const val ALCANCE = 42f
private const val ALTURA_DELE = 125f

/** Uns quarenta segundos, com ele correndo cada vez mais. */
const val COMPRIMENTO = 6_500f

/** O osso mágico atrai o que está até aqui à frente, em qualquer altura. */
const val IMA_S = 5.5f
private const val PUXA = 130f

const val ESTRELA_VALE = 5

/** Passar por cima da poça sem pisar. */
const val PULOU_VALE = 2

/** O ritmo muda no caminho, que termina em festa. [desde] é a parte já andada. */
enum class Passada(val desde: Float, val velocidade: Float) { PASSEANDO(0f, 140f), TROTANDO(.23f, 158f), CORRENDO(.48f, 178f), FESTA(.82f, 195f) }

fun passada(andado: Float): Passada = Passada.entries.last { andado >= it.desde }

enum class Achado { BOLINHA, CORACAO, BORBOLETA, POCA, ESQUILO, FLOR, ESTRELA, OSSO }

/** [doEsquilo] é o que ele deixa cair enquanto foge: só aparece quando ele passa. */
data class Coisa(val tipo: Achado, val x: Float, val h: Float = 0f, val largura: Float = 0f, val doEsquilo: Boolean = false)

data class Trilha(val coisas: List<Coisa>, val comprimento: Float = COMPRIMENTO)

/** A mesma semente dá sempre o mesmo caminho. */
fun gerarTrilha(semente: Int): Trilha {
    val sorte = Random(semente)
    val coisas = mutableListOf<Coisa>()
    var x = 420f
    fun premio() = if (sorte.nextInt(3) == 0) Achado.CORACAO else Achado.BOLINHA
    fun fileira(de: Float, passo: Float, vararg alturas: Float) = alturas.forEachIndexed { i, h -> coisas += Coisa(premio(), x + de + i * passo, h) }

    // Cada peça põe as coisas dela a partir de x e devolve quanto chão usou, com sobra antes da próxima.
    fun reta(): Float {
        fileira(0f, 52f, 45f, 45f, 45f)
        return 330f
    }
    // Com um arco em cima: o pulo certo passa pela poça e junta tudo.
    fun poca(de: Float): Float {
        coisas += Coisa(Achado.POCA, x + de, largura = 42f + sorte.nextInt(15))
        fileira(de - 48f, 48f, 150f, 195f, 150f)
        return de + 290f
    }
    fun umaPoca() = poca(90f)

    // No compasso do pulo: cair de uma já é a hora de sair para a outra.
    fun duasPocas(): Float {
        umaPoca()
        return poca(305f)
    }
    fun arco(): Float {
        fileira(0f, 46f, 130f, 200f, 200f, 130f)
        return 350f
    }
    fun susto(): Float {
        coisas += Coisa(Achado.BORBOLETA, x + 60f, 70f)
        fileira(150f, 0f, 190f)
        return 340f
    }
    // Só quem segura o pulo alcança.
    fun estrela(): Float {
        coisas += Coisa(Achado.ESTRELA, x + 120f, 285f)
        fileira(20f, 50f, 45f, 45f)
        return 380f
    }
    fun osso(): Float {
        coisas += Coisa(Achado.OSSO, x + 40f, 130f)
        fileira(190f, 58f, 45f, 200f, 45f, 200f, 45f, 200f, 45f)
        return 690f
    }
    fun amigo(): Float {
        if (sorte.nextBoolean()) {
            coisas += Coisa(Achado.FLOR, x + 60f)
            x += 240f
            x += arco()
            x += arco()
            return reta()
        }
        coisas += Coisa(Achado.ESQUILO, x + 60f)
        // Ele foge aos pulos, e o que cai fica na altura do pulo dele.
        for (i in 0 until 14) coisas += Coisa(premio(), x + 280f + i * 54f, 50f + 125f * abs(sin(i * PI.toFloat() / 4.5f)), doEsquilo = true)
        return 1_130f
    }

    fun trecho(passada: Passada, pecas: List<() -> Float>) {
        x = maxOf(x, COMPRIMENTO * passada.desde)
        for (peca in pecas) x += peca() + sorte.nextInt(25)
    }
    trecho(Passada.PASSEANDO, listOf(::reta, ::umaPoca, if (sorte.nextBoolean()) ::susto else ::arco))
    trecho(Passada.TROTANDO, listOf(::osso, ::duasPocas, ::estrela).shuffled(sorte))
    trecho(Passada.CORRENDO, listOf(::amigo, ::duasPocas, ::estrela).shuffled(sorte))
    // A festa não tem poça: é só pular e juntar.
    x = maxOf(x, COMPRIMENTO * Passada.FESTA.desde)
    coisas += Coisa(Achado.OSSO, x + 60f, 45f)
    var onda = 0
    while (x + 180f + onda * 40f < COMPRIMENTO - 260f) {
        fileira(180f + onda * 40f, 0f, 50f + 150f * abs(sin(onda * PI.toFloat() / 5)))
        onda++
    }
    // A última fica quase na porta de casa.
    coisas += Coisa(Achado.ESTRELA, COMPRIMENTO - 220f, 285f)
    return Trilha(coisas.sortedBy { it.x })
}

data class Caminhada(
    val x: Float = 0f,
    val h: Float = 0f,
    val vh: Float = 0f,
    val tempo: Float = 0f,
    val folego: Float = 0f,
    val toque: Float = 0f,
    val lento: Float = 0f,
    val sujo: Float = 0f,
    /** Quanto resta do osso mágico. */
    val ima: Float = 0f,
    /** Quantas pegou desde a última poça. */
    val seguidas: Int = 0,
    /** Índices das coisas da trilha que já aconteceram: pegas, espantadas, pisadas ou encontradas. */
    val feitas: Set<Int> = emptySet(),
    val chegou: Boolean = false,
) {
    val noChao: Boolean get() = h <= 0f

    fun quantos(trilha: Trilha, tipo: Achado): Int = feitas.count { trilha.coisas[it].tipo == tipo }

    /** Poças que ficaram para trás sem ele pisar. */
    fun puladas(trilha: Trilha): Int = trilha.coisas.withIndex().count { (i, it) -> it.tipo == Achado.POCA && i !in feitas && it.x + it.largura / 2 < x - PATAS }

    /** O que conta para as estrelas e o recorde. */
    fun pontos(trilha: Trilha): Int =
        quantos(trilha, Achado.BOLINHA) + quantos(trilha, Achado.CORACAO) + ESTRELA_VALE * quantos(trilha, Achado.ESTRELA) + PULOU_VALE * puladas(trilha)
}

/** [apertou] é o dedo que acabou de encostar; [segurando], o dedo ainda na tela. */
fun andar(c: Caminhada, trilha: Trilha, apertou: Boolean = false, segurando: Boolean = false): Caminhada {
    if (c.chegou) return c
    var vh = c.vh
    var folego = c.folego
    var toque = if (apertou) TOQUE_ADIANTADO else (c.toque - PASSO).coerceAtLeast(0f)
    if (c.noChao && toque > 0f) {
        vh = IMPULSO
        folego = FOLEGO
        toque = 0f
    }
    var h = c.h
    if (vh != 0f || h > 0f) {
        // Soltou, acabou o fôlego: não dá para planar apertando de novo.
        if (!segurando && !apertou) folego = 0f
        val g = if (folego > 0f && vh > 0f) GRAVIDADE_SEGURANDO else GRAVIDADE
        folego = (folego - PASSO).coerceAtLeast(0f)
        h += vh * PASSO - g * PASSO * PASSO / 2
        vh -= g * PASSO
        if (h <= 0f) {
            h = 0f
            vh = 0f
        }
    }
    val x = c.x + passada(c.x / trilha.comprimento).velocidade * (if (c.lento > 0f) .6f else 1f) * PASSO
    var lento = (c.lento - PASSO).coerceAtLeast(0f)
    var sujo = (c.sujo - PASSO).coerceAtLeast(0f)
    var ima = (c.ima - PASSO).coerceAtLeast(0f)
    var seguidas = c.seguidas

    var feitas = c.feitas
    trilha.coisas.forEachIndexed { i, coisa ->
        if (i in feitas) return@forEachIndexed
        val dx = coisa.x - x
        val alcanca = dx in -ALCANCE..ALCANCE && coisa.h in h..h + ALTURA_DELE
        val aconteceu = when (coisa.tipo) {
            Achado.BOLINHA, Achado.CORACAO -> alcanca || (ima > 0f && dx in -ALCANCE..PUXA)
            Achado.ESTRELA, Achado.OSSO -> alcanca
            Achado.BORBOLETA -> dx < 110f
            Achado.ESQUILO, Achado.FLOR -> dx < 70f
            Achado.POCA -> h < 8f && x + PATAS > coisa.x - coisa.largura / 2 && x - PATAS < coisa.x + coisa.largura / 2
        }
        if (aconteceu) {
            feitas = feitas + i
            when (coisa.tipo) {
                Achado.POCA -> {
                    lento = LENTIDAO
                    sujo = SUJEIRA
                    seguidas = 0
                }
                Achado.OSSO -> ima = IMA_S
                Achado.BOLINHA, Achado.CORACAO, Achado.ESTRELA -> seguidas++
                else -> {}
            }
        }
    }
    return Caminhada(x, h, vh, c.tempo + PASSO, folego, toque, lento, sujo, ima, seguidas, feitas, x >= trilha.comprimento)
}
