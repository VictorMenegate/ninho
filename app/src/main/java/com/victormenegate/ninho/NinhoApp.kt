package com.victormenegate.ninho

import android.app.Application
import com.victormenegate.ninho.aviso.criarCanais
import com.victormenegate.ninho.nuvem.Nuvem

class NinhoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Nuvem.iniciar(this)
        criarCanais(this)
    }
}
