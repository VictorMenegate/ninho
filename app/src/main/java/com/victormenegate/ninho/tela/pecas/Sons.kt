package com.victormenegate.ninho.tela.pecas

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.SystemClock
import androidx.annotation.RawRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.victormenegate.ninho.R

/**
 * Os efeitos sonoros, gerados por `arte/sons/gerar.py`. [espera] é o mínimo entre dois iguais, em ms:
 * quem a tem se repete muito e muda um pouco de tom a cada vez.
 */
enum class Som(@param:RawRes val arquivo: Int, internal val espera: Long = 0) {
    TOQUE(R.raw.som_toque, 60), CERTO(R.raw.som_certo), NAO(R.raw.som_nao, 500), OSSINHO(R.raw.som_ossinho, 90),
    PREMIO(R.raw.som_premio), NIVEL(R.raw.som_nivel), ESTRELA(R.raw.som_estrela), ENVIO(R.raw.som_envio),
    AU(R.raw.som_au, 250), LATIDO(R.raw.som_latido, 700), ROSNADO(R.raw.som_rosnado, 700), RONCO(R.raw.som_ronco, 1_100),
    MORDIDA(R.raw.som_mordida, 150), BOLHA(R.raw.som_bolha, 110), AGUA(R.raw.som_agua), SACODE(R.raw.som_sacode),
    QUIQUE(R.raw.som_quique, 80), PULO(R.raw.som_pulo, 160), MERGULHO(R.raw.som_mergulho, 300), PUXAO(R.raw.som_puxao, 130),
    TERRA(R.raw.som_terra, 160), FOTO(R.raw.som_foto), BOCEJO(R.raw.som_bocejo), ESPIRRO(R.raw.som_espirro),
}

/** Quem faz o barulho. À parte, para os testes ouvirem o que tocaria. */
internal interface Caixa {
    /** Devolve o número do toque, ou 0 se ficou quieta. */
    fun tocar(som: Som, tom: Float, volume: Float, voltas: Int): Int
    fun parar(toque: Int)
    fun calar()
}

/**
 * O som confirma o que a mão acabou de fazer. Toca por cima da música que estiver tocando, e fica quieto com o
 * celular no silencioso, com o app atrás de outro e com o interruptor dos ajustes desligado.
 */
object Sons {
    /** `null` até [preparar]: nas fotos dos testes nada toca. */
    internal var caixa: Caixa? = null
    internal var relogio: () -> Long = SystemClock::uptimeMillis
    private val ritmo = Ritmo()
    private var tocados = 0
    private var naFrente = false

    /** Já teve dedo na tela desde que o app veio para a frente. A festa que começa sozinha espera por ele. */
    var teveDedo = false
        private set

    var ligados by mutableStateOf(true)
        private set

    private fun notas(c: Context) = c.getSharedPreferences("sons", Context.MODE_PRIVATE)

    fun preparar(contexto: Context) {
        if (caixa != null) return
        val c = contexto.applicationContext
        ligados = notas(c).getBoolean("ligados", true)
        caixa = CaixaDoCelular(c)
    }

    fun ligar(contexto: Context, sim: Boolean) {
        ligados = sim
        notas(contexto).edit { putBoolean("ligados", sim) }
        if (sim) tocar(Som.AU)
    }

    fun veioParaFrente() {
        naFrente = true
    }

    fun foiParaTras() {
        naFrente = false
        teveDedo = false
        caixa?.calar()
    }

    fun dedoNaTela() {
        teveDedo = true
    }

    /** Sem [tom], o que se repete varia sozinho; a escala vai de .5 a 2. [espera] em ms, para ser mais raro que o normal. */
    fun tocar(som: Som, tom: Float? = null, volume: Float = 1f, voltas: Int = 0, espera: Long = som.espera): Int {
        val caixa = caixa ?: return 0
        if (!ligados || !naFrente || !ritmo.cabe(som, relogio(), espera)) return 0
        tocados++
        return caixa.tocar(som, tom ?: ritmo.tom(som), volume, voltas)
    }

    fun parar(toque: Int) {
        if (toque != 0) caixa?.parar(toque)
    }

    /** O som de apertar um botão, que se cala quando a [acao] dele já tem o seu. */
    fun noBotao(acao: () -> Unit) {
        val antes = tocados
        acao()
        if (tocados == antes) tocar(Som.TOQUE)
    }
}

private class CaixaDoCelular(c: Context) : Caixa {
    private val audio = c.getSystemService(AudioManager::class.java)
    private val pool = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
    ).build()
    private val numeros = Som.entries.associateWith { pool.load(c, it.arquivo, 1) }

    override fun tocar(som: Som, tom: Float, volume: Float, voltas: Int): Int {
        if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return 0
        return pool.play(numeros.getValue(som), volume, volume, 1, voltas, tom)
    }

    override fun parar(toque: Int) = pool.stop(toque)

    override fun calar() = pool.autoPause()
}

/** Repete [som] enquanto [ativo] e a tela está na frente. */
@Composable
fun SomEnquanto(ativo: Boolean, som: Som, volume: Float = 1f) {
    LifecycleResumeEffect(ativo, som) {
        val toque = if (ativo) Sons.tocar(som, volume = volume, voltas = -1) else 0
        onPauseOrDispose { Sons.parar(toque) }
    }
}
