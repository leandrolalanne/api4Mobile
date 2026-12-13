package com.example.recordatorios.ui.state

import com.example.recordatorios.validation.validarClave
import com.example.recordatorios.validation.validarEmail

/**
 * Formulario de registro e ingreso. Cuando la sesión queda activa no hace falta navegar:
 * MainActivity observa la sesión y muestra el listado.
 */
data class LoginUiState(
    val email: String = "",
    val clave: String = "",
    val modoRegistro: Boolean = false,
    val cargando: Boolean = false,
    val error: String? = null,
    val intentoDeEnvio: Boolean = false
) {
    // Los errores de los campos aparecen recién después del primer intento
    val errorEmail: String? get() = if (intentoDeEnvio) validarEmail(email) else null
    val errorClave: String? get() = if (intentoDeEnvio) validarClave(clave) else null

    val esValido: Boolean
        get() = validarEmail(email) == null && validarClave(clave) == null
}
