package com.example.recordatorios.data.auth

import kotlinx.coroutines.flow.StateFlow

/**
 * Ni las pantallas ni los ViewModels conocen Firebase: dependen de esta interfaz.
 * En el flavor pruebas es Firebase Authentication y en desarrollo, la versión simulada.
 */
interface ServicioAutenticacion {
    val estado: StateFlow<EstadoSesion>

    /** Lanzan ErrorAutenticacion con un mensaje para la persona usuaria. */
    suspend fun iniciarSesion(email: String, clave: String)
    suspend fun registrar(email: String, clave: String)

    fun cerrarSesion()
}

/** El uid asocia cada recordatorio con su dueño, en Room y en Firestore. */
data class Usuario(val uid: String, val email: String)

sealed interface EstadoSesion {
    /** Al abrir la app el proveedor tarda un momento en confirmar si había una sesión guardada. */
    data object Comprobando : EstadoSesion

    /** @param sesionPerdida la sesión guardada ya no es válida (cuenta borrada o deshabilitada). */
    data class SinSesion(val sesionPerdida: Boolean = false) : EstadoSesion
    data class Activa(val usuario: Usuario) : EstadoSesion
}

val EstadoSesion.uid: String?
    get() = (this as? EstadoSesion.Activa)?.usuario?.uid

/** Error ya traducido: la pantalla no ve excepciones ni códigos del proveedor. */
class ErrorAutenticacion(mensaje: String) : Exception(mensaje)
