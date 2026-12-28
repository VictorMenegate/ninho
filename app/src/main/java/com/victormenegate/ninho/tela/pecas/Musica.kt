package com.victormenegate.ninho.tela.pecas

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.SystemClock
import android.util.Log
import androidx.annotation.RawRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.victormenegate.ninho.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** As músicas, compostas por `arte/sons/musicas.py`. O [volume] é baixo: os efeitos passam por cima. */
enum class Faixa(@param:RawRes internal val arquivo: Int, internal val volume: Float) {
    /** Continua de onde parou: ir a outra tela e voltar não a recomeça. */
    CASA(R.raw.musica_casa, .2f),
    BRINCAR(R.raw.musica_brincar, .24f), PASSEIO(R.raw.musica_passeio, .24f), DORMIR(R.raw.musica_dormir, .22f),
    /** Toca uma vez só, do começo e sem crescer devagar: o jogo conta o tempo por ela. */
    DANCA(R.raw.musica_danca, .6f),
}

/** Quem toca. À parte, para os testes saberem o que estaria tocando. */
internal interface Vitrola {
    /** Troca para [faixa] ou, com `null`, para o silêncio: a de antes some e a nova cresce. */
    fun tocar(faixa: Faixa?)
    /** O app voltou para a frente: se perdeu a vez para a música de outro app, pode tentar de novo. */
    fun escutar()
    /** Em que ponto está, em ms, ou `null` enquanto nada sai. */
    fun onde(): Int?
}

/**
 * A música de fundo. Cala com o celular no silencioso, com o app atrás de outro, com a chave dos ajustes desligada
 * e com qualquer outra música tocando no celular.
 */
object Musica {
    /** `null` até [preparar]: nos testes nada toca. */
    internal var vitrola: Vitrola? = null
    private val pedidos = mutableListOf<Pedido>()
    private var naFrente = false

    var ligada by mutableStateOf(true)
        private set

    internal class Pedido(val faixa: Faixa?)

    private fun notas(c: Context) = c.getSharedPreferences("sons", Context.MODE_PRIVATE)

    fun preparar(contexto: Context) {
        if (vitrola != null) return
        val c = contexto.applicationContext
        ligada = notas(c).getBoolean("musica", true)
        vitrola = VitrolaDoCelular(c)
    }

    fun ligar(contexto: Context, sim: Boolean) {
        ligada = sim
        notas(contexto).edit { putBoolean("musica", sim) }
        acertar()
    }

    fun veioParaFrente() {
        naFrente = true
        vitrola?.escutar()
        acertar()
    }

    fun foiParaTras() {
        naFrente = false
        acertar()
    }

    /** Em que ponto da música se está, em ms. */
    fun onde(): Int? = vitrola?.onde()

    internal fun pedir(faixa: Faixa?) = Pedido(faixa).also {
        pedidos += it
        acertar()
    }

    internal fun largar(pedido: Pedido) {
        pedidos -= pedido
        acertar()
    }

    private fun acertar() {
        vitrola?.tocar(if (ligada && naFrente) pedidos.lastOrNull()?.faixa else null)
    }
}

/** Enquanto isto estiver na tela a música é [faixa], e com `null` é o silêncio. Se mais de um pede, vale o último. */
@Composable
fun MusicaDaqui(faixa: Faixa?) = DisposableEffect(faixa) {
    val pedido = Musica.pedir(faixa)
    onDispose { Musica.largar(pedido) }
}

private class VitrolaDoCelular(private val c: Context) : Vitrola {
    private val audio = c.getSystemService(AudioManager::class.java)
    private val jeito = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val foco = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(jeito)
        .setOnAudioFocusChangeListener { mudou ->
            when (mudou) {
                AudioManager.AUDIOFOCUS_GAIN -> cedeu = false
                AudioManager.AUDIOFOCUS_LOSS -> { perdeu = true; temFoco = false }
                else -> cedeu = true
            }
            respeitar()
        }.build()

    private val quer = MutableStateFlow<Faixa?>(null)
    private var disco: MediaPlayer? = null
    private var naAgulha: Faixa? = null
    private var volume = 0f
    private var parouEm = 0
    /** A que horas a dança se calou no meio, ou 0. */
    private var calouAs = 0L
    /** Alguém pôs outra música depois desta: a daqui só volta quando o app voltar para a frente. */
    private var perdeu = false
    private var cedeu = false
    private var temFoco = false
    /** Até quando esperar calado: entre uma música e outra o outro app também para um instante. */
    private var esperaAte = 0L

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.Main).launch {
            quer.collectLatest { faixa ->
                if (faixa != naAgulha) {
                    if (disco?.isPlaying == true) levar(0f, 350)
                    tirar()
                    // Trocar de disco no meio perderia o tocador aberto.
                    if (faixa != null) withContext(NonCancellable) { por(faixa) }
                    // Quem já saiu do app não pode calar o som do outro para que foi.
                    currentCoroutineContext().ensureActive()
                }
                if (faixa == null || disco == null) return@collectLatest
                respeitar()
                if (faixa == Faixa.DANCA) {
                    volume(faixa.volume)
                    // O jogo já conta o tempo sem ela: se entrasse no meio, ele voltaria ao começo.
                    if (disco?.isPlaying != true) return@collectLatest
                } else levar(faixa.volume, 1_400)
                // Nem o botão do silencioso nem a música que para em outro app avisam: é preciso olhar.
                while (true) {
                    delay(1_000)
                    respeitar()
                }
            }
        }
    }

    override fun tocar(faixa: Faixa?) {
        quer.value = faixa
    }

    override fun escutar() {
        perdeu = false
    }

    /** Música ou vídeo de outro app, que não se corta. Os efeitos daqui não contam: são som de jogo. */
    private fun outroToca(): Boolean {
        val agora = SystemClock.elapsedRealtime()
        if (audio.activePlaybackConfigurations.any { it.audioAttributes.usage == AudioAttributes.USAGE_MEDIA }) esperaAte = agora + 4_000
        return agora < esperaAte
    }

    override fun onde(): Int? = disco?.takeIf { naAgulha == quer.value && it.isPlaying }?.currentPosition

    private suspend fun por(faixa: Faixa) {
        val novo = withContext(Dispatchers.IO) {
            runCatching {
                MediaPlayer().apply {
                    setAudioAttributes(jeito)
                    c.resources.openRawResourceFd(faixa.arquivo).use { setDataSource(it.fileDescriptor, it.startOffset, it.length) }
                    isLooping = faixa != Faixa.DANCA
                    prepare()
                    if (faixa == Faixa.CASA) seekTo(parouEm)
                }
            }.onFailure { Log.w("Musica", "abrindo $faixa", it) }.getOrNull()
        } ?: return
        disco = novo
        naAgulha = faixa
        volume(0f)
    }

    private fun tirar() {
        disco?.run {
            if (naAgulha == Faixa.CASA) parouEm = currentPosition
            release()
        }
        disco = null
        naAgulha = null
        calouAs = 0
        if (temFoco) audio.abandonAudioFocusRequest(foco)
        temFoco = false
        cedeu = false
    }

    /** Toca ou se cala, conforme o que se passa no celular. */
    private fun respeitar() {
        val disco = disco ?: return
        val pode = !perdeu && !cedeu && audio.ringerMode == AudioManager.RINGER_MODE_NORMAL && (temFoco || !outroToca())
        if (!pode) {
            if (disco.isPlaying) {
                disco.pause()
                calouAs = SystemClock.elapsedRealtime()
            }
            return
        }
        val acabou = !disco.isLooping && disco.currentPosition > disco.duration - 300
        if (disco.isPlaying || acabou) return
        if (!temFoco) temFoco = audio.requestAudioFocus(foco) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (!temFoco) return
        // A dança seguiu sem a música, e é a música que alcança o jogo.
        if (naAgulha == Faixa.DANCA && calouAs > 0) disco.seekTo(disco.currentPosition + (SystemClock.elapsedRealtime() - calouAs).toInt())
        calouAs = 0
        disco.start()
    }

    private fun volume(novo: Float) {
        volume = novo
        disco?.setVolume(novo, novo)
    }

    private suspend fun levar(ate: Float, ms: Long) {
        val de = volume
        val passos = (ms / 35).toInt()
        for (i in 1..passos) {
            delay(35)
            volume(de + (ate - de) * i / passos)
        }
    }
}
