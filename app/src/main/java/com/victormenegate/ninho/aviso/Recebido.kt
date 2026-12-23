package com.victormenegate.ninho.aviso

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.content.edit
import androidx.glance.appwidget.updateAll
import com.victormenegate.ninho.desenho.paraBitmap
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.widget.Retrato
import com.victormenegate.ninho.widget.WidgetDesenho
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Cópia no aparelho do último desenho recebido: o widget precisa dela sem internet e sem o app aberto. */
object Recebido {
    data class Atual(val nome: String, val papel: Int, val imagem: Bitmap)

    // 600 px cabe folgado no limite de memória que o Android dá a um widget.
    private const val LADO_PX = 600
    private val trava = Mutex()

    /** Uma sessão do Glance já aberta não relê o arquivo sozinha; ela observa este número. */
    val versao = MutableStateFlow(0)

    private fun arquivo(c: Context) = File(c.filesDir, "recebido.png")
    private fun notas(c: Context) = c.getSharedPreferences("recebido", Context.MODE_PRIVATE)

    fun ler(c: Context): Atual? {
        val imagem = arquivo(c).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) } ?: return null
        return Atual(notas(c).getString("nome", "").orEmpty(), notas(c).getInt("papel", -1), imagem)
    }

    /** Busca o último desenho do outro. Devolve algo só quando ele é novo neste aparelho. */
    suspend fun sincronizar(c: Context): Atual? = trava.withLock {
        withContext(Dispatchers.IO) {
            val sessao = Nuvem.sessaoAgora() ?: return@withContext null
            val ultimo = Nuvem.ultimoDoOutro(sessao) ?: return@withContext null
            if (ultimo.id == notas(c).getString("id", null)) return@withContext null

            val imagem = ultimo.desenho.paraBitmap(LADO_PX)
            // Troca de uma vez, para o widget nunca pegar meio arquivo.
            val novo = File(c.filesDir, "recebido.tmp")
            novo.outputStream().use { imagem.compress(Bitmap.CompressFormat.PNG, 100, it) }
            check(novo.renameTo(arquivo(c)))
            notas(c).edit(commit = true) {
                putString("id", ultimo.id)
                putString("nome", sessao.outroNome)
                putInt("papel", ultimo.desenho.papel)
            }
            mudou(c)
            Atual(sessao.outroNome, ultimo.desenho.papel, imagem)
        }
    }

    /** Chamado ao sair da conta: limpa o que todos os widgets guardam. */
    suspend fun esquecer(c: Context) {
        trava.withLock {
            arquivo(c).delete()
            notas(c).edit(commit = true) { clear() }
            mudou(c)
        }
        Retrato.esquecer(c)
    }

    private suspend fun mudou(c: Context) {
        versao.value++
        WidgetDesenho().updateAll(c)
    }
}
