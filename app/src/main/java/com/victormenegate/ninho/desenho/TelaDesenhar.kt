package com.victormenegate.ninho.desenho

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.tela.paleta
import kotlin.math.abs

private val Tinta = Color(0xFF24304D)
private val CANETAS = listOf(
    "Tinta" to Tinta, "Coral" to Color(0xFFE8655A), "Mel" to Color(0xFFFFC145), "Folha" to Color(0xFF4F9D5B),
    "Céu" to Color(0xFF3F8FD2), "Uva" to Color(0xFF8A5BB8), "Branco" to Color.White,
)
private val PAPEIS = listOf(
    "Branco" to Color.White, "Creme" to Color(0xFFFFF1D2), "Rosa" to Color(0xFFFFD9DC),
    "Azul" to Color(0xFFCFE8F5), "Noite" to Color(0xFF1B2A41),
)
private val PONTAS = listOf("Fina" to 8, "Média" to 20, "Grossa" to 48)

/** Fica fora da tela para o rascunho sobreviver a girar o aparelho ou voltar sem querer. */
class Rascunho : ViewModel() {
    val tracos = mutableStateListOf<Traco>()
    var papel by mutableIntStateOf(Color.White.toArgb())
    var cor by mutableIntStateOf(Tinta.toArgb())
    var ponta by mutableIntStateOf(20)
    var erro by mutableStateOf<String?>(null)
}

@Composable
fun TelaDesenhar(s: Sessao.Juntos, nav: Navegador, r: Rascunho = viewModel()) {
    val fechar = nav::voltar
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(fechar) { Text("Voltar") }
            Box(Modifier.weight(1f))
            TextButton({ r.tracos.removeLastOrNull() }, enabled = r.tracos.isNotEmpty()) { Text("Desfazer") }
            TextButton({ r.tracos.clear() }, enabled = r.tracos.isNotEmpty()) { Text("Limpar") }
        }

        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Folha(
                Desenho(r.papel, r.tracos.toList()),
                Modifier.clip(MaterialTheme.shapes.large)
                    .semantics { contentDescription = "Folha de desenho" }
                    .pointerInput(Unit) { riscar(r) },
            )
        }

        Linha {
            PONTAS.forEach { (nome, valor) ->
                Bolinha("Ponta $nome", r.ponta == valor, Color.White, { r.ponta = valor }) {
                    Box(Modifier.size((6 + valor / 3).dp).background(Tinta, CircleShape))
                }
            }
            Box(Modifier.weight(1f))
            PAPEIS.forEach { (nome, cor) ->
                Bolinha("Papel $nome", r.papel == cor.toArgb(), cor, { r.papel = cor.toArgb() }, 30.dp)
            }
        }
        Linha {
            CANETAS.forEach { (nome, cor) ->
                Bolinha("Caneta $nome", r.cor == cor.toArgb(), cor, { r.cor = cor.toArgb() }, 38.dp)
            }
        }

        r.erro?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(
            {
                if (r.tracos.paraTexto().length > MAX_TEXTO) {
                    r.erro = "Desenho grande demais. Desfaça alguns traços."
                } else {
                    Nuvem.enviar(s, Desenho(r.papel, r.tracos.toList()))
                    r.tracos.clear()
                    r.erro = null
                    fechar()
                }
            },
            Modifier.fillMaxWidth().heightIn(min = 60.dp),
            enabled = r.tracos.isNotEmpty(),
            colors = ButtonDefaults.buttonColors(containerColor = Mel.face, contentColor = Mel.texto),
        ) { Text("Mandar") }
    }
}

private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.riscar(r: Rascunho) = awaitEachGesture {
    fun unidade(v: Float) = (v / size.width * LADO).toInt().coerceIn(0, LADO)

    val dedo = awaitFirstDown()
    dedo.consume()
    val pontos = mutableListOf(unidade(dedo.position.x), unidade(dedo.position.y))
    val cor = r.cor
    val ponta = r.ponta
    r.tracos.add(Traco(cor, ponta, pontos.toList()))
    val indice = r.tracos.lastIndex

    fun juntar(p: Offset) {
        val x = unidade(p.x)
        val y = unidade(p.y)
        // Tremida de menos de 3 milésimos não aparece e só engorda o desenho.
        if (abs(x - pontos[pontos.size - 2]) + abs(y - pontos.last()) < 3) return
        pontos += x
        pontos += y
    }

    while (true) {
        val toque = awaitPointerEvent().changes.firstOrNull { it.id == dedo.id } ?: break
        if (!toque.pressed) break
        toque.historical.forEach { juntar(it.position) }
        juntar(toque.position)
        toque.consume()
        if (indice > r.tracos.lastIndex) break
        r.tracos[indice] = Traco(cor, ponta, pontos.toList())
    }
}

@Composable
private fun Linha(conteudo: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) = Row(
    Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
    content = conteudo,
)

@Composable
private fun Bolinha(nome: String, escolhida: Boolean, cor: Color, aoTocar: () -> Unit, lado: Dp = 38.dp, dentro: @Composable () -> Unit = {}) = Box(
    Modifier.size(width = lado + 6.dp, height = 48.dp)
        .clickable(role = Role.RadioButton, onClick = aoTocar)
        .semantics { contentDescription = nome; selected = escolhida },
    contentAlignment = Alignment.Center,
) {
    Box(
        Modifier.size(lado).background(cor, CircleShape)
            .border(if (escolhida) 3.dp else 1.dp, if (escolhida) paleta.forte.face else MaterialTheme.colorScheme.outline, CircleShape),
        contentAlignment = Alignment.Center,
    ) { dentro() }
}
