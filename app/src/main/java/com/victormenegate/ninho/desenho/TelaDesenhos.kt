package com.victormenegate.ninho.desenho

import android.annotation.SuppressLint
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.text.format.DateUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.victormenegate.ninho.Navegador
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.aviso.Recebido
import com.victormenegate.ninho.aviso.receber
import com.victormenegate.ninho.nuvem.DesenhoGuardado
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao
import com.victormenegate.ninho.tela.Mel
import com.victormenegate.ninho.widget.ReceptorDoWidget
import kotlinx.coroutines.launch

@Composable
fun TelaDesenhos(s: Sessao.Juntos, nav: Navegador) {
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    val fluxo = remember(s.casalId) { Nuvem.recentes(s) }
    val recentes by fluxo.collectAsStateWithLifecycle(null)
    val doOutro = recentes?.firstOrNull { it.autor == s.outroUid }

    // Com o app aberto o widget também acompanha, mesmo que o push demore.
    LaunchedEffect(doOutro?.id) { if (doOutro != null) receber(contexto) }

    var semWidget by remember { mutableStateOf(false) }
    var podeAtrasar by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        semWidget = !temWidget(contexto)
        podeAtrasar = !liberadoDaBateria(contexto)
        onPauseOrDispose {}
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        LazyVerticalGrid(
            GridCells.Fixed(3),
            Modifier.weight(1f),
            contentPadding = PaddingValues(20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val inteira: (androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope.() -> GridItemSpan) = { GridItemSpan(maxLineSpan) }

            item(span = inteira) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Você e ${s.outroNome}",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TextButton({ escopo.launch { Recebido.esquecer(contexto); Nuvem.sair(contexto) } }) { Text("Sair") }
                }
            }

            item(span = inteira) {
                if (doOutro != null) Principal(doOutro, s.outroNome)
                else if (recentes != null) Vazio(s.outroNome)
            }

            if (semWidget) item(span = inteira) {
                Dica("Veja os desenhos na tela inicial", "Pôr widget") { fixarWidget(contexto) }
            }
            if (podeAtrasar) item(span = inteira) {
                Dica("A bateria pode atrasar os desenhos", "Liberar") { pedirBateria(contexto) }
            }

            val antigos = recentes.orEmpty().filter { it.id != doOutro?.id }
            if (antigos.isNotEmpty()) {
                item(span = inteira) {
                    Text("Desenhos de vocês", Modifier.padding(top = 10.dp), style = MaterialTheme.typography.titleMedium)
                }
                items(antigos, key = { it.id }) { d ->
                    Column {
                        val de = if (d.autor == s.uid) "Você" else s.outroNome
                        Folha(d.desenho, Modifier.clip(MaterialTheme.shapes.medium).semantics { contentDescription = "Desenho de $de" })
                        Text(de, Modifier.padding(start = 4.dp), style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                    }
                }
            }
        }

        Button(
            { nav.abrir(Rota.DESENHAR) },
            Modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp).fillMaxWidth().heightIn(min = 60.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Mel.face, contentColor = Mel.texto),
        ) { Text("Desenhar para ${s.outroNome}", maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

@Composable
private fun Principal(d: DesenhoGuardado, nome: String) = Column {
    Folha(
        d.desenho,
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).semantics { contentDescription = "Desenho de $nome" },
    )
    val agora = System.currentTimeMillis()
    val quando = if (agora - d.em < DateUtils.MINUTE_IN_MILLIS) "agora"
    else DateUtils.getRelativeTimeSpanString(d.em, agora, DateUtils.MINUTE_IN_MILLIS)
    Text("$nome, $quando", Modifier.padding(start = 4.dp, top = 6.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Vazio(nome: String) = Surface(shape = MaterialTheme.shapes.large) {
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(painterResource(R.drawable.filhote), null, Modifier.size(150.dp))
        Text("$nome ainda não desenhou", style = MaterialTheme.typography.titleMedium)
        Text("Comece você.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Dica(texto: String, acao: String, aoTocar: () -> Unit) = Surface(shape = MaterialTheme.shapes.medium) {
    Row(Modifier.padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(texto, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        TextButton(aoTocar) { Text(acao) }
    }
}

private fun componente(c: Context) = ComponentName(c, ReceptorDoWidget::class.java)

private fun temWidget(c: Context) = AppWidgetManager.getInstance(c).getAppWidgetIds(componente(c)).isNotEmpty()

private fun fixarWidget(c: Context) {
    AppWidgetManager.getInstance(c).requestPinAppWidget(componente(c), null, null)
}

private fun liberadoDaBateria(c: Context) =
    c.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(c.packageName)

// A Play Store restringe este pedido; o app é instalado direto e entrega mensagem de pessoa para pessoa.
@SuppressLint("BatteryLife")
private fun pedirBateria(c: Context) = c.startActivity(
    Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${c.packageName}")),
)
