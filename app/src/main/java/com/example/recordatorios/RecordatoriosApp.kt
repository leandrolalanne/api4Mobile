package com.example.recordatorios

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import com.example.recordatorios.data.Dependencias

/** Se crea antes que cualquier pantalla: acá se preparan las instancias únicas. */
class RecordatoriosApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Dependencias.inicializar(this)

        // onAvailable se llama al abrir la app si hay red y cada vez que la red vuelve:
        // en los dos casos se envía lo que quedó pendiente
        getSystemService(ConnectivityManager::class.java).registerDefaultNetworkCallback(
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    Dependencias.repositorio.sincronizarEnSegundoPlano()
                }
            }
        )
    }
}
