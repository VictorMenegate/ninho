package com.victormenegate.ninho.pedidos

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.datas.diaDaSemana
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Folha
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.Papel
import com.victormenegate.ninho.tela.Tom
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoRedondo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.Cartao
import com.victormenegate.ninho.tela.pecas.Etiqueta
import com.victormenegate.ninho.tela.pecas.Rosto
import com.victormenegate.ninho.tela.pecas.Tecla
import com.victormenegate.ninho.tela.pecas.pintura
import java.time.LocalDate

/** [ESPERANDO] é o cartão tocado; [PARADO], os outros enquanto isso. */
internal enum class Botao { LIGADO, ESPERANDO, PARADO }

/** Quem espera o servidor fica afundado na cor cheia: apagado em cima de um cartão colorido, vira lama. */
@Composable
private fun BotaoDoCartao(texto: String, estado: Botao, tom: Tom, modifier: Modifier = Modifier, @DrawableRes icone: Int? = null, aoTocar: () -> Unit) =
    Tecla(
        aoTocar, modifier.fillMaxWidth().padding(top = 14.dp).heightIn(min = 62.dp), tom,
        ligado = estado != Botao.PARADO, presa = estado == Botao.ESPERANDO,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icone != null) Image(pintura(icone), null, Modifier.size(32.dp))
            Text(if (estado == Botao.ESPERANDO) "Um instante…" else texto, style = MaterialTheme.typography.labelLarge)
        }
    }

@Composable
internal fun Ganho(ossinhos: Int) = Etiqueta("+$ossinhos", cor = Color.White, corDoTexto = Papel.texto, icone = R.drawable.obj_ossinho)

/** Quanto a outra pessoa ganha: com o rosto dela, para o número não parecer meu. */
@Composable
private fun GanhoDoOutro(ossinhos: Int, s: Sessao.Juntos) = Row(
    Modifier.clip(CircleShape).background(s.corDoOutro.macio).padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)
        .clearAndSetSemantics { contentDescription = "${s.outroNome} ganha $ossinhos" },
    horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Rosto(s.outroNome, s.corDoOutro, lado = 30.dp)
    Image(pintura(R.drawable.obj_ossinho), null, Modifier.size(20.dp))
    Text("+$ossinhos", style = MaterialTheme.typography.labelMedium, color = s.corDoOutro.tinta)
}

/** De quanto em quanto tempo o pedido volta. O xis é o jeito de parar, para qualquer um dos dois. */
@Composable
internal fun Volta(p: Pedido, cor: Color = Color.White, aoParar: () -> Unit) {
    val nome = p.repete?.nome ?: return
    Box(
        Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = aoParar).heightIn(min = 48.dp)
            .semantics { contentDescription = "$nome. ${pararDeRepetir(p)}" },
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            Modifier.clip(CircleShape).background(cor).padding(horizontal = 12.dp, vertical = 6.dp).clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(pintura(R.drawable.ic_repetir), null, Modifier.size(16.dp))
            Text(nome, style = MaterialTheme.typography.labelMedium, color = Papel.texto, maxLines = 1)
            Image(pintura(R.drawable.ic_fechar), null, Modifier.size(12.dp), alpha = .55f)
        }
    }
}

private fun pararDeRepetir(p: Pedido) = "Parar de repetir ${p.titulo}"

/** O que eu tenho para fazer, cheio, na cor de quem espera. */
@Composable
internal fun Fazer(
    quem: String,
    titulo: String,
    cor: Paleta,
    estado: Botao,
    aoFazer: () -> Unit,
    nota: String? = null,
    volta: @Composable () -> Unit = {},
    selo: @Composable () -> Unit,
) =
    Cartao(cor = cor.forte.face, corDoTexto = Color.White, quina = cor.forte.quina) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(quem, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            selo()
        }
        Text(titulo, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.headlineSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
        if (nota != null) Text(nota, style = MaterialTheme.typography.bodyMedium)
        volta()
        BotaoDoCartao("Fiz!", estado, Mel, icone = R.drawable.obj_pata, aoTocar = aoFazer)
    }

@Composable
internal fun Conferir(
    p: Pedido,
    s: Sessao.Juntos,
    estado: Botao,
    aoConfirmar: (de: Offset) -> Unit,
    aoDevolver: () -> Unit,
    aoParar: () -> Unit,
) {
    val cor = s.corDe(p.para)
    val botao = remember { arrayOf(Offset.Unspecified) }
    Cartao(cor = cor.macio, corDoTexto = cor.tinta, quina = cor.forte.face) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Rosto(s.nomeDe(p.para), cor, lado = 34.dp)
            Text("${s.nomeDe(p.para)} fez!", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Ganho(p.ossinhos)
        }
        Text(p.titulo, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.headlineSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
        Volta(p, aoParar = aoParar)
        BotaoDoCartao(
            "Confirmar", estado, Folha,
            Modifier.onGloballyPositioned { botao[0] = it.boundsInRoot().center },
        ) { aoConfirmar(botao[0]) }
        BotaoTexto("Ainda não", aoDevolver, Modifier.align(Alignment.CenterHorizontally), cor = cor.tinta)
    }
}

@Composable
internal fun Esperando(p: Pedido, s: Sessao.Juntos, aoApagar: (() -> Unit)?, aoParar: () -> Unit) = Cartao(recuo = 12.dp) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Rosto(s.outroNome, s.corDoOutro, lado = 44.dp)
        Column(Modifier.weight(1f)) {
            Text(p.titulo, style = MaterialTheme.typography.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Image(pintura(R.drawable.obj_ossinho), "Ossinhos", Modifier.size(20.dp))
                Text("${p.ossinhos}", style = MaterialTheme.typography.labelMedium)
                Text(
                    when {
                        p.estado == Estado.FEITO -> "${s.outroNome} vai conferir"
                        p.devolvido -> "Voltou para ${s.outroNome}"
                        else -> "${s.outroNome} vai fazer"
                    },
                    Modifier.padding(start = 6.dp),
                    style = MaterialTheme.typography.bodyMedium, color = paleta.tintaFraca, maxLines = 1,
                )
            }
            Volta(p, paleta.fundo, aoParar)
        }
        if (aoApagar != null) BotaoRedondo(R.drawable.ic_lixo, "Desistir de ${p.titulo}", aoApagar, lado = 48.dp)
    }
}

/** O próximo de um que se repete: sem cor e sem “Fiz!”, só quando volta. Nunca passa de uma semana, então o dia dela basta. */
@Composable
internal fun Depois(p: Pedido, s: Sessao.Juntos, hoje: LocalDate, aoParar: () -> Unit) = Row(
    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(Color.White.copy(alpha = .65f)).padding(horizontal = 12.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
) {
    Rosto(s.nomeDe(p.para), s.corDe(p.para), lado = 34.dp)
    Column(Modifier.weight(1f)) {
        Text(p.titulo, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(pintura(R.drawable.ic_repetir), null, Modifier.size(14.dp), alpha = .6f)
            val dia = p.valeDe!!
            Text(
                "Volta " + if (dia == hoje.plusDays(1)) "amanhã" else dia.diaDaSemana(),
                style = MaterialTheme.typography.bodyMedium, color = paleta.tintaFraca, maxLines = 1,
            )
        }
    }
    BotaoRedondo(R.drawable.ic_fechar, pararDeRepetir(p), aoParar, lado = 44.dp)
}

/** A minha festa: quem fez comemora quando o pagamento cai. */
@Composable
internal fun Ganhei(feitos: List<Pedido>, s: Sessao.Juntos, modifier: Modifier = Modifier) = Cartao(
    modifier, s.minhaCor.forte.face, Color.White, s.minhaCor.forte.quina, recuo = 12.dp,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        var vez by remember { mutableIntStateOf(0) }
        FilhoteAnimado(Animacao.PULO, Modifier.size(104.dp), vez = vez) { if (vez < 2) vez++ }
        Column(Modifier.weight(1f)) {
            Text("+${feitos.sumOf { it.ossinhos }} ossinhos!", style = MaterialTheme.typography.headlineSmall)
            Text(
                if (feitos.all { it.pagaNaHora }) "Na hora!" else "${s.outroNome} confirmou",
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
internal fun Feito(titulo: String, texto: String, quem: String, s: Sessao.Juntos) = Row(
    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(Color.White.copy(alpha = .65f)).padding(12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
) {
    Rosto(s.nomeDe(quem), s.corDe(quem), lado = 34.dp)
    Column(Modifier.weight(1f)) {
        Text(titulo, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(texto, style = MaterialTheme.typography.bodyMedium, color = paleta.tintaFraca, maxLines = 1)
    }
}

@Composable
internal fun Recolhido(nome: String, quantos: Int, aberto: Boolean, alternar: () -> Unit) =
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        BotaoTexto(if (aberto) "Esconder" else "$nome ($quantos)", alternar, cor = paleta.tintaFraca)
    }

/** Nada esperando: ele ocupa o lugar e diz o que dá para fazer aqui. */
@Composable
internal fun Sossego(animacao: Animacao, frase: String, lado: Dp = 150.dp) = Column(
    Modifier.fillMaxWidth().padding(vertical = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
) {
    FilhoteAnimado(animacao, Modifier.size(lado))
    Text(frase, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
}

/** Abre a folha de pedir já preenchida. */
@Composable
internal fun IdeiaDePedido(ideia: PedidoPronto, s: Sessao.Juntos, aoTocar: () -> Unit) = Tecla(aoTocar, Modifier.fillMaxWidth(), Papel.copy(texto = paleta.tinta)) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 9.dp, bottom = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        if (ideia.figura != null) Image(pintura(ideia.figura), null, Modifier.size(42.dp))
        Text(ideia.titulo, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        GanhoDoOutro(ideia.tamanho.ossinhos, s)
    }
}
