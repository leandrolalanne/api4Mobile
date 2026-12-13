package com.example.recordatorios.data.auth

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

const val EMAIL_DEMO = "demo@recordatorios.com"
const val CLAVE_DEMO = "clave123"

/**
 * Los mismos estados y errores que Firebase, en memoria. Se usa en el flavor desarrollo
 * y en los tests. Al cerrar la app la sesión se pierde y hay que volver a entrar.
 * La clave "sinred" simula que no hay conexión.
 */
class AutenticacionSimulada(private val demoraMs: Long = 600) : ServicioAutenticacion {

    private val cuentas = mutableMapOf(EMAIL_DEMO to CLAVE_DEMO)

    private val _estado = MutableStateFlow<EstadoSesion>(EstadoSesion.SinSesion())
    override val estado: StateFlow<EstadoSesion> = _estado.asStateFlow()

    override suspend fun iniciarSesion(email: String, clave: String) {
        delay(demoraMs)
        val correo = email.trim().lowercase()
        if (clave == "sinred") throw ErrorAutenticacion("Sin conexión. Revisá la red y volvé a intentarlo.")
        if (cuentas[correo] != clave) throw ErrorAutenticacion("Correo o contraseña incorrectos.")
        _estado.value = EstadoSesion.Activa(Usuario(uidPara(correo), correo))
    }

    override suspend fun registrar(email: String, clave: String) {
        delay(demoraMs)
        val correo = email.trim().lowercase()
        if (correo in cuentas) throw ErrorAutenticacion("Ya existe una cuenta con ese correo.")
        cuentas[correo] = clave
        _estado.value = EstadoSesion.Activa(Usuario(uidPara(correo), correo))
    }

    override fun cerrarSesion() {
        _estado.value = EstadoSesion.SinSesion()
    }

    // El mismo correo siempre tiene el mismo uid, como en Firebase
    private fun uidPara(correo: String) = "uid-" + correo.hashCode().toUInt().toString(16)
}
