package com.victormenegate.ninho.nuvem

import android.os.ParcelFileDescriptor
import android.system.Os
import android.system.OsConstants
import java.io.File
import java.net.InetSocketAddress

/**
 * Uma conexão pode morrer calada: o celular mudou de antena, o roteador esqueceu dela. O Firestore leva até 50 s para
 * notar, e até lá tudo o que se pede a ele fica parado. Fechar o soquete é o que o Android faz quando a rede muda: o
 * Firestore percebe na hora, abre outra conexão e retoma de onde estava. Devolve quantas fechou.
 */
internal fun largarConexoes(porta: Int = 443): Int = File("/proc/self/fd").list().orEmpty().count { numero ->
    try {
        Os.readlink("/proc/self/fd/$numero").startsWith("socket:") && ParcelFileDescriptor.fromFd(numero.toInt()).use { copia ->
            val destino = Os.getpeername(copia.fileDescriptor) as? InetSocketAddress
            (destino?.port == porta).also { if (it) Os.shutdown(copia.fileDescriptor, OsConstants.SHUT_RDWR) }
        }
    } catch (_: Exception) {
        // Já se fechou sozinho, ou é um soquete sem outra ponta.
        false
    }
}
