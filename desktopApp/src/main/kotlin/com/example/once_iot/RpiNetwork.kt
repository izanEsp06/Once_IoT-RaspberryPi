@file:Suppress("PropertyName", "SpellCheckingInspection")

package com.example.once_iot

import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

data class AuthRequest(
    val usuario: String,
    val password: String
)

data class AuthResponse(
    val ok: Boolean,
    val mensaje: String,
    val usuario: String? = null
)

data class EstadoResponse(
    val leds: Map<String, Boolean>,
    val sensor: SensorData,
    val sistema: SistemaData,
    val dispositivos: List<DispositivoItem>,
    val historial: List<LogItem>,
    val cancion_actual: String?,
    val alarma_armada: Boolean = false,
    val alarma_sonando: Boolean = false
)

data class SensorData(
    val temperatura: Float?,
    val humedad: Float?,
    val distancia_cm: Float?
)

data class SistemaData(
    val cpu_porcentaje: Float,
    val ram_porcentaje: Float,
    val disco_libre_gb: Float,
    val disco_total_gb: Float
)

data class DispositivoItem(
    val nombre: String,
    val tipo: String,
    val valor: String,
    val activo: Boolean
)

data class LogItem(
    val led: String,
    val accion: String,
    val fecha: String
)

data class CancionRequest(
    val consulta: String
)

interface RpiApi {
    @POST("registro")
    suspend fun registrar(@Body request: AuthRequest): Response<AuthResponse>

    @POST("login")
    suspend fun login(@Body request: AuthRequest): Response<AuthResponse>

    @GET("estado-completo")
    suspend fun getEstado(): EstadoResponse

    @POST("led/{nombre}/{estado}")
    suspend fun cambiarLed(
        @Path("nombre") nombre: String,
        @Path("estado") estado: String
    )

    @POST("alarma/{accion}")
    suspend fun controlarAlarma(@Path("accion") accion: String): Map<String, Boolean>

    @POST("reproducir")
    suspend fun reproducirMusica(@Body request: CancionRequest)

    @POST("parar-musica")
    suspend fun pararMusica()
}

object RetrofitClient {
    private var retrofit: Retrofit? = null
    private var currentUrl: String = ""

    fun getApi(ip: String): RpiApi {
        val baseUrl = "http://$ip:8000/"
        if (retrofit == null || currentUrl != baseUrl) {
            currentUrl = baseUrl
            retrofit = Retrofit.Builder()
                .baseUrl(baseUrl)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
        }
        return retrofit!!.create(RpiApi::class.java)
    }
}