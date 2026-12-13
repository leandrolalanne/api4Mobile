package com.example.recordatorios.data

import android.database.sqlite.SQLiteException
import android.util.Log
import com.example.recordatorios.data.local.EstadoSync
import com.example.recordatorios.data.local.RecordatorioDao
import com.example.recordatorios.data.preferencias.RepositorioPreferencias
import com.example.recordatorios.domain.Categoria
import com.example.recordatorios.domain.Recordatorio
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import java.io.IOException

private const val TAG = "Almacenamiento"

/** Room es la única fuente de datos de las pantallas. */
class RepositorioLocal(
    private val dao: RecordatorioDao,
    private val preferencias: RepositorioPreferencias
) : RepositorioRecordatorios {

    private var fallarProximoGuardado = false

    // Según la preferencia, se usa la consulta completa o la que filtra los completados
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observarRecordatorios(): Flow<List<Recordatorio>> = preferencias.preferencias
        .map { it.mostrarCompletados }
        .distinctUntilChanged()
        .flatMapLatest { mostrar -> if (mostrar) dao.observarTodos() else dao.observarSinCompletados() }
        .map { filas -> filas.map { it.aDominio() } }

    override fun observarPorId(id: Int): Flow<Recordatorio?> =
        dao.observarPorId(id).map { it?.aDominio() }

    override suspend fun guardar(recordatorio: Recordatorio) {
        if (fallarProximoGuardado) {
            fallarProximoGuardado = false
            throw IOException("Error al guardar simulado")
        }
        escribir { dao.insertar(recordatorio.aEntity(EstadoSync.PENDIENTE)) }
    }

    // Todo cambio local queda pendiente hasta que el servidor lo confirme
    override suspend fun actualizar(recordatorio: Recordatorio) {
        escribir { dao.actualizar(recordatorio.aEntity(EstadoSync.PENDIENTE)) }
    }

    override suspend fun eliminar(id: Int) {
        escribir { dao.buscarPorId(id)?.let { dao.eliminar(it) } }
    }

    override fun obtenerCategorias(): List<Categoria> = DatosSimulados.categorias

    override suspend fun vaciar() = dao.eliminarTodos()

    override suspend fun restaurar() {
        dao.eliminarTodos()
        dao.insertarTodos(DatosSimulados.recordatorios.map { it.aEntity(EstadoSync.SINCRONIZADO) })
        fallarProximoGuardado = false
    }

    override fun simularErrorAlGuardar() {
        fallarProximoGuardado = true
    }

    /** Los errores de SQLite se pasan a IOException, que es lo que manejan los ViewModels. */
    private suspend fun escribir(operacion: suspend () -> Unit) {
        try {
            operacion()
        } catch (e: SQLiteException) {
            Log.e(TAG, "No se pudo escribir en la base", e)
            throw IOException("No se pudo guardar el recordatorio", e)
        }
    }
}
