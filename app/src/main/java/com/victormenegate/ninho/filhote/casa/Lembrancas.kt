package com.victormenegate.ninho.filhote.casa

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.victormenegate.ninho.R
import com.victormenegate.ninho.Rota
import com.victormenegate.ninho.tela.Coral
import com.victormenegate.ninho.tela.pecas.BotaoRedondo

/** O álbum e a câmera, empilhados ao lado dele. O pontinho diz que há figurinha para colar. */
@Composable
fun Lembrancas(figurinhaNova: Boolean, abrir: (Rota) -> Unit, modifier: Modifier = Modifier) =
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box {
            BotaoRedondo(
                R.drawable.obj_album, if (figurinhaNova) "Álbum, figurinha nova" else "Álbum", { abrir(Rota.ALBUM) }, lado = 48.dp,
            )
            if (figurinhaNova) Box(
                Modifier.align(Alignment.TopEnd).size(18.dp).clip(CircleShape).background(Coral.face).border(3.dp, Color.White, CircleShape),
            )
        }
        BotaoRedondo(R.drawable.obj_camera, "Tirar foto", { abrir(Rota.FOTO) }, lado = 48.dp)
    }
