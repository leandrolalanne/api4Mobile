package com.example.recordatorios.data.remoto

import com.example.recordatorios.data.DatosSimulados
import com.example.recordatorios.data.aDto
import com.example.recordatorios.data.aEntity
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import java.io.File
import java.net.SocketTimeoutException
import java.net.UnknownHostException

enum class ModoServidor { NORMAL, ERROR_SERVIDOR, SOLICITUD_INVALIDA, TIMEOUT }

/**
 * Servidor de prueba que vive dentro de la app: un interceptor de OkHttp que responde
 * con JSON y códigos HTTP reales en lugar de mandar el pedido a internet.
 * Retrofit, el converter y las excepciones funcionan igual que con un servidor de verdad.
 *
 * @param hayRed sin conexión en el dispositivo responde como si no se pudiera llegar al servidor.
 * @param archivo donde el servidor guarda sus datos, para que no se pierdan al cerrar la app
 *        (como en un servidor real). null: solo en memoria, para los tests.
 */
class ServidorSimulado(
    private val hayRed: () -> Boolean = { true },
    private val demoraMs: Long = 500,
    private val archivo: File? = null
) : Interceptor {

    @Volatile
    var modo = ModoServidor.NORMAL

    // La primera vez arranca con los mismos recordatorios de ejemplo que la app
    private val registros: MutableMap<Int, RecordatorioDto> =
        (archivo?.takeIf { it.exists() }?.let { json.decodeFromString<List<RecordatorioDto>>(it.readText()) }
            ?: DatosSimulados.recordatorios.map { it.aEntity().aDto() })
            .associateBy { it.id }
            .toMutableMap()

    // Corre en los hilos de OkHttp, nunca en el principal: por eso se puede usar sleep
    override fun intercept(chain: Interceptor.Chain): Response {
        val pedido = chain.request()
        Thread.sleep(demoraMs)

        if (!hayRed()) throw UnknownHostException("Sin conexión: no se puede llegar a ${pedido.url.host}")
        return when (modo) {
            ModoServidor.TIMEOUT -> throw SocketTimeoutException("El servidor no respondió a tiempo")
            ModoServidor.ERROR_SERVIDOR -> responder(pedido, 503, """{"error":"Servidor no disponible"}""")
            ModoServidor.SOLICITUD_INVALIDA -> responder(pedido, 400, """{"error":"Datos inválidos"}""")
            ModoServidor.NORMAL -> synchronized(registros) { atender(pedido) }
        }
    }

    private fun atender(pedido: Request): Response {
        val id = pedido.url.pathSegments.getOrNull(1)?.toIntOrNull()
        return when {
            pedido.method == "GET" && id == null ->
                responder(pedido, 200, json.encodeToString(registros.values.toList()))

            // Guardar dos veces el mismo id deja un solo registro
            pedido.method == "PUT" && id != null -> {
                val recordatorio = leerCuerpo(pedido).copy(id = id)
                registros[id] = recordatorio
                guardarEnArchivo()
                responder(pedido, 200, json.encodeToString(recordatorio))
            }

            // Borrar algo que ya no existe también responde bien, así se puede reintentar
            pedido.method == "DELETE" && id != null -> {
                registros.remove(id)
                guardarEnArchivo()
                responder(pedido, 204, "")
            }

            else -> responder(pedido, 404, """{"error":"Ruta inexistente"}""")
        }
    }

    private fun guardarEnArchivo() {
        archivo?.writeText(json.encodeToString(registros.values.toList()))
    }

    private fun leerCuerpo(pedido: Request): RecordatorioDto {
        val buffer = Buffer()
        pedido.body?.writeTo(buffer)
        return json.decodeFromString(buffer.readUtf8())
    }

    private fun responder(pedido: Request, codigo: Int, cuerpo: String): Response =
        Response.Builder()
            .request(pedido)
            .protocol(Protocol.HTTP_1_1)
            .code(codigo)
            .message(if (codigo < 400) "OK" else "Error")
            .body(cuerpo.toResponseBody("application/json".toMediaType()))
            .build()
}
