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
 * Todas las que leen recordatorios filtran por el uid de la sesión.
 */
@Dao
interface RecordatorioDao {

    @Query("SELECT * FROM recordatorios WHERE usuario_uid = :uid AND eliminado = 0 ORDER BY id")
    fun observarTodos(uid: String): Flow<List<RecordatorioEntity>>

    /** Filtro por estado: se usa cuando la preferencia oculta los completados. */
    @Query(
        "SELECT * FROM recordatorios WHERE usuario_uid = :uid AND eliminado = 0 " +
            "AND estado != 'COMPLETADO' ORDER BY id"
    )
    fun observarSinCompletados(uid: String): Flow<List<RecordatorioEntity>>

    // Con el id de un recordatorio de otra cuenta no devuelve nada
    @Query("SELECT * FROM recordatorios WHERE id = :id AND usuario_uid = :uid AND eliminado = 0")
    fun observarPorId(id: Int, uid: String): Flow<RecordatorioEntity?>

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

    @Query("SELECT * FROM recordatorios WHERE remoto_id = :remotoId")
    suspend fun buscarPorRemotoId(remotoId: String): RecordatorioEntity?

    /** Lo que falta enviar al servidor: los pendientes y los que fallaron antes. */
    @Query("SELECT * FROM recordatorios WHERE usuario_uid = :uid AND sincronizacion != 'SINCRONIZADO'")
    suspend fun pendientes(uid: String): List<RecordatorioEntity>

    @Query("SELECT * FROM recordatorios WHERE usuario_uid = :uid AND sincronizacion = 'SINCRONIZADO'")
    suspend fun sincronizados(uid: String): List<RecordatorioEntity>

    @Query("UPDATE recordatorios SET sincronizacion = :estado WHERE id = :id")
    suspend fun actualizarSincronizacion(id: Int, estado: String)

    @Query("UPDATE recordatorios SET eliminado = 1, sincronizacion = 'PENDIENTE' WHERE id = :id")
    suspend fun marcarEliminado(id: Int)

    @Query("UPDATE recordatorios SET eliminado = 1, sincronizacion = 'PENDIENTE' WHERE usuario_uid = :uid")
    suspend fun marcarEliminadosDeUsuario(uid: String)

    /** Las filas de antes del login pasan a ser de la primera cuenta que entra. */
    @Query("UPDATE recordatorios SET usuario_uid = :uid WHERE usuario_uid IS NULL")
    suspend fun asignarSinDueno(uid: String)

    // Al cerrar sesión: lo sincronizado ya está en Firestore, lo pendiente se conserva oculto
    @Query("DELETE FROM recordatorios WHERE usuario_uid = :uid AND sincronizacion = 'SINCRONIZADO'")
    suspend fun eliminarSincronizados(uid: String)

    @Query("DELETE FROM recordatorios WHERE usuario_uid = :uid")
    suspend fun eliminarDeUsuario(uid: String)
}
