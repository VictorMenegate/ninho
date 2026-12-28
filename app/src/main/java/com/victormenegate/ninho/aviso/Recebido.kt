package com.victormenegate.ninho.aviso

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import androidx.glance.appwidget.updateAll
import com.victormenegate.ninho.desenho.paraBitmap
import com.victormenegate.ninho.nuvem.DesenhoGuardado
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.widget.Retrato
import com.victormenegate.ninho.widget.WidgetDesenho
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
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

    /** Busca o último desenho do outro e chama [avisar] se ele for novidade neste aparelho. */
    suspend fun sincronizar(c: Context, avisar: (Atual) -> Unit) = trava.withLock {
        withContext(Dispatchers.IO) {
            val sessao = Nuvem.sessaoAgora() ?: return@withContext
            val ultimo = Nuvem.ultimoDoOutro(sessao)
            // Daqui em diante vai até o fim: gravado e não avisado, o desenho nunca mais seria novidade.
            withContext(NonCancellable) { if (guardar(c, sessao.outroNome, ultimo, avisar)) mudou(c) }
        }
    }

    /**
     * Devolve se o widget tem o que redesenhar. Novidade é o desenho feito depois do último que este
     * aparelho viu: apagado o mais novo, o anterior volta ao widget calado.
     */
    internal fun guardar(c: Context, nome: String, ultimo: DesenhoGuardado?, avisar: (Atual) -> Unit): Boolean {
        val notas = notas(c)
        if (ultimo?.id == notas.getString("id", null)) return false
        if (ultimo == null) {
            arquivo(c).delete()
            notas.edit(commit = true) { remove("id") }
            return true
        }
        val imagem = ultimo.desenho.paraBitmap(LADO_PX)
        // Troca de uma vez, para o widget nunca pegar meio arquivo.
        val novo = File(c.filesDir, "recebido.tmp")
        novo.outputStream().use { imagem.compress(Bitmap.CompressFormat.PNG, 100, it) }
        check(novo.renameTo(arquivo(c)))
        // Num celular novo, o que já existia antes dele também não é novidade.
        val visto = notas.getLong("em", c.packageManager.getPackageInfo(c.packageName, 0).firstInstallTime)
        notas.edit(commit = true) {
            putString("id", ultimo.id)
            putString("nome", nome)
            putInt("papel", ultimo.desenho.papel)
            putLong("em", maxOf(visto, ultimo.em))
        }
        if (ultimo.em > visto) avisar(Atual(nome, ultimo.desenho.papel, imagem))
        return true
    }

    /** Chamado ao sair da conta: limpa os avisos na gaveta e o que os widgets guardam. */
    suspend fun esquecer(c: Context) {
        NotificationManagerCompat.from(c).cancelAll()
        trava.withLock {
            arquivo(c).delete()
            notas(c).edit(commit = true) { clear().putLong("em", System.currentTimeMillis()) }
            mudou(c)
        }
        Retrato.esquecer(c)
    }

    private suspend fun mudou(c: Context) {
        versao.value++
        WidgetDesenho().updateAll(c)
    }
}
