package com.example.recordatorios.data.remoto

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
 * Guarda los recordatorios de cada cuenta por separado y, como las reglas de Firestore,
 * responde 403 si se piden los de un uid que no es el de la sesión.
 *
 * @param uidSesion el uid de la cuenta que inició sesión en la app.
 * @param hayRed sin conexión en el dispositivo responde como si no se pudiera llegar al servidor.
 * @param archivo donde el servidor guarda sus datos, para que no se pierdan al cerrar la app
 *        (como en un servidor real). null: solo en memoria, para los tests.
 */
class ServidorSimulado(
    private val uidSesion: () -> String?,
    private val hayRed: () -> Boolean = { true },
    private val demoraMs: Long = 500,
    private val archivo: File? = null
) : Interceptor {

    @Volatile
    var modo = ModoServidor.NORMAL

    // uid -> (id remoto -> recordatorio). Cada cuenta nueva arranca sin recordatorios
    private val registros: MutableMap<String, MutableMap<String, RecordatorioDto>> =
        (archivo?.takeIf { it.exists() }?.let { json.decodeFromString<Map<String, List<RecordatorioDto>>>(it.readText()) }
            ?: emptyMap())
            .mapValues { (_, lista) -> lista.associateBy { it.id }.toMutableMap() }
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

    // Rutas: usuarios/{uid}/recordatorios y usuarios/{uid}/recordatorios/{id}
    private fun atender(pedido: Request): Response {
        val uid = pedido.url.pathSegments.getOrNull(1)
        val id = pedido.url.pathSegments.getOrNull(3)
        if (uid == null || uid != uidSesion()) {
            return responder(pedido, 403, """{"error":"Sin permiso para los datos de otra cuenta"}""")
        }
        val deLaCuenta = registros.getOrPut(uid) { mutableMapOf() }
        return when {
            pedido.method == "GET" && id == null ->
                responder(pedido, 200, json.encodeToString(deLaCuenta.values.toList()))

            // Guardar dos veces el mismo id deja un solo registro
            pedido.method == "PUT" && id != null -> {
                val recordatorio = leerCuerpo(pedido).copy(id = id)
                deLaCuenta[id] = recordatorio
                guardarEnArchivo()
                responder(pedido, 200, json.encodeToString(recordatorio))
            }

            // Borrar algo que ya no existe también responde bien, así se puede reintentar
            pedido.method == "DELETE" && id != null -> {
                deLaCuenta.remove(id)
                guardarEnArchivo()
                responder(pedido, 204, "")
            }

            else -> responder(pedido, 404, """{"error":"Ruta inexistente"}""")
        }
    }

    private fun guardarEnArchivo() {
        archivo?.writeText(json.encodeToString(registros.mapValues { it.value.values.toList() }))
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
