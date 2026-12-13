package com.example.recordatorios.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.recordatorios.BuildConfig
import com.example.recordatorios.data.auth.AutenticacionFirebase
import com.example.recordatorios.data.auth.AutenticacionSimulada
import com.example.recordatorios.data.auth.ServicioAutenticacion
import com.example.recordatorios.data.local.crearBase
import com.example.recordatorios.data.preferencias.RepositorioPreferencias
import com.example.recordatorios.data.preferencias.dataStore
import com.example.recordatorios.data.remoto.ServidorSimulado
import com.example.recordatorios.data.remoto.crearApi
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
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

    lateinit var autenticacion: ServicioAutenticacion
        private set

    /** null cuando local.properties tiene la URL de un servidor real. */
    var servidorSimulado: ServidorSimulado? = null
        private set

    fun inicializar(context: Context) {
        val app = context.applicationContext
        preferencias = RepositorioPreferencias(app.dataStore)

        val usarFirebase = inicializarFirebase(app)
        autenticacion = if (usarFirebase) AutenticacionFirebase(FirebaseAuth.getInstance()) else AutenticacionSimulada()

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

    /**
     * Firebase se inicializa a mano con los datos de firebase.properties (llegan por BuildConfig).
     * Sin el plugin google-services el proyecto compila aunque falte la configuración.
     */
    private fun inicializarFirebase(app: Context): Boolean {
        if (!BuildConfig.USAR_FIREBASE || BuildConfig.FIREBASE_PROJECT_ID.isBlank()) {
            Log.i("Dependencias", "Ambiente ${BuildConfig.FLAVOR}: servicios simulados")
            return false
        }
        if (FirebaseApp.getApps(app).isEmpty()) {
            val opciones = FirebaseOptions.Builder()
                .setApiKey(BuildConfig.FIREBASE_API_KEY)
                .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                .build()
            FirebaseApp.initializeApp(app, opciones)
        }
        Log.i("Dependencias", "Ambiente ${BuildConfig.FLAVOR}: Firebase ${BuildConfig.FIREBASE_PROJECT_ID}")
        return true
    }

    private fun hayRed(conectividad: ConnectivityManager): Boolean =
        conectividad.getNetworkCapabilities(conectividad.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}
