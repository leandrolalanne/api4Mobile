package com.example.recordatorios.data

import android.content.Context
import com.example.recordatorios.data.local.crearBase
import com.example.recordatorios.data.preferencias.RepositorioPreferencias
import com.example.recordatorios.data.preferencias.dataStore

/** Crea una sola vez las dependencias que necesitan un Context. */
object Dependencias {

    lateinit var preferencias: RepositorioPreferencias
        private set

    lateinit var repositorio: RepositorioRecordatorios
        private set

    fun inicializar(context: Context) {
        val app = context.applicationContext
        preferencias = RepositorioPreferencias(app.dataStore)
        // Una sola base para toda la app
        val base = crearBase(app)
        repositorio = RepositorioLocal(base.recordatorioDao(), preferencias)
    }
}
