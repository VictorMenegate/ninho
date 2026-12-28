package com.victormenegate.ninho.desenho

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import java.io.File

const val BRANCO = -1

/** A borracha é caneta na cor do papel. A transparência quase nula só serve para reconhecê-la se o papel mudar. */
internal fun borracha(papel: Int) = (papel and 0x00FFFFFF) or (0xFE shl 24)

private fun Traco.sobre(papel: Int) = if (cor ushr 24 == 0xFE) copy(cor = borracha(papel)) else this

/** Fica fora da tela para o rascunho sobreviver a voltar sem querer; [guardar] cobre o app encerrado pelo sistema. */
class Rascunho : ViewModel() {
    val tracos = mutableStateListOf<Traco>()

    /** O que o dedo está fazendo agora: um traço, ou os vários de um carimbo. Só entra em [tracos] ao [soltar]. */
    var naMao by mutableStateOf(emptyList<Traco>())
    var papel by mutableIntStateOf(BRANCO)
        private set

    /** `null` é a cor da pessoa, que pode mudar nos ajustes. */
    var cor by mutableStateOf<Int?>(null)
        private set
    var ponta by mutableIntStateOf(20)
        private set
    var apagando by mutableStateOf(false)
        private set
    var carimbo by mutableStateOf<Carimbo?>(null)
        private set
    var erro by mutableStateOf<String?>(null)

    /** Como voltar atrás de cada passo, do mais velho para o mais novo. */
    private val passos = mutableStateListOf<() -> Unit>()

    val podeDesfazer: Boolean get() = passos.isNotEmpty() || tracos.isNotEmpty()

    // ---- o que o dedo faz: só uma ferramenta vale por vez ----

    fun pegarPonta(nova: Int) {
        ponta = nova
        apagando = false
        carimbo = null
    }

    fun pegarBorracha() {
        apagando = true
        carimbo = null
    }

    fun pegarCarimbo(novo: Carimbo) {
        carimbo = novo
        apagando = false
    }

    fun pegarCor(nova: Int?) {
        cor = nova
        apagando = false
    }

    // ---- a folha ----

    fun colar(novos: List<Traco>) {
        val antes = tracos.size
        tracos.addAll(novos)
        passos += { while (tracos.size > antes) tracos.removeAt(tracos.lastIndex) }
    }

    fun soltar() {
        if (naMao.isNotEmpty()) colar(naMao)
        naMao = emptyList()
    }

    fun desfazer() {
        erro = null
        when {
            naMao.isNotEmpty() -> naMao = emptyList()
            passos.isNotEmpty() -> passos.removeAt(passos.lastIndex)()
            // Rascunho reaberto: os traços voltaram, os passos não.
            tracos.isNotEmpty() -> tracos.removeAt(tracos.lastIndex)
        }
    }

    /** É só mais um passo: quem erra o dedo na lixeira desfaz. */
    fun limpar() {
        erro = null
        naMao = emptyList()
        if (tracos.isEmpty()) return
        val antes = tracos.toList()
        tracos.clear()
        passos += { tracos.addAll(antes.map { it.sobre(papel) }) }
    }

    /** Folha nova, sem volta: a antiga já foi mandada. */
    fun recomecar() {
        naMao = emptyList()
        tracos.clear()
        passos.clear()
        erro = null
    }

    fun trocarPapel(novo: Int) {
        for (i in tracos.indices) tracos[i] = tracos[i].sobre(novo)
        papel = novo
    }

    // ---- a cópia no aparelho ----

    private var aberto = false

    /** Só vale na primeira vez: depois dela, o que está na memória é mais novo. */
    fun abrir(arquivo: File) {
        if (aberto) return
        aberto = true
        val texto = if (arquivo.exists()) arquivo.readText() else return
        papel = texto.substringBefore('\n').toIntOrNull() ?: return
        tracos.addAll(lerTracos(texto.substringAfter('\n', "")))
    }

    fun guardar(arquivo: File) {
        if (tracos.isEmpty()) arquivo.delete() else arquivo.writeText("$papel\n${tracos.paraTexto()}")
    }

    companion object {
        fun arquivo(c: Context, uid: String) = File(c.filesDir, "rascunho-$uid.txt")
    }
}
