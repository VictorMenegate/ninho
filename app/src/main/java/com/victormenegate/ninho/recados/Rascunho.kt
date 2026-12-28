package com.victormenegate.ninho.recados

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.core.content.edit
import androidx.lifecycle.compose.LifecycleStartEffect
import com.victormenegate.ninho.nuvem.Sessao
import java.util.UUID

private fun sortear() = UUID.randomUUID().toString()

/** O bilhete que ainda não foi. O [id] é um por texto: mandar de novo depois de uma resposta perdida não manda em dobro. */
class Rascunho(texto: String = "", id: String = sortear()) {
    var texto by mutableStateOf(TextFieldValue(texto, TextRange(texto.length)))
        private set
    var id = id
        private set

    fun escrever(novo: TextFieldValue) {
        if (novo.text != texto.text) id = sortear()
        texto = novo
    }

    fun limpar() = escrever(TextFieldValue(""))
}

/** Fica no aparelho, com o id junto: voltar sem querer ou ir ver um aviso não apaga o que a pessoa escreveu. */
@Composable
internal fun lembrarRascunho(s: Sessao.Juntos): Rascunho {
    val notas = notas(LocalContext.current)
    val chave = "rascunho/${s.casalId}/${s.uid}"
    val rascunho = remember(chave) { Rascunho(notas.getString(chave, null).orEmpty(), notas.getString("$chave/id", null) ?: sortear()) }
    LifecycleStartEffect(rascunho) {
        onStopOrDispose {
            notas.edit { putString(chave, rascunho.texto.text); putString("$chave/id", rascunho.id) }
        }
    }
    return rascunho
}
