package com.victormenegate.ninho.pedidos

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.casa.contar
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.Rosto
import com.victormenegate.ninho.tela.pecas.pintura
import java.time.LocalDate

/** O que os botões dos cartões fazem. O [estado] é o de cada um enquanto o servidor responde. */
internal class NosCartoes(
    val estado: (id: String) -> Botao,
    val fazer: (Pedido) -> Unit,
    val confirmar: (Pedido, de: Offset) -> Unit,
    val devolver: (Pedido) -> Unit,
    val cumprir: (Guardado) -> Unit,
    val abrir: (Assunto, sobre: String) -> Unit,
)

/** Com mais que isso na tela, as ideias só empurrariam a lista. Um cartão para mim ocupa por dois. */
private const val POUCOS = 2

/** [ganhei] é o que está em festa, e [ondeGanhei] marca de onde os ossinhos voam. */
internal fun LazyListScope.listaDePedidos(
    s: Sessao.Juntos,
    pedidos: List<Pedido>,
    paraVoce: ParaVoce,
    hoje: LocalDate,
    ganhei: List<Pedido>,
    ondeGanhei: Modifier,
    dobras: MutableState<Set<String>>,
    mao: NosCartoes,
) {
    val (depois, agora) = pedidos.partition { it.ficaParaDepois(hoje) }
    val comOutro = agora.filter {
        (it.de == s.uid && it.estado == Estado.ABERTO) || (it.para == s.uid && it.estado == Estado.FEITO)
    }
    val parar = { p: Pedido -> mao.abrir(Assunto.PARAR, p.id) }
    val ocupado = paraVoce.quantos * 2 + comOutro.size + depois.size

    if (ganhei.isNotEmpty()) item(key = "ganhei") { Ganhei(ganhei, s, ondeGanhei) }
    if (paraVoce.quantos > 0) titulo("Para você")
    else if (pedidos.isEmpty()) item { Sossego(Animacao.SENTAR, "Peça algo.\n${s.outroNome} faz e ganha ossinhos.") }
    else if (ganhei.isEmpty()) item { Sossego(Animacao.FELIZ, "Tudo em dia!", if (comOutro.size > POUCOS) 84.dp else 150.dp) }

    items(paraVoce.cumprir, key = { it.id }) { g ->
        Fazer("${s.outroNome} quer agora", g.titulo, s.corDoOutro, mao.estado(g.id), { mao.cumprir(g) }) {
            Etiqueta("Vale", cor = Color.White, corDoTexto = Papel.texto, icone = R.drawable.obj_presente)
        }
    }
    items(paraVoce.conferir, key = { it.id }) { p ->
        Conferir(p, s, mao.estado(p.id), { de -> mao.confirmar(p, de) }, { mao.devolver(p) }) { parar(p) }
    }
    items(paraVoce.fazer, key = { it.id }) { p ->
        Fazer(
            "${s.outroNome} pediu", p.titulo, s.corDoOutro, mao.estado(p.id), { mao.fazer(p) },
            nota = "Quase! Falta um tiquinho.".takeIf { p.devolvido },
            volta = { Volta(p) { parar(p) } },
        ) { Ganho(p.ossinhos) }
    }

    if (comOutro.isNotEmpty()) titulo("Com ${s.outroNome}")
    items(comOutro, key = { it.id }) { p ->
        Esperando(p, s, if (p.de == s.uid) ({ mao.abrir(Assunto.DESISTIR, p.id) }) else null) { parar(p) }
    }
    if (depois.isNotEmpty()) titulo("Depois")
    items(depois.sortedBy { it.valeDe }, key = { it.id }) { p -> Depois(p, s, hoje) { parar(p) } }
    if (ocupado <= POUCOS) {
        titulo("Que tal pedir?")
        val ideias = PEDIDOS_PRONTOS.filter { i ->
            i.figura != null && pedidos.none { it.titulo == i.titulo && it.estado != Estado.CONFIRMADO }
        }
        items(ideias.take(if (comOutro.isEmpty() && depois.isEmpty()) 3 else 2), key = { it.titulo }) {
            IdeiaDePedido(it, s) { mao.abrir(Assunto.PEDIR, it.titulo) }
        }
    }
    recolhidos("Feitos", pedidos.filter { it.estado == Estado.CONFIRMADO }, dobras, { it.id }) {
        Feito(it.titulo, "${s.nomeDe(it.para)} ganhou ${it.ossinhos}", it.para, s)
    }
}

internal fun LazyListScope.listaDeVales(
    s: Sessao.Juntos,
    vales: List<Vale>,
    guardados: List<Guardado>,
    dobras: MutableState<Set<String>>,
    abrir: (Assunto, sobre: String) -> Unit,
) {
    val (meus, doOutro) = vales.partition { it.de == s.uid }
    val tenho = guardados.filter { it.para == s.uid && it.uso == Uso.GUARDADO }
    val cobrei = guardados.filter { it.para == s.uid && it.uso == Uso.COBRADO }
    val dele = s.corDoOutro.forte

    if (vales.isEmpty() && guardados.isEmpty()) item { Sossego(Animacao.SENTAR, "Ofereça um mimo.\n${s.outroNome} troca por ossinhos.") }
    if (tenho.isNotEmpty() || cobrei.isNotEmpty()) titulo("Guardados")
    items(cobrei, key = { it.id }) { g ->
        Cupom("${s.outroNome} já sabe", g.titulo, dele.face, dele.quina) { Rosto(s.outroNome, s.corDoOutro, lado = 44.dp) }
    }
    items(tenho, key = { it.id }) { g ->
        Cupom("De ${s.outroNome}", g.titulo, dele.face, dele.quina) { BotaoDoCupom("Usar") { abrir(Assunto.USAR, g.id) } }
    }
    if (doOutro.isNotEmpty()) titulo("De ${s.outroNome}")
    items(doOutro, key = { it.id }) { v ->
        val falta = v.preco - s.ossinhos
        when {
            tenho.any { it.vale == v.id } -> Cupom("Já está guardado", v.titulo, dele.face, dele.quina) {
                Image(pintura(R.drawable.ic_certo), null, Modifier.size(34.dp), colorFilter = ColorFilter.tint(Color.White))
            }
            falta > 0 -> Cupom(
                "${s.ossinhos} de ${v.preco}", v.titulo, dele.face, dele.quina, progresso = s.ossinhos / v.preco.toFloat(),
            ) { PrecoLonge(v.preco, falta, s.corDoOutro) }
            else -> Cupom("Para trocar", v.titulo, dele.face, dele.quina) { Preco(v.preco) { abrir(Assunto.TROCAR, v.id) } }
        }
    }
    if (meus.isNotEmpty()) titulo("Você oferece")
    items(meus, key = { it.id }) { v ->
        val cor = s.minhaCor
        Cupom(contar(v.preco, "ossinho", "ossinhos"), v.titulo, cor.macio, cor.forte.face, cor.tinta) {
            BotaoRedondo(R.drawable.ic_lixo, "Tirar ${v.titulo}", { abrir(Assunto.TIRAR, v.id) }, lado = 48.dp)
        }
    }
    if (meus.isEmpty()) {
        titulo("Que tal oferecer?")
        items(VALES_PRONTOS.take(3), key = { it.titulo }) { IdeiaDeVale(it) { abrir(Assunto.OFERECER, it.titulo) } }
    }
    recolhidos("${s.outroNome} guardou", guardados.filter { it.de == s.uid && it.uso == Uso.GUARDADO }, dobras, { it.id }) {
        Feito(it.titulo, "Ainda não usou", s.outroUid, s)
    }
    recolhidos("Usados", guardados.filter { it.uso == Uso.CUMPRIDO }, dobras, { it.id }) {
        Feito(it.titulo, "${s.nomeDe(it.para)} usou", it.para, s)
    }
}

private fun LazyListScope.titulo(texto: String) = item(key = texto) {
    Text(texto, Modifier.padding(start = 6.dp, top = 6.dp), style = MaterialTheme.typography.titleMedium)
}

/** O que já passou, atrás de um toque. [dobras] guarda os nomes das partes abertas. */
private fun <T> LazyListScope.recolhidos(
    nome: String,
    lista: List<T>,
    dobras: MutableState<Set<String>>,
    id: (T) -> String,
    linha: @Composable (T) -> Unit,
) {
    if (lista.isEmpty()) return
    val aberta = nome in dobras.value
    item { Recolhido(nome, lista.size, aberta) { dobras.value = if (aberta) dobras.value - nome else dobras.value + nome } }
    if (aberta) items(lista, key = id) { linha(it) }
}
