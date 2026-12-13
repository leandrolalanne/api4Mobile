package com.example.recordatorios.domain

/* Funciones sobre colecciones. Ninguna modifica la lista original. */

/** Set: las categorías usadas, sin repetir. */
fun categoriasSinRepetir(recordatorios: List<Recordatorio>): Set<Categoria> =
    recordatorios.map { it.categoria }.toSet()

fun filtrarPorEstado(recordatorios: List<Recordatorio>, estado: EstadoRecordatorio): List<Recordatorio> =
    recordatorios.filter { it.estado == estado }

fun filtrarPorPrioridad(recordatorios: List<Recordatorio>, prioridad: Prioridad): List<Recordatorio> =
    recordatorios.filter { it.prioridad == prioridad }

fun pendientes(recordatorios: List<Recordatorio>): List<Recordatorio> =
    recordatorios.filter { it.estaPendiente() }

/** De mayor a menor prioridad. */
fun ordenarPorPrioridad(recordatorios: List<Recordatorio>): List<Recordatorio> =
    recordatorios.sortedByDescending { it.prioridad.nivel }

/** Primero los que vencen antes. Los que no tienen fecha quedan al final. */
fun ordenarPorFecha(recordatorios: List<Recordatorio>): List<Recordatorio> =
    recordatorios.sortedWith(compareBy(nullsLast()) { it.fechaLimite })

fun aplicarPreferencias(recordatorios: List<Recordatorio>, preferencias: Preferencias): List<Recordatorio> {
    val visibles = if (preferencias.mostrarCompletados) recordatorios
    else recordatorios.filter { it.estado != EstadoRecordatorio.Completado }
    return when (preferencias.orden) {
        Orden.FECHA -> ordenarPorFecha(visibles)
        Orden.PRIORIDAD -> ordenarPorPrioridad(visibles)
    }
}
