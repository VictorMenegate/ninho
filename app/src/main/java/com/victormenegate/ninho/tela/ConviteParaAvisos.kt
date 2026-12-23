package com.victormenegate.ninho.tela

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import com.victormenegate.ninho.filhote.arte.Animacao
import com.victormenegate.ninho.filhote.arte.FilhoteAnimado
import com.victormenegate.ninho.tela.pecas.BotaoGordo
import com.victormenegate.ninho.tela.pecas.BotaoTexto
import com.victormenegate.ninho.tela.pecas.FolhaDeBaixo

/** Uma vez só por aparelho, antes da janela do sistema. Quem deixou para depois liga nos ajustes. */
@Composable
fun ConviteParaAvisos(outroNome: String) {
    if (Build.VERSION.SDK_INT < 33) return
    val contexto = LocalContext.current
    val notas = remember { contexto.getSharedPreferences("avisos", Context.MODE_PRIVATE) }
    var aberto by remember {
        mutableStateOf(!notas.getBoolean("convidou", false) && !NotificationManagerCompat.from(contexto).areNotificationsEnabled())
    }
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val fechar = {
        notas.edit { putBoolean("convidou", true) }
        aberto = false
    }
    if (aberto) FolhaDeBaixo(fechar, "Saber na hora?") {
        ConviteConteudo(outroNome, aoQuerer = { fechar(); pedir.launch(Manifest.permission.POST_NOTIFICATIONS) }, aoDeixar = fechar)
    }
}

@Composable
fun ConviteConteudo(outroNome: String, aoQuerer: () -> Unit, aoDeixar: () -> Unit) = Column(
    Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
) {
    FilhoteAnimado(Animacao.PARADO, Modifier.size(190.dp), segurando = "envelope")
    Text("Quando $outroNome desenhar ou mandar recado.", textAlign = TextAlign.Center)
    BotaoGordo("Quero avisos", aoQuerer, Modifier.fillMaxWidth().padding(top = 14.dp), Mel)
    BotaoTexto("Agora não", aoDeixar, cor = paleta.tintaFraca)
}
