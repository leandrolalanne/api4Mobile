package com.example.recordatorios.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.recordatorios.BuildConfig
import com.example.recordatorios.data.auth.AutenticacionFirebase
import com.example.recordatorios.data.auth.AutenticacionSimulada
import com.example.recordatorios.data.auth.ServicioAutenticacion
import com.example.recordatorios.data.auth.uid
import com.example.recordatorios.data.local.crearBase
import com.example.recordatorios.data.preferencias.RepositorioPreferencias
import com.example.recordatorios.data.preferencias.dataStore
import com.example.recordatorios.data.remoto.FuenteRemota
import com.example.recordatorios.data.remoto.RemotoFirestore
import com.example.recordatorios.data.remoto.RemotoRetrofit
import com.example.recordatorios.data.remoto.ServidorSimulado
import com.example.recordatorios.data.remoto.crearApi
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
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

    /** null con Firebase o cuando local.properties tiene la URL de un servidor real. */
    var servidorSimulado: ServidorSimulado? = null
        private set

    fun inicializar(context: Context) {
        val app = context.applicationContext
        preferencias = RepositorioPreferencias(app.dataStore)

        val usarFirebase = inicializarFirebase(app)
        autenticacion = if (usarFirebase) AutenticacionFirebase(FirebaseAuth.getInstance()) else AutenticacionSimulada()

        val remoto: FuenteRemota = if (usarFirebase) crearFirestore() else crearRetrofit(app)

        // Una sola base y una sola fuente remota para toda la app
        val base = crearBase(app)
        repositorio = RepositorioLocal(base.recordatorioDao(), remoto, preferencias, autenticacion.estado, alcanceApp)
    }

    // La caché de Firestore queda en memoria: la única copia local de los recordatorios es Room
    private fun crearFirestore(): FuenteRemota {
        val firestore = FirebaseFirestore.getInstance()
        firestore.firestoreSettings = FirebaseFirestoreSettings.Builder()
            .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
            .build()
        return RemotoFirestore(firestore)
    }

    private fun crearRetrofit(app: Context): FuenteRemota {
        if (BuildConfig.API_URL.isNotBlank()) return RemotoRetrofit(crearApi(BuildConfig.API_URL))
        val conectividad = app.getSystemService(ConnectivityManager::class.java)
        val servidor = ServidorSimulado(
            uidSesion = { autenticacion.estado.value.uid },
            hayRed = { hayRed(conectividad) },
            archivo = File(app.filesDir, "servidor_usuarios.json")
        )
        servidorSimulado = servidor
        return RemotoRetrofit(crearApi(URL_SIMULADA, servidor))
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
