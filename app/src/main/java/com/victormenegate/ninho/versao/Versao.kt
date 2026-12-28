package com.victormenegate.ninho.versao

import android.os.Build
import org.json.JSONException
import org.json.JSONObject

/** Uma versão publicada, como está no `versao.json`, ao lado do [arquivo]. */
data class Versao(val codigo: Int, val nome: String, val arquivo: String)

internal fun lerVersao(texto: String): Versao? = try {
    JSONObject(texto).run { Versao(getInt("codigo"), getString("nome"), getString("arquivo")) }.takeIf { '/' !in it.arquivo }
} catch (_: JSONException) {
    null
}

/** Do Android 12 em diante o app se troca sem perguntar, depois que a pessoa deixa uma vez. */
internal fun trocaSozinho(sdk: Int, permitido: Boolean) = permitido && sdk >= Build.VERSION_CODES.S
