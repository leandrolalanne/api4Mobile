package com.example.recordatorios

import com.example.recordatorios.data.auth.AutenticacionSimulada
import com.example.recordatorios.data.auth.CLAVE_DEMO
import com.example.recordatorios.data.auth.EMAIL_DEMO
import com.example.recordatorios.data.auth.ErrorAutenticacion
import com.example.recordatorios.data.auth.EstadoSesion
import com.example.recordatorios.data.auth.uid
import com.example.recordatorios.validation.validarClave
import com.example.recordatorios.validation.validarEmail
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class AutenticacionTest {

    private val auth = AutenticacionSimulada(demoraMs = 0)

    @Test
    fun `validaciones del formulario de acceso`() {
        assertNull(validarEmail("ana@correo.com"))
        assertNotNull(validarEmail("ana.correo.com"))
        assertNotNull(validarEmail(" "))
        assertNull(validarClave("clave123"))
        assertNotNull(validarClave("123"))
    }

    @Test
    fun `iniciar y cerrar sesion cambia el estado`() = runTest {
        assertTrue(auth.estado.value is EstadoSesion.SinSesion)
        auth.iniciarSesion(EMAIL_DEMO, CLAVE_DEMO)
        assertNotNull(auth.estado.value.uid)
        auth.cerrarSesion()
        assertNull(auth.estado.value.uid)
    }

    @Test
    fun `una clave incorrecta da un error para la persona y no abre sesion`() = runTest {
        try {
            auth.iniciarSesion(EMAIL_DEMO, "otraclave")
            fail("Tenía que rechazar la clave")
        } catch (e: ErrorAutenticacion) {
            assertEquals("Correo o contraseña incorrectos.", e.message)
        }
        assertNull(auth.estado.value.uid)
    }

    @Test
    fun `cada cuenta tiene su propio uid`() = runTest {
        auth.registrar("ana@correo.com", "clave123")
        val uidAna = auth.estado.value.uid
        auth.cerrarSesion()
        auth.registrar("beto@correo.com", "clave123")
        assertNotEquals(uidAna, auth.estado.value.uid)
    }
}
