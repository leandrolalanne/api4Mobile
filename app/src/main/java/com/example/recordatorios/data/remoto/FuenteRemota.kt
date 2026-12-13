package com.example.recordatorios.data.remoto

/**
 * Lo que el repositorio necesita del servicio remoto, sin saber cuál es.
 * En el flavor pruebas es Firestore y en desarrollo, Retrofit contra el servidor simulado.
 * Los errores llegan como IOException (sin red), SecurityException (sin permiso)
 * o HttpException, y el repositorio los traduce a ResultadoSync.
 */
interface FuenteRemota {
    suspend fun listar(uid: String): List<RecordatorioDto>
    suspend fun guardar(uid: String, recordatorio: RecordatorioDto)
    suspend fun eliminar(uid: String, id: String)
}

/** Retrofit no deja que su interfaz herede de otra, por eso esta clase la adapta. */
class RemotoRetrofit(private val api: RecordatoriosApi) : FuenteRemota {

    override suspend fun listar(uid: String) = api.listar(uid)

    override suspend fun guardar(uid: String, recordatorio: RecordatorioDto) {
        api.guardar(uid, recordatorio.id, recordatorio)
    }

    override suspend fun eliminar(uid: String, id: String) = api.eliminar(uid, id)
}
