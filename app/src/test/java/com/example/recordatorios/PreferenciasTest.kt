package com.example.recordatorios

import com.example.recordatorios.data.preferencias.textoAOrden
import com.example.recordatorios.data.preferencias.textoATema
import com.example.recordatorios.domain.Categoria
import com.example.recordatorios.domain.EstadoRecordatorio
import com.example.recordatorios.domain.Orden
import com.example.recordatorios.domain.Preferencias
import com.example.recordatorios.domain.Prioridad
import com.example.recordatorios.domain.Recordatorio
import com.example.recordatorios.domain.Tema
import com.example.recordatorios.domain.aplicarPreferencias
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class PreferenciasTest {

    @Test
    fun `sin datos guardados se usan los valores por defecto`() {
        assertEquals(Tema.CLARO, textoATema(null))
        assertEquals(Orden.FECHA, textoAOrden(null))
    }

    @Test
    fun `un valor desconocido vuelve al valor por defecto`() {
        assertEquals(Tema.CLARO, textoATema("VIOLETA"))
        assertEquals(Orden.FECHA, textoAOrden("ALFABETICO"))
    }

    @Test
    fun `un valor valido se recupera`() {
        assertEquals(Tema.OSCURO, textoATema("OSCURO"))
        assertEquals(Orden.PRIORIDAD, textoAOrden("PRIORIDAD"))
    }

    private val hoy = LocalDate.of(2026, 12, 1)
    private val estudio = Categoria(2, "Estudio")
    private val lista = listOf(
        Recordatorio(1, "Sin fecha", estudio, Prioridad.Alta, EstadoRecordatorio.Pendiente),
        Recordatorio(2, "Lejano", estudio, Prioridad.Baja, EstadoRecordatorio.Pendiente, fechaLimite = hoy.plusDays(9)),
        Recordatorio(3, "Cercano", estudio, Prioridad.Media, EstadoRecordatorio.Completado, fechaLimite = hoy.plusDays(1))
    )

    @Test
    fun `por fecha primero los mas proximos y al final los que no tienen fecha`() {
        assertEquals(listOf(3, 2, 1), aplicarPreferencias(lista, Preferencias()).map { it.id })
    }

    @Test
    fun `ocultar completados y ordenar por prioridad`() {
        val preferencias = Preferencias(mostrarCompletados = false, orden = Orden.PRIORIDAD)
        assertEquals(listOf(1, 2), aplicarPreferencias(lista, preferencias).map { it.id })
    }
}
