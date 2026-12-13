package com.example.recordatorios.validation

/*
 * Misma convención que Validaciones.kt: null si el dato es válido o el mensaje de error.
 * Avisan antes de esperar al servidor, pero el que decide es el proveedor.
 */

const val MIN_CARACTERES_CLAVE = 6

private val FORMATO_EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

fun validarEmail(email: String): String? = when {
    email.isBlank() -> "El correo es obligatorio"
    !FORMATO_EMAIL.matches(email.trim()) -> "Revisá el formato del correo"
    else -> null
}

fun validarClave(clave: String): String? = when {
    clave.isEmpty() -> "La contraseña es obligatoria"
    clave.length < MIN_CARACTERES_CLAVE -> "Usá al menos $MIN_CARACTERES_CLAVE caracteres"
    else -> null
}
