package com.example.recordatorios

import com.example.recordatorios.data.DatosSimulados
import com.example.recordatorios.data.aDto
import com.example.recordatorios.data.aEntity
import com.example.recordatorios.data.remoto.ModoServidor
import com.example.recordatorios.data.remoto.RemotoRetrofit
import com.example.recordatorios.data.remoto.ServidorSimulado
import com.example.recordatorios.data.remoto.crearApi
import com.example.recordatorios.data.traducirError
import com.example.recordatorios.domain.ResultadoSync
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/** Retrofit contra el servidor simulado: sin emulador ni internet. */
class SincronizacionTest {

    private var hayRed = true
    private var uidSesion: String? = "uid-ana"
    private val servidor = ServidorSimulado(uidSesion = { uidSesion }, hayRed = { hayRed }, demoraMs = 0)
    private val remoto = RemotoRetrofit(crearApi("https://recordatorios.example/", servidor))

    private val nuevo = DatosSimulados.recordatorios[0].copy(titulo = "Estudiar Firebase")
        .aEntity("uid-ana", "abc123").aDto()

    private suspend fun resultadoDeListar(uid: String = "uid-ana"): ResultadoSync = try {
        remoto.listar(uid)
        ResultadoSync.Ok
    } catch (e: Exception) {
        traducirError(e)
    }

    @Test
    fun `una cuenta nueva no tiene recordatorios en el servidor`() = runTest {
        assertTrue(remoto.listar("uid-ana").isEmpty())
    }

    @Test
    fun `guardar dos veces el mismo id no duplica el registro`() = runTest {
        remoto.guardar("uid-ana", nuevo)
        remoto.guardar("uid-ana", nuevo.copy(estado = "EN_CURSO"))
        val guardados = remoto.listar("uid-ana")
        assertEquals(1, guardados.size)
        assertEquals("EN_CURSO", guardados[0].estado)
    }

    @Test
    fun `eliminar quita el registro del servidor`() = runTest {
        remoto.guardar("uid-ana", nuevo)
        remoto.eliminar("uid-ana", "abc123")
        assertTrue(remoto.listar("uid-ana").isEmpty())
    }

    @Test
    fun `otra cuenta no ve ni puede pedir los recordatorios ajenos`() = runTest {
        remoto.guardar("uid-ana", nuevo)

        uidSesion = "uid-beto"
        assertTrue(remoto.listar("uid-beto").isEmpty())
        assertEquals(ResultadoSync.SinAutorizacion, resultadoDeListar("uid-ana"))

        uidSesion = null
        assertEquals(ResultadoSync.SinAutorizacion, resultadoDeListar("uid-ana"))
    }

    @Test
    fun `cada error se traduce a su resultado`() = runTest {
        servidor.modo = ModoServidor.ERROR_SERVIDOR
        assertEquals(ResultadoSync.ErrorServidor(503), resultadoDeListar())

        servidor.modo = ModoServidor.SOLICITUD_INVALIDA
        assertEquals(ResultadoSync.SolicitudInvalida(400), resultadoDeListar())

        servidor.modo = ModoServidor.TIMEOUT
        assertEquals(ResultadoSync.Timeout, resultadoDeListar())

        servidor.modo = ModoServidor.NORMAL
        hayRed = false
        assertEquals(ResultadoSync.SinConexion, resultadoDeListar())
    }

    @Test
    fun `los errores de Firestore llegan traducidos`() {
        // Así llegan desde RemotoFirestore: permiso denegado y sin confirmación del servidor
        assertEquals(ResultadoSync.SinAutorizacion, traducirError(SecurityException("PERMISSION_DENIED")))
        assertEquals(ResultadoSync.SinConexion, traducirError(IOException("Firestore no confirmó el cambio")))
    }
}
