package com.example.recordatorios.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Las consultas que usa la interfaz devuelven Flow: Room las vuelve a ejecutar
 * cada vez que cambia la tabla y la lista se actualiza sola.
 */
@Dao
interface RecordatorioDao {

    @Query("SELECT * FROM recordatorios ORDER BY id")
    fun observarTodos(): Flow<List<RecordatorioEntity>>

    /** Filtro por estado: se usa cuando la preferencia oculta los completados. */
    @Query("SELECT * FROM recordatorios WHERE estado != 'COMPLETADO' ORDER BY id")
    fun observarSinCompletados(): Flow<List<RecordatorioEntity>>

    @Query("SELECT * FROM recordatorios WHERE id = :id")
    fun observarPorId(id: Int): Flow<RecordatorioEntity?>

    @Insert
    suspend fun insertar(recordatorio: RecordatorioEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodos(recordatorios: List<RecordatorioEntity>)

    @Update
    suspend fun actualizar(recordatorio: RecordatorioEntity)

    @Delete
    suspend fun eliminar(recordatorio: RecordatorioEntity)

    @Query("SELECT * FROM recordatorios WHERE id = :id")
    suspend fun buscarPorId(id: Int): RecordatorioEntity?

    @Query("DELETE FROM recordatorios")
    suspend fun eliminarTodos()
}
