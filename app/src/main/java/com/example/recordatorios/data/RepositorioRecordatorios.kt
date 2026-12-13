package com.example.recordatorios.data

import com.example.recordatorios.domain.Categoria
import com.example.recordatorios.domain.Recordatorio
import com.example.recordatorios.domain.ResultadoSync
import kotlinx.coroutines.flow.Flow

/**
 * Operaciones que tiene que ofrecer cualquier fuente de datos.
 * Los ViewModels dependen de esta interfaz y nunca del DAO.
 */
interface RepositorioRecordatorios {
    /** Emite la lista de nuevo cada vez que cambia la base. */
    fun observarRecordatorios(): Flow<List<Recordatorio>>
    fun observarPorId(id: Int): Flow<Recordatorio?>
    suspend fun guardar(recordatorio: Recordatorio)
    suspend fun actualizar(recordatorio: Recordatorio)
    suspend fun eliminar(id: Int)

    /** Envía los pendientes y trae lo del servidor. Nunca lanza errores de red: los traduce. */
    suspend fun sincronizar(): ResultadoSync

    /** Sincroniza sin esperar el resultado, solo si la sincronización automática está activada. */
    fun sincronizarEnSegundoPlano()

    fun obtenerCategorias(): List<Categoria>

    /** Borra del dispositivo lo que ya está en el servidor antes de que se cierre la sesión. */
    suspend fun alCerrarSesion()

    /** Prueba de autorización: pide al servicio los recordatorios de otra cuenta. */
    suspend fun leerOtraCuenta(): ResultadoSync

    // Para probar los estados de la interfaz
    suspend fun vaciar()
    suspend fun restaurar()
    fun simularErrorAlGuardar()
}
