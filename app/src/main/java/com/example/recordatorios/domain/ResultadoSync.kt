package com.example.recordatorios.domain

/**
 * Resultado de sincronizar con el servidor. Cada error se resuelve distinto,
 * por eso no alcanza con un Boolean. Los datos locales se conservan en todos los casos.
 */
sealed interface ResultadoSync {
    object Ok : ResultadoSync
    object SinConexion : ResultadoSync
    object Timeout : ResultadoSync
    data class ErrorServidor(val codigo: Int) : ResultadoSync
    data class SolicitudInvalida(val codigo: Int) : ResultadoSync
    object RespuestaInvalida : ResultadoSync
}

fun ResultadoSync.mensaje(): String = when (this) {
    ResultadoSync.Ok -> "Sincronización completada"
    ResultadoSync.SinConexion -> "Sin conexión. Los cambios quedan guardados y se envían cuando vuelva la red."
    ResultadoSync.Timeout -> "El servidor no respondió a tiempo. Los datos locales se conservaron."
    is ResultadoSync.ErrorServidor -> "Error del servidor (HTTP $codigo). Los cambios siguen pendientes para el próximo intento."
    is ResultadoSync.SolicitudInvalida -> "El servidor rechazó los datos (HTTP $codigo). Los datos locales se conservaron."
    ResultadoSync.RespuestaInvalida -> "El servidor respondió con un formato inesperado."
}
