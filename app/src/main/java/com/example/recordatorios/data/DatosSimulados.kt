package com.example.recordatorios.data

import android.util.Log
import com.example.recordatorios.domain.Categoria
import com.example.recordatorios.domain.EstadoRecordatorio
import com.example.recordatorios.domain.Prioridad
import com.example.recordatorios.domain.Recordatorio
import com.example.recordatorios.domain.Ubicacion
import com.example.recordatorios.validation.validarRecordatorio
import java.time.LocalDate

private const val TAG = "DatosSimulados"

/** Datos de ejemplo. Se cargan en la base con "Restaurar datos". */
object DatosSimulados {

    val trabajo = Categoria(1, "Trabajo")
    val estudio = Categoria(2, "Estudio")
    val salud = Categoria(3, "Salud")
    val personal = Categoria(4, "Personal")

    val categorias = listOf(trabajo, estudio, salud, personal)

    private val hoy = LocalDate.now()

    private val todos = listOf(
        Recordatorio(
            1, "Entregar la Actividad 2", estudio, Prioridad.Alta, EstadoRecordatorio.EnCurso,
            descripcion = "Subir el PDF con las capturas y el link al repositorio",
            fechaLimite = hoy.plusDays(3)
        ),
        Recordatorio(
            2, "Reunión de equipo", trabajo, Prioridad.Media, EstadoRecordatorio.Pendiente,
            fechaLimite = hoy.plusDays(1),
            ubicacion = Ubicacion(-34.6037, -58.3816, "Oficina central")
        ),
        Recordatorio(
            3, "Turno con el dentista", salud, Prioridad.Alta, EstadoRecordatorio.Pendiente,
            descripcion = "Llevar la orden de la obra social",
            fechaLimite = hoy.plusDays(7)
        ),
        Recordatorio(
            4, "Pagar el alquiler", personal, Prioridad.Alta, EstadoRecordatorio.Completado,
            fechaLimite = hoy.minusDays(2)
        ),
        Recordatorio(
            5, "Repasar colecciones de Kotlin", estudio, Prioridad.Media, EstadoRecordatorio.Pendiente,
            descripcion = "List, Set y Map"
        ),
        Recordatorio(
            6, "Actualizar el informe mensual", trabajo, Prioridad.Baja, EstadoRecordatorio.EnCurso,
            fechaLimite = hoy.plusDays(5)
        ),
        Recordatorio(7, "Salir a correr", salud, Prioridad.Baja, EstadoRecordatorio.Pendiente),
        Recordatorio(8, "Llamar a la abuela", personal, Prioridad.Media, EstadoRecordatorio.Pendiente),
        // Estos dos no pasan la validación y no se muestran
        Recordatorio(9, "  ", trabajo, Prioridad.Alta, EstadoRecordatorio.Pendiente),
        Recordatorio(
            10, "Presentar el trámite", personal, Prioridad.Media, EstadoRecordatorio.Pendiente,
            fechaLimite = hoy.minusDays(1)
        )
    )

    /** Solo los recordatorios válidos. Los inválidos se informan en Logcat. */
    val recordatorios: List<Recordatorio> = todos.filter { recordatorio ->
        val errores = validarRecordatorio(recordatorio, hoy)
        if (errores.isNotEmpty()) {
            Log.w(TAG, "Recordatorio ${recordatorio.id} descartado: ${errores.joinToString()}")
        }
        errores.isEmpty()
    }
}
