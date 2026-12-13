package com.example.recordatorios.domain

enum class Tema { CLARO, OSCURO }

enum class Orden { FECHA, PRIORIDAD }

/**
 * Configuración de la app. Los valores por defecto se usan cuando todavía no hay nada guardado,
 * cuando lo guardado no es una opción válida o cuando falla la lectura.
 */
data class Preferencias(
    val tema: Tema = Tema.CLARO,
    val mostrarCompletados: Boolean = true,
    val orden: Orden = Orden.FECHA,
    val sincronizacionAutomatica: Boolean = true
)

fun Tema.texto(): String = when (this) {
    Tema.CLARO -> "Claro"
    Tema.OSCURO -> "Oscuro"
}

fun Orden.texto(): String = when (this) {
    Orden.FECHA -> "Por fecha"
    Orden.PRIORIDAD -> "Por prioridad"
}
