package com.example.recordatorios.data

import com.example.recordatorios.data.local.EstadoSync
import com.example.recordatorios.data.local.RecordatorioEntity
import com.example.recordatorios.domain.Categoria
import com.example.recordatorios.domain.EstadoRecordatorio
import com.example.recordatorios.domain.EstadoSincronizacion
import com.example.recordatorios.domain.Prioridad
import com.example.recordatorios.domain.Recordatorio
import com.example.recordatorios.domain.Ubicacion
import java.time.LocalDate

/* Conversiones entre el modelo de la app (Recordatorio) y la fila de Room (RecordatorioEntity). */

fun Recordatorio.aEntity(sincronizacion: String = EstadoSync.PENDIENTE) = RecordatorioEntity(
    id = id,
    titulo = titulo,
    descripcion = descripcion,
    categoria = categoria.nombre,
    prioridad = prioridad.aTexto(),
    estado = estado.aTexto(),
    // ISO (2026-12-13): se ordena bien como texto y se vuelve a leer con LocalDate.parse
    fechaLimite = fechaLimite?.toString(),
    latitud = ubicacion?.latitud,
    longitud = ubicacion?.longitud,
    ubicacionDescripcion = ubicacion?.descripcion,
    sincronizacion = sincronizacion
)

fun RecordatorioEntity.aDominio() = Recordatorio(
    id = id,
    titulo = titulo,
    categoria = DatosSimulados.categorias.find { it.nombre == categoria } ?: Categoria(0, categoria),
    prioridad = textoAPrioridad(prioridad),
    estado = textoAEstado(estado),
    descripcion = descripcion,
    fechaLimite = fechaLimite?.let { LocalDate.parse(it) },
    ubicacion = if (latitud != null && longitud != null) {
        Ubicacion(latitud, longitud, ubicacionDescripcion ?: "")
    } else {
        null
    },
    sincronizacion = when (sincronizacion) {
        EstadoSync.SINCRONIZADO -> EstadoSincronizacion.Sincronizado
        EstadoSync.ERROR -> EstadoSincronizacion.ConError
        else -> EstadoSincronizacion.Pendiente
    }
)

fun Prioridad.aTexto(): String = when (this) {
    Prioridad.Alta -> "ALTA"
    Prioridad.Media -> "MEDIA"
    Prioridad.Baja -> "BAJA"
}

// Un valor desconocido no rompe la app: se usa una opción por defecto
fun textoAPrioridad(valor: String): Prioridad = when (valor) {
    "ALTA" -> Prioridad.Alta
    "BAJA" -> Prioridad.Baja
    else -> Prioridad.Media
}

fun EstadoRecordatorio.aTexto(): String = when (this) {
    EstadoRecordatorio.Pendiente -> "PENDIENTE"
    EstadoRecordatorio.EnCurso -> "EN_CURSO"
    EstadoRecordatorio.Completado -> "COMPLETADO"
}

fun textoAEstado(valor: String): EstadoRecordatorio = when (valor) {
    "EN_CURSO" -> EstadoRecordatorio.EnCurso
    "COMPLETADO" -> EstadoRecordatorio.Completado
    else -> EstadoRecordatorio.Pendiente
}
