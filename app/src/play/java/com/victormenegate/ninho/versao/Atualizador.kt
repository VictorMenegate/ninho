package com.victormenegate.ninho.versao

import android.content.Context
import androidx.work.WorkManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Quem troca a versão é a loja, e ela proíbe que o app faça isso sozinho: aqui não há o que procurar nem instalar. */
object Atualizador {
    const val existe = false
    val pronta: StateFlow<Versao?> = MutableStateFlow(null)

    suspend fun procurar(c: Context): Versao? = null
    fun permitido(c: Context) = false
    fun pedirPermissao(c: Context) {}
    suspend fun instalar(c: Context, versao: Versao, perguntando: Boolean) {}
}

/** Quem instalou antes por fora tem a busca de 3 em 3 horas agendada, e ela não existe mais. */
fun procurarVersoes(c: Context) {
    WorkManager.getInstance(c).cancelUniqueWork("versao")
}
