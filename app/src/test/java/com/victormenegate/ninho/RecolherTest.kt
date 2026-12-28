package com.victormenegate.ninho

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import com.victormenegate.ninho.aviso.criarCanais
import com.victormenegate.ninho.aviso.notificar
import com.victormenegate.ninho.tela.RecolherAoVer
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class)
class RecolherTest {
    @get:Rule val tela = createComposeRule()
    private val contexto = ApplicationProvider.getApplicationContext<Application>()
    private val gaveta get() = shadowOf(contexto.getSystemService(NotificationManager::class.java)).allNotifications
        .map { it.extras.getString("android.title") }

    @Test fun `passar pela casa a caminho da tela pedida nao recolhe o recado`() {
        criarCanais(contexto)
        shadowOf(contexto).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        for (tipo in listOf("recado", "pedido")) notificar(contexto, "casal", tipo, null, Rota.CASA, tipo = tipo)

        val dono = object : LifecycleOwner { override val lifecycle = LifecycleRegistry(this) }
        var rota by mutableStateOf(Rota.CASA)
        tela.setContent { CompositionLocalProvider(LocalLifecycleOwner provides dono) { RecolherAoVer(rota) } }
        tela.runOnIdle {
            // Tocar no aviso do pedido traz o app de volta na casa; a tela pedida só abre no quadro seguinte.
            dono.lifecycle.currentState = Lifecycle.State.RESUMED
            rota = Rota.PEDIDOS
        }
        tela.waitForIdle()
        tela.mainClock.advanceTimeBy(5_000)
        assertEquals(listOf("recado"), gaveta)

        tela.runOnIdle { rota = Rota.CASA }
        tela.waitForIdle()
        tela.mainClock.advanceTimeBy(5_000)
        assertEquals("agora ela está vendo a casa", emptyList<String>(), gaveta)
    }
}
