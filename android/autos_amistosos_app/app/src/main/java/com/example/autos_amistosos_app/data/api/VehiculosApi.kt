package com.example.autos_amistosos_app.data.api

import com.example.autos_amistosos_app.data.model.base.ResultadoResponse
import com.example.autos_amistosos_app.data.model.vehiculos.VehiculoDetalleResponse
import com.example.autos_amistosos_app.data.model.vehiculos.VehiculoRequest
import com.example.autos_amistosos_app.data.model.vehiculos.VehiculosResponse
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query

interface VehiculosApi {
    @GET("backend/controllers/vehiculos_api.php")
    fun listar(): Call<VehiculosResponse?>

    @POST("backend/controllers/vehiculos_api.php")
    fun crear(@Body vehiculo: VehiculoRequest?): Call<ResultadoResponse?>

    @GET("backend/controllers/vehiculos_api.php")
    fun obtener(@Query("id") id: String?): Call<VehiculoDetalleResponse?>

    @PUT("backend/controllers/vehiculos_api.php")
    fun actualizar(
        @Query("id") id: String?,
        @Body vehiculo: VehiculoRequest?
    ): Call<ResultadoResponse?>

    @DELETE("backend/controllers/vehiculos_api.php")
    fun eliminar(@Query("id") id: String?): Call<ResultadoResponse?>

    @GET("backend/controllers/vehiculos_api.php")
    fun buscar(
        @Query("criterio") criterio: String?,
        @Query("valor") valor: String?
    ): Call<VehiculosResponse?>
}