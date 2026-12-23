package com.victormenegate.ninho

import android.app.Application
import com.victormenegate.ninho.aviso.criarCanal
import com.victormenegate.ninho.nuvem.Nuvem

class NinhoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Nuvem.iniciar(this)
        criarCanal(this)
    }
}
