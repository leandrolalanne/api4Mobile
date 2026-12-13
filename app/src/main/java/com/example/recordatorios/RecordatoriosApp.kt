package com.example.recordatorios

import android.app.Application
import com.example.recordatorios.data.Dependencias

/** Se crea antes que cualquier pantalla: acá se preparan las instancias únicas. */
class RecordatoriosApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Dependencias.inicializar(this)
    }
}
