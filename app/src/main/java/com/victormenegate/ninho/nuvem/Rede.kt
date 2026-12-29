package com.victormenegate.ninho.nuvem

import android.os.ParcelFileDescriptor
import android.system.Os
import android.system.OsConstants
import android.util.Log
import com.victormenegate.ninho.BuildConfig
import java.io.File
import java.net.InetSocketAddress

/** A porta do Firestore, no ar e no emulador. */
private val PORTA = if (BuildConfig.EMULADOR) 8080 else 443

/**
 * Uma conexão pode morrer calada: o celular mudou de antena, o roteador esqueceu dela. O Firestore leva até 50 s para
 * notar, e até lá tudo o que se pede a ele fica parado. Fechar o soquete é o que o Android faz quando a rede muda: o
 * Firestore percebe na hora, abre outra conexão e retoma de onde estava.
 */
internal fun largarConexoes(porque: String) {
    val quantas = File("/proc/self/fd").list().orEmpty().count(::largar)
    Log.i("Rede", "$porque, larguei $quantas")
}

private fun largar(numero: String): Boolean = try {
    Os.readlink("/proc/self/fd/$numero").startsWith("socket:") && ParcelFileDescriptor.fromFd(numero.toInt()).use { copia ->
        val destino = Os.getpeername(copia.fileDescriptor) as? InetSocketAddress
        (destino?.port == PORTA).also { if (it) Os.shutdown(copia.fileDescriptor, OsConstants.SHUT_RDWR) }
    }
} catch (_: Exception) {
    // Já se fechou sozinho, ou é um soquete sem outra ponta.
    false
}
