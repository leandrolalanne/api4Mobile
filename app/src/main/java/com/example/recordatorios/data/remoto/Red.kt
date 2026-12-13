package com.example.recordatorios.data.remoto

import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

// Si el servidor agrega campos nuevos, la app los ignora en lugar de fallar
val json = Json { ignoreUnknownKeys = true }

/**
 * Arma Retrofit y OkHttp. Se llama una sola vez desde Dependencias.
 * @param baseUrl tiene que terminar en "/".
 * @param servidorSimulado si no es null, responde los pedidos dentro de la app.
 */
fun crearApi(baseUrl: String, servidorSimulado: Interceptor? = null): RecordatoriosApi {
    // En Logcat (filtro "okhttp") se ve cada pedido con su código de respuesta
    val log = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }

    val cliente = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .addInterceptor(log)
        .apply { if (servidorSimulado != null) addInterceptor(servidorSimulado) }
        .build()

    return Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(cliente)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(RecordatoriosApi::class.java)
}
