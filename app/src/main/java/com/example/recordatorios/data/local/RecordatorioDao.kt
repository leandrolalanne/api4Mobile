package com.example.recordatorios.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * Las consultas que usa la interfaz devuelven Flow: Room las vuelve a ejecutar
 * cada vez que cambia la tabla y la lista se actualiza sola.
 */
@Dao
interface RecordatorioDao {

    @Query("SELECT * FROM recordatorios WHERE eliminado = 0 ORDER BY id")
    fun observarTodos(): Flow<List<RecordatorioEntity>>

    /** Filtro por estado: se usa cuando la preferencia oculta los completados. */
    @Query("SELECT * FROM recordatorios WHERE eliminado = 0 AND estado != 'COMPLETADO' ORDER BY id")
    fun observarSinCompletados(): Flow<List<RecordatorioEntity>>

    @Query("SELECT * FROM recordatorios WHERE id = :id AND eliminado = 0")
    fun observarPorId(id: Int): Flow<RecordatorioEntity?>

    @Insert
    suspend fun insertar(recordatorio: RecordatorioEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodos(recordatorios: List<RecordatorioEntity>)

    @Update
    suspend fun actualizar(recordatorio: RecordatorioEntity)

    /** Lo que llega del servidor: inserta si no existe y reemplaza si ya existe. */
    @Upsert
    suspend fun insertarOActualizar(recordatorio: RecordatorioEntity)

    @Delete
    suspend fun eliminar(recordatorio: RecordatorioEntity)

    @Query("SELECT * FROM recordatorios WHERE id = :id")
    suspend fun buscarPorId(id: Int): RecordatorioEntity?

    /** Lo que falta enviar al servidor: los pendientes y los que fallaron antes. */
    @Query("SELECT * FROM recordatorios WHERE sincronizacion != 'SINCRONIZADO'")
    suspend fun pendientes(): List<RecordatorioEntity>

    @Query("UPDATE recordatorios SET sincronizacion = :estado WHERE id = :id")
    suspend fun actualizarSincronizacion(id: Int, estado: String)

    @Query("UPDATE recordatorios SET eliminado = 1, sincronizacion = 'PENDIENTE' WHERE id = :id")
    suspend fun marcarEliminado(id: Int)

    @Query("DELETE FROM recordatorios")
    suspend fun eliminarTodos()
}
