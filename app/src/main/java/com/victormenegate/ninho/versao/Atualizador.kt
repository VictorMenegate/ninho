package com.victormenegate.ninho.versao

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageInstaller.SessionParams
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.IntentCompat
import androidx.core.content.edit
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.victormenegate.ninho.BuildConfig
import com.victormenegate.ninho.MainActivity
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.aviso.VERSOES
import com.victormenegate.ninho.aviso.comRede
import com.victormenegate.ninho.aviso.notificar
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

/** O app não está na loja: ele mesmo procura, baixa e instala a versão nova. */
object Atualizador {
    /** Compilado sem endereço, não há onde procurar. */
    val existe get() = BuildConfig.VERSOES.isNotEmpty()

    private val baixada = MutableStateFlow<Versao?>(null)

    /** Já no celular, só falta instalar. */
    val pronta: StateFlow<Versao?> get() = baixada

    private fun pasta(c: Context) = File(c.cacheDir, "versoes")

    private fun abrir(arquivo: String) = (URL("${BuildConfig.VERSOES}/$arquivo").openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 30_000
        useCaches = false
    }.inputStream

    /** Baixa a versão publicada, se for mais nova que esta. */
    suspend fun procurar(c: Context): Versao? = withContext(Dispatchers.IO) {
        val versao = if (existe) lerVersao(abrir("versao.json").bufferedReader().use { it.readText() }) else null
        if (versao == null || versao.codigo <= BuildConfig.VERSION_CODE) {
            pasta(c).deleteRecursively()
            return@withContext null
        }
        val apk = File(pasta(c), versao.arquivo)
        if (!apk.exists()) {
            pasta(c).deleteRecursively()
            pasta(c).mkdirs()
            // Só ganha o nome depois de inteiro: uma queda no meio não deixa um app pela metade para instalar.
            val chegando = File(pasta(c), "chegando")
            abrir(versao.arquivo).use { de -> chegando.outputStream().use(de::copyTo) }
            chegando.renameTo(apk)
        }
        versao.also { baixada.value = it }
    }

    fun permitido(c: Context) = c.packageManager.canRequestPackageInstalls()

    /** Onde a pessoa deixa o Ninho instalar as próprias versões. */
    fun pedirPermissao(c: Context) =
        c.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${c.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    /** [perguntando], o sistema abre a janela dele, que no fim oferece abrir o app de novo. Senão, troca calado. */
    suspend fun instalar(c: Context, versao: Versao, perguntando: Boolean) = withContext(Dispatchers.IO) {
        val apk = File(pasta(c), versao.arquivo)
        val pedido = SessionParams(SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(c.packageName)
            setSize(apk.length())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setRequireUserAction(if (perguntando) SessionParams.USER_ACTION_REQUIRED else SessionParams.USER_ACTION_NOT_REQUIRED)
            }
        }
        val instalador = c.packageManager.packageInstaller
        val id = instalador.createSession(pedido)
        instalador.openSession(id).use { sessao ->
            sessao.openWrite("ninho", 0, apk.length()).use { para ->
                apk.inputStream().use { it.copyTo(para) }
                sessao.fsync(para)
            }
            // O sistema põe a resposta dentro deste intent, então ele precisa aceitar mudança.
            val mudavel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            val resposta = PendingIntent.getBroadcast(c, id, Intent(c, Instalou::class.java), PendingIntent.FLAG_UPDATE_CURRENT or mudavel)
            sessao.commit(resposta.intentSender)
        }
    }

    internal fun recomecar(c: Context) {
        pasta(c).deleteRecursively()
        baixada.value = null
    }

    /** Uma vez por versão: quem não quis agora acha o botão em Ajustes. */
    internal fun avisar(c: Context, versao: Versao) {
        val notas = c.getSharedPreferences("versao", Context.MODE_PRIVATE)
        if (notas.getInt("avisada", 0) == versao.codigo) return
        if (notificar(c, VERSOES, "Ninho novo!", "Toque para atualizar", Rota.AJUSTES)) notas.edit { putInt("avisada", versao.codigo) }
    }
}

/** O que o sistema responde a cada instalação. Dando certo, quem ouve já é a versão nova. */
class Instalou : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        when (val estado = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_SUCCESS, PackageInstaller.STATUS_FAILURE_ABORTED -> {}
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val janela = IntentCompat.getParcelableExtra(i, Intent.EXTRA_INTENT, Intent::class.java)
                if (MainActivity.naFrente && janela != null) c.startActivity(janela.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                else Atualizador.pronta.value?.let { Atualizador.avisar(c, it) }
            }
            else -> {
                Log.w("Versao", "instalando: $estado ${i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)}")
                Atualizador.recomecar(c)
            }
        }
    }
}

/** Com o app aberto só baixa: trocar agora o fecharia na mão de quem usa. */
class BuscarVersao(c: Context, p: WorkerParameters) : CoroutineWorker(c, p) {
    override suspend fun doWork(): Result = try {
        val nova = Atualizador.procurar(applicationContext)
        if (nova != null && !MainActivity.naFrente) {
            if (trocaSozinho(Build.VERSION.SDK_INT, Atualizador.permitido(applicationContext))) Atualizador.instalar(applicationContext, nova, perguntando = false)
            else Atualizador.avisar(applicationContext, nova)
        }
        Result.success()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("Versao", "procurando versão nova", e)
        Result.retry()
    }
}

fun procurarVersoes(c: Context) {
    if (Atualizador.existe) WorkManager.getInstance(c).enqueueUniquePeriodicWork(
        "versao", ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<BuscarVersao>(3, TimeUnit.HOURS).setConstraints(comRede).build(),
    )
}
