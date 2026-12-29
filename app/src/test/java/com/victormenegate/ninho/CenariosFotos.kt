package com.victormenegate.ninho

import android.app.Application
import android.graphics.BitmapFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.filhote.Contrato
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Necessidade
import com.victormenegate.ninho.filhote.Premio
import com.victormenegate.ninho.filhote.TipoDeItem
import com.victormenegate.ninho.filhote.casa.CasaConteudo
import com.victormenegate.ninho.filhote.casa.escuroEmCima
import com.victormenegate.ninho.filhote.ninho.Lar
import com.victormenegate.ninho.tela.pecas.figuraDe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Todo cenário do contrato, na casa: um novo entra aqui sozinho. */
class CenariosFotos : Fotos() {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val contrato = Contrato.de(app)
    private val lugares = contrato.itens.filter { it.tipo == TipoDeItem.CENARIO }

    @Test fun casa() {
        var onde by mutableStateOf("sala")
        val filhote = Filhote("Golden", 0, 105, Necessidade.entries.associateWith { Filhote.Medida(80.0, 1_000L) })
        montar { CasaConteudo(ana, filhote.copy(cenario = onde), contrato, 1_000L, {}, { Premio(0, 0, subiu = false, aprendeu = false) }) }
        for (l in lugares) {
            onde = l.id
            denovo("cenario-${l.id}", 600)
        }
    }

    /** Os lugares do ninho, com tudo que cabe neles. */
    @Test fun ninho() {
        var onde by mutableStateOf(contrato.ninho.first())
        val filhote = Filhote("Golden", 0, 105, Necessidade.entries.associateWith { Filhote.Medida(80.0, 1_000L) }, nivel = 30)
        montar {
            CasaConteudo(
                ana, filhote.copy(mora = onde.id, pecas = contrato.ninho.flatMap { it.pecas }.map { it.id }.toSet()), contrato, 1_000L, {},
                { Premio(0, 0, subiu = false, aprendeu = false) },
            )
        }
        for (l in contrato.ninho) {
            onde = l
            denovo("cenario-ninho-${l.id}", 600)
        }
    }

    /** A hora do celular fica branca ou preta por aqui: no meio do caminho nenhuma das duas se lê. */
    @Test fun `a faixa de cima e bem clara ou bem escura`() {
        for ((id, figura) in lugares.map { it.id to it.figura } + contrato.ninho.map { it.id to Lar("sala", it.id).fundo }) {
            val b = BitmapFactory.decodeResource(app.resources, figuraDe(app, figura), BitmapFactory.Options().apply { inScaled = false })
            assertEquals(id, 1080 to 2160, b.width to b.height)
            val escuro = b.asImageBitmap().escuroEmCima()
            for (coluna in 0 until 6) {
                val pontos = (0 until 180 step 9).flatMap { x -> (20 until 110 step 9).map { y -> Color(b.getPixel(coluna * 180 + x, y)).luminance() } }
                val luz = pontos.average()
                assertTrue("$id, coluna $coluna: $luz", if (escuro) luz < .18 else luz > .32)
            }
        }
    }
}
