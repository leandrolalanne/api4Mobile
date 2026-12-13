package com.example.recordatorios.data.remoto

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path

/** Contrato del servicio: así viaja un recordatorio en el JSON. No llega nunca a Compose. */
@Serializable
data class RecordatorioDto(
    val id: Int,
    val titulo: String,
    val descripcion: String? = null,
    val categoria: String,
    val prioridad: String,
    val estado: String,
    val fechaLimite: String? = null,
    val latitud: Double? = null,
    val longitud: Double? = null,
    val ubicacion: String? = null
)

/**
 * Si la respuesta es 2xx devuelve el cuerpo convertido. Con 4xx o 5xx lanza HttpException
 * y sin red o con timeout lanza IOException.
 */
interface RecordatoriosApi {

    @GET("recordatorios")
    suspend fun listar(): List<RecordatorioDto>

    // PUT con el id local: si se reintenta, el servidor reemplaza el mismo registro en vez de crear otro
    @PUT("recordatorios/{id}")
    suspend fun guardar(@Path("id") id: Int, @Body recordatorio: RecordatorioDto): RecordatorioDto

    @DELETE("recordatorios/{id}")
    suspend fun eliminar(@Path("id") id: Int)
}
