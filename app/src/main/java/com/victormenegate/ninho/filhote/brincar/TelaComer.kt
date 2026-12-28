package com.victormenegate.ninho.filhote.brincar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.filhote.Acao
import com.victormenegate.ninho.filhote.ComFilhote
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.CuidadorDaNuvem
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Item
import com.victormenegate.ninho.filhote.Necessidade
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.TipoDeItem
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.BOCA
import com.victormenegate.ninho.filhote.arte.CHAO
import com.victormenegate.ninho.filhote.arte.Manias
import com.victormenegate.ninho.filhote.casa.CamadaDaFesta
import com.victormenegate.ninho.filhote.casa.CamadaDe
import com.victormenegate.ninho.filhote.casa.Ideia
import com.victormenegate.ninho.filhote.casa.Particulas
import com.victormenegate.ninho.filhote.casa.lembrarFesta
import com.victormenegate.ninho.filhote.casa.pedido
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.paleta
import com.victormenegate.ninho.tela.pecas.Som
import com.victormenegate.ninho.tela.pecas.Sons
import com.victormenegate.ninho.tela.pecas.figura
import com.victormenegate.ninho.tela.pecas.granulado
import com.victormenegate.ninho.tela.pecas.lembrarTarefa
import com.victormenegate.ninho.tela.pecas.pintura
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun TelaComer(s: Sessao.Juntos, nav: Navegador) {
    val agora = lembrarAgora()
    ComFilhote(s) { ele, contrato ->
        ComerConteudo(
            ele, contrato, agora, s.ossinhos,
            cuidar = { CuidadorDaNuvem.cuidar(Acao.COMER, it) },
            aoVoltar = nav::voltar,
            abrirLoja = { nav.abrir(Rota.LOJA, it) },
        )
    }
}

private val MIGALHAS = listOf(Color(0xFFC98A3D), Color(0xFFE8B765), Color(0xFF9C6428))

@Composable
fun ComerConteudo(
    filhote: Filhote,
    contrato: Contrato,
    agora: Long,
    ossinhos: Int,
    cuidar: suspend (String) -> Premio,
    aoVoltar: () -> Unit,
    abrirLoja: (String) -> Unit,
) = Box(Modifier.fillMaxSize()) {
    val densidade = LocalDensity.current
    val tremor = LocalHapticFeedback.current
    val escopo = rememberCoroutineScope()
    val festa = lembrarFesta()
    val tarefa = lembrarTarefa()
    val migalhas = remember { Particulas() }

    val nivel = filhote.nivel(contrato)
    val real = filhote.quanto(Necessidade.BARRIGA, contrato, agora)
    // A barriga sobe na hora da mordida, sem esperar o servidor.
    var previsto by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(filhote.necessidades[Necessidade.BARRIGA]) { previsto = null }
    val barriga = maxOf(real, previsto ?: 0)
    val estaCheio = barriga >= contrato.barrigaCheia

    var naMao by remember { mutableStateOf<Item?>(null) }
    var perto by remember { mutableStateOf(false) }
    // Uma mordida por gesto: com o dedo parado na boca dele, a mochila se esvaziava sozinha.
    val mordeu = remember { booleanArrayOf(false) }
    var comendo by remember { mutableStateOf(false) }
    var voando by remember { mutableStateOf<Item?>(null) }
    // Sem folga, a mola passa um segundo acertando centésimos de pixel antes da primeira mordida.
    val posicao = remember { Animatable(Offset.Zero, Offset.VectorConverter, Offset(4f, 4f)) }
    var tamanho by remember { mutableFloatStateOf(1f) }
    var ideia by remember { mutableStateOf<Ideia?>(null) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var recusas by remember { mutableIntStateOf(0) }
    val nao = remember { Animatable(0f) }

    LaunchedEffect(tarefa.erro) { tarefa.erro?.let { aviso = it } }
    LaunchedEffect(ideia, aviso) {
        if (ideia != null || aviso != null) {
            delay(2_400)
            ideia = null
            aviso = null
            tarefa.erro = null
        }
    }
    LaunchedEffect(recusas) {
        if (recusas > 0) {
            nao.snapTo(0f)
            nao.animateTo(1f, tween(900))
        }
    }

    fun soltarMigalhas(boca: Offset) {
        val pedacos = List(9) { Triple(Random.nextFloat() * 2 - 1, Random.nextFloat(), MIGALHAS[it % MIGALHAS.size]) }
        migalhas.soltar(700) { t ->
            for ((lado, forca, cor) in pedacos) {
                val x = lado * 80.dp.toPx() * t
                val y = (-50 - 60 * forca).dp.toPx() * t + 220.dp.toPx() * t * t
                drawCircle(cor, (3 + 3 * forca).dp.toPx() * (1 - t * .5f), boca + Offset(x, y), alpha = 1 - t * t)
            }
        }
    }

    /** [de] é onde a comida está agora; [boca], onde ela é mordida. */
    fun dar(item: Item, de: Offset, boca: Offset) {
        if (tarefa.ocupada) return
        if (estaCheio) {
            ideia = CHEIO
            recusas++
            tremor.performHapticFeedback(HapticFeedbackType.Reject)
            Sons.tocar(Som.NAO)
            return
        }
        ideia = null
        aviso = null
        tarefa.fazer({ when (it) { "sem-comida" -> "Acabou!"; "cheio" -> "Ele está cheio"; else -> null } }) {
            voando = item
            tamanho = 1f
            var serviu = false
            try {
                coroutineScope {
                    val pedido = async { withTimeoutOrNull(15_000) { cuidar(item.id) } }
                    posicao.snapTo(de)
                    posicao.animateTo(boca, spring(dampingRatio = .75f, stiffness = 260f))
                    comendo = true
                    for (resta in listOf(.7f, .42f, 0f)) {
                        delay(280)
                        tamanho = resta
                        tremor.performHapticFeedback(HapticFeedbackType.ContextClick)
                        Sons.tocar(Som.MORDIDA)
                        soltarMigalhas(boca)
                    }
                    previsto = barrigaDepois(barriga, item.efeito[Necessidade.BARRIGA] ?: 0)
                    delay(450)
                    comendo = false
                    val premio = pedido.await()
                    if (premio != null) {
                        serviu = true
                        voando = null
                        festa.comemorar(premio, nivel, boca)
                        ideia = DELICIA
                    } else {
                        aviso = "Sem internet"
                    }
                }
            } finally {
                if (!serviu) previsto = null
                comendo = false
                voando = null
            }
        }
    }

    fun devolver(item: Item, de: Offset, para: Offset) = escopo.launch {
        if (tarefa.ocupada) return@launch
        voando = item
        tamanho = 1f
        posicao.snapTo(de)
        posicao.animateTo(para, spring(dampingRatio = .8f, stiffness = 500f))
        if (!tarefa.ocupada) voando = null
    }

    val comidas = remember(contrato) { contrato.itens.filter { it.tipo == TipoDeItem.COMIDA } }
    val acimaDoDedo = with(densidade) { ACIMA_DO_DEDO.toPx() }
    fun arrastar(item: Item, dedo: Offset, palco: Palco) {
        if (tarefa.ocupada || mordeu[0]) return
        val boca = palco.naTela(BOCA.x, BOCA.y)
        val onde = dedo - Offset(0f, acimaDoDedo)
        val alcance = alcance(onde, boca, palco.lado)
        naMao = item
        perto = alcance != Alcance.LONGE && !estaCheio
        escopo.launch { posicao.snapTo(onde) }
        // Encostou na boca, ele já pega: não precisa soltar.
        if (alcance == Alcance.NA_BOCA && !estaCheio) {
            mordeu[0] = true
            naMao = null
            perto = false
            dar(item, onde, boca)
        }
    }

    fun soltar(item: Item, dedo: Offset, origem: Offset, palco: Palco) {
        mordeu[0] = false
        if (naMao == null) return
        naMao = null
        perto = false
        val boca = palco.naTela(BOCA.x, BOCA.y)
        val onde = dedo - Offset(0f, acimaDoDedo)
        val longe = alcance(onde, boca, palco.lado) == Alcance.LONGE
        val cheio = estaCheio
        if (!longe) dar(item, onde, boca)
        if (longe || cheio) devolver(item, onde, origem)
    }

    PalcoDoCuidado(
        filhote, contrato,
        topo = { TopoDoCuidado(R.drawable.obj_tigela, "Barriga", barriga, nivel, ossinhos, festa, aoVoltar) },
        embaixo = { palco ->
            Bandeja {
                for (linha in comidas.chunked(3)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (item in linha) {
                        val guardadas = filhote.mochila[item.id] ?: 0
                        val falta = item.preco > 0 && guardadas == 0
                        var lugar by remember { mutableStateOf(Offset.Zero) }
                        Comida(
                            item,
                            // O que já está indo para a boca sai da conta na hora.
                            tem = if (item.preco == 0) null else guardadas - (if (voando?.id == item.id) 1 else 0),
                            falta = falta,
                            Modifier.weight(1f).onGloballyPositioned { lugar = it.boundsInRoot().center },
                            aoTocar = { if (falta) abrirLoja(item.id) else dar(item, lugar, palco.naTela(BOCA.x, BOCA.y)) },
                            aoArrastar = { if (!falta) arrastar(item, it, palco) },
                            aoSoltar = { soltar(item, it, lugar, palco) },
                        )
                    }
                }
            }
        },
        meio = { palco ->
            FilhoteNoPalco(
                palco,
                when {
                    comendo || perto -> Animacao.COMENDO
                    ideia == DELICIA -> Animacao.FELIZ
                    barriga < 30 -> Animacao.TRISTE
                    else -> Animacao.PARADO
                },
                filhote.nome, filhote.vestindo,
                Modifier.graphicsLayer {
                    // Vira o rosto para um lado e para o outro, apoiado nas patas.
                    val t = nao.value
                    transformOrigin = TransformOrigin(.5f, CHAO)
                    rotationZ = 9f * sin(t * 5 * PI.toFloat()) * (1 - t)
                    val cresce = if (perto) 1.04f else 1f
                    scaleX = cresce
                    scaleY = cresce
                },
                manias = Manias.ESPERANDO_COMIDA,
            )
            val pensando = ideia ?: when {
                comendo || naMao != null || voando != null -> null
                barriga < 30 -> pedido(Necessidade.BARRIGA)
                estaCheio -> null
                else -> QUERENDO
            }
            val contado = aviso
            if (contado != null) AvisoNoPalco(palco, contado) else if (pensando != null) IdeiaNoPalco(palco, pensando)
        },
        frente = {
            CamadaDe(migalhas, Modifier.fillMaxSize())
            val item = naMao ?: voando
            if (item != null) {
                val escala by animateFloatAsState(if (perto) 1.25f else 1f, spring(dampingRatio = .45f), label = "comida")
                Image(
                    pintura(figura(item.figura)), null,
                    Modifier.offset {
                        val meio = 42.dp.toPx()
                        IntOffset((posicao.value.x - meio).roundToInt(), (posicao.value.y - meio).roundToInt())
                    }.size(84.dp).graphicsLayer {
                        scaleX = escala * tamanho
                        scaleY = escala * tamanho
                    },
                )
            }
            CamadaDaFesta(festa, vestindo = filhote.vestindo)
        },
    )
}

private val DELICIA = Ideia(R.drawable.obj_coracao, "Gostou")
private val CHEIO = Ideia(R.drawable.obj_tigela, "Cheio", nao = true)
private val QUERENDO = Ideia(R.drawable.obj_osso, "Quer comida")

/** O dedo não pode tapar o que carrega. */
private val ACIMA_DO_DEDO = 46.dp

@Composable
private fun Bandeja(conteudo: @Composable () -> Unit) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
        .background(Color.White).navigationBarsPadding().padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
) { conteudo() }

/** Arrastar leva até a boca; tocar também serve. A que acabou fica apagada e leva à loja. */
@Composable
private fun Comida(
    item: Item,
    /** `null` é sem fim. */
    tem: Int?,
    falta: Boolean,
    modifier: Modifier,
    aoTocar: () -> Unit,
    aoArrastar: (Offset) -> Unit,
    aoSoltar: (Offset) -> Unit,
) = Box(
    modifier.semantics {
        contentDescription = when {
            falta -> "${item.nome}, comprar na loja"
            tem == null -> "${item.nome}, à vontade"
            else -> "${item.nome}, $tem"
        }
        role = Role.Button
        onClick { aoTocar(); true }
    }.arrastavel(item.id, aoTocar = aoTocar, aoArrastar = aoArrastar, aoSoltar = aoSoltar),
) {
    val fundo = if (falta) Color(0xFFEEF1F6) else paleta.fundo
    Column(
        Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(22.dp))
            .background(if (falta) Color(0xFFD5DBE7) else paleta.macio).padding(bottom = 5.dp)
            .clip(RoundedCornerShape(22.dp)).background(fundo).granulado().padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(pintura(figura(item.figura)), null, Modifier.size(56.dp).alpha(if (falta) .3f else 1f))
        Text(item.nome, style = MaterialTheme.typography.labelMedium, color = if (falta) paleta.tintaFraca else paleta.tinta, maxLines = 1)
    }
    Box(
        Modifier.align(Alignment.TopEnd).size(30.dp).clip(CircleShape).background(Color.White).padding(3.dp)
            .clip(CircleShape).background(if (falta) Mel.face else paleta.forte.face),
        contentAlignment = Alignment.Center,
    ) {
        if (falta) Image(pintura(R.drawable.obj_sacola), null, Modifier.size(19.dp))
        else Text(tem?.toString() ?: "\u221e", style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1)
    }
}
