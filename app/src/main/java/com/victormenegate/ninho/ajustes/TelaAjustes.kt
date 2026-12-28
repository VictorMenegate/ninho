package com.victormenegate.ninho.ajustes

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.victormenegate.ninho.BuildConfig
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.aviso.ligarPresos
import com.victormenegate.ninho.aviso.prendePedidos
import com.victormenegate.ninho.filhote.CuidadorDaNuvem
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.filhote.filhoteAoVivo
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.BotaoFigura
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.Cabecalho
import com.victormenegate.ninho.tela.pecas.Campo
import com.victormenegate.ninho.tela.pecas.Cartao
import com.victormenegate.ninho.tela.pecas.FolhaDeBaixo
import com.victormenegate.ninho.tela.pecas.Musica
import com.victormenegate.ninho.tela.pecas.Rosto
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.lembrarTarefa
import com.victormenegate.ninho.tela.pecas.pintura
import com.victormenegate.ninho.versao.Atualizador
import kotlinx.coroutines.launch

private enum class Aberta { NADA, NOME, WIDGETS, SAIR }

@Composable
fun TelaAjustes(s: Sessao.Juntos, nav: Navegador) {
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    val filhote by filhoteAoVivo(s)
    val aparelho = lembrarAparelho()
    val cores = lembrarTarefa()
    val batismo = lembrarTarefa()
    var aberta by rememberSaveable { mutableStateOf(Aberta.NADA) }
    var presos by remember { mutableStateOf(prendePedidos(contexto)) }
    val nova by Atualizador.pronta.collectAsStateWithLifecycle()
    // A resposta pode se perder e a troca chegar pelo banco: aí o erro já não é verdade.
    LaunchedEffect(s.minhaCor) { cores.erro = null }

    AjustesConteudo(
        s = s,
        filhote = filhote?.nome.orEmpty(),
        vestindo = filhote?.vestindo.orEmpty(),
        widgets = aparelho.postos.size,
        avisos = aparelho.avisos,
        trocando = cores.ocupada,
        erro = cores.erro,
        aoVoltar = nav::voltar,
        aoMudarNome = { batismo.erro = null; aberta = Aberta.NOME },
        aoTrocarCores = { cores.fazer { Nuvem.trocarCores(s.corDoOutro) } },
        aoPorWidget = { aberta = Aberta.WIDGETS },
        aoLigarAvisos = aparelho::ligarAvisos,
        aoSair = { aberta = Aberta.SAIR },
        sons = Sons.ligados,
        mudo = aparelho.mudo,
        aoLigarSons = { Sons.ligar(contexto, it) },
        musica = Musica.ligada,
        aoLigarMusica = { Musica.ligar(contexto, it) },
        presos = presos,
        aoLigarPresos = { presos = it; ligarPresos(contexto, it) },
        sozinho = aparelho.atualizaSozinho,
        aoLigarVersoes = { Atualizador.pedirPermissao(contexto) },
        nova = nova != null,
        aoAtualizar = { nova?.let { escopo.launch { Atualizador.instalar(contexto, it, perguntando = true) } } },
    )

    FolhaDaBateria(aparelho)
    when (aberta) {
        Aberta.NADA -> {}
        Aberta.NOME -> FolhaDeBaixo({ aberta = Aberta.NADA }, "Nome dele") {
            var nome by rememberSaveable { mutableStateOf(filhote?.nome.orEmpty()) }
            NomeDoFilhote(nome, { nome = it; batismo.erro = null }, batismo.ocupada, batismo.erro) {
                batismo.fazer({ if (it == "nome-invalido") "Só letras e números." else null }) {
                    CuidadorDaNuvem.batizar(nome)
                    aberta = Aberta.NADA
                }
            }
        }

        Aberta.WIDGETS -> FolhaDosWidgets(aparelho) { aberta = Aberta.NADA }

        Aberta.SAIR -> FolhaDeBaixo({ aberta = Aberta.NADA }, "Sair mesmo?") {
            ConfirmarSaida(aoFicar = { aberta = Aberta.NADA }) {
                aberta = Aberta.NADA
                escopo.launch { Nuvem.sair(contexto) }
            }
        }
    }
}

@Composable
fun AjustesConteudo(
    s: Sessao.Juntos,
    filhote: String,
    vestindo: Map<Lugar, String>,
    /** Quantos dos três já estão na tela inicial. */
    widgets: Int,
    avisos: Avisos,
    trocando: Boolean,
    erro: String?,
    aoVoltar: () -> Unit,
    aoMudarNome: () -> Unit,
    aoTrocarCores: () -> Unit,
    aoPorWidget: () -> Unit,
    aoLigarAvisos: () -> Unit,
    aoSair: () -> Unit,
    sons: Boolean = true,
    /** O celular está no silencioso ou só vibrando: ligados ou não, os sons não saem. */
    mudo: Boolean = false,
    aoLigarSons: (Boolean) -> Unit = {},
    musica: Boolean = true,
    aoLigarMusica: (Boolean) -> Unit = {},
    presos: Boolean = true,
    aoLigarPresos: (Boolean) -> Unit = {},
    /** `null` onde não há de onde buscar versão nova. */
    sozinho: Boolean? = null,
    aoLigarVersoes: () -> Unit = {},
    nova: Boolean = false,
    aoAtualizar: () -> Unit = {},
) = Column(Modifier.fillMaxSize().statusBarsPadding()) {
    Cabecalho("Ajustes", Modifier.padding(horizontal = 16.dp), aoVoltar)
    Column(
        Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp).navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (nova) BotaoGordo("Atualizar o Ninho", aoAtualizar, Modifier.fillMaxWidth(), Mel, icone = R.drawable.obj_presente)

        Cartao(Modifier.fillMaxWidth()) {
            // Do tamanho que deixa "Mudar nome" inteiro na tela mais estreita.
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(88.dp).clip(CircleShape).background(paleta.macio), Alignment.Center) {
                    var vez by remember { mutableIntStateOf(0) }
                    FilhoteAnimado(Animacao.FELIZ, Modifier.size(82.dp), vestindo, vez) { vez++ }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(filhote, style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    BotaoGordo("Mudar nome", aoMudarNome, Modifier.fillMaxWidth(), icone = R.drawable.obj_lapis)
                }
            }
        }

        Cartao(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Pessoa("Você", s.meuNome, s.minhaCor, Modifier.weight(1f))
                    Pessoa(s.outroNome, s.outroNome, s.corDoOutro, Modifier.weight(1f))
                }
                BotaoGordo(if (trocando) "Trocando…" else "Trocar cores", aoTrocarCores, Modifier.fillMaxWidth(), Mel, ligado = !trocando)
                if (erro != null) Text(erro, color = MaterialTheme.colorScheme.error)
            }
        }

        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val metade = Modifier.weight(1f).fillMaxHeight()
            val todos = WidgetDoApp.entries.size
            val quantos = if (widgets == todos) "Pronto" else "$widgets de $todos"
            BotaoFigura(R.drawable.obj_moldura, "Pôr widgets", aoPorWidget, metade, figuraDp = 60.dp, estado = quantos) {
                Situacao(quantos, widgets == todos)
            }
            // Já ligado não tem o que tocar: vira um cartão parado.
            if (avisos == Avisos.NA_HORA) Cartao(metade, recuo = 10.dp) {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Image(pintura(R.drawable.obj_envelope), null, Modifier.size(60.dp))
                    Text("Avisos", style = MaterialTheme.typography.labelMedium)
                    Situacao("Ligado", true)
                }
            } else {
                val (acao, estado) = if (avisos == Avisos.DEMORAM) "Mais rápido" to "Ligado, mas pode demorar" else "Ligar" to "Desligado"
                BotaoFigura(R.drawable.obj_envelope, "Avisos", aoLigarAvisos, metade, figuraDp = 60.dp, estado = estado) {
                    Situacao(acao, false)
                }
            }
        }

        if (avisos != Avisos.DESLIGADOS) CartaoDosPresos(presos, aoLigarPresos)
        CartaoDosSons(sons, mudo, aoLigarSons)
        CartaoDaMusica(musica, mudo, aoLigarMusica)
        if (sozinho != null) CartaoDaVersao(sozinho, aoLigarVersoes)

        BotaoTexto("Sair da conta", aoSair, cor = paleta.tintaFraca)
        Text("Versão ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium, color = paleta.tintaFraca)
    }
}

/** Prévia: quem é de que cor agora. */
@Composable
private fun Pessoa(quem: String, nome: String, cor: Paleta, modifier: Modifier) = Column(
    modifier.clip(MaterialTheme.shapes.medium).background(cor.macio).padding(10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(4.dp),
) {
    Rosto(nome, cor, lado = 56.dp)
    Text(quem, color = cor.tinta, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Text(cor.id, color = cor.tinta)
}

@Composable
fun NomeDoFilhote(nome: String, aoMudar: (String) -> Unit, ocupado: Boolean, erro: String?, aoSalvar: () -> Unit) {
    val salvar = { if (nome.isNotBlank() && !ocupado) aoSalvar() }
    Campo(
        nome, aoMudar, "Nome", maximo = 20,
        teclado = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
        aoConfirmar = salvar,
    )
    if (erro != null) Text(erro, color = MaterialTheme.colorScheme.error)
    BotaoGordo(if (ocupado) "Salvando…" else "Salvar", salvar, Modifier.fillMaxWidth(), ligado = nome.isNotBlank() && !ocupado)
}

@Composable
fun ConfirmarSaida(aoFicar: () -> Unit, aoSair: () -> Unit) =
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        BotaoGordo("Ficar", aoFicar, Modifier.weight(1f))
        BotaoGordo("Sair", aoSair, Modifier.weight(1f), Coral)
    }
