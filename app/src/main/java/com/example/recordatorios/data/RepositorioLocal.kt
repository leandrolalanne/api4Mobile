package com.example.recordatorios.data

import android.database.sqlite.SQLiteException
import android.util.Log
import com.example.recordatorios.data.auth.EstadoSesion
import com.example.recordatorios.data.auth.uid
import com.example.recordatorios.data.local.EstadoSync
import com.example.recordatorios.data.local.RecordatorioDao
import com.example.recordatorios.data.preferencias.RepositorioPreferencias
import com.example.recordatorios.data.remoto.FuenteRemota
import com.example.recordatorios.data.remoto.RecordatorioDto
import com.example.recordatorios.domain.Categoria
import com.example.recordatorios.domain.Recordatorio
import com.example.recordatorios.domain.ResultadoSync
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.UUID

private const val TAG = "Almacenamiento"
private const val TAG_SYNC = "Sincronizacion"

/**
 * Repositorio local-first: coordina Room, DataStore y el servicio remoto.
 * - Las pantallas leen solo de Room, así funcionan aunque no haya red.
 * - Cada cambio se guarda primero en Room como pendiente y después se intenta enviar.
 * - Lo que responde el servidor se guarda en Room, nunca va directo a la pantalla.
 * - Todo se lee y se envía con el uid de la sesión: cada cuenta ve solo lo suyo.
 *
 * @param alcance de la app y no de una pantalla: un envío no se corta si se cierra el detalle.
 */
class RepositorioLocal(
    private val dao: RecordatorioDao,
    private val remoto: FuenteRemota,
    private val preferencias: RepositorioPreferencias,
    private val sesion: StateFlow<EstadoSesion>,
    private val alcance: CoroutineScope
) : RepositorioRecordatorios {

    private var fallarProximoGuardado = false

    // Si la vuelta de la red y un guardado piden sincronizar a la vez, el segundo espera
    // y ya no encuentra pendientes: el mismo cambio no se envía dos veces
    private val mutex = Mutex()

    // La última cuenta que cerró sesión en este dispositivo, para la prueba de autorización
    private var uidAnterior: String? = null

    init {
        alcance.launch {
            sesion.map { it.uid }.distinctUntilChanged().collect { uid ->
                if (uid != null) {
                    dao.asignarSinDueno(uid)
                    sincronizarEnSegundoPlano()
                }
            }
        }
    }

    /** Se llama antes de cerrar la sesión, mientras el uid todavía es el de la cuenta que sale. */
    override suspend fun alCerrarSesion() = mutex.withLock {
        val uid = sesion.value.uid ?: return@withLock
        dao.eliminarSincronizados(uid)
        uidAnterior = uid
    }

    // Sin sesión no hay lista. Con sesión, la consulta completa o la que filtra los completados
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observarRecordatorios(): Flow<List<Recordatorio>> =
        combine(
            sesion.map { it.uid }.distinctUntilChanged(),
            preferencias.preferencias.map { it.mostrarCompletados }.distinctUntilChanged()
        ) { uid, mostrar -> uid to mostrar }
            .flatMapLatest { (uid, mostrar) ->
                when {
                    uid == null -> flowOf(emptyList())
                    mostrar -> dao.observarTodos(uid)
                    else -> dao.observarSinCompletados(uid)
                }
            }
            .map { filas -> filas.map { it.aDominio() } }

    override fun observarPorId(id: Int): Flow<Recordatorio?> {
        val uid = sesion.value.uid ?: return flowOf(null)
        return dao.observarPorId(id, uid).map { it?.aDominio() }
    }

    override suspend fun guardar(recordatorio: Recordatorio) {
        if (fallarProximoGuardado) {
            fallarProximoGuardado = false
            throw IOException("Error al guardar simulado")
        }
        val uid = sesion.value.uid ?: throw IOException("No hay una sesión activa")
        // El id remoto se crea una sola vez, acá: todos los reintentos usan el mismo documento
        escribir { dao.insertar(recordatorio.aEntity(uid, UUID.randomUUID().toString())) }
    }

    // Todo cambio local queda pendiente hasta que el servidor lo confirme
    override suspend fun actualizar(recordatorio: Recordatorio) {
        val actual = dao.buscarPorId(recordatorio.id) ?: return
        escribir { dao.actualizar(recordatorio.aEntity(actual.usuarioUid, actual.remotoId)) }
    }

    override suspend fun eliminar(id: Int) {
        escribir { dao.marcarEliminado(id) }
    }

    override suspend fun sincronizar(): ResultadoSync = mutex.withLock {
        val uid = sesion.value.uid ?: return@withLock ResultadoSync.SinAutorizacion
        try {
            enviarPendientes(uid)
            val remotos = remoto.listar(uid)
            remotos.forEach { incorporar(it, uid) }
            quitarBorradosEnOtroDispositivo(remotos, uid)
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

    private suspend fun enviarPendientes(uid: String) {
        dao.pendientes(uid).forEach { fila ->
            try {
                if (fila.eliminado) {
                    remoto.eliminar(uid, fila.remotoId)
                    dao.eliminar(fila)
                } else {
                    remoto.guardar(uid, fila.aDto())
                    // Si se editó mientras viajaba, queda pendiente para el próximo envío
                    if (dao.buscarPorId(fila.id) == fila) {
                        dao.actualizarSincronizacion(fila.id, EstadoSync.SINCRONIZADO)
                    }
                }
            } catch (e: Exception) {
                // El servicio rechazó el cambio: queda marcado para reintentar.
                // Sin red no se marca nada, sigue pendiente hasta que vuelva la conexión
                if (e is HttpException || e is SecurityException) {
                    dao.actualizarSincronizacion(fila.id, EstadoSync.ERROR)
                }
                throw e
            }
        }
    }

    /** Un cambio local que todavía no se envió gana sobre la versión del servidor. */
    private suspend fun incorporar(dto: RecordatorioDto, uid: String) {
        val local = dao.buscarPorRemotoId(dto.id)
        if (local == null || local.sincronizacion == EstadoSync.SINCRONIZADO) {
            dao.insertarOActualizar(dto.aEntity(local?.id ?: 0, uid))
        }
    }

    // Si ya estaba sincronizado y no vino en la lista, se borró desde otro dispositivo
    private suspend fun quitarBorradosEnOtroDispositivo(remotos: List<RecordatorioDto>, uid: String) {
        val ids = remotos.map { it.id }.toSet()
        dao.sincronizados(uid).filter { it.remotoId !in ids }.forEach { dao.eliminar(it) }
    }

    override suspend fun leerOtraCuenta(): ResultadoSync {
        val otroUid = uidAnterior ?: "otra-cuenta"
        return try {
            val datos = remoto.listar(otroUid)
            Log.w(TAG_SYNC, "Se leyeron ${datos.size} recordatorios de $otroUid")
            ResultadoSync.Ok
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.i(TAG_SYNC, "Lectura de $otroUid rechazada: ${e.message}")
            traducirError(e)
        }
    }

    override fun obtenerCategorias(): List<Categoria> = DatosSimulados.categorias

    override suspend fun vaciar() {
        sesion.value.uid?.let { dao.eliminarDeUsuario(it) }
    }

    // Lo anterior se elimina también en el servidor y los ejemplos se suben como nuevos
    override suspend fun restaurar() {
        val uid = sesion.value.uid ?: return
        fallarProximoGuardado = false
        escribir {
            dao.marcarEliminadosDeUsuario(uid)
            dao.insertarTodos(
                DatosSimulados.recordatorios.map { it.copy(id = 0).aEntity(uid, UUID.randomUUID().toString()) }
            )
        }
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
    is SecurityException -> ResultadoSync.SinAutorizacion
    is HttpException -> when {
        error.code() == 401 || error.code() == 403 -> ResultadoSync.SinAutorizacion
        error.code() >= 500 -> ResultadoSync.ErrorServidor(error.code())
        else -> ResultadoSync.SolicitudInvalida(error.code())
    }
    is SerializationException -> ResultadoSync.RespuestaInvalida
    else -> throw error
}
