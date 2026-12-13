package com.example.recordatorios.data

import android.database.sqlite.SQLiteException
import android.util.Log
import com.example.recordatorios.data.local.EstadoSync
import com.example.recordatorios.data.local.RecordatorioDao
import com.example.recordatorios.data.local.RecordatorioEntity
import com.example.recordatorios.data.preferencias.RepositorioPreferencias
import com.example.recordatorios.data.remoto.RecordatorioDto
import com.example.recordatorios.data.remoto.RecordatoriosApi
import com.example.recordatorios.domain.Categoria
import com.example.recordatorios.domain.Recordatorio
import com.example.recordatorios.domain.ResultadoSync
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

private const val TAG = "Almacenamiento"
private const val TAG_SYNC = "Sincronizacion"

/**
 * Repositorio local-first: coordina Room, DataStore y el servicio remoto.
 * - Las pantallas leen solo de Room, así funcionan aunque no haya red.
 * - Cada cambio se guarda primero en Room como pendiente y después se intenta enviar.
 * - Lo que responde el servidor se guarda en Room, nunca va directo a la pantalla.
 *
 * @param alcance de la app y no de una pantalla: un envío no se corta si se cierra el detalle.
 */
class RepositorioLocal(
    private val dao: RecordatorioDao,
    private val remoto: RecordatoriosApi,
    private val preferencias: RepositorioPreferencias,
    private val alcance: CoroutineScope
) : RepositorioRecordatorios {

    private var fallarProximoGuardado = false

    // Si la vuelta de la red y un guardado piden sincronizar a la vez, el segundo espera
    // y ya no encuentra pendientes: el mismo cambio no se envía dos veces
    private val mutex = Mutex()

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
        escribir { dao.marcarEliminado(id) }
    }

    override suspend fun sincronizar(): ResultadoSync = mutex.withLock {
        try {
            enviarPendientes()
            remoto.listar().forEach { incorporar(it) }
            ResultadoSync.Ok
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG_SYNC, "No se pudo sincronizar: ${e.message}")
            traducirError(e)
        }
    }

    override fun sincronizarEnSegundoPlano() {
        alcance.launch {
            // La preferencia se consulta antes de cada intento automático
            if (preferencias.preferencias.first().sincronizacionAutomatica) sincronizar()
        }
    }

    private suspend fun enviarPendientes() {
        dao.pendientes().forEach { fila ->
            try {
                if (fila.eliminado) {
                    remoto.eliminar(fila.id)
                    dao.eliminar(fila)
                } else {
                    remoto.guardar(fila.id, fila.aDto())
                    // Si se editó mientras viajaba, queda pendiente para el próximo envío
                    if (dao.buscarPorId(fila.id) == fila) {
                        dao.actualizarSincronizacion(fila.id, EstadoSync.SINCRONIZADO)
                    }
                }
            } catch (e: HttpException) {
                // El servidor respondió con error: queda marcado para reintentar.
                // Sin red no se marca nada, sigue pendiente hasta que vuelva la conexión
                dao.actualizarSincronizacion(fila.id, EstadoSync.ERROR)
                throw e
            }
        }
    }

    /** Un cambio local que todavía no se envió gana sobre la versión del servidor. */
    private suspend fun incorporar(dto: RecordatorioDto) {
        val local: RecordatorioEntity? = dao.buscarPorId(dto.id)
        if (local == null || local.sincronizacion == EstadoSync.SINCRONIZADO) {
            dao.insertarOActualizar(dto.aEntity())
        }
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

    /** Escribe en Room y avisa que hay algo nuevo para enviar. */
    private suspend fun escribir(operacion: suspend () -> Unit) {
        try {
            operacion()
        } catch (e: SQLiteException) {
            Log.e(TAG, "No se pudo escribir en la base", e)
            throw IOException("No se pudo guardar el recordatorio", e)
        }
        sincronizarEnSegundoPlano()
    }
}

/** Los errores de red se resuelven acá, en la capa de datos, y no en las pantallas. */
fun traducirError(error: Exception): ResultadoSync = when (error) {
    is SocketTimeoutException -> ResultadoSync.Timeout
    is IOException -> ResultadoSync.SinConexion
    is HttpException ->
        if (error.code() >= 500) ResultadoSync.ErrorServidor(error.code())
        else ResultadoSync.SolicitudInvalida(error.code())
    is SerializationException -> ResultadoSync.RespuestaInvalida
    else -> throw error
}
