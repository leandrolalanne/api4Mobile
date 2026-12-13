package com.example.recordatorios

import com.example.recordatorios.data.aDominio
import com.example.recordatorios.data.aDto
import com.example.recordatorios.data.aEntity
import com.example.recordatorios.data.local.EstadoSync
import com.example.recordatorios.data.textoAPrioridad
import com.example.recordatorios.domain.Categoria
import com.example.recordatorios.domain.EstadoRecordatorio
import com.example.recordatorios.domain.EstadoSincronizacion
import com.example.recordatorios.domain.Prioridad
import com.example.recordatorios.domain.Recordatorio
import com.example.recordatorios.domain.Ubicacion
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class MapeadoresTest {

    private val recordatorio = Recordatorio(
        id = 7,
        titulo = "Reunión de equipo",
        categoria = Categoria(1, "Trabajo"),
        prioridad = Prioridad.Alta,
        estado = EstadoRecordatorio.EnCurso,
        descripcion = "Llevar el informe",
        fechaLimite = LocalDate.of(2026, 12, 20),
        ubicacion = Ubicacion(-34.6, -58.38, "Oficina"),
        sincronizacion = EstadoSincronizacion.Sincronizado
    )

    @Test
    fun `ida y vuelta entre dominio y entidad conserva los datos`() {
        val entidad = recordatorio.aEntity("uid-ana", "abc123", EstadoSync.SINCRONIZADO)
        assertEquals("2026-12-20", entidad.fechaLimite)
        assertEquals("EN_CURSO", entidad.estado)
        assertEquals(recordatorio, entidad.aDominio())
    }

    @Test
    fun `un cambio local queda pendiente`() {
        val entidad = recordatorio.aEntity("uid-ana", "abc123")
        assertEquals(EstadoSync.PENDIENTE, entidad.sincronizacion)
        assertEquals(EstadoSincronizacion.Pendiente, entidad.aDominio().sincronizacion)
    }

    @Test
    fun `el remoto usa el id remoto y al volver conserva el id local y el dueño`() {
        val dto = recordatorio.aEntity("uid-ana", "abc123").aDto()
        assertEquals("abc123", dto.id)

        val deVuelta = dto.aEntity(idLocal = 7, usuarioUid = "uid-ana")
        assertEquals(7, deVuelta.id)
        assertEquals("abc123", deVuelta.remotoId)
        assertEquals("uid-ana", deVuelta.usuarioUid)
        assertEquals(EstadoSync.SINCRONIZADO, deVuelta.sincronizacion)
    }

    @Test
    fun `una prioridad desconocida usa la media`() {
        assertEquals(Prioridad.Media, textoAPrioridad("URGENTE"))
    }
}
