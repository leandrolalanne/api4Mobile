package com.example.recordatorios.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Fila de la tabla "recordatorios". Es el modelo de la base, no el de la pantalla.
 * Los tipos propios (prioridad, estado, fecha) se guardan como texto y los convierten los mapeadores.
 */
@Entity(tableName = "recordatorios")
data class RecordatorioEntity(
    // Si vale 0, Room asigna el próximo número. Después el id no cambia nunca
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val titulo: String,
    val descripcion: String?,
    val categoria: String,
    val prioridad: String,
    val estado: String,
    @ColumnInfo(name = "fecha_limite") val fechaLimite: String?,
    val latitud: Double? = null,
    val longitud: Double? = null,
    @ColumnInfo(name = "ubicacion") val ubicacionDescripcion: String? = null,
    val sincronizacion: String,
    // Eliminado sin conexión: se oculta y se borra recién cuando el servidor lo confirma
    @ColumnInfo(defaultValue = "0") val eliminado: Boolean = false
)

object EstadoSync {
    const val PENDIENTE = "PENDIENTE"
    const val SINCRONIZADO = "SINCRONIZADO"
    const val ERROR = "ERROR"
}
