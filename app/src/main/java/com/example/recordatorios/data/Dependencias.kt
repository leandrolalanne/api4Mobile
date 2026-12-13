package com.example.recordatorios.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.recordatorios.BuildConfig
import com.example.recordatorios.data.local.crearBase
import com.example.recordatorios.data.preferencias.RepositorioPreferencias
import com.example.recordatorios.data.preferencias.dataStore
import com.example.recordatorios.data.remoto.ServidorSimulado
import com.example.recordatorios.data.remoto.crearApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File

// Nunca se resuelve: el servidor simulado responde antes de salir a internet
private const val URL_SIMULADA = "https://recordatorios.example/"

/** Crea una sola vez las dependencias que necesitan un Context. */
object Dependencias {

    // Tareas que no dependen de una pantalla, como la sincronización automática
    private val alcanceApp = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var preferencias: RepositorioPreferencias
        private set

    lateinit var repositorio: RepositorioRecordatorios
        private set

    /** null cuando local.properties tiene la URL de un servidor real. */
    var servidorSimulado: ServidorSimulado? = null
        private set

    fun inicializar(context: Context) {
        val app = context.applicationContext
        preferencias = RepositorioPreferencias(app.dataStore)

        val conectividad = app.getSystemService(ConnectivityManager::class.java)
        val api = if (BuildConfig.API_URL.isBlank()) {
            val servidor = ServidorSimulado(
                hayRed = { hayRed(conectividad) },
                archivo = File(app.filesDir, "servidor_simulado.json")
            )
            servidorSimulado = servidor
            crearApi(URL_SIMULADA, servidor)
        } else {
            crearApi(BuildConfig.API_URL)
        }

        // Una sola base y un solo Retrofit para toda la app
        val base = crearBase(app)
        repositorio = RepositorioLocal(base.recordatorioDao(), api, preferencias, alcanceApp)
    }

    private fun hayRed(conectividad: ConnectivityManager): Boolean =
        conectividad.getNetworkCapabilities(conectividad.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}
