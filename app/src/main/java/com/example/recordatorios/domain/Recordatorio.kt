package com.example.recordatorios.domain

import java.time.LocalDate

/**
 * Modelo principal. Todas las propiedades son val: para cambiar algo se usa copy().
 * Los datos opcionales son nullables o tienen un valor por defecto.
 */
data class Recordatorio(
    val id: Int,
    val titulo: String,
    val categoria: Categoria,
    val prioridad: Prioridad,
    val estado: EstadoRecordatorio,
    val descripcion: String? = null,
    val fechaLimite: LocalDate? = null,
    val ubicacion: Ubicacion? = null,
    val sincronizacion: EstadoSincronizacion = EstadoSincronizacion.Pendiente
)

data class Categoria(
    val id: Int,
    val nombre: String
)

/** Ubicación opcional del recordatorio (se usa en los avisos por lugar más adelante). */
data class Ubicacion(
    val latitud: Double,
    val longitud: Double,
    val descripcion: String
)
