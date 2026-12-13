package com.example.recordatorios.domain

/** Sealed classes: el conjunto de opciones es cerrado y el when no necesita else. */

sealed class Prioridad(val nivel: Int) {
    object Alta : Prioridad(3)
    object Media : Prioridad(2)
    object Baja : Prioridad(1)
}

val prioridades = listOf(Prioridad.Alta, Prioridad.Media, Prioridad.Baja)

sealed class EstadoRecordatorio {
    object Pendiente : EstadoRecordatorio()
    object EnCurso : EstadoRecordatorio()
    object Completado : EstadoRecordatorio()
}

/** Si el servidor ya confirmó el último cambio local. */
sealed class EstadoSincronizacion {
    object Pendiente : EstadoSincronizacion()
    object Sincronizado : EstadoSincronizacion()
    object ConError : EstadoSincronizacion()
}
