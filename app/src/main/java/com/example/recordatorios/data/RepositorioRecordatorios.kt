package com.example.recordatorios.data

import com.example.recordatorios.domain.Categoria
import com.example.recordatorios.domain.Recordatorio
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
    fun obtenerCategorias(): List<Categoria>

    // Para probar los estados de la interfaz
    suspend fun vaciar()
    suspend fun restaurar()
    fun simularErrorAlGuardar()
}
