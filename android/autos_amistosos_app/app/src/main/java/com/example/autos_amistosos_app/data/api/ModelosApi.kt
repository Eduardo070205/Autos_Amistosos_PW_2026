package com.example.autos_amistosos_app.data.api

import com.example.autos_amistosos_app.data.model.base.ResultadoResponse
import com.example.autos_amistosos_app.data.model.modelos.ModeloDetalleResponse
import com.example.autos_amistosos_app.data.model.modelos.ModeloRequest
import com.example.autos_amistosos_app.data.model.modelos.ModelosResponse
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query

interface ModelosApi {
    @GET("backend/controllers/modelos_api.php")
    fun listar(): Call<ModelosResponse?>

    @POST("backend/controllers/modelos_api.php")
    fun crear(@Body modelo: ModeloRequest?): Call<ResultadoResponse?>

    @PUT("backend/controllers/modelos_api.php")
    fun actualizar(@Query("id") id: Int, @Body modelo: ModeloRequest?): Call<ResultadoResponse?>

    @GET("backend/controllers/modelos_api.php")
    fun obtener(@Query("id") id: Int): Call<ModeloDetalleResponse?>

    @DELETE("backend/controllers/modelos_api.php")
    fun eliminar(@Query("id") id: Int): Call<ResultadoResponse?>

    @GET("backend/controllers/modelos_api.php")
    fun buscar(
        @Query("criterio") criterio: String?,
        @Query("valor") valor: String?
    ): Call<ModelosResponse?>
}