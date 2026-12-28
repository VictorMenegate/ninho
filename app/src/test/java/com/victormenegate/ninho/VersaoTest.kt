package com.victormenegate.ninho

import android.app.Application
import com.victormenegate.ninho.versao.Versao
import com.victormenegate.ninho.versao.lerVersao
import com.victormenegate.ninho.versao.trocaSozinho
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class VersaoTest {
    @Test fun `le o que o script publica`() {
        assertEquals(Versao(412, "1.412", "ninho-412.apk"), lerVersao("""{"codigo": 412, "nome": "1.412", "arquivo": "ninho-412.apk"}"""))
    }

    @Test fun `pagina de erro, campo faltando ou caminho estranho nao viram versao`() {
        assertNull(lerVersao("<html>404</html>"))
        assertNull(lerVersao("""{"codigo": 412}"""))
        assertNull(lerVersao("""{"codigo": 412, "nome": "x", "arquivo": "../fora.apk"}"""))
    }

    @Test fun `so troca calado com a permissao e do Android 12 em diante`() {
        assertTrue(trocaSozinho(31, permitido = true))
        assertFalse(trocaSozinho(30, permitido = true))
        assertFalse(trocaSozinho(36, permitido = false))
    }
}
