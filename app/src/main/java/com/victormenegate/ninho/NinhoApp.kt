package com.victormenegate.ninho

import android.app.Application
import com.victormenegate.ninho.aviso.criarCanais
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.tela.pecas.esquecerImagens

class NinhoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Nuvem.iniciar(this)
        criarCanais(this)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_BACKGROUND) esquecerImagens()
    }
}
