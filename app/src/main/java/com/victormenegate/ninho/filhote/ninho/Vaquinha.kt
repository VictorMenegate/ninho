package com.victormenegate.ninho.filhote.ninho

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import com.victormenegate.ninho.filhote.Cantinho
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Peca
import com.victormenegate.ninho.filhote.Posto
import com.victormenegate.ninho.nuvem.FalhaDeRegra
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Quanto o dedo fica parado antes de o que ele pôs seguir para o servidor. */
internal const val JUNTA_MS = 650L

/** Depois da resposta o ninho mudado chega em instantes. Passado isto, vale só o que o servidor diz. */
internal const val ASSENTA_MS = 4_000L

/** Quantos ossinhos saem por vez para quem segura o botão e já pôs [ja]: vai ganhando pressa. */
internal fun deUmaVez(ja: Int): Int = when {
    ja < 10 -> 1
    ja < 40 -> 2
    else -> 5
}

/**
 * Os ossinhos que a pessoa está pondo. Cada um conta na tela na hora, e vão juntos ao servidor quando o dedo para: um
 * pedido por ossinho seriam dezenas por peça.
 */
@Stable
internal class Punhado(private val escopo: CoroutineScope, private val juntar: suspend (peca: String, quanto: Int) -> Posto) {
    /** Quanto haverá desta pessoa em cada peça quando tudo tiver chegado. */
    private val previsto = mutableStateMapOf<String, Int>()
    private val naMao = mutableMapOf<String, Int>()
    private val toques = mutableMapOf<String, Int>()
    private var espera: Job? = null
    private val vez = Mutex()

    var aoChegar: (peca: String, posto: Posto) -> Unit = { _, _ -> }
    var aoFalhar: (Exception) -> Unit = {}

    /** Quanto a tela mostra desta pessoa em [peca], quando o servidor diz [jaPostos]. */
    fun meus(peca: String, jaPostos: Int): Int = maxOf(jaPostos, previsto[peca] ?: 0)

    /** O que sobra dos [ossinhos] que o servidor diz, tirando os que ele ainda não viu saírem. */
    fun sobra(ossinhos: Int, jaPostos: (peca: String) -> Int): Int =
        ossinhos - previsto.entries.sumOf { (peca, quanto) -> (quanto - jaPostos(peca)).coerceAtLeast(0) }

    fun por(peca: String, jaPostos: Int, quanto: Int) {
        previsto[peca] = meus(peca, jaPostos) + quanto
        naMao[peca] = (naMao[peca] ?: 0) + quanto
        toques[peca] = (toques[peca] ?: 0) + 1
        espera?.cancel()
        espera = escopo.launch {
            delay(JUNTA_MS)
            mandar()
        }
    }

    /** Já, sem esperar o dedo parar: a peça encheu, ou a tela vai fechar. */
    fun mandar() {
        espera?.cancel()
        // Um pedido por vez: dois juntos disputariam o mesmo documento.
        escopo.launch {
            vez.withLock { while (naMao.isNotEmpty()) mandar(naMao.keys.first()) }
        }
    }

    private suspend fun mandar(peca: String) {
        val quanto = naMao.remove(peca) ?: return
        val toque = toques[peca]
        try {
            val posto = juntar(peca, quanto)
            aoChegar(peca, posto)
            escopo.launch {
                delay(ASSENTA_MS)
                if (toques[peca] == toque) previsto.remove(peca)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            previsto[peca] = (previsto[peca] ?: 0) - quanto
            // O outro terminou a peça antes: ela aparece pronta, e os ossinhos ficam.
            if (e is FalhaDeRegra && e.motivo == "ja-tem") return
            Log.w("Ninho", "pondo ossinhos", e)
            aoFalhar(e)
        }
    }
}

/** A peça com que [lugar] abre: a que está mais perto de ficar pronta, ou a mais barata que ninguém começou. */
internal fun Filhote.pecaDaVez(lugar: Cantinho): Peca {
    val faltam = lugar.pecas.filter { it.id !in pecas }
    return faltam.filter { posto(it) > 0 }.minByOrNull { it.preco - posto(it) } ?: faltam.minByOrNull { it.preco } ?: lugar.pecas.last()
}

/** O lugar em que a tela abre: onde há peça das [novas], onde os dois já juntam, ou o primeiro que falta encher. */
internal fun Filhote.lugarDaVez(contrato: Contrato, novas: Set<String>): Int {
    val abertos = contrato.ninho.filter { it.nivel <= nivel(contrato) }
    fun um(serve: (Peca) -> Boolean) = abertos.indexOfFirst { it.pecas.any(serve) }.takeIf { it >= 0 }
    return um { it.id in novas } ?: um { it.id !in pecas && posto(it) > 0 } ?: um { it.id !in pecas }
        ?: abertos.indexOfFirst { it.id == mora }.coerceAtLeast(0)
}

/** O botão grande do cartão. */
internal sealed interface BotaoDoNinho {
    /** O lugar está trancado, e é brincando que se chega no nível dele. */
    data object Brincar : BotaoDoNinho
    data object Por : BotaoDoNinho
    data object GanharMais : BotaoDoNinho

    /** A escolhida já está pronta: leva à [peca] que falta. */
    data class Proxima(val peca: Peca) : BotaoDoNinho
    data object Morar : BotaoDoNinho
    data object Morando : BotaoDoNinho
}

/** [ossinhos] são os que a pessoa tem. */
internal fun Filhote.botaoDo(lugar: Cantinho, escolhida: Peca, contrato: Contrato, ossinhos: Int): BotaoDoNinho = when {
    nivel(contrato) < lugar.nivel -> BotaoDoNinho.Brincar
    escolhida.id !in pecas -> if (ossinhos > 0) BotaoDoNinho.Por else BotaoDoNinho.GanharMais
    lugar.pecas.any { it.id !in pecas } -> BotaoDoNinho.Proxima(pecaDaVez(lugar))
    mora == lugar.id -> BotaoDoNinho.Morando
    else -> BotaoDoNinho.Morar
}

/** As peças que esta pessoa já viu prontas. As outras saltam quando ela chega. */
class PecasVistas(private val notas: SharedPreferences) {
    val quais: Set<String> get() = notas.getStringSet(CHAVE, null).orEmpty()

    fun ver(pecas: Set<String>) = notas.edit { putStringSet(CHAVE, pecas.toSet()) }

    private companion object {
        const val CHAVE = "vistas"
    }
}

@Composable
fun lembrarPecasVistas(): PecasVistas {
    val contexto = LocalContext.current
    return remember { PecasVistas(contexto.getSharedPreferences("ninho", Context.MODE_PRIVATE)) }
}
