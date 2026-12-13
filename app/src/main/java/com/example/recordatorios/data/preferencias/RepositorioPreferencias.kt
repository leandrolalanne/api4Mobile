package com.example.recordatorios.data.preferencias

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.recordatorios.domain.Orden
import com.example.recordatorios.domain.Preferencias
import com.example.recordatorios.domain.Tema
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private const val TAG = "Preferencias"

/** Una sola instancia por app: el delegado se declara una vez en el nivel superior. */
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "preferencias")

/** Guarda solo configuraciones simples. Los recordatorios van a Room. */
class RepositorioPreferencias(private val dataStore: DataStore<Preferences>) {

    // Los nombres de las claves no se cambian: se perdería lo guardado
    private object Claves {
        val TEMA = stringPreferencesKey("tema")
        val MOSTRAR_COMPLETADOS = booleanPreferencesKey("mostrar_completados")
        val ORDEN = stringPreferencesKey("orden")
        val SINCRONIZACION_AUTOMATICA = booleanPreferencesKey("sincronizacion_automatica")
    }

    val preferencias: Flow<Preferencias> = dataStore.data
        .catch { error ->
            // Si no se puede leer el archivo se sigue con los valores por defecto
            if (error is IOException) {
                Log.e(TAG, "No se pudieron leer las preferencias", error)
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { valores ->
            Preferencias(
                tema = textoATema(valores[Claves.TEMA]),
                mostrarCompletados = valores[Claves.MOSTRAR_COMPLETADOS] ?: true,
                orden = textoAOrden(valores[Claves.ORDEN]),
                sincronizacionAutomatica = valores[Claves.SINCRONIZACION_AUTOMATICA] ?: true
            )
        }

    suspend fun guardarTema(tema: Tema) {
        dataStore.edit { it[Claves.TEMA] = tema.name }
    }

    suspend fun guardarMostrarCompletados(mostrar: Boolean) {
        dataStore.edit { it[Claves.MOSTRAR_COMPLETADOS] = mostrar }
    }

    suspend fun guardarOrden(orden: Orden) {
        dataStore.edit { it[Claves.ORDEN] = orden.name }
    }

    suspend fun guardarSincronizacionAutomatica(activada: Boolean) {
        dataStore.edit { it[Claves.SINCRONIZACION_AUTOMATICA] = activada }
    }

    /** Para probar cómo responde la app a un valor que no es una opción válida. */
    suspend fun guardarTemaInvalido() {
        dataStore.edit { it[Claves.TEMA] = "VIOLETA" }
    }
}

// Se busca por nombre en lugar de usar valueOf, que falla con un valor desconocido
fun textoATema(valor: String?): Tema {
    val tema = Tema.entries.find { it.name == valor }
    if (tema == null && valor != null) Log.w(TAG, "Tema desconocido \"$valor\", se usa el claro")
    return tema ?: Tema.CLARO
}

fun textoAOrden(valor: String?): Orden {
    val orden = Orden.entries.find { it.name == valor }
    if (orden == null && valor != null) Log.w(TAG, "Orden desconocido \"$valor\", se ordena por fecha")
    return orden ?: Orden.FECHA
}
