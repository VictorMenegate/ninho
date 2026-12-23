package com.victormenegate.ninho.tela.pecas

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import androidx.annotation.RawRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.victormenegate.ninho.R

/** Os efeitos sonoros, gerados por `arte/sons/gerar.py`. */
enum class Som(@param:RawRes val arquivo: Int) {
    TOQUE(R.raw.som_toque), CERTO(R.raw.som_certo), NAO(R.raw.som_nao), OSSINHO(R.raw.som_ossinho),
    PREMIO(R.raw.som_premio), NIVEL(R.raw.som_nivel), ESTRELA(R.raw.som_estrela), ENVIO(R.raw.som_envio),
    AU(R.raw.som_au), LATIDO(R.raw.som_latido), ROSNADO(R.raw.som_rosnado), RONCO(R.raw.som_ronco),
    MORDIDA(R.raw.som_mordida), BOLHA(R.raw.som_bolha), AGUA(R.raw.som_agua), SACODE(R.raw.som_sacode),
    QUIQUE(R.raw.som_quique), PULO(R.raw.som_pulo), MERGULHO(R.raw.som_mergulho), PUXAO(R.raw.som_puxao),
    TERRA(R.raw.som_terra), FOTO(R.raw.som_foto),
}

/** Toca por cima da música que estiver tocando e fica quieto com o celular no silencioso. */
object Sons {
    private var pool: SoundPool? = null
    private var audio: AudioManager? = null
    private var numeros = emptyMap<Som, Int>()

    var ligados by mutableStateOf(true)
        private set

    private fun notas(c: Context) = c.getSharedPreferences("sons", Context.MODE_PRIVATE)

    fun preparar(contexto: Context) {
        if (pool != null) return
        val c = contexto.applicationContext
        ligados = notas(c).getBoolean("ligados", true)
        audio = c.getSystemService(AudioManager::class.java)
        val atributos = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        pool = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(atributos).build().also { p ->
            numeros = Som.entries.associateWith { p.load(c, it.arquivo, 1) }
        }
    }

    fun ligar(contexto: Context, sim: Boolean) {
        ligados = sim
        notas(contexto).edit { putBoolean("ligados", sim) }
        if (sim) tocar(Som.AU)
    }

    /** [tom] de .5 a 2: varie um pouco o que se repete muito, para não cansar. */
    fun tocar(som: Som, tom: Float = 1f, volume: Float = 1f, voltas: Int = 0): Int {
        if (!ligados || audio?.ringerMode != AudioManager.RINGER_MODE_NORMAL) return 0
        return pool?.play(numeros.getValue(som), volume, volume, 1, voltas, tom) ?: 0
    }

    fun parar(toque: Int) {
        if (toque != 0) pool?.stop(toque)
    }
}

/** Repete [som] enquanto [ativo] e a tela está na frente. */
@Composable
fun SomEnquanto(ativo: Boolean, som: Som, volume: Float = 1f) {
    LifecycleResumeEffect(ativo, som) {
        val toque = if (ativo) Sons.tocar(som, volume = volume, voltas = -1) else 0
        onPauseOrDispose { Sons.parar(toque) }
    }
}
