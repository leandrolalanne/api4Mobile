package com.example.recordatorios

import com.example.recordatorios.data.DatosSimulados
import com.example.recordatorios.data.aDto
import com.example.recordatorios.data.aEntity
import com.example.recordatorios.data.remoto.ModoServidor
import com.example.recordatorios.data.remoto.ServidorSimulado
import com.example.recordatorios.data.remoto.crearApi
import com.example.recordatorios.data.traducirError
import com.example.recordatorios.domain.ResultadoSync
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** Retrofit contra el servidor simulado: sin emulador ni internet. */
class SincronizacionTest {

    private var hayRed = true
    private val servidor = ServidorSimulado(hayRed = { hayRed }, demoraMs = 0)
    private val api = crearApi("https://recordatorios.example/", servidor)

    private suspend fun resultadoDeListar(): ResultadoSync = try {
        api.listar()
        ResultadoSync.Ok
    } catch (e: Exception) {
        traducirError(e)
    }

    @Test
    fun `respuesta exitosa trae los recordatorios del servidor`() = runTest {
        assertEquals(DatosSimulados.recordatorios.size, api.listar().size)
    }

    @Test
    fun `guardar dos veces el mismo id no duplica el registro`() = runTest {
        val nuevo = DatosSimulados.recordatorios[0].copy(id = 50, titulo = "Estudiar Retrofit").aEntity().aDto()
        api.guardar(50, nuevo)
        api.guardar(50, nuevo.copy(estado = "EN_CURSO"))
        val guardados = api.listar().filter { it.id == 50 }
        assertEquals(1, guardados.size)
        assertEquals("EN_CURSO", guardados[0].estado)
    }

    @Test
    fun `eliminar quita el registro del servidor`() = runTest {
        api.eliminar(1)
        assertEquals(DatosSimulados.recordatorios.size - 1, api.listar().size)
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
}
