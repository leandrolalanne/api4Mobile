package com.example.recordatorios.data.remoto

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

private const val ESPERA_MAXIMA_MS = 10_000L

/**
 * Cloud Firestore en users/{uid}/reminders/{reminderId}.
 * El documento usa el id remoto del recordatorio: guardarlo otra vez lo actualiza, no lo duplica.
 * Que una cuenta no pueda leer lo de otra lo deciden las reglas (firestore.rules), no la app.
 */
class RemotoFirestore(private val db: FirebaseFirestore) : FuenteRemota {

    private fun coleccion(uid: String) = db.collection("users").document(uid).collection("reminders")

    override suspend fun listar(uid: String): List<RecordatorioDto> = traducirErrores {
        // Source.SERVER: sin red falla en lugar de devolver una copia vieja. La copia local es Room
        coleccion(uid).get(Source.SERVER).await().documents.map { it.aDto() }
    }

    override suspend fun guardar(uid: String, recordatorio: RecordatorioDto) = traducirErrores {
        esperarConfirmacion(coleccion(uid).document(recordatorio.id).set(recordatorio.aMapa()))
    }

    override suspend fun eliminar(uid: String, id: String) = traducirErrores {
        esperarConfirmacion(coleccion(uid).document(id).delete())
    }

    // Sin red, Firestore deja el cambio en su caché y la tarea recién termina cuando el
    // servidor confirma. Si tarda demasiado, el recordatorio sigue pendiente en Room
    private suspend fun esperarConfirmacion(tarea: Task<Void>) {
        withTimeoutOrNull(ESPERA_MAXIMA_MS) { tarea.await(); true }
            ?: throw IOException("Firestore no confirmó el cambio")
    }

    // Los códigos de Firestore no salen de la capa de datos
    private suspend fun <T> traducirErrores(operacion: suspend () -> T): T = try {
        operacion()
    } catch (e: FirebaseFirestoreException) {
        throw when (e.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                SecurityException("Firestore rechazó la operación: ${e.code}", e)
            else -> IOException("Firestore: ${e.code}", e)
        }
    }

    private fun RecordatorioDto.aMapa(): Map<String, Any?> = mapOf(
        "titulo" to titulo,
        "descripcion" to descripcion,
        "categoria" to categoria,
        "prioridad" to prioridad,
        "estado" to estado,
        "fechaLimite" to fechaLimite,
        "latitud" to latitud,
        "longitud" to longitud,
        "ubicacion" to ubicacion
    )

    private fun DocumentSnapshot.aDto() = RecordatorioDto(
        id = id,
        titulo = getString("titulo").orEmpty(),
        descripcion = getString("descripcion"),
        categoria = getString("categoria").orEmpty(),
        prioridad = getString("prioridad").orEmpty(),
        estado = getString("estado").orEmpty(),
        fechaLimite = getString("fechaLimite"),
        latitud = getDouble("latitud"),
        longitud = getDouble("longitud"),
        ubicacion = getString("ubicacion")
    )
}
